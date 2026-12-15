package com.example.execution

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlin.math.sqrt

interface SandboxBridge {
    suspend fun onPrint(text: String)
    suspend fun onDelay(ms: Long)
    suspend fun onDuckyCommand(commandLine: String)
    suspend fun checkPauseAndCancel()
}

class SandboxExecutionException(message: String) : RuntimeException(message)

private class ReturnSignal(val value: Any?) : RuntimeException()
private class BreakSignal : RuntimeException()
private class ContinueSignal : RuntimeException()

/**
 * Pure-Kotlin isolated Python subset interpreter running strictly inside app memory.
 * Blocks OS/network/shell modules while supporting core Python automation logic.
 */
class IsolatedPythonRunner(private val bridge: SandboxBridge) {

    private data class PyLine(val lineNum: Int, val indent: Int, val text: String)
    private data class PyFunction(val params: List<String>, val body: List<PyLine>)

    private val globals = linkedMapOf<String, Any?>()
    private val functions = linkedMapOf<String, PyFunction>()
    private var stepCounter = 0
    private val maxSteps = 10_000

    suspend fun run(code: String) {
        val parsed = parseLines(code)
        executeBlock(parsed, globals)
    }

    private fun parseLines(code: String): List<PyLine> {
        val result = mutableListOf<PyLine>()
        val rawLines = code.split('\n')
        val buffer = StringBuilder()
        var startLineNum = 1
        var startIndent = 0
        var openDepth = 0

        for (idx in rawLines.indices) {
            val clean = stripCommentOutsideQuotes(rawLines[idx])
            if (clean.isBlank() && openDepth == 0) continue

            val trimmed = clean.trim()
            if (openDepth == 0) {
                startLineNum = idx + 1
                startIndent = clean.takeWhile { it == ' ' || it == '\t' }
                    .sumOf { if (it == '\t') 4 else 1 }
                buffer.clear()
                buffer.append(trimmed)
            } else if (trimmed.isNotEmpty()) {
                buffer.append(' ').append(trimmed)
            }

            openDepth += countBracketDeltaOutsideStrings(clean)
            if (openDepth < 0) openDepth = 0

            if (openDepth == 0 && buffer.isNotEmpty()) {
                result.add(PyLine(startLineNum, startIndent, buffer.toString()))
                buffer.clear()
            }
        }
        if (buffer.isNotEmpty()) {
            result.add(PyLine(startLineNum, startIndent, buffer.toString()))
        }
        return result
    }

    private fun countBracketDeltaOutsideStrings(line: String): Int {
        var delta = 0
        var inSingle = false
        var inDouble = false
        var esc = false
        for (c in line) {
            if (esc) {
                esc = false
                continue
            }
            if (c == '\\') {
                esc = true
                continue
            }
            if (c == '\'' && !inDouble) inSingle = !inSingle
            else if (c == '"' && !inSingle) inDouble = !inDouble
            else if (!inSingle && !inDouble) {
                when (c) {
                    '(', '[', '{' -> delta++
                    ')', ']', '}' -> delta--
                }
            }
        }
        return delta
    }

    private fun stripCommentOutsideQuotes(line: String): String {
        var inSingle = false
        var inDouble = false
        var esc = false
        for (i in line.indices) {
            val c = line[i]
            if (esc) {
                esc = false; continue
            }
            if (c == '\\') {
                esc = true; continue
            }
            if (c == '\'' && !inDouble) inSingle = !inSingle
            else if (c == '"' && !inSingle) inDouble = !inDouble
            else if (c == '#' && !inSingle && !inDouble) return line.substring(0, i)
        }
        return line
    }

