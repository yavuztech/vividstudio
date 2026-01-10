package com.yavuztech.vividstudio.data.preferences

enum class AppLanguage(val storedValue: String) {
    System("system"),
    Turkish("tr"),
    English("en"),
    ;

    companion object {
        fun fromStoredValue(value: String?): AppLanguage {
            return entries.firstOrNull { it.storedValue == value } ?: System
        }
    }
}
