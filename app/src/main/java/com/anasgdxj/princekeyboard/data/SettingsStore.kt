package com.anasgdxj.princekeyboard.data

import android.content.Context
import android.content.SharedPreferences
import com.anasgdxj.princekeyboard.constants.KeyboardConstants
import org.json.JSONObject

class SettingsStore(context: Context) {
    private val appContext = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val legacyDefaultPreferences: SharedPreferences =
        appContext.getSharedPreferences(
            LEGACY_BASE_PACKAGE_NAME + LEGACY_DEFAULT_PREFS_SUFFIX,
            Context.MODE_PRIVATE,
        )
    private val legacyFirstRunPreferences: SharedPreferences =
        appContext.getSharedPreferences(LEGACY_FIRST_RUN_FILE, Context.MODE_PRIVATE)

    fun loadKeyboardSettings(): KeyboardSettings {
        return try {
            val raw = prefs.getString(SETTINGS_KEY, null)
            val parsed = if (raw != null) JSONObject(raw) else JSONObject()
            val legacyTheme = readLegacyThemeIndex()
            val fallbackTheme = KeyboardConstants.legacyIndexToThemeId(legacyTheme)
            val rawHeight = if (parsed.has("key_height_dp")) {
                parsed.optDouble("key_height_dp", DEFAULT_KEY_HEIGHT.toDouble()).toInt()
            } else {
                DEFAULT_KEY_HEIGHT
            }
            val storedTheme = if (parsed.has("keyboard_theme")) {
                KeyboardThemeId.fromId(parsed.optString("keyboard_theme"))
            } else {
                null
            }
            val themeId = storedTheme ?: fallbackTheme

            val swipeGestures = readSwipeGestureSettings(parsed)
            val settings = KeyboardSettings(
                arabic = if (parsed.has("arabic")) parsed.optBoolean("arabic", true) else true,
                suggestionsEnabled = if (parsed.has("suggestions_enabled")) {
                    parsed.optBoolean("suggestions_enabled", true)
                } else {
                    true
                },
                vibrationEnabled = if (parsed.has("vibration_enabled")) {
                    parsed.optBoolean("vibration_enabled", false)
                } else {
                    false
                },
                soundEnabled = if (parsed.has("sound_enabled")) {
                    parsed.optBoolean("sound_enabled", false)
                } else {
                    false
                },
                numberRowEnabled = if (parsed.has("number_row_enabled")) {
                    parsed.optBoolean("number_row_enabled", false)
                } else {
                    false
                },
                swipeTypingEnabled = if (parsed.has("swipe_typing_enabled")) {
                    parsed.optBoolean("swipe_typing_enabled", false)
                } else {
                    false
                },
                keyHeightDp = rawHeight.coerceIn(40, 60),
                keyboardTheme = themeId,
                swipeGestures = swipeGestures,
                clipboardHistoryEnabled = parsed.optBoolean("clipboard_history_enabled", false),
                voiceInputEnabled = parsed.optBoolean("voice_input_enabled", false),
                autoCapitalizationEnabled = parsed.optBoolean("auto_capitalization_enabled", true),
                doubleSpacePeriodEnabled = parsed.optBoolean("double_space_period_enabled", true),
                diacriticsRowEnabled = parsed.optBoolean("diacritics_row_enabled", true),
                showKeyPopup = parsed.optBoolean("show_key_popup", true),
                soundVolume = parsed.optDouble("sound_volume", 0.4).toFloat().let {
                    if (it.isFinite()) it.coerceIn(0.1f, 1f) else 0.4f
                },
                longPressDelayMs = parsed.optInt("long_press_delay_ms", 420).coerceIn(250, 700),
            )

            if (storedTheme == null && isSupportedLegacyTheme(legacyTheme)) {
                saveKeyboardSettings(settings)
            }
            settings
        } catch (_: Exception) {
            KeyboardSettings()
        }
    }

