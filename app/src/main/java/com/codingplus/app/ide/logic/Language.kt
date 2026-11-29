package com.codingplus.app.ide.logic

enum class Language(val extension: String) {
    PYTHON("py"), JSON("json"), TEXT("txt"), UNKNOWN("");

    companion object {
        fun fromFileName(name: String): Language {
            val ext = name.substringAfterLast('.', "").lowercase()
            return entries.firstOrNull { it.extension == ext } ?: UNKNOWN
        }
    }
}