    private suspend fun executeBlock(lines: List<PyLine>, env: MutableMap<String, Any?>) {
        var i = 0
        while (i < lines.size) {
            bridge.checkPauseAndCancel()
            currentCoroutineContext().ensureActive()
            if (++stepCounter > maxSteps) {
                throw SandboxExecutionException("Превышен лимит шагов ($maxSteps) — возможен бесконечный цикл")
            }

            val line = lines[i]
            val text = line.text

            when {
                text.startsWith("import ") -> {
                    val mod = text.removePrefix("import ").trim().substringBefore(" as ").trim()
                    handleImport(mod, line.lineNum)
                    i++
                }

                text.startsWith("from ") -> {
                    val mod = text.removePrefix("from ").substringBefore(" import ").trim()
                    handleImport(mod, line.lineNum)
                    i++
                }

                text.startsWith("def ") && text.endsWith(":") -> {
                    val sig = text.removePrefix("def ").removeSuffix(":").trim()
                    val name = sig.substringBefore("(").trim()
                    val paramsRaw = sig.substringAfter("(", "").substringBeforeLast(")")
                    val params = paramsRaw.split(',').map { it.trim() }.filter { it.isNotEmpty() }
                    val (body, nextIdx) = collectIndentedBlock(lines, i + 1, line.indent)
                    functions[name] = PyFunction(params, body)
                    i = nextIdx
                }

                text.startsWith("if ") && text.endsWith(":") -> {
                    i = handleIfChain(lines, i, env)
                }

                text.startsWith("for ") && text.endsWith(":") -> {
                    val header = text.removePrefix("for ").removeSuffix(":").trim()
                    val varName = header.substringBefore(" in ").trim()
                    val iterExpr = header.substringAfter(" in ").trim()
                    val iterable = toIterable(evalExpr(iterExpr, env), line.lineNum)
                    val (body, nextIdx) = collectIndentedBlock(lines, i + 1, line.indent)
                    for (item in iterable) {
                        bridge.checkPauseAndCancel()
                        env[varName] = item
                        try {
                            executeBlock(body, env)
                        } catch (_: ContinueSignal) {
                            continue
                        } catch (_: BreakSignal) {
                            break
                        }
                    }
                    i = nextIdx
                }

                text.startsWith("while ") && text.endsWith(":") -> {
                    val condExpr = text.removePrefix("while ").removeSuffix(":").trim()
                    val (body, nextIdx) = collectIndentedBlock(lines, i + 1, line.indent)
                    while (isTruthy(evalExpr(condExpr, env))) {
                        bridge.checkPauseAndCancel()
                        if (++stepCounter > maxSteps) {
                            throw SandboxExecutionException("Превышен лимит шагов в цикле while (строка ${line.lineNum})")
                        }
                        try {
                            executeBlock(body, env)
                        } catch (_: ContinueSignal) {
                            continue
                        } catch (_: BreakSignal) {
                            break
                        }
                    }
                    i = nextIdx
                }

                text == "pass" -> i++
                text == "break" -> throw BreakSignal()
                text == "continue" -> throw ContinueSignal()
                text == "return" -> throw ReturnSignal(null)
                text.startsWith("return ") -> {
                    val value = evalExpr(text.removePrefix("return ").trim(), env)
                    throw ReturnSignal(value)
                }

                else -> {
                    executeStatement(text, env, line.lineNum)
                    i++
                }
            }
        }
    }

    private fun handleImport(mod: String, lineNum: Int) {
        val allowed = setOf("time", "json", "math", "ducky", "random")
        if (mod !in allowed) {
            throw SandboxExecutionException(
                "Строка $lineNum: модуль '$mod' запрещён или недоступен в изолированной песочнице Android. Разрешены: time, json, math, ducky, random"
            )
        }
    }

