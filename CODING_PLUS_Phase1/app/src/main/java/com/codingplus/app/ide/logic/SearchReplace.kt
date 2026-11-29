package com.codingplus.app.ide.logic

data class SearchMatch(val start: Int, val end: Int)
data class ReplaceResult(val text: String, val replacements: Int)

object SearchReplace {
    fun findAll(text: String, query: String, ignoreCase: Boolean = false): List<SearchMatch> {
        if (query.isEmpty()) return emptyList()
        val result = mutableListOf<SearchMatch>()
        var from = 0
        while (from <= text.length - query.length) {
            val index = text.indexOf(query, from, ignoreCase)
            if (index < 0) break
            result += SearchMatch(index, index + query.length)
            from = index + query.length
        }
        return result
    }

    fun replaceAll(text: String, query: String, replacement: String, ignoreCase: Boolean = false): ReplaceResult {
        val matches = findAll(text, query, ignoreCase)
        if (matches.isEmpty()) return ReplaceResult(text, 0)
        val out = StringBuilder()
        var cursor = 0
        matches.forEach {
            out.append(text, cursor, it.start)
            out.append(replacement)
            cursor = it.end
        }
        out.append(text.substring(cursor))
        return ReplaceResult(out.toString(), matches.size)
    }
}
