package com.volumex.controller.settings

enum class ThemeMode(val id: String) {
    LIGHT("light"),
    DARK("dark"),
    SYSTEM("system");

    companion object {
        fun fromId(id: String?): ThemeMode =
            entries.find { it.id == id } ?: LIGHT
    }
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val floatingEnabled: Boolean = false,
    val floatingButtonSizeDp: Float = 56f,
    val floatingButtonOpacity: Float = 0.92f,
    val floatingPosX: Int = 24,
    val floatingPosY: Int = 360,
    val vibrationEnabled: Boolean = true,
    val persistentNotificationEnabled: Boolean = false,
    val notificationControlsEnabled: Boolean = true
)