    fun saveLegacyThemeSelection(themeId: KeyboardThemeId) {
        val legacyIndex = KeyboardConstants.getThemeOption(themeId).legacyIndex
        val editor = legacyDefaultPreferences.edit()
            .putString(LEGACY_EXTERNAL_SKIN_KEY, "")
        if (legacyIndex.isNotEmpty()) {
            editor.putString(LEGACY_THEME_KEY, legacyIndex)
        }
        editor.apply()
    }

    fun saveKeyboardSettings(next: KeyboardSettings) {
        try {
            val json = JSONObject().apply {
                put("arabic", next.arabic)
                put("suggestions_enabled", next.suggestionsEnabled)
                put("vibration_enabled", next.vibrationEnabled)
                put("sound_enabled", next.soundEnabled)
                put("number_row_enabled", next.numberRowEnabled)
                put("swipe_typing_enabled", next.swipeTypingEnabled)
                put("key_height_dp", next.keyHeightDp.coerceIn(40, 60))
                put("keyboard_theme", next.keyboardTheme.id)
                put("swipe_gestures", JSONObject().apply {
                    put("right", next.swipeGestures.right.id)
                    put("left", next.swipeGestures.left.id)
                    put("up", next.swipeGestures.up.id)
                    put("down", next.swipeGestures.down.id)
                })
                put("clipboard_history_enabled", next.clipboardHistoryEnabled)
                put("voice_input_enabled", next.voiceInputEnabled)
                put("auto_capitalization_enabled", next.autoCapitalizationEnabled)
                put("double_space_period_enabled", next.doubleSpacePeriodEnabled)
                put("diacritics_row_enabled", next.diacriticsRowEnabled)
                put("show_key_popup", next.showKeyPopup)
                put("sound_volume", next.soundVolume.coerceIn(0.1f, 1f))
                put("long_press_delay_ms", next.longPressDelayMs.coerceIn(250, 700))
            }
            prefs.edit().putString(SETTINGS_KEY, json.toString()).apply()
        } catch (_: Exception) {
            // Ignore persistence write errors.
        }
    }

    fun loadFirstRunPreferences(): FirstRunPreferences {
        val current = try {
            val raw = prefs.getString(FIRST_RUN_KEY, null)
            if (raw == null) {
                null
            } else {
                val parsed = JSONObject(raw)
                FirstRunPreferences(
                    click = if (parsed.has("click")) parsed.optString("click", "0") else "0",
                    skipNextTime = if (parsed.has("Checkbox1")) {
                        parsed.optBoolean("Checkbox1", true)
                    } else {
                        true
                    },
                )
            }
        } catch (_: Exception) {
            null
        }
        if (current != null) return current

        val legacy = readLegacyFirstRunPreferences() ?: return FirstRunPreferences()
        saveFirstRunPreferences(legacy)
        return legacy
    }

    fun markSetupRequested() {
        val current = loadFirstRunPreferences()
        saveFirstRunPreferences(current.copy(click = "2"))
    }

    fun saveFirstRunPreferences(firstRun: FirstRunPreferences) {
        try {
            val json = JSONObject().apply {
                put("click", firstRun.click)
                put("Checkbox1", firstRun.skipNextTime)
            }
            prefs.edit().putString(FIRST_RUN_KEY, json.toString()).apply()
        } catch (_: Exception) {
            // Ignore persistence write errors.
        }
    }

    private fun readSwipeGestureSettings(parsed: JSONObject): SwipeGestureSettings {
        val stored = parsed.optJSONObject("swipe_gestures")
        if (stored != null) {
            fun read(direction: String): SwipeGestureAction =
                SwipeGestureAction.fromId(stored.optString(direction)) ?: SwipeGestureAction.NONE
            return SwipeGestureSettings(
                right = read("right"),
                left = read("left"),
                up = read("up"),
                down = read("down"),
            )
        }
        fun readLegacy(direction: SwipeGestureDirection): SwipeGestureAction {
            val value = legacyDefaultPreferences.all[direction.preferenceKey] as? String ?: return SwipeGestureAction.NONE
            return SwipeGestureAction.fromLegacyValue(value) ?: SwipeGestureAction.NONE
        }
        return SwipeGestureSettings(
            right = readLegacy(SwipeGestureDirection.RIGHT),
            left = readLegacy(SwipeGestureDirection.LEFT),
            up = readLegacy(SwipeGestureDirection.UP),
            down = readLegacy(SwipeGestureDirection.DOWN),
        )
    }