    private suspend fun handleIfChain(
        lines: List<PyLine>,
        startIdx: Int,
        env: MutableMap<String, Any?>
    ): Int {
        val baseIndent = lines[startIdx].indent
        var idx = startIdx
        var executed = false

        while (idx < lines.size && lines[idx].indent == baseIndent) {
            val t = lines[idx].text
            when {
                (idx == startIdx && t.startsWith("if ") && t.endsWith(":")) -> {
                    val cond = t.removePrefix("if ").removeSuffix(":").trim()
                    val (body, next) = collectIndentedBlock(lines, idx + 1, baseIndent)
                    if (!executed && isTruthy(evalExpr(cond, env))) {
                        executeBlock(body, env)
                        executed = true
                    }
                    idx = next
                }

                (t.startsWith("elif ") && t.endsWith(":")) -> {
                    val cond = t.removePrefix("elif ").removeSuffix(":").trim()
                    val (body, next) = collectIndentedBlock(lines, idx + 1, baseIndent)
                    if (!executed && isTruthy(evalExpr(cond, env))) {
                        executeBlock(body, env)
                        executed = true
                    }
                    idx = next
                }

                (t == "else:") -> {
                    val (body, next) = collectIndentedBlock(lines, idx + 1, baseIndent)
                    if (!executed) {
                        executeBlock(body, env)
                        executed = true
                    }
                    idx = next
                    break
                }

                else -> break
            }
        }
        return idx
    }

    private fun collectIndentedBlock(
        lines: List<PyLine>,
        startIdx: Int,
        parentIndent: Int
    ): Pair<List<PyLine>, Int> {
        val body = mutableListOf<PyLine>()
        var idx = startIdx
        while (idx < lines.size && lines[idx].indent > parentIndent) {
            body.add(lines[idx])
            idx++
        }
        return body to idx
    }

    private suspend fun executeStatement(stmt: String, env: MutableMap<String, Any?>, lineNum: Int) {
        val augOps = listOf("+=", "-=", "*=", "/=")
        for (op in augOps) {
            val idx = findTopLevelToken(stmt, op)
            if (idx > 0) {
                val target = stmt.substring(0, idx).trim()
                val rhs = evalExpr(stmt.substring(idx + op.length).trim(), env)
                val current = env[target] ?: globals[target]
                    ?: throw SandboxExecutionException("Строка $lineNum: переменная '$target' не определена")
                val updated = when (op) {
                    "+=" -> addValues(current, rhs, lineNum)
                    "-=" -> subValues(current, rhs, lineNum)
                    "*=" -> mulValues(current, rhs, lineNum)
                    "/=" -> divValues(current, rhs, lineNum)
                    else -> current
                }
                env[target] = updated
                return
            }
        }

        val eqIdx = findTopLevelAssignment(stmt)
        if (eqIdx > 0) {
            val target = stmt.substring(0, eqIdx).trim()
            val value = evalExpr(stmt.substring(eqIdx + 1).trim(), env)
            env[target] = value
            return
        }

        evalExpr(stmt, env)
    }

