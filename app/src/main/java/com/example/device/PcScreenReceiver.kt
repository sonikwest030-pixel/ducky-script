package com.example.device

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothServerSocket
import android.bluetooth.BluetoothSocket
import android.graphics.Bitmap
import android.graphics.BitmapFactory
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
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.EOFException
import java.io.IOException
import java.io.InputStream
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.nio.charset.StandardCharsets
import java.util.UUID

private const val TAG = "PcScreenReceiver"

data class ScreenStreamState(
    val isListening: Boolean = false,
    val isReceivingFrames: Boolean = false,
    val latestFrame: Bitmap? = null,
    val frameWidth: Int = 0,
    val frameHeight: Int = 0,
    val fps: Int = 0,
    val transportLabel: String = "",
    val statusMessage: String = "Ожидание трансляции реального экрана ПК",
    val phoneIpAddress: String = "",
    val listenPort: Int = PcScreenReceiver.DEFAULT_PORT,
    val btSppActive: Boolean = false
)

/**
 * Real dual-channel live desktop screen receiver supporting:
 * 1. Bluetooth Classic RFCOMM (SPP UUID 00001101-...) binary "DSCR" JPEG stream.
 * 2. Local Wi-Fi / USB-tethering TCP/HTTP Server (port 8728) receiving JPEG frames
 *    and serving the inspectable Windows PowerShell screen capture script (/agent.ps1).
 */
