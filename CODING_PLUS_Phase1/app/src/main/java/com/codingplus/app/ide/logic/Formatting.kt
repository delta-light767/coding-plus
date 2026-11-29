package com.codingplus.app.ide.logic

object Formatting {
    /** Conservative indentation formatter. It does not rewrite expressions or claim full Black compliance. */
    fun formatPython(source: String, indentWidth: Int = 4): String {
        require(indentWidth in 1..8)
        var level = 0
        return source.lines().joinToString("\n") { raw ->
            val line = raw.trim()
            if (line.isEmpty()) return@joinToString ""
            if (line.startsWith("return ") || line == "return" || line.startsWith("pass") ||
                line.startsWith("break") || line.startsWith("continue") || line.startsWith("raise") ||
                line.startsWith("elif ") || line == "else:" || line.startsWith("except") ||
                line == "finally:") {
                level = (level - 1).coerceAtLeast(0)
            }
            val formatted = " ".repeat(level * indentWidth) + line
            if (line.endsWith(":")) level++
            formatted
        }
    }

    fun formatJson(source: String): String {
        val out = StringBuilder()
        var depth = 0
        var quoted = false
        var escaped = false
        source.forEach { ch ->
            if (quoted) {
                out.append(ch)
                if (escaped) escaped = false
                else if (ch == '\\') escaped = true
                else if (ch == '"') quoted = false
            } else when (ch) {
                '"' -> { quoted = true; out.append(ch) }
                '{', '[' -> { out.append(ch); depth++; out.append('\n'); out.append("  ".repeat(depth)) }
                '}', ']' -> { depth = (depth - 1).coerceAtLeast(0); out.append('\n'); out.append("  ".repeat(depth)); out.append(ch) }
                ',' -> { out.append(ch); out.append('\n'); out.append("  ".repeat(depth)) }
                ':' -> out.append(": ")
                else -> if (!ch.isWhitespace()) out.append(ch)
            }
        }
        return out.toString()
    }
}