    private suspend fun evalExpr(raw: String, env: MutableMap<String, Any?>): Any? {
        val expr = raw.trim()
        if (expr.isEmpty()) return null

        // Unwrap outer parentheses if matching whole expression
        if (expr.startsWith("(") && expr.endsWith(")") && isWrappedByOuterParens(expr)) {
            return evalExpr(expr.substring(1, expr.length - 1), env)
        }

        // Inline ternary: <trueExpr> if <condExpr> else <falseExpr>
        findTopLevelKeyword(expr, "if")?.let { ifIdx ->
            val tail = expr.substring(ifIdx + 2)
            findTopLevelKeyword(tail, "else")?.let { relElseIdx ->
                val trueExpr = expr.substring(0, ifIdx).trim()
                val condExpr = tail.substring(0, relElseIdx).trim()
                val falseExpr = tail.substring(relElseIdx + 4).trim()
                return if (isTruthy(evalExpr(condExpr, env))) {
                    evalExpr(trueExpr, env)
                } else {
                    evalExpr(falseExpr, env)
                }
            }
        }

        // Boolean OR / AND
        findTopLevelKeyword(expr, "or")?.let { idx ->
            val left = evalExpr(expr.substring(0, idx), env)
            return if (isTruthy(left)) left else evalExpr(expr.substring(idx + 2), env)
        }
        findTopLevelKeyword(expr, "and")?.let { idx ->
            val left = evalExpr(expr.substring(0, idx), env)
            return if (!isTruthy(left)) left else evalExpr(expr.substring(idx + 3), env)
        }
        if (expr.startsWith("not ")) {
            return !isTruthy(evalExpr(expr.substring(4), env))
        }

        // Comparisons
        for (op in listOf("==", "!=", "<=", ">=", "<", ">")) {
            val idx = findTopLevelToken(expr, op)
            if (idx > 0) {
                val l = evalExpr(expr.substring(0, idx), env)
                val r = evalExpr(expr.substring(idx + op.length), env)
                return compareValues(l, r, op)
            }
        }

        // Addition / subtraction
        findTopLevelAddSub(expr)?.let { (idx, op) ->
            val l = evalExpr(expr.substring(0, idx), env)
            val r = evalExpr(expr.substring(idx + 1), env)
            return if (op == '+') addValues(l, r, 0) else subValues(l, r, 0)
        }

        // Multiplication / division / modulo
        findTopLevelMulDiv(expr)?.let { (idx, op) ->
            val l = evalExpr(expr.substring(0, idx), env)
            val r = evalExpr(expr.substring(idx + op.length), env)
            return when (op) {
                "*" -> mulValues(l, r, 0)
                "/" -> divValues(l, r, 0)
                "//" -> (toDouble(l) / toDouble(r)).toLong()
                "%" -> toLong(l) % toLong(r)
                else -> 0
            }
        }

        // Literals
        if (expr == "True") return true
        if (expr == "False") return false
        if (expr == "None") return null
        expr.toLongOrNull()?.let { return it }
        expr.toDoubleOrNull()?.let { return it }

        // f-string
        if ((expr.startsWith("f\"") && expr.endsWith("\"")) ||
            (expr.startsWith("f'") && expr.endsWith("'"))
        ) {
            val inner = expr.substring(2, expr.length - 1)
            return evalFString(inner, env)
        }

        // Regular string
        if ((expr.startsWith("\"") && expr.endsWith("\"")) ||
            (expr.startsWith("'") && expr.endsWith("'"))
        ) {
            return expr.substring(1, expr.length - 1)
                .replace("\\\\", "\\")
                .replace("\\n", "\n")
                .replace("\\t", "\t")
                .replace("\\\"", "\"")
                .replace("\\'", "'")
        }

        // List literal
        if (expr.startsWith("[") && expr.endsWith("]")) {
            val inner = expr.substring(1, expr.length - 1).trim()
            if (inner.isEmpty()) return mutableListOf<Any?>()
            return splitTopLevelArgs(inner).map { evalExpr(it, env) }.toMutableList()
        }

        // Dict literal
        if (expr.startsWith("{") && expr.endsWith("}")) {
            val inner = expr.substring(1, expr.length - 1).trim()
            val map = linkedMapOf<Any?, Any?>()
            if (inner.isNotEmpty()) {
                for (entry in splitTopLevelArgs(inner)) {
                    val colon = findTopLevelToken(entry, ":")
                    if (colon > 0) {
                        val k = evalExpr(entry.substring(0, colon), env)
                        val v = evalExpr(entry.substring(colon + 1), env)
                        map[k] = v
                    }
                }
            }
            return map
        }

        // Function / method calls
        val parenIdx = findTopLevelChar(expr, '(')
        if (parenIdx > 0 && expr.endsWith(")")) {
            val target = expr.substring(0, parenIdx).trim()
            val argsStr = expr.substring(parenIdx + 1, expr.length - 1).trim()
            val args = if (argsStr.isEmpty()) emptyList() else splitTopLevelArgs(argsStr).map { evalExpr(it, env) }
            return invokeCall(target, args, env)
        }

        // Variable lookup
        if (expr == "math.pi") return Math.PI
        if (env.containsKey(expr)) return env[expr]
        if (globals.containsKey(expr)) return globals[expr]

        throw SandboxExecutionException("Неизвестный идентификатор или выражение: '$expr'")
    }

