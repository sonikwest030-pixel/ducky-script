package com.example.execution

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import org.json.JSONArray
import org.json.JSONObject

/**
 * Pure-Kotlin isolated JavaScript subset interpreter for safe local automation scripts.
 */
class IsolatedJsRunner(private val bridge: SandboxBridge) {
    private val env = linkedMapOf<String, Any?>()

    suspend fun run(code: String) {
        val statements = code
            .replace("\r\n", "\n")
            .split('\n')
            .map { stripLineComment(it).trim() }
            .filter { it.isNotEmpty() }

        for (rawStmt in statements) {
            bridge.checkPauseAndCancel()
            currentCoroutineContext().ensureActive()
            val stmt = rawStmt.removeSuffix(";").trim()
            if (stmt.isEmpty() || stmt == "{" || stmt == "}") continue

            when {
                stmt.startsWith("const ") || stmt.startsWith("let ") || stmt.startsWith("var ") -> {
                    val decl = stmt.substringAfter(' ').trim()
                    val eqIdx = decl.indexOf('=')
                    if (eqIdx > 0) {
                        val name = decl.substring(0, eqIdx).trim()
                        val valExpr = decl.substring(eqIdx + 1).trim()
                        env[name] = evalJsExpr(valExpr)
                    }
                }

                stmt.startsWith("console.log(") && stmt.endsWith(")") -> {
                    val inner = stmt.removePrefix("console.log(").removeSuffix(")").trim()
                    val value = evalJsExpr(inner)
                    bridge.onPrint(value?.toString() ?: "undefined")
                }

                stmt.startsWith("delay(") && stmt.endsWith(")") -> {
                    val inner = stmt.removePrefix("delay(").removeSuffix(")").trim()
                    val ms = evalJsExpr(inner)?.toString()?.toLongOrNull()?.coerceIn(0L, 60_000L) ?: 0L
                    bridge.onDelay(ms)
                }

                stmt.startsWith("ducky.string(") && stmt.endsWith(")") -> {
                    val inner = stmt.removePrefix("ducky.string(").removeSuffix(")").trim()
                    val text = evalJsExpr(inner)?.toString().orEmpty()
                    bridge.onDuckyCommand("STRING $text")
                }

                stmt.startsWith("ducky.delay(") && stmt.endsWith(")") -> {
                    val inner = stmt.removePrefix("ducky.delay(").removeSuffix(")").trim()
                    val ms = evalJsExpr(inner)?.toString()?.toLongOrNull()?.coerceIn(0L, 60_000L) ?: 0L
                    bridge.onDuckyCommand("DELAY $ms")
                }

                stmt == "ducky.enter()" -> {
                    bridge.onDuckyCommand("ENTER")
                }

                stmt.startsWith("ducky.command(") && stmt.endsWith(")") -> {
                    val inner = stmt.removePrefix("ducky.command(").removeSuffix(")").trim()
                    val cmdLine = evalJsExpr(inner)?.toString()?.trim().orEmpty()
                    if (cmdLine.isNotEmpty()) {
                        bridge.onDuckyCommand(cmdLine)
                    }
                }

                else -> {
                    val eqIdx = stmt.indexOf('=')
                    if (eqIdx > 0 && !stmt.contains("==")) {
                        val name = stmt.substring(0, eqIdx).trim()
                        val valExpr = stmt.substring(eqIdx + 1).trim()
                        env[name] = evalJsExpr(valExpr)
                    } else {
                        evalJsExpr(stmt)
                    }
                }
            }
        }
    }

    private fun evalJsExpr(raw: String): Any? {
        val expr = raw.trim()
        if (expr == "true") return true
        if (expr == "false") return false
        if (expr == "null") return null
        expr.toLongOrNull()?.let { return it }
        expr.toDoubleOrNull()?.let { return it }

        if ((expr.startsWith("\"") && expr.endsWith("\"")) ||
            (expr.startsWith("'") && expr.endsWith("'")) ||
            (expr.startsWith("`") && expr.endsWith("`"))
        ) {
            return expr.substring(1, expr.length - 1)
                .replace("\\\\", "\\")
                .replace("\\n", "\n")
                .replace("\\t", "\t")
                .replace("\\\"", "\"")
                .replace("\\'", "'")
        }

        if (expr.startsWith("JSON.stringify(") && expr.endsWith(")")) {
            val inner = expr.removePrefix("JSON.stringify(").removeSuffix(")").trim()
            val v = evalJsExpr(inner)
            return when (v) {
                is JSONObject, is JSONArray -> v.toString()
                else -> JSONObject.quote(v?.toString().orEmpty())
            }
        }

        if (expr.startsWith("JSON.parse(") && expr.endsWith(")")) {
            val inner = expr.removePrefix("JSON.parse(").removeSuffix(")").trim()
            val s = evalJsExpr(inner)?.toString().orEmpty().trim()
            return if (s.startsWith("[")) JSONArray(s) else JSONObject(s)
        }

        if (expr.contains("+")) {
            val parts = splitTopLevelPlus(expr)
            if (parts.size > 1) {
                val evaluated = parts.map { evalJsExpr(it) }
                return if (evaluated.any { it is String }) {
                    evaluated.joinToString("") { it?.toString().orEmpty() }
                } else {
                    evaluated.sumOf { (it as? Number)?.toDouble() ?: 0.0 }
                }
            }
        }

        if (env.containsKey(expr)) return env[expr]
        return expr
    }

    private fun splitTopLevelPlus(s: String): List<String> {
        val result = mutableListOf<String>()
        var inQuote: Char? = null
        var start = 0
        for (i in s.indices) {
            val c = s[i]
            if (c == '"' || c == '\'' || c == '`') {
                inQuote = when {
                    inQuote == null -> c
                    inQuote == c -> null
                    else -> inQuote
                }
            } else if (c == '+' && inQuote == null) {
                result.add(s.substring(start, i).trim())
                start = i + 1
            }
        }
        result.add(s.substring(start).trim())
        return result
    }

    private fun stripLineComment(line: String): String {
        var inQuote: Char? = null
        for (i in line.indices) {
            val c = line[i]
            if (c == '"' || c == '\'' || c == '`') {
                inQuote = when {
                    inQuote == null -> c
                    inQuote == c -> null
                    else -> inQuote
                }
            } else if (inQuote == null && line.startsWith("//", i)) {
                return line.substring(0, i)
            }
        }
        return line
    }
}
