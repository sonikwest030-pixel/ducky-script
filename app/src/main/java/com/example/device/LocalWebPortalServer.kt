package com.example.device

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.security.SecureRandom
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

private const val PORTAL_TAG = "LocalWebPortal"

data class PortalFileEntry(
    val id: String,
    val displayName: String,
    val diskName: String,
    val sizeBytes: Long,
    val fromVisitor: Boolean,
    val addedAtMs: Long = System.currentTimeMillis()
)

enum class ControlRequestStatus { PENDING, APPROVED, DENIED, REVOKED }

data class ControlAccessRequest(
    val id: String,
    val deviceName: String,
    val clientIp: String,
    val status: ControlRequestStatus = ControlRequestStatus.PENDING,
    val issuedToken: String? = null,
    val requestedAtMs: Long = System.currentTimeMillis()
)

data class WebPortalState(
    val isRunning: Boolean = false,
    val port: Int = LocalWebPortalServer.DEFAULT_PORT,
    val localIp: String = "",
    val portalUrl: String = "",
    val pinRequired: Boolean = false,
    val pinCode: String = "",
    val isScreenSharing: Boolean = false,
    val isMediaProjectionActive: Boolean = false,
    val sharedFiles: List<PortalFileEntry> = emptyList(),
    val pendingControlRequests: List<ControlAccessRequest> = emptyList(),
    val approvedControllerName: String? = null,
    val liveSyncedText: String = "",
    val lastControlAction: String = "",
    val lastPointerNorm: Pair<Float, Float>? = null,
    val visitorCountEstimate: Int = 0,
    val statusMessage: String = "Веб-портал готов к запуску"
)