    private suspend fun invokeCall(
        target: String,
        args: List<Any?>,
        env: MutableMap<String, Any?>
    ): Any? {
        return when (target) {
            "print" -> {
                val msg = args.joinToString(" ") { formatPyValue(it) }
                bridge.onPrint(msg)
                null
            }
            "len" -> {
                when (val item = args.firstOrNull()) {
                    is String -> item.length.toLong()
                    is Collection<*> -> item.size.toLong()
                    is Map<*, *> -> item.size.toLong()
                    else -> throw SandboxExecutionException("len() не поддерживается для данного типа")
                }
            }
            "range" -> {
                when (args.size) {
                    1 -> (0L until toLong(args[0])).toList()
                    2 -> (toLong(args[0]) until toLong(args[1])).toList()
                    3 -> {
                        val step = toLong(args[2]).takeIf { it != 0L } ?: 1L
                        val start = toLong(args[0])
                        val stop = toLong(args[1])
                        if (step > 0) (start until stop step step).toList()
                        else (start downTo stop + 1 step -step).toList()
                    }
                    else -> throw SandboxExecutionException("range() принимает от 1 до 3 аргументов")
                }
            }
            "int" -> toLong(args.firstOrNull())
            "float" -> toDouble(args.firstOrNull())
            "str" -> formatPyValue(args.firstOrNull())
            "bool" -> isTruthy(args.firstOrNull())
            "abs" -> {
                val v = args.firstOrNull()
                if (v is Double) abs(v) else abs(toLong(v))
            }
            "round" -> toDouble(args.firstOrNull()).roundToLong()
            "min" -> args.minOfOrNull { toDouble(it) }
            "max" -> args.maxOfOrNull { toDouble(it) }
            "sum" -> {
                val list = args.firstOrNull() as? Iterable<*> ?: emptyList<Any?>()
                list.sumOf { toDouble(it) }
            }
            "time.sleep", "sleep" -> {
                val sec = toDouble(args.firstOrNull()).coerceIn(0.0, 60.0)
                bridge.onDelay((sec * 1000).toLong())
                null
            }
            "math.sqrt" -> sqrt(toDouble(args.firstOrNull()))
            "math.floor" -> floor(toDouble(args.firstOrNull())).toLong()
            "math.ceil" -> ceil(toDouble(args.firstOrNull())).toLong()
            "math.pow" -> toDouble(args.getOrNull(0)).pow(toDouble(args.getOrNull(1)))
            "json.dumps" -> toJsonValue(args.firstOrNull()).toString()
            "json.loads" -> {
                val rawJson = args.firstOrNull()?.toString().orEmpty().trim()
                if (rawJson.startsWith("[")) JSONArray(rawJson) else JSONObject(rawJson)
            }
            "random.randint" -> {
                val lo = toLong(args.getOrNull(0))
                val hi = toLong(args.getOrNull(1))
                if (lo >= hi) lo else kotlin.random.Random.nextLong(lo, hi + 1)
            }
            "random.choice" -> {
                val list = (args.firstOrNull() as? Iterable<*>)?.toList().orEmpty()
                if (list.isEmpty()) throw SandboxExecutionException("random.choice() получил пустую последовательность")
                list[kotlin.random.Random.nextInt(list.size)]
            }
            "ducky.string" -> {
                val text = args.firstOrNull()?.toString().orEmpty()
                bridge.onDuckyCommand("STRING $text")
                null
            }
            "ducky.delay" -> {
                val ms = toLong(args.firstOrNull()).coerceIn(0L, 60_000L)
                bridge.onDuckyCommand("DELAY $ms")
                null
            }
            "ducky.enter" -> {
                bridge.onDuckyCommand("ENTER")
                null
            }
            "ducky.command" -> {
                val cmdLine = args.firstOrNull()?.toString()?.trim().orEmpty()
                if (cmdLine.isNotEmpty()) {
                    bridge.onDuckyCommand(cmdLine)
                }
                null
            }
            else -> {
                val fn = functions[target]
                    ?: throw SandboxExecutionException("Функция '$target' не определена в изолированной среде")
                val localEnv = linkedMapOf<String, Any?>()
                localEnv.putAll(globals)
                fn.params.forEachIndexed { idx, pName ->
                    localEnv[pName] = args.getOrNull(idx)
                }
                try {
                    executeBlock(fn.body, localEnv)
                    null
                } catch (ret: ReturnSignal) {
                    ret.value
                }
            }
        }
    }

