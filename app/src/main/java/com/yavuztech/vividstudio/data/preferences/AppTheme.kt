package com.yavuztech.vividstudio.data.preferences

enum class AppTheme(val storedValue: String) {
    System("system"),
    Light("light"),
    Dark("dark"),
    ;

    companion object {
        fun fromStoredValue(value: String?): AppTheme {
            return entries.firstOrNull { it.storedValue == value } ?: System
        }
    }
}
