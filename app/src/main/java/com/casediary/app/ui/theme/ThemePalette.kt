package com.casediary.app.ui.theme

enum class AppThemePalette(val storageKey: String) {
    HERITAGE_CHAMBERS("heritage_chambers"),
    MODERN_CORPORATE("modern_corporate"),
    CLEAN_LEGAL_TECH("clean_legal_tech"),
    BRUTALIST_MONOCHROME("brutalist_monochrome"),
    ;

    companion object {
        val DEFAULT: AppThemePalette = HERITAGE_CHAMBERS

        fun fromStorageKey(key: String?): AppThemePalette {
            return entries.firstOrNull { it.storageKey == key } ?: DEFAULT
        }
    }
}

enum class AppDarkModePreference(val storageKey: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark"),
    ;

    companion object {
        val DEFAULT: AppDarkModePreference = SYSTEM

        fun fromStorageKey(key: String?): AppDarkModePreference {
            return entries.firstOrNull { it.storageKey == key } ?: DEFAULT
        }
    }
}
