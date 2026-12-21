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

enum class SwipeGestureDirection(val preferenceKey: String) {
    RIGHT("swipe_right"),
    LEFT("swipe_left"),
    UP("swipe_up"),
    DOWN("swipe_down");

    companion object {
        fun fromDelta(deltaX: Float, deltaY: Float, thresholdPx: Float): SwipeGestureDirection? {
            if (!deltaX.isFinite() || !deltaY.isFinite() || !thresholdPx.isFinite() || thresholdPx <= 0f) return null
            val absX = kotlin.math.abs(deltaX)
            val absY = kotlin.math.abs(deltaY)
            if (maxOf(absX, absY) < thresholdPx || absX == absY) return null
            return if (absX > absY) {
                if (deltaX > 0f) RIGHT else LEFT
            } else {
                if (deltaY > 0f) DOWN else UP
            }
        }
    }
}

enum class SwipeGestureAction(val id: String) {
    NONE("none"),
    DELETE_WORD("delete_word"),
    OPEN_SETTINGS("open_settings"),
    HIDE_KEYBOARD("hide_keyboard"),
    PASTE_FROM_CLIPBOARD("paste_from_clipboard"),
    ACCEPT_SUGGESTION("accept_suggestion"),
    NEXT_LANGUAGE("next_language"),
    PREVIOUS_LANGUAGE("previous_language"),
    MOVE_CURSOR_RIGHT("move_cursor_right"),
    MOVE_CURSOR_LEFT("move_cursor_left"),
    MOVE_CURSOR_UP("move_cursor_up"),
    MOVE_CURSOR_DOWN("move_cursor_down"),
    TOGGLE_SYMBOLS("toggle_symbols"),
    TOGGLE_CAPS_LOCK("toggle_caps_lock"),
    START_VOICE("start_voice");

    companion object {
        fun fromId(value: String?): SwipeGestureAction? = entries.firstOrNull { it.id == value }

        fun fromLegacyValue(value: String?): SwipeGestureAction? {
            val normalized = value?.trim()?.lowercase()
                ?.replace('_', ' ')?.replace('-', ' ')?.replace(Regex("\\s+"), " ")
                ?: return null
            return when (normalized) {
                "do nothing", "nothing", "none", "no action",
                "لا شيء", "لا تفعل شيئا", "لا تفعل شيئاً", "عدم تنفيذ أي إجراء",
                "عدم فعل شيء", "بدون إجراء", "بدون اجراء" -> NONE
                "delete word", "delete previous word", "حذف كلمة", "حذف الكلمة",
                "حذف الكلمة السابقة" -> DELETE_WORD
                "go to settings", "open settings", "settings", "فتح الإعدادات",
                "فتح الاعدادات", "الإعدادات", "الاعدادات" -> OPEN_SETTINGS
                "close keyboard", "hide keyboard", "إغلاق لوحة المفاتيح",
                "اغلاق لوحة المفاتيح", "إغلاق الكيبورد", "اغلاق الكيبورد" -> HIDE_KEYBOARD
                "paste from clipboard", "paste clipboard", "paste", "لصق من الحافظة",
                "لصق من حافظه", "لصق" -> PASTE_FROM_CLIPBOARD
                "pick suggestion", "pickup suggestion", "accept suggestion",
                "اختيار الاقتراح", "اختيار الاقتراح الافتراضي", "قبول الاقتراح" -> ACCEPT_SUGGESTION
                "next language", "next lang", "اللغة التالية", "اللغة التاليه", "اللغة القادمة" -> NEXT_LANGUAGE
                "previous language", "prev language", "prev lang", "اللغة السابقة", "اللغة السابقه" -> PREVIOUS_LANGUAGE
                "move cursor right", "key right", "تحريك المؤشر لليمين", "المؤشر لليمين",
                "السهم الأيمن", "السهم الايمن" -> MOVE_CURSOR_RIGHT
                "move cursor left", "key left", "تحريك المؤشر لليسار", "المؤشر لليسار",
                "السهم الأيسر", "السهم الايسر" -> MOVE_CURSOR_LEFT
                "move cursor up", "key up", "تحريك المؤشر للأعلى", "تحريك المؤشر للاعلى",
                "السهم للأعلى", "السهم للاعلى" -> MOVE_CURSOR_UP
                "move cursor down", "key down", "تحريك المؤشر للأسفل", "تحريك المؤشر للاسفل",
                "السهم للأسفل", "السهم للاسفل" -> MOVE_CURSOR_DOWN
                "toggle symbols", "switch symbols", "تبديل الرموز", "تغيير الرموز",
                "تبديل لوحة الرموز" -> TOGGLE_SYMBOLS
                "toggle caps lock", "caps lock", "تبديل الأحرف الكبيرة",
                "تبديل الاحرف الكبيرة", "تفعيل الأحرف الكبيرة", "تفعيل الاحرف الكبيرة" -> TOGGLE_CAPS_LOCK
                "start voice", "start voice input", "voice input", "speech",
                "gesture start voice", "gesture start voice input",
                "بدء الإملاء الصوتي", "الإملاء الصوتي", "التعرف على الكلام", "تشغيل الصوت" -> START_VOICE
                else -> null
            }
        }
    }
}

data class SwipeGestureSettings(
    val right: SwipeGestureAction = SwipeGestureAction.NONE,
    val left: SwipeGestureAction = SwipeGestureAction.NONE,
    val up: SwipeGestureAction = SwipeGestureAction.NONE,
    val down: SwipeGestureAction = SwipeGestureAction.NONE,
) {
    fun actionFor(direction: SwipeGestureDirection): SwipeGestureAction = when (direction) {
        SwipeGestureDirection.RIGHT -> right
        SwipeGestureDirection.LEFT -> left
        SwipeGestureDirection.UP -> up
        SwipeGestureDirection.DOWN -> down
    }

    fun hasActiveActions(): Boolean =
        right != SwipeGestureAction.NONE || left != SwipeGestureAction.NONE ||
            up != SwipeGestureAction.NONE || down != SwipeGestureAction.NONE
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

data class ClipboardHistoryEntry(val id: Long, val text: String)

data class KeyboardSettings(
    val arabic: Boolean = true,
    val suggestionsEnabled: Boolean = true,
    val vibrationEnabled: Boolean = false,
    val soundEnabled: Boolean = false,
    val numberRowEnabled: Boolean = false,
    val keyHeightDp: Int = 47,
    val keyboardTheme: KeyboardThemeId = KeyboardThemeId.MIDNIGHT,
    val swipeTypingEnabled: Boolean = false,
    val swipeGestures: SwipeGestureSettings = SwipeGestureSettings(),
    val clipboardHistoryEnabled: Boolean = false,
    val voiceInputEnabled: Boolean = false,
    val autoCapitalizationEnabled: Boolean = true,
    val doubleSpacePeriodEnabled: Boolean = true,
    val diacriticsRowEnabled: Boolean = true,
    val showKeyPopup: Boolean = true,
    val soundVolume: Float = 0.4f,
    val longPressDelayMs: Int = 420,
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
