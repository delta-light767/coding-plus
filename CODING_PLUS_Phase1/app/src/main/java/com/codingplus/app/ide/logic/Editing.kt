package com.codingplus.app.ide.logic

data class TextEdit(val text: String, val cursor: Int)

/** Pure editor operations suitable for unit testing. */
object Editing {
    fun autoIndent(text: String, cursor: Int): TextEdit {
        val safe = cursor.coerceIn(0, text.length)
        val lineStart = text.lastIndexOf('\n', (safe - 1).coerceAtLeast(0)).let { it + 1 }
        val previousLine = text.substring(lineStart, safe)
        val indent = previousLine.takeWhile { it == ' ' || it == '\t' }
        val extra = if (previousLine.trimEnd().endsWith(":")) "    " else ""
        val insertion = "\n$indent$extra"
        return TextEdit(text.substring(0, safe) + insertion + text.substring(safe), safe + insertion.length)
    }

    fun pairFor(open: Char): Char? = when (open) {
        '(' -> ')'; '[' -> ']'; '{' -> '}'; '\'' -> '\''; '"' -> '"'; else -> null
    }

    fun insertPair(text: String, cursor: Int, open: Char): TextEdit {
        val close = pairFor(open) ?: return TextEdit(text, cursor.coerceIn(0, text.length))
        val p = cursor.coerceIn(0, text.length)
        return TextEdit(text.substring(0, p) + open + close + text.substring(p), p + 1)
    }
}

class UndoRedoHistory(private val limit: Int = 200) {
    private val undo = mutableListOf<String>()
    private val redo = mutableListOf<String>()
    var current: String = ""
        private set

    fun record(newText: String) {
        if (newText == current) return
        undo.add(current)
        while (undo.size > limit) undo.removeAt(0)
        current = newText
        redo.clear()
    }

    fun undo(): String {
        if (undo.isEmpty()) return current
        redo.add(current)
        current = undo.removeAt(undo.lastIndex)
        return current
    }

    fun redo(): String {
        if (redo.isEmpty()) return current
        undo.add(current)
        current = redo.removeAt(redo.lastIndex)
        return current
    }
}
