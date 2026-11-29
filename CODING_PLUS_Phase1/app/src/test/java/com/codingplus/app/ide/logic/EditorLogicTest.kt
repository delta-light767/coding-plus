package com.codingplus.app.ide.logic

import org.junit.Assert.*
import org.junit.Test

class EditorLogicTest {
    @Test fun detectsPythonExtensionCaseInsensitively() {
        assertEquals(Language.PYTHON, Language.fromFileName("main.PY"))
    }

    @Test fun highlightsKeywordsStringsAndComments() {
        val tokens = Highlighter.tokenize("def f():\n    print('hi') # note")
        assertTrue(tokens.any { it.kind == HighlightToken.Kind.KEYWORD })
        assertTrue(tokens.any { it.kind == HighlightToken.Kind.STRING })
        assertTrue(tokens.any { it.kind == HighlightToken.Kind.COMMENT })
    }

    @Test fun pairsBracketsAndMovesCursorInside() {
        val edit = Editing.insertPair("ab", 1, '(')
        assertEquals("a()b", edit.text)
        assertEquals(2, edit.cursor)
    }

    @Test fun undoRedoRestoresText() {
        val history = UndoRedoHistory()
        history.record("one")
        history.record("two")
        assertEquals("one", history.undo())
        assertEquals("two", history.redo())
    }

    @Test fun replacesAllOccurrences() {
        val result = SearchReplace.replaceAll("foo foo", "foo", "bar")
        assertEquals("bar bar", result.text)
        assertEquals(2, result.replacements)
    }

    @Test fun formatsJsonWithIndentation() {
        val formatted = Formatting.formatJson("{\"a\":[1,2]}")
        assertTrue(formatted.contains("\n"))
    }
}