    /**
     * Reproduces the original home reset scope without clearing keyboard settings,
     * AutoText shortcuts or the optional clipboard-history database.
     */
    fun resetLegacyHomePreferences() {
        listOf(
            LEGACY_COLOR_PREFS_FILE,
            LEGACY_FIRST_RUN_FILE,
            LEGACY_CLICK1_PREFS_FILE,
            LEGACY_VIEW_PREFS_FILE,
        ).forEach { name ->
            try {
                appContext.getSharedPreferences(name, Context.MODE_PRIVATE)
                    .edit()
                    .clear()
                    .apply()
            } catch (_: Exception) {
                // A failed legacy preference reset must not crash the app.
            }
        }
        saveFirstRunPreferences(
            FirstRunPreferences(
                click = "2",
                skipNextTime = false,
            ),
        )
    }

    private fun readLegacyThemeIndex(): String? {
        val rawValue = legacyDefaultPreferences.all[LEGACY_THEME_KEY]
            ?: prefs.all[LEGACY_THEME_KEY]
        return when (rawValue) {
            is String -> rawValue
            is Number -> rawValue.toInt().toString()
            else -> null
        }
    }

    private fun isSupportedLegacyTheme(value: String?): Boolean {
        val originalIndex = value?.toIntOrNull()
        if (originalIndex != null && originalIndex in 0..14) return true
        return value != null && KeyboardConstants.THEME_OPTIONS.any { option ->
            option.legacyIndex.isNotEmpty() && option.legacyIndex == value
        }
    }

    private fun readLegacyFirstRunPreferences(): FirstRunPreferences? {
        val values = legacyFirstRunPreferences.all
        if (!values.containsKey(LEGACY_CLICK_KEY) && !values.containsKey(LEGACY_CHECKBOX_KEY)) {
            return null
        }

        val rawClick = values[LEGACY_CLICK_KEY]
        val click = when (rawClick) {
            is String -> rawClick
            is Number -> rawClick.toInt().toString()
            else -> "0"
        }.takeIf { it == "0" || it == "1" || it == "2" } ?: "0"

        val skipNextTime = when (val checkbox = values[LEGACY_CHECKBOX_KEY]) {
            is Boolean -> checkbox
            is String -> checkbox.toBooleanStrictOrNull() ?: true
            else -> true
        }

        return FirstRunPreferences(
            click = click,
            skipNextTime = skipNextTime,
        )
    }

    companion object {
        private const val PREFS_NAME = "prince_anas_keyboard_prefs"
        private const val SETTINGS_KEY = "keyboard_settings"
        private const val FIRST_RUN_KEY = "click"
        private const val LEGACY_FIRST_RUN_FILE = "click"
        private const val LEGACY_COLOR_PREFS_FILE = "color"
        private const val LEGACY_CLICK1_PREFS_FILE = "click1"
        private const val LEGACY_VIEW_PREFS_FILE = "view"
        private const val LEGACY_CLICK_KEY = "click"
        private const val LEGACY_CHECKBOX_KEY = "Checkbox1"
        private const val LEGACY_DEFAULT_PREFS_SUFFIX = "_preferences"
        private const val LEGACY_BASE_PACKAGE_NAME = "com.anasgdxj.princekeyboard"
        private const val LEGACY_THEME_KEY = "pref_keyboard_layout_20100902"
        private const val LEGACY_EXTERNAL_SKIN_KEY = "external_skin"
        private const val DEFAULT_KEY_HEIGHT = 47
    }
}
