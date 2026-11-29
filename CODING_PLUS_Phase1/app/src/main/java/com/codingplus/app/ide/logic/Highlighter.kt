package com.codingplus.app.ide.logic

data class HighlightToken(val start: Int, val end: Int, val kind: Kind) {
    enum class Kind { KEYWORD, STRING, COMMENT, NUMBER, BUILTIN }
}

/** Platform-independent lexical scanner. It returns ranges; UI code chooses colors. */
object Highlighter {
    private val keywords = setOf(
        "False", "None", "True", "and", "as", "assert", "async", "await", "break",
        "class", "continue", "def", "del", "elif", "else", "except", "finally",
        "for", "from", "global", "if", "import", "in", "is", "lambda", "nonlocal",
        "not", "or", "pass", "raise", "return", "try", "while", "with", "yield"
    )
    private val builtins = setOf("print", "len", "range", "str", "int", "float", "list", "dict", "set", "sum")

    fun tokenize(source: String): List<HighlightToken> {
        val out = mutableListOf<HighlightToken>()
        var i = 0
        while (i < source.length) {
            val c = source[i]
            if (c == '#') {
                val end = source.indexOf('\n', i).let { if (it < 0) source.length else it }
                out += HighlightToken(i, end, HighlightToken.Kind.COMMENT); i = end
            } else if (c == '\'' || c == '"') {
                val quote = if (source.startsWith("$c$c$c", i)) "$c$c$c" else c.toString()
                val start = i
                i += quote.length
                while (i < source.length) {
                    if (source[i] == '\\') { i = (i + 2).coerceAtMost(source.length); continue }
                    if (source.startsWith(quote, i)) { i += quote.length; break }
                    i++
                }
                out += HighlightToken(start, i, HighlightToken.Kind.STRING)
            } else if (c.isDigit()) {
                val start = i++
                while (i < source.length && (source[i].isLetterOrDigit() || source[i] in "._")) i++
                out += HighlightToken(start, i, HighlightToken.Kind.NUMBER)
            } else if (c.isLetter() || c == '_') {
                val start = i++
                while (i < source.length && (source[i].isLetterOrDigit() || source[i] == '_')) i++
                val word = source.substring(start, i)
                val kind = when (word) {
                    in keywords -> HighlightToken.Kind.KEYWORD
                    in builtins -> HighlightToken.Kind.BUILTIN
                    else -> null
                }
                if (kind != null) out += HighlightToken(start, i, kind)
            } else i++
        }
        return out
    }
}