    private fun toJsonValue(value: Any?): Any = when (value) {
        null -> JSONObject.NULL
        is Map<*, *> -> JSONObject().apply {
            value.forEach { (k, v) -> put(k.toString(), toJsonValue(v)) }
        }
        is Iterable<*> -> JSONArray().apply {
            value.forEach { put(toJsonValue(it)) }
        }
        else -> value
    }

    private suspend fun evalFString(template: String, env: MutableMap<String, Any?>): String {
        val sb = StringBuilder()
        var i = 0
        while (i < template.length) {
            if (template[i] == '{') {
                val close = template.indexOf('}', i + 1)
                if (close != -1) {
                    val innerExpr = template.substring(i + 1, close)
                    sb.append(formatPyValue(evalExpr(innerExpr, env)))
                    i = close + 1
                    continue
                }
            }
            sb.append(template[i])
            i++
        }
        return sb.toString()
    }

    private fun toIterable(value: Any?, lineNum: Int): Iterable<Any?> = when (value) {
        is Iterable<*> -> value
        is String -> value.map { it.toString() }
        else -> throw SandboxExecutionException("Строка $lineNum: объект не является итерируемым")
    }

    private fun isTruthy(v: Any?): Boolean = when (v) {
        null -> false
        is Boolean -> v
        is Long -> v != 0L
        is Double -> v != 0.0
        is String -> v.isNotEmpty()
        is Collection<*> -> v.isNotEmpty()
        is Map<*, *> -> v.isNotEmpty()
        else -> true
    }

    private fun toLong(v: Any?): Long = when (v) {
        is Long -> v
        is Int -> v.toLong()
        is Double -> v.toLong()
        is Boolean -> if (v) 1L else 0L
        is String -> v.trim().toLongOrNull()
            ?: throw SandboxExecutionException("Невозможно преобразовать '$v' в целое число")
        else -> throw SandboxExecutionException("Ожидалось число, получено: $v")
    }

    private fun toDouble(v: Any?): Double = when (v) {
        is Double -> v
        is Long -> v.toDouble()
        is Int -> v.toDouble()
        is String -> v.trim().toDoubleOrNull()
            ?: throw SandboxExecutionException("Невозможно преобразовать '$v' в число")
        else -> throw SandboxExecutionException("Ожидалось число, получено: $v")
    }

    private fun addValues(a: Any?, b: Any?, lineNum: Int): Any = when {
        a is String || b is String -> formatPyValue(a) + formatPyValue(b)
        a is Double || b is Double -> toDouble(a) + toDouble(b)
        a is Long && b is Long -> a + b
        a is List<*> && b is List<*> -> (a + b).toMutableList()
        else -> throw SandboxExecutionException("Строка $lineNum: операция '+' не поддерживается для этих типов")
    }

    private fun subValues(a: Any?, b: Any?, lineNum: Int): Any =
        if (a is Double || b is Double) toDouble(a) - toDouble(b) else toLong(a) - toLong(b)