class PcScreenReceiver(
    private val bluetoothManager: BluetoothDeviceManager
) {
    companion object {
        const val DEFAULT_PORT = 8728
        val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
        private val MAGIC_BYTES = "DSCR".toByteArray(StandardCharsets.US_ASCII)
        private const val MAX_FRAME_BYTES = 4_000_000

        fun encodeDscrFrame(jpegBytes: ByteArray): ByteArray {
            val len = jpegBytes.size
            val out = ByteArray(8 + len)
            System.arraycopy(MAGIC_BYTES, 0, out, 0, 4)
            out[4] = ((len ushr 24) and 0xFF).toByte()
            out[5] = ((len ushr 16) and 0xFF).toByte()
            out[6] = ((len ushr 8) and 0xFF).toByte()
            out[7] = (len and 0xFF).toByte()
            System.arraycopy(jpegBytes, 0, out, 8, len)
            return out
        }

        fun readDscrFrames(
            input: InputStream,
            onFrameBytes: (ByteArray) -> Unit
        ) {
            val bis = if (input is BufferedInputStream) input else BufferedInputStream(input, 65536)
            val lenBuf = ByteArray(4)
            while (true) {
                var matched = 0
                while (matched < 4) {
                    val b = bis.read()
                    if (b == -1) return
                    val byteVal = b.toByte()
                    if (byteVal == MAGIC_BYTES[matched]) {
                        matched++
                    } else {
                        matched = if (byteVal == MAGIC_BYTES[0]) 1 else 0
                    }
                }
                if (!readExact(bis, lenBuf, 0, 4)) break
                val len = parseLength(lenBuf, 0)
                if (len !in 16..MAX_FRAME_BYTES) continue
                val payload = ByteArray(len)
                if (!readExact(bis, payload, 0, len)) break
                onFrameBytes(payload)
            }
        }

        private fun parseLength(buf: ByteArray, offset: Int): Int =
            ((buf[offset].toInt() and 0xFF) shl 24) or
                ((buf[offset + 1].toInt() and 0xFF) shl 16) or
                ((buf[offset + 2].toInt() and 0xFF) shl 8) or
                (buf[offset + 3].toInt() and 0xFF)

        private fun readExact(input: InputStream, dest: ByteArray, off: Int, len: Int): Boolean {
            var readTotal = 0
            while (readTotal < len) {
                val n = input.read(dest, off + readTotal, len - readTotal)
                if (n <= 0) return false
                readTotal += n
            }
            return true
        }

        fun buildWindowsScreenAgentScript(hostIp: String, port: Int = DEFAULT_PORT): String {
            val safeHost = hostIp.ifBlank { "192.168.1.100" }
            return """
                param(
                    [string]${'$'}HostIp = "$safeHost",
                    [int]${'$'}Port = $port,
                    [string]${'$'}ComPort = "",
                    [int]${'$'}MaxWidth = 1024,
                    [int]${'$'}Quality = 55
                )
                Add-Type -AssemblyName System.Windows.Forms,System.Drawing
                [System.Windows.Forms.Application]::EnableVisualStyles()
                ${'$'}codec = [System.Drawing.Imaging.ImageCodecInfo]::GetImageEncoders() | Where-Object { ${'$'}_.MimeType -eq 'image/jpeg' } | Select-Object -First 1
                ${'$'}encParams = New-Object System.Drawing.Imaging.EncoderParameters(1)
                ${'$'}encParams.Param[0] = New-Object System.Drawing.Imaging.EncoderParameter([System.Drawing.Imaging.Encoder]::Quality, [long]${'$'}Quality)
                Write-Host "[DuckyScreen] Streaming real desktop -> ${'$'}HostIp`:${'$'}Port (Ctrl+C or close window to stop)" -ForegroundColor Cyan

                ${'$'}stream = ${'$'}null
                ${'$'}tcp = ${'$'}null
                ${'$'}serial = ${'$'}null
                try {
                    if (${'$'}ComPort -ne "") {
                        ${'$'}serial = New-Object System.IO.Ports.SerialPort(${'$'}ComPort, 115200)
                        ${'$'}serial.Open()
                        ${'$'}stream = ${'$'}serial.BaseStream
                    } else {
                        ${'$'}tcp = New-Object System.Net.Sockets.TcpClient(${'$'}HostIp, ${'$'}Port)
                        ${'$'}tcp.NoDelay = ${'$'}true
                        ${'$'}stream = ${'$'}tcp.GetStream()
                    }
                    ${'$'}magic = [System.Text.Encoding]::ASCII.GetBytes("DSCR")
                    while (${'$'}true) {
                        ${'$'}bounds = [System.Windows.Forms.SystemInformation]::VirtualScreen
                        ${'$'}bmp = New-Object System.Drawing.Bitmap(${'$'}bounds.Width, ${'$'}bounds.Height)
                        ${'$'}g = [System.Drawing.Graphics]::FromImage(${'$'}bmp)
                        ${'$'}g.CopyFromScreen(${'$'}bounds.Location, [System.Drawing.Point]::Empty, ${'$'}bounds.Size)
                        ${'$'}g.Dispose()

                        ${'$'}sendBmp = ${'$'}bmp
                        if (${'$'}bounds.Width -gt ${'$'}MaxWidth) {
                            ${'$'}newH = [int](${'$'}bounds.Height * (${'$'}MaxWidth / [double]${'$'}bounds.Width))
                            ${'$'}scaled = New-Object System.Drawing.Bitmap(${'$'}bmp, ${'$'}MaxWidth, ${'$'}newH)
                            ${'$'}bmp.Dispose()
                            ${'$'}sendBmp = ${'$'}scaled
                        }

                        ${'$'}ms = New-Object System.IO.MemoryStream
                        ${'$'}sendBmp.Save(${'$'}ms, ${'$'}codec, ${'$'}encParams)
                        ${'$'}sendBmp.Dispose()
                        ${'$'}bytes = ${'$'}ms.ToArray()
                        ${'$'}ms.Dispose()

                        ${'$'}len = ${'$'}bytes.Length
                        ${'$'}lenBuf = [byte[]]@(
                            [byte]((${'$'}len -shr 24) -band 255),
                            [byte]((${'$'}len -shr 16) -band 255),
                            [byte]((${'$'}len -shr 8) -band 255),
                            [byte](${'$'}len -band 255)
                        )
                        ${'$'}stream.Write(${'$'}magic, 0, 4)
                        ${'$'}stream.Write(${'$'}lenBuf, 0, 4)
                        ${'$'}stream.Write(${'$'}bytes, 0, ${'$'}len)
                        ${'$'}stream.Flush()
                        Start-Sleep -Milliseconds 50
                    }
                } finally {
                    if (${'$'}tcp) { ${'$'}tcp.Close() }
                    if (${'$'}serial) { ${'$'}serial.Close() }
                }
            """.trimIndent()
        }

        fun buildHidLaunchOneLiner(hostIp: String, port: Int = DEFAULT_PORT): String {
            val ip = hostIp.ifBlank { "192.168.1.100" }
            return "\$u='http://$ip:$port/agent.ps1'; iwr \$u -OutFile \"\$env:TEMP\\dscr.ps1\"; powershell -ExecutionPolicy Bypass -File \"\$env:TEMP\\dscr.ps1\""
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _streamState = MutableStateFlow(ScreenStreamState())
    val streamState: StateFlow<ScreenStreamState> = _streamState.asStateFlow()

    private var tcpJob: Job? = null
    private var btServerJob: Job? = null
    private var tcpServerSocket: ServerSocket? = null
    private var btServerSocket: BluetoothServerSocket? = null

    private var frameCountWindow = 0
    private var windowStartMs = System.currentTimeMillis()

    fun refreshLocalIp(): String {
        val ip = findLocalIpv4Address()
        _streamState.update { it.copy(phoneIpAddress = ip) }
        return ip
    }

    fun startReceivers() {
        val ip = findLocalIpv4Address()
        _streamState.update { it.copy(phoneIpAddress = ip) }

        if (tcpJob?.isActive != true) {
            tcpJob = scope.launch { runTcpServerLoop() }
        }
        if (btServerJob?.isActive != true) {
            btServerJob = scope.launch { runBluetoothSppServerLoop() }
        }
    }

    fun stopReceivers() {
        tcpJob?.cancel()
        tcpJob = null
        btServerJob?.cancel()
        btServerJob = null
        try { tcpServerSocket?.close() } catch (_: Exception) {}
        try { btServerSocket?.close() } catch (_: Exception) {}
        tcpServerSocket = null
        btServerSocket = null
        _streamState.update {
            it.copy(
                isListening = false,
                btSppActive = false,
                isReceivingFrames = false,
                statusMessage = "Приёмник экрана остановлен"
            )
        }
    }

    fun clearScreenFrame() {
        _streamState.update {
            it.copy(
                isReceivingFrames = false,
                latestFrame = null,
                fps = 0,
                transportLabel = "",
                statusMessage = "Ожидание новых кадров с компьютера"
            )
        }
    }

    @SuppressLint("MissingPermission")
    fun connectBluetoothSppClient(address: String) {
        val adapter = bluetoothManager.getAdapterForRfcomm() ?: return
        if (!bluetoothManager.hasRfcommConnectPermission()) {
            _streamState.update { it.copy(statusMessage = "Нет разрешения BLUETOOTH_CONNECT для SPP") }
            return
        }
        scope.launch {
            var socket: BluetoothSocket? = null
            try {
                _streamState.update { it.copy(statusMessage = "Подключение к Bluetooth SPP-потоку экрана...") }
                val device = adapter.getRemoteDevice(address)
                socket = device.createRfcommSocketToServiceRecord(SPP_UUID)
                socket.connect()
                _streamState.update {
                    it.copy(
                        transportLabel = "Bluetooth SPP",
                        statusMessage = "Приём экрана по Bluetooth SPP..."
                    )
                }
                readDscrFrames(socket.inputStream) { bytes ->
                    handleDecodedJpeg(bytes, "Bluetooth SPP")
                }
            } catch (e: Exception) {
                Log.w(TAG, "Bluetooth SPP client error", e)
                _streamState.update {
                    it.copy(
                        isReceivingFrames = false,
                        statusMessage = "Bluetooth SPP экран не активен на ПК (${e.localizedMessage ?: "нет потока"})"
                    )
                }
            } finally {
                try { socket?.close() } catch (_: Exception) {}
            }
        }
    }

    private suspend fun runTcpServerLoop() {
        try {
            val server = ServerSocket(DEFAULT_PORT)
            tcpServerSocket = server
            _streamState.update {
                it.copy(
                    isListening = true,
                    statusMessage = "Готов к приёму экрана: ${it.phoneIpAddress.ifBlank { "Wi-Fi" }}:$DEFAULT_PORT и Bluetooth SPP"
                )
            }
            while (scope.isActive && !server.isClosed) {
                val client = server.accept()
                scope.launch { handleIncomingTcpClient(client) }
            }
        } catch (e: Exception) {
            if (e !is IOException || tcpServerSocket != null) {
                Log.w(TAG, "TCP screen server stopped", e)
            }
        }
    }

    private fun handleIncomingTcpClient(socket: Socket) {
        socket.use { sock ->
            try {
                sock.soTimeout = 15_000
                val bis = BufferedInputStream(sock.getInputStream(), 65536)
                bis.mark(16)
                val peek = ByteArray(4)
                val n = bis.read(peek)
                if (n <= 0) return
                val head = String(peek, 0, n, StandardCharsets.US_ASCII)
                bis.reset()

                if (head == "DSCR") {
                    _streamState.update {
                        it.copy(
                            transportLabel = "Wi-Fi TCP",
                            statusMessage = "Получение экрана ПК по локальному каналу..."
                        )
                    }
                    readDscrFrames(bis) { bytes ->
                        handleDecodedJpeg(bytes, "Wi-Fi TCP")
                    }
                    _streamState.update {
                        it.copy(
                            isReceivingFrames = false,
                            fps = 0,
                            statusMessage = "Поток экрана ПК завершён"
                        )
                    }
                } else {
                    handleHttpClient(bis, sock)
                }
            } catch (e: Exception) {
                Log.w(TAG, "Client handler ended", e)
            }
        }
    }

    private fun handleHttpClient(bis: BufferedInputStream, sock: Socket) {
        val out = sock.getOutputStream()
        val requestLine = readAsciiLine(bis) ?: return
        var contentLength = 0
        while (true) {
            val hdr = readAsciiLine(bis) ?: break
            if (hdr.isEmpty()) break
            if (hdr.startsWith("Content-Length:", ignoreCase = true)) {
                contentLength = hdr.substringAfter(':').trim().toIntOrNull() ?: 0
            }
        }

        val parts = requestLine.split(' ')
        val method = parts.getOrNull(0).orEmpty().uppercase()
        val path = parts.getOrNull(1).orEmpty()

        when {
            method == "GET" && path.startsWith("/agent.ps1") -> {
                val ip = sock.localAddress?.hostAddress?.takeIf { !it.contains(":") }.orEmpty()
                    .ifBlank { findLocalIpv4Address() }
                val scriptBytes = buildWindowsScreenAgentScript(ip, DEFAULT_PORT)
                    .toByteArray(StandardCharsets.UTF_8)
                val headers = buildString {
                    append("HTTP/1.1 200 OK\r\n")
                    append("Content-Type: text/plain; charset=utf-8\r\n")
                    append("Content-Length: ${scriptBytes.size}\r\n")
                    append("Connection: close\r\n\r\n")
                }.toByteArray(StandardCharsets.US_ASCII)
                out.write(headers)
                out.write(scriptBytes)
                out.flush()
            }

            method == "POST" && path.startsWith("/frame") && contentLength in 16..MAX_FRAME_BYTES -> {
                val body = ByteArray(contentLength)
                var read = 0
                while (read < contentLength) {
                    val c = bis.read(body, read, contentLength - read)
                    if (c <= 0) throw EOFException("Incomplete HTTP JPEG body")
                    read += c
                }
                handleDecodedJpeg(body, "Wi-Fi HTTP")
                val ok = "HTTP/1.1 200 OK\r\nContent-Length: 2\r\nConnection: close\r\n\r\nOK"
                    .toByteArray(StandardCharsets.US_ASCII)
                out.write(ok)
                out.flush()
            }

            else -> {
                val resp = "HTTP/1.1 200 OK\r\nContent-Type: text/plain; charset=utf-8\r\nContent-Length: 18\r\nConnection: close\r\n\r\nDuckyScreen Ready\n"
                    .toByteArray(StandardCharsets.US_ASCII)
                out.write(resp)
                out.flush()
            }
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun runBluetoothSppServerLoop() {
        val adapter: BluetoothAdapter = bluetoothManager.getAdapterForRfcomm() ?: return
        if (!bluetoothManager.hasRfcommConnectPermission() || !adapter.isEnabled) return

        try {
            val server = adapter.listenUsingRfcommWithServiceRecord("DuckyScreenStream", SPP_UUID)
            btServerSocket = server
            _streamState.update { it.copy(btSppActive = true) }
            while (scope.isActive) {
                val client = server.accept() ?: break
                scope.launch {
                    client.use { btSock ->
                        try {
                            readDscrFrames(btSock.inputStream) { bytes ->
                                handleDecodedJpeg(bytes, "Bluetooth SPP")
                            }
                        } catch (e: Exception) {
                            Log.w(TAG, "BT SPP stream closed", e)
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "BT SPP listener unavailable", e)
            _streamState.update { it.copy(btSppActive = false) }
        }
    }

    private fun handleDecodedJpeg(bytes: ByteArray, transport: String) {
        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return
        frameCountWindow++
        val now = System.currentTimeMillis()
        val elapsed = now - windowStartMs
        val currentFps = if (elapsed >= 1000L) {
            val computed = ((frameCountWindow * 1000L) / elapsed).toInt().coerceAtLeast(1)
            frameCountWindow = 0
            windowStartMs = now
            computed
        } else {
            _streamState.value.fps.coerceAtLeast(1)
        }
        _streamState.update {
            it.copy(
                isReceivingFrames = true,
                latestFrame = bmp,
                frameWidth = bmp.width,
                frameHeight = bmp.height,
                fps = currentFps,
                transportLabel = transport,
                statusMessage = "Экран ПК: ${bmp.width}×${bmp.height} ($currentFps FPS • $transport)"
            )
        }
    }

    private fun readAsciiLine(bis: InputStream): String? {
        val baos = ByteArrayOutputStream()
        while (true) {
            val b = bis.read()
            if (b == -1) return if (baos.size() == 0) null else baos.toString("UTF-8").trimEnd('\r')
            if (b == '\n'.code) return baos.toString("UTF-8").trimEnd('\r')
            baos.write(b)
        }
    }

    private fun findLocalIpv4Address(): String {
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
}