class LocalWebPortalServer(
    private val context: Context,
    private val onControlTouch: (normX: Float, normY: Float, action: String) -> Unit,
    private val onControlText: (text: String) -> Unit,
    private val onControlKey: (keyName: String) -> Unit
) {
    companion object {
        const val DEFAULT_PORT = 8730
        private const val MAX_UPLOAD_BYTES = 25 * 1024 * 1024L
        private val secureRandom = SecureRandom()

        fun generatePin(): String = "%04d".format(secureRandom.nextInt(10_000))

        fun generateToken(): String {
            val bytes = ByteArray(16)
            secureRandom.nextBytes(bytes)
            return bytes.joinToString("") { "%02x".format(it) }
        }

        fun sanitizeFileName(raw: String): String {
            val trimmed = raw.substringAfterLast('/').substringAfterLast('\\').trim()
            val cleaned = trimmed.replace(Regex("[^a-zA-Zа-яА-Я0-9._ -]"), "_").trim('.')
            return cleaned.ifBlank { "file_${System.currentTimeMillis()}.bin" }.take(80)
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val portalDir: File = File(context.filesDir, "portal_files").apply { mkdirs() }
    private val filesMap = ConcurrentHashMap<String, PortalFileEntry>()
    private val requestsMap = ConcurrentHashMap<String, ControlAccessRequest>()
    private val seenClientIps = ConcurrentHashMap.newKeySet<String>()

    @Volatile
    private var latestPhoneScreenJpeg: ByteArray? = null

    @Volatile
    private var activeControlToken: String? = null

    private var serverJob: Job? = null
    private var serverSocket: ServerSocket? = null

    private val _state = MutableStateFlow(
        WebPortalState(
            pinCode = generatePin(),
            localIp = findLocalIpv4(),
            portalUrl = buildPortalUrl(findLocalIpv4(), DEFAULT_PORT)
        )
    )
    val state: StateFlow<WebPortalState> = _state.asStateFlow()

    init {
        ScreenShareHolder.onFrameCaptured = { jpeg ->
            latestPhoneScreenJpeg = jpeg
            if (!_state.value.isMediaProjectionActive) {
                _state.update { it.copy(isScreenSharing = true, isMediaProjectionActive = true) }
            }
        }
        ScreenShareHolder.onServiceStopped = {
            latestPhoneScreenJpeg = null
            _state.update { it.copy(isMediaProjectionActive = false) }
        }
    }

    fun startServer() {
        val ip = findLocalIpv4()
        if (serverJob?.isActive == true) {
            _state.update {
                it.copy(localIp = ip, portalUrl = buildPortalUrl(ip, it.port))
            }
            return
        }
        serverJob = scope.launch {
            var boundPort = DEFAULT_PORT
            val srv = try {
                ServerSocket(DEFAULT_PORT)
            } catch (_: Exception) {
                ServerSocket(0).also { boundPort = it.localPort }
            }
            serverSocket = srv
            val resolvedIp = findLocalIpv4()
            _state.update {
                it.copy(
                    isRunning = true,
                    port = boundPort,
                    localIp = resolvedIp,
                    portalUrl = buildPortalUrl(resolvedIp, boundPort),
                    statusMessage = "Сайт запущен: ${buildPortalUrl(resolvedIp, boundPort)}"
                )
            }
            try {
                while (scope.isActive && !srv.isClosed) {
                    val client = srv.accept()
                    scope.launch { handleClient(client) }
                }
            } catch (e: Exception) {
                if (serverSocket != null) {
                    Log.w(PORTAL_TAG, "Web portal server stopped", e)
                }
            } finally {
                _state.update {
                    it.copy(
                        isRunning = false,
                        statusMessage = "Веб-портал остановлен"
                    )
                }
            }
        }
    }

    fun stopServer() {
        serverJob?.cancel()
        serverJob = null
        try { serverSocket?.close() } catch (_: Exception) {}
        serverSocket = null
        stopScreenSharing()
        _state.update {
            it.copy(
                isRunning = false,
                statusMessage = "Веб-портал остановлен"
            )
        }
    }

    fun setCanvasScreenSharing(enabled: Boolean) {
        _state.update {
            it.copy(
                isScreenSharing = enabled,
                statusMessage = if (enabled) "Показ экрана на сайте включён" else "Показ экрана на сайте остановлен"
            )
        }
    }

    fun stopScreenSharing() {
        latestPhoneScreenJpeg = null
        ScreenShareForegroundService.stop(context)
        _state.update {
            it.copy(isScreenSharing = false, isMediaProjectionActive = false)
        }
    }

    fun setPinRequired(required: Boolean) {
        _state.update {
            val pin = if (it.pinCode.isBlank()) generatePin() else it.pinCode
            it.copy(pinRequired = required, pinCode = pin)
        }
    }

    fun regeneratePin() {
        _state.update { it.copy(pinCode = generatePin()) }
    }

    fun updateLiveSyncedText(text: String) {
        _state.update { it.copy(liveSyncedText = text) }
    }

    fun addSharedBytes(rawName: String, bytes: ByteArray, fromVisitor: Boolean = false): PortalFileEntry {
        val safeName = sanitizeFileName(rawName)
        val id = UUID.randomUUID().toString()
        val diskName = "$id.bin"
        val dest = resolveConfinedFile(diskName)
        FileOutputStream(dest).use { it.write(bytes) }
        val entry = PortalFileEntry(
            id = id,
            displayName = safeName,
            diskName = diskName,
            sizeBytes = bytes.size.toLong(),
            fromVisitor = fromVisitor
        )
        filesMap[id] = entry
        syncFilesState()
        return entry
    }

    fun addSharedUri(uri: Uri): Result<PortalFileEntry> {
        return try {
            val displayName = queryDisplayName(uri) ?: "shared_file"
            val safeName = sanitizeFileName(displayName)
            val id = UUID.randomUUID().toString()
            val diskName = "$id.bin"
            val dest = resolveConfinedFile(diskName)
            var totalBytes = 0L
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { out ->
                    val buf = ByteArray(16 * 1024)
                    while (true) {
                        val n = input.read(buf)
                        if (n <= 0) break
                        totalBytes += n
                        if (totalBytes > MAX_UPLOAD_BYTES) {
                            dest.delete()
                            return Result.failure(IllegalArgumentException("Файл превышает лимит 25 МБ"))
                        }
                        out.write(buf, 0, n)
                    }
                }
            } ?: return Result.failure(IllegalStateException("Не удалось открыть выбранный файл"))

            val entry = PortalFileEntry(
                id = id,
                displayName = safeName,
                diskName = diskName,
                sizeBytes = totalBytes,
                fromVisitor = false
            )
            filesMap[id] = entry
            syncFilesState()
            Result.success(entry)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun removeFile(id: String) {
        val removed = filesMap.remove(id)
        if (removed != null) {
            runCatching { resolveConfinedFile(removed.diskName).delete() }
            syncFilesState()
        }
    }

    fun readFileAsText(id: String): String? {
        val entry = filesMap[id] ?: return null
        if (entry.sizeBytes > 512 * 1024L) return null
        val file = resolveConfinedFile(entry.diskName)
        if (!file.exists()) return null
        return file.readText(StandardCharsets.UTF_8)
    }

    fun readFileBytes(id: String): Pair<String, ByteArray>? {
        val entry = filesMap[id] ?: return null
        val file = resolveConfinedFile(entry.diskName)
        if (!file.exists()) return null
        return entry.displayName to file.readBytes()
    }

    fun approveControlRequest(requestId: String) {
        val req = requestsMap[requestId] ?: return
        val token = generateToken()
        activeControlToken = token
        val updated = req.copy(status = ControlRequestStatus.APPROVED, issuedToken = token)
        requestsMap[requestId] = updated
        // Revoke older approved sessions
        requestsMap.keys.forEach { key ->
            if (key != requestId && requestsMap[key]?.status == ControlRequestStatus.APPROVED) {
                requestsMap[key] = requestsMap[key]!!.copy(status = ControlRequestStatus.REVOKED, issuedToken = null)
            }
        }
        syncControlState(approvedName = req.deviceName, action = "Разрешён доступ для «${req.deviceName}»")
    }

    fun denyControlRequest(requestId: String) {
        val req = requestsMap[requestId] ?: return
        requestsMap[requestId] = req.copy(status = ControlRequestStatus.DENIED, issuedToken = null)
        syncControlState(approvedName = _state.value.approvedControllerName, action = "Отклонён запрос «${req.deviceName}»")
    }

    fun revokeControlAccess() {
        activeControlToken = null
        requestsMap.keys.forEach { key ->
            val item = requestsMap[key] ?: return@forEach
            if (item.status == ControlRequestStatus.APPROVED || item.status == ControlRequestStatus.PENDING) {
                requestsMap[key] = item.copy(status = ControlRequestStatus.REVOKED, issuedToken = null)
            }
        }
        syncControlState(approvedName = null, action = "Доступ управления отозван")
    }

    private fun handleClient(socket: Socket) {
        socket.use { sock ->
            try {
                sock.soTimeout = 15_000
                val clientIp = sock.inetAddress?.hostAddress ?: "local"
                seenClientIps.add(clientIp)
                val bis = BufferedInputStream(sock.getInputStream(), 65536)
                val out = sock.getOutputStream()

                val requestLine = readLineAscii(bis) ?: return
                val headers = mutableMapOf<String, String>()
                while (true) {
                    val line = readLineAscii(bis) ?: break
                    if (line.isEmpty()) break
                    val idx = line.indexOf(':')
                    if (idx > 0) {
                        headers[line.substring(0, idx).trim().lowercase()] =
                            line.substring(idx + 1).trim()
                    }
                }

                val parts = requestLine.split(' ')
                val method = parts.getOrNull(0).orEmpty().uppercase()
                val rawTarget = parts.getOrNull(1).orEmpty()
                val path = rawTarget.substringBefore('?')
                val query = parseQuery(rawTarget.substringAfter('?', ""))
                val contentLength = headers["content-length"]?.toIntOrNull()?.coerceAtLeast(0) ?: 0

                if (method == "GET" && (path == "/" || path == "/index.html")) {
                    val html = PortalWebPageHtml.buildHtml().toByteArray(StandardCharsets.UTF_8)
                    writeResponse(out, 200, "text/html; charset=utf-8", html)
                    return
                }

                if (_state.value.pinRequired) {
                    val suppliedPin = headers["x-portal-pin"] ?: query["pin"].orEmpty()
                    if (suppliedPin != _state.value.pinCode) {
                        drainBody(bis, contentLength)
                        writeJson(out, 401, JSONObject().put("error", "PIN required"))
                        return
                    }
                }

                when {
                    method == "GET" && path == "/api/state" -> {
                        val reqId = query["requestId"].orEmpty()
                        val req = if (reqId.isNotEmpty()) requestsMap[reqId] else null
                        val authToken = headers["authorization"]?.removePrefix("Bearer ")?.trim()
                        val tokenValid = !authToken.isNullOrEmpty() && authToken == activeControlToken

                        val filesJson = JSONArray()
                        _state.value.sharedFiles.forEach { f ->
                            filesJson.put(
                                JSONObject()
                                    .put("id", f.id)
                                    .put("name", f.displayName)
                                    .put("size", f.sizeBytes)
                                    .put("fromVisitor", f.fromVisitor)
                            )
                        }

                        val json = JSONObject()
                            .put("isScreenSharing", _state.value.isScreenSharing)
                            .put("liveText", _state.value.liveSyncedText)
                            .put("files", filesJson)
                            .put("tokenValid", tokenValid)
                            .put("controlStatus", req?.status?.name ?: "NONE")
                        if (req?.status == ControlRequestStatus.APPROVED && req.issuedToken != null) {
                            json.put("controlToken", req.issuedToken)
                        }
                        writeJson(out, 200, json)
                    }

                    method == "GET" && path == "/api/files" -> {
                        val filesJson = JSONArray()
                        _state.value.sharedFiles.forEach { f ->
                            filesJson.put(
                                JSONObject()
                                    .put("id", f.id)
                                    .put("name", f.displayName)
                                    .put("size", f.sizeBytes)
                            )
                        }
                        writeJson(out, 200, JSONObject().put("files", filesJson))
                    }

                    method == "GET" && path == "/api/download" -> {
                        val id = query["id"].orEmpty()
                        val entry = filesMap[id]
                        val file = entry?.let { resolveConfinedFile(it.diskName) }
                        if (entry == null || file == null || !file.exists()) {
                            writeResponse(out, 404, "text/plain; charset=utf-8", "File not found".toByteArray())
                        } else {
                            val headerSafeName = entry.displayName.replace("\"", "_").replace("\r", "").replace("\n", "")
                            val header = buildString {
                                append("HTTP/1.1 200 OK\r\n")
                                append("Content-Type: application/octet-stream\r\n")
                                append("Content-Disposition: attachment; filename=\"$headerSafeName\"\r\n")
                                append("Content-Length: ${file.length()}\r\n")
                                append("Connection: close\r\n\r\n")
                            }.toByteArray(StandardCharsets.US_ASCII)
                            out.write(header)
                            FileInputStream(file).use { fis ->
                                val buf = ByteArray(16384)
                                while (true) {
                                    val n = fis.read(buf)
                                    if (n <= 0) break
                                    out.write(buf, 0, n)
                                }
                            }
                            out.flush()
                        }
                    }

                    method == "POST" && path == "/api/upload" -> {
                        if (contentLength <= 0 || contentLength > MAX_UPLOAD_BYTES) {
                            drainBody(bis, contentLength.coerceAtMost(2_000_000))
                            writeJson(out, 413, JSONObject().put("error", "Invalid or oversized upload"))
                            return
                        }
                        val rawName = query["name"].orEmpty().ifBlank { "upload.bin" }
                        val safeName = sanitizeFileName(rawName)
                        val id = UUID.randomUUID().toString()
                        val diskName = "$id.bin"
                        val dest = resolveConfinedFile(diskName)
                        var remaining = contentLength
                        FileOutputStream(dest).use { fos ->
                            val buf = ByteArray(16384)
                            while (remaining > 0) {
                                val toRead = minOf(buf.size, remaining)
                                val n = bis.read(buf, 0, toRead)
                                if (n <= 0) break
                                fos.write(buf, 0, n)
                                remaining -= n
                            }
                        }
                        val entry = PortalFileEntry(
                            id = id,
                            displayName = safeName,
                            diskName = diskName,
                            sizeBytes = dest.length(),
                            fromVisitor = true
                        )
                        filesMap[id] = entry
                        syncFilesState()
                        writeJson(out, 200, JSONObject().put("id", id).put("name", safeName))
                    }

                    method == "GET" && path == "/api/screen.jpg" -> {
                        val state = _state.value
                        if (!state.isScreenSharing) {
                            writeResponse(out, 404, "text/plain", "Screen sharing paused".toByteArray())
                            return
                        }
                        val jpg = latestPhoneScreenJpeg ?: renderWorkspacePreviewJpeg(state)
                        writeResponse(out, 200, "image/jpeg", jpg)
                    }

                    method == "POST" && path == "/api/control/request" -> {
                        val bodyBytes = readFixedBody(bis, contentLength.coerceAtMost(8192))
                        val reqJson = runCatching { JSONObject(String(bodyBytes, StandardCharsets.UTF_8)) }.getOrNull()
                        val devName = (reqJson?.optString("deviceName").orEmpty().ifBlank { "Устройство ($clientIp)" }).take(48)
                        val reqId = generateToken()
                        requestsMap[reqId] = ControlAccessRequest(
                            id = reqId,
                            deviceName = devName,
                            clientIp = clientIp,
                            status = ControlRequestStatus.PENDING
                        )
                        syncControlState(
                            approvedName = _state.value.approvedControllerName,
                            action = "Запрос доступа от «$devName»"
                        )
                        writeJson(out, 200, JSONObject().put("requestId", reqId))
                    }

                    method == "POST" && path == "/api/control/touch" -> {
                        if (!isControlAuthorized(headers)) {
                            drainBody(bis, contentLength)
                            writeJson(out, 403, JSONObject().put("error", "Control not approved"))
                            return
                        }
                        val body = String(readFixedBody(bis, contentLength.coerceAtMost(4096)), StandardCharsets.UTF_8)
                        val json = runCatching { JSONObject(body) }.getOrNull()
                        val nx = (json?.optDouble("x", 0.5) ?: 0.5).toFloat().coerceIn(0f, 1f)
                        val ny = (json?.optDouble("y", 0.5) ?: 0.5).toFloat().coerceIn(0f, 1f)
                        val act = json?.optString("action", "tap").orEmpty().take(16)
                        _state.update {
                            it.copy(
                                lastPointerNorm = nx to ny,
                                lastControlAction = "Веб-клик (${(nx * 100).toInt()}%, ${(ny * 100).toInt()}%)"
                            )
                        }
                        onControlTouch(nx, ny, act)
                        writeJson(out, 200, JSONObject().put("ok", true))
                    }

                    method == "POST" && path == "/api/control/text" -> {
                        if (!isControlAuthorized(headers)) {
                            drainBody(bis, contentLength)
                            writeJson(out, 403, JSONObject().put("error", "Control not approved"))
                            return
                        }
                        val body = String(readFixedBody(bis, contentLength.coerceAtMost(8192)), StandardCharsets.UTF_8)
                        val text = runCatching { JSONObject(body).optString("text") }.getOrNull().orEmpty().take(500)
                        if (text.isNotEmpty()) {
                            onControlText(text)
                            _state.update {
                                it.copy(lastControlAction = "Веб-ввод текста (${text.take(24)})")
                            }
                        }
                        writeJson(out, 200, JSONObject().put("ok", true))
                    }

                    method == "POST" && path == "/api/control/key" -> {
                        if (!isControlAuthorized(headers)) {
                            drainBody(bis, contentLength)
                            writeJson(out, 403, JSONObject().put("error", "Control not approved"))
                            return
                        }
                        val body = String(readFixedBody(bis, contentLength.coerceAtMost(2048)), StandardCharsets.UTF_8)
                        val key = runCatching { JSONObject(body).optString("key") }.getOrNull().orEmpty().uppercase().take(20)
                        if (key.isNotEmpty()) {
                            onControlKey(key)
                            _state.update { it.copy(lastControlAction = "Веб-клавиша: $key") }
                        }
                        writeJson(out, 200, JSONObject().put("ok", true))
                    }

                    else -> writeResponse(out, 404, "text/plain", "Not Found".toByteArray())
                }
            } catch (e: Exception) {
                Log.w(PORTAL_TAG, "HTTP handler error", e)
            }
        }
    }

    private fun isControlAuthorized(headers: Map<String, String>): Boolean {
        val token = headers["authorization"]?.removePrefix("Bearer ")?.trim().orEmpty()
        val active = activeControlToken ?: return false
        return token.isNotEmpty() && token == active
    }

    private fun resolveConfinedFile(diskName: String): File {
        val target = File(portalDir, diskName).canonicalFile
        val basePath = portalDir.canonicalFile.path + File.separator
        require(target.path.startsWith(basePath)) { "Path escapes portal sandbox" }
        return target
    }

    private fun syncFilesState() {
        val list = filesMap.values.sortedByDescending { it.addedAtMs }
        _state.update { it.copy(sharedFiles = list, visitorCountEstimate = seenClientIps.size) }
    }

    private fun syncControlState(approvedName: String?, action: String) {
        val pending = requestsMap.values
            .filter { it.status == ControlRequestStatus.PENDING }
            .sortedByDescending { it.requestedAtMs }
        _state.update {
            it.copy(
                pendingControlRequests = pending,
                approvedControllerName = approvedName,
                lastControlAction = action,
                visitorCountEstimate = seenClientIps.size
            )
        }
    }

    private fun renderWorkspacePreviewJpeg(state: WebPortalState): ByteArray {
        val w = 720
        val h = 440
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.rgb(9, 13, 24))

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(0, 229, 255)
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRect(12f, 12f, (w - 12).toFloat(), (h - 12).toFloat(), borderPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(0, 229, 255)
            textSize = 26f
            isFakeBoldText = true
        }
        canvas.drawText("DuckyScript Studio • Живой холст", 32f, 54f, titlePaint)

        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(230, 240, 255)
            textSize = 22f
        }
        val lines = state.liveSyncedText.ifBlank { "Пишите во вкладке «Живой ввод» — текст сразу появится здесь..." }
            .chunked(46)
            .take(10)
        var y = 104f
        lines.forEach { ln ->
            canvas.drawText(ln, 32f, y, bodyPaint)
            y += 32f
        }

        state.lastPointerNorm?.let { (nx, ny) ->
            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(255, 61, 113) }
            canvas.drawCircle(nx * w, ny * h, 10f, dotPaint)
        }

        val baos = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, 70, baos)
        bmp.recycle()
        return baos.toByteArray()
    }

    private fun queryDisplayName(uri: Uri): String? {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) return cursor.getString(idx)
            }
        }
        return uri.lastPathSegment
    }

    private fun parseQuery(raw: String): Map<String, String> {
        if (raw.isBlank()) return emptyMap()
        return raw.split('&').mapNotNull { pair ->
            val eq = pair.indexOf('=')
            if (eq <= 0) null
            else runCatching {
                URLDecoder.decode(pair.substring(0, eq), "UTF-8") to
                    URLDecoder.decode(pair.substring(eq + 1), "UTF-8")
            }.getOrNull()
        }.toMap()
    }

    private fun readLineAscii(bis: InputStream): String? {
        val baos = ByteArrayOutputStream()
        while (true) {
            val b = bis.read()
            if (b == -1) return if (baos.size() == 0) null else baos.toString("UTF-8").trimEnd('\r')
            if (b == '\n'.code) return baos.toString("UTF-8").trimEnd('\r')
            baos.write(b)
        }
    }

    private fun readFixedBody(bis: InputStream, length: Int): ByteArray {
        val out = ByteArray(length)
        var read = 0
        while (read < length) {
            val n = bis.read(out, read, length - read)
            if (n <= 0) break
            read += n
        }
        return if (read == length) out else out.copyOf(read)
    }

    private fun drainBody(bis: InputStream, length: Int) {
        if (length <= 0) return
        val buf = ByteArray(minOf(4096, length))
        var rem = length
        while (rem > 0) {
            val n = bis.read(buf, 0, minOf(buf.size, rem))
            if (n <= 0) break
            rem -= n
        }
    }

    private fun writeJson(out: java.io.OutputStream, code: Int, json: JSONObject) {
        writeResponse(out, code, "application/json; charset=utf-8", json.toString().toByteArray(StandardCharsets.UTF_8))
    }

    private fun writeResponse(out: java.io.OutputStream, code: Int, contentType: String, body: ByteArray) {
        val statusText = when (code) {
            200 -> "OK"
            401 -> "Unauthorized"
            403 -> "Forbidden"
            404 -> "Not Found"
            413 -> "Payload Too Large"
            else -> "Error"
        }
        val headers = buildString {
            append("HTTP/1.1 $code $statusText\r\n")
            append("Content-Type: $contentType\r\n")
            append("Content-Length: ${body.size}\r\n")
            append("Cache-Control: no-store\r\n")
            append("Connection: close\r\n\r\n")
        }.toByteArray(StandardCharsets.US_ASCII)
        out.write(headers)
        out.write(body)
        out.flush()
    }

    private fun buildPortalUrl(ip: String, port: Int): String =
        if (ip.isNotBlank()) "http://$ip:$port" else "http://127.0.0.1:$port"

    private fun findLocalIpv4(): String {
        return try {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return ""
            val candidates = mutableListOf<String>()
            while (interfaces.hasMoreElements()) {
                val ni = interfaces.nextElement()
                if (!ni.isUp || ni.isLoopback) continue
                val addrs = ni.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val host = addr.hostAddress.orEmpty()
                        if (host.startsWith("192.168.") || host.startsWith("10.") || host.startsWith("172.")) {
                            candidates.add(host)
                        }
                    }
                }
            }
            candidates.firstOrNull { it.startsWith("192.168.") } ?: candidates.firstOrNull().orEmpty()
        } catch (_: Exception) {
            ""
        }
    }

    fun release() {
        stopServer()
        ScreenShareHolder.onFrameCaptured = null
        ScreenShareHolder.onServiceStopped = null
    }
}