    private fun mulValues(a: Any?, b: Any?, lineNum: Int): Any = when {
        a is String && b is Long -> a.repeat(b.toInt().coerceIn(0, 1000))
        a is Double || b is Double -> toDouble(a) * toDouble(b)
        else -> toLong(a) * toLong(b)
    }

    private fun divValues(a: Any?, b: Any?, lineNum: Int): Double {
        val denom = toDouble(b)
        if (denom == 0.0) throw SandboxExecutionException("Деление на ноль (строка $lineNum)")
        return toDouble(a) / denom
    }

    private fun compareValues(a: Any?, b: Any?, op: String): Boolean {
        if (op == "==") return a == b
        if (op == "!=") return a != b
        val da = toDouble(a)
        val db = toDouble(b)
        return when (op) {
            "<" -> da < db
            "<=" -> da <= db
            ">" -> da > db
            ">=" -> da >= db
            else -> false
        }
    }

    private fun formatPyValue(v: Any?): String = when (v) {
        null -> "None"
        is Boolean -> if (v) "True" else "False"
        is List<*> -> v.joinToString(", ", "[", "]") { formatPyValue(it) }
        is Map<*, *> -> v.entries.joinToString(", ", "{", "}") {
            "${formatPyValue(it.key)}: ${formatPyValue(it.value)}"
        }
        else -> v.toString()
    }

    private fun isEscapedQuote(s: String, idx: Int): Boolean {
        var slashes = 0
        var p = idx - 1
        while (p >= 0 && s[p] == '\\') {
            slashes++
            p--
        }
        return slashes % 2 == 1
    }

    private fun isWrappedByOuterParens(expr: String): Boolean {
        var depth = 0
        var inSingle = false
        var inDouble = false
        for (i in expr.indices) {
            val c = expr[i]
            if (c == '\'' && !inDouble && !isEscapedQuote(expr, i)) inSingle = !inSingle
            else if (c == '"' && !inSingle && !isEscapedQuote(expr, i)) inDouble = !inDouble
            else if (!inSingle && !inDouble) {
                if (c == '(') depth++
                else if (c == ')') {
                    depth--
                    if (depth == 0 && i < expr.lastIndex) return false
                }
            }
        }
        return depth == 0
    }

    private fun findTopLevelAssignment(s: String): Int {
        var depth = 0
        var inSingle = false
        var inDouble = false
        for (i in s.indices) {
            val c = s[i]
            if (c == '\'' && !inDouble && !isEscapedQuote(s, i)) inSingle = !inSingle
            else if (c == '"' && !inSingle && !isEscapedQuote(s, i)) inDouble = !inDouble
            else if (!inSingle && !inDouble) {
                when (c) {
                    '(', '[', '{' -> depth++
                    ')', ']', '}' -> depth--
                    '=' -> if (depth == 0) {
                        val prev = s.getOrNull(i - 1)
                        val next = s.getOrNull(i + 1)
                        if (prev !in listOf('=', '!', '<', '>') && next != '=') return i
                    }
                }
            }
        }
        return -1
    }

    private fun findTopLevelToken(s: String, token: String): Int {
        var depth = 0
        var inSingle = false
        var inDouble = false
        for (i in 0..(s.length - token.length)) {
            val c = s[i]
            if (c == '\'' && !inDouble && !isEscapedQuote(s, i)) inSingle = !inSingle
            else if (c == '"' && !inSingle && !isEscapedQuote(s, i)) inDouble = !inDouble
            else if (!inSingle && !inDouble) {
                if (c == '(' || c == '[' || c == '{') depth++
                else if (c == ')' || c == ']' || c == '}') depth--
                else if (depth == 0 && s.startsWith(token, i)) return i
            }
        }
        return -1
    }

