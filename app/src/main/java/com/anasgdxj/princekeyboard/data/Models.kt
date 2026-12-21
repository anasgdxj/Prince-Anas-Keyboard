package com.anasgdxj.princekeyboard.data

import androidx.compose.ui.graphics.Color

enum class PageId(val route: String) {
    SETUP("setup"),
    HOME("home"),
    SETTINGS("settings"),
    THEMES("themes"),
    LANGUAGES("languages"),
    DECORATIONS("decorations"),
    SHORTCUTS("shortcuts"),
    UPDATES("updates"),
    ABOUT("about"),
}

enum class KeyboardThemeId(val id: String) {
    MIDNIGHT("midnight"),
    CARBON("carbon"),
    CERAMIC("ceramic"),
    TWILIGHT("twilight"),
    MONOCHROME("monochrome"),
    PINK("pink");

    companion object {
        fun fromId(value: String?): KeyboardThemeId? =
            entries.firstOrNull { it.id == value }
    }
}

data class ThemeOption(
    val id: KeyboardThemeId,
    val legacyIndex: String,
    val title: String,
    val description: String,
    val background: Color,
    val key: Color,
    val accent: Color,
    val text: Color,
    val candidate: Color,
)

data class KeyboardSettings(
    val arabic: Boolean = true,
    val suggestionsEnabled: Boolean = true,
    val vibrationEnabled: Boolean = false,
    val soundEnabled: Boolean = false,
    val numberRowEnabled: Boolean = false,
    val keyHeightDp: Int = 47,
    val keyboardTheme: KeyboardThemeId = KeyboardThemeId.MIDNIGHT,
    val swipeTypingEnabled: Boolean = false,
)

data class FirstRunPreferences(
    val click: String = "0",
    val skipNextTime: Boolean = true,
)

data class KeyboardShortcut(
    val key: String,
    val value: String,
)

data class LatinImeCandidate(
    val text: String,
    val frequency: Int,
)

data class PublishedRelease(
    val tagName: String,
    val title: String,
    val pageUrl: String,
    val publishedAt: String,
    val summary: String,
    val apkAssetName: String?,
    val apkAssetSize: Long?,
    val apkAssetUrl: String?,
)

enum class ToastTone {
    NEUTRAL,
    ERROR,
}

data class ToastMessage(
    val id: Long,
    val message: String,
    val tone: ToastTone = ToastTone.NEUTRAL,
)
