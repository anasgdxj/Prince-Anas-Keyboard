package com.anasgdxj.princekeyboard.data

import android.content.Context
import android.content.SharedPreferences
import com.anasgdxj.princekeyboard.constants.KeyboardConstants
import org.json.JSONObject

class SettingsStore(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadKeyboardSettings(): KeyboardSettings {
        return try {
            val raw = prefs.getString(SETTINGS_KEY, null)
            val parsed = if (raw != null) JSONObject(raw) else JSONObject()
            val legacyTheme = prefs.getString(LEGACY_THEME_KEY, null)
            val fallbackTheme = KeyboardConstants.legacyIndexToThemeId(legacyTheme)
            val rawHeight = if (parsed.has("key_height_dp")) {
                parsed.optDouble("key_height_dp", DEFAULT_KEY_HEIGHT.toDouble()).toInt()
            } else {
                DEFAULT_KEY_HEIGHT
            }
            val themeId = if (parsed.has("keyboard_theme")) {
                KeyboardThemeId.fromId(parsed.optString("keyboard_theme")) ?: fallbackTheme
            } else {
                fallbackTheme
            }

            KeyboardSettings(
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
                keyHeightDp = rawHeight.coerceIn(40, 60),
                keyboardTheme = themeId,
            )
        } catch (_: Exception) {
            KeyboardSettings()
        }
    }

    fun saveKeyboardSettings(next: KeyboardSettings) {
        try {
            val json = JSONObject().apply {
                put("arabic", next.arabic)
                put("suggestions_enabled", next.suggestionsEnabled)
                put("vibration_enabled", next.vibrationEnabled)
                put("sound_enabled", next.soundEnabled)
                put("number_row_enabled", next.numberRowEnabled)
                put("key_height_dp", next.keyHeightDp.coerceIn(40, 60))
                put("keyboard_theme", next.keyboardTheme.id)
            }
            val editor = prefs.edit().putString(SETTINGS_KEY, json.toString())
            val option = KeyboardConstants.getThemeOption(next.keyboardTheme)
            if (option.legacyIndex.isNotEmpty()) {
                editor.putString(LEGACY_THEME_KEY, option.legacyIndex)
                editor.putString(LEGACY_SKIN_KEY, "")
            } else {
                editor.remove(LEGACY_THEME_KEY)
            }
            editor.apply()
        } catch (_: Exception) {
            // Ignore persistence write errors.
        }
    }

    fun loadFirstRunPreferences(): FirstRunPreferences {
        return try {
            val raw = prefs.getString(FIRST_RUN_KEY, null) ?: return FirstRunPreferences()
            val parsed = JSONObject(raw)
            FirstRunPreferences(
                click = if (parsed.has("click")) parsed.optString("click", "0") else "0",
                skipNextTime = if (parsed.has("Checkbox1")) {
                    parsed.optBoolean("Checkbox1", true)
                } else {
                    true
                },
            )
        } catch (_: Exception) {
            FirstRunPreferences()
        }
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

    companion object {
        private const val PREFS_NAME = "prince_anas_keyboard_prefs"
        private const val SETTINGS_KEY = "keyboard_settings"
        private const val FIRST_RUN_KEY = "click"
        private const val LEGACY_THEME_KEY = "pref_keyboard_layout_20100902"
        private const val LEGACY_SKIN_KEY = "external_skin"
        private const val DEFAULT_KEY_HEIGHT = 47
    }
}