    private fun findTopLevelKeyword(s: String, kw: String): Int? {
        var depth = 0
        var inSingle = false
        var inDouble = false
        for (i in 0..(s.length - kw.length)) {
            val c = s[i]
            if (c == '\'' && !inDouble && !isEscapedQuote(s, i)) inSingle = !inSingle
            else if (c == '"' && !inSingle && !isEscapedQuote(s, i)) inDouble = !inDouble
            else if (!inSingle && !inDouble) {
                if (c == '(' || c == '[' || c == '{') depth++
                else if (c == ')' || c == ']' || c == '}') depth--
                else if (depth == 0 && s.startsWith(kw, i)) {
                    val leftOk = i == 0 || s[i - 1].isWhitespace()
                    val rightOk = i + kw.length == s.length || s[i + kw.length].isWhitespace()
                    if (leftOk && rightOk) return i
                }
            }
        }
        return null
    }

    private fun findTopLevelAddSub(s: String): Pair<Int, Char>? {
        var depth = 0
        var inSingle = false
        var inDouble = false
        for (i in s.lastIndex downTo 1) {
            val c = s[i]
            if (c == '\'' && !inDouble && !isEscapedQuote(s, i)) inSingle = !inSingle
            else if (c == '"' && !inSingle && !isEscapedQuote(s, i)) inDouble = !inDouble
            else if (!inSingle && !inDouble) {
                when (c) {
                    ')', ']', '}' -> depth++
                    '(', '[', '{' -> depth--
                    '+', '-' -> if (depth == 0) {
                        val prevNonSpace = s.substring(0, i).trimEnd().lastOrNull()
                        if (prevNonSpace != null && prevNonSpace !in listOf('+', '-', '*', '/', '(', '[', ',', '=')) {
                            return i to c
                        }
                    }
                }
            }
        }
        return null
    }

    private fun findTopLevelMulDiv(s: String): Pair<Int, String>? {
        var depth = 0
        var inSingle = false
        var inDouble = false
        for (i in s.lastIndex downTo 1) {
            val c = s[i]
            if (c == '\'' && !inDouble && !isEscapedQuote(s, i)) inSingle = !inSingle
            else if (c == '"' && !inSingle && !isEscapedQuote(s, i)) inDouble = !inDouble
            else if (!inSingle && !inDouble) {
                when (c) {
                    ')', ']', '}' -> depth++
                    '(', '[', '{' -> depth--
                    '*', '%', '/' -> if (depth == 0) {
                        if (c == '/' && s.getOrNull(i - 1) == '/') return (i - 1) to "//"
                        return i to c.toString()
                    }
                }
            }
        }
        return null
    }

    private fun findTopLevelChar(s: String, target: Char): Int {
        var depth = 0
        var inSingle = false
        var inDouble = false
        for (i in s.indices) {
            val c = s[i]
            if (c == '\'' && !inDouble && !isEscapedQuote(s, i)) inSingle = !inSingle
            else if (c == '"' && !inSingle && !isEscapedQuote(s, i)) inDouble = !inDouble
            else if (!inSingle && !inDouble) {
                if (c == target && depth == 0) return i
                if (c == '(' || c == '[' || c == '{') depth++
                else if (c == ')' || c == ']' || c == '}') depth--
            }
        }
        return -1
    }

    private fun splitTopLevelArgs(s: String): List<String> {
        val result = mutableListOf<String>()
        var depth = 0
        var inSingle = false
        var inDouble = false
        var start = 0
        for (i in s.indices) {
            val c = s[i]
            if (c == '\'' && !inDouble && !isEscapedQuote(s, i)) inSingle = !inSingle
            else if (c == '"' && !inSingle && !isEscapedQuote(s, i)) inDouble = !inDouble
            else if (!inSingle && !inDouble) {
                if (c == '(' || c == '[' || c == '{') depth++
                else if (c == ')' || c == ']' || c == '}') depth--
                else if (c == ',' && depth == 0) {
                    result.add(s.substring(start, i).trim())
                    start = i + 1
                }
            }
        }
        result.add(s.substring(start).trim())
        return result.filter { it.isNotEmpty() }
    }
}
