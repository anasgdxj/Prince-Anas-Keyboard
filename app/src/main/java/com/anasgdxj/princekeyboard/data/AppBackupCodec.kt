package com.anasgdxj.princekeyboard.data

import org.json.JSONArray
import org.json.JSONObject

data class AppBackupSnapshot(
    val settings: KeyboardSettings,
    val firstRun: FirstRunPreferences,
    val shortcuts: List<KeyboardShortcut>,
)

/**
 * Versioned, self-contained JSON backup for user-owned keyboard settings and shortcuts.
 * Parsing is completed and validated before the caller writes anything to preferences.
 */
object AppBackupCodec {
    const val FORMAT_NAME = "prince-anas-keyboard-backup"
    const val FORMAT_VERSION = 1
    const val MAX_BACKUP_BYTES = 2 * 1024 * 1024

    fun encode(
        settings: KeyboardSettings,
        firstRun: FirstRunPreferences,
        shortcuts: List<KeyboardShortcut>,
    ): String {
        require(shortcuts.size <= ShortcutFileCodec.MAX_ENTRIES) {
            "عدد الاختصارات يتجاوز الحد المسموح."
        }

        val shortcutArray = JSONArray()
        shortcuts.forEach { shortcut ->
            shortcutArray.put(
                JSONObject().apply {
                    put("key", shortcut.key)
                    put("value", shortcut.value)
                },
            )
        }

        val payload = JSONObject().apply {
            put("format", FORMAT_NAME)
            put("version", FORMAT_VERSION)
            put("created_at_epoch_ms", System.currentTimeMillis())
            put(
                "settings",
                JSONObject().apply {
                    put("arabic", settings.arabic)
                    put("suggestions_enabled", settings.suggestionsEnabled)
                    put("vibration_enabled", settings.vibrationEnabled)
                    put("sound_enabled", settings.soundEnabled)
                    put("number_row_enabled", settings.numberRowEnabled)
                    put("swipe_typing_enabled", settings.swipeTypingEnabled)
                    put("swipe_gestures", JSONObject().apply {
                        put("right", settings.swipeGestures.right.id)
                        put("left", settings.swipeGestures.left.id)
                        put("up", settings.swipeGestures.up.id)
                        put("down", settings.swipeGestures.down.id)
                    })
                    put("clipboard_history_enabled", settings.clipboardHistoryEnabled)
                    put("voice_input_enabled", settings.voiceInputEnabled)
                    put("auto_capitalization_enabled", settings.autoCapitalizationEnabled)
                    put("double_space_period_enabled", settings.doubleSpacePeriodEnabled)
                    put("diacritics_row_enabled", settings.diacriticsRowEnabled)
                    put("show_key_popup", settings.showKeyPopup)
                    put("sound_volume", settings.soundVolume.coerceIn(0.1f, 1f))
                    put("long_press_delay_ms", settings.longPressDelayMs.coerceIn(250, 700))
                    put("key_height_dp", settings.keyHeightDp.coerceIn(40, 60))
                    put("keyboard_theme", settings.keyboardTheme.id)
                },
            )
            put(
                "first_run",
                JSONObject().apply {
                    put("click", firstRun.click)
                    put("skip_next_time", firstRun.skipNextTime)
                },
            )
            put("shortcuts", shortcutArray)
        }
        return payload.toString(2) + "\n"
    }

    fun decode(content: String, byteSize: Long = content.toByteArray(Charsets.UTF_8).size.toLong()): AppBackupSnapshot {
        if (byteSize <= 0L) {
            throw IllegalArgumentException("ملف النسخة الاحتياطية فارغ.")
        }
        if (byteSize > MAX_BACKUP_BYTES) {
            throw IllegalArgumentException("حجم النسخة الاحتياطية يتجاوز 2 ميغابايت.")
        }

        val root = try {
            JSONObject(content.trimStart('\uFEFF', ' ', '\t', '\r', '\n'))
        } catch (_: Exception) {
            throw IllegalArgumentException("ملف النسخة الاحتياطية ليس JSON صالحاً.")
        }

        if (root.optString("format") != FORMAT_NAME) {
            throw IllegalArgumentException("صيغة النسخة الاحتياطية غير معروفة.")
        }
        if (root.optInt("version", -1) != FORMAT_VERSION) {
            throw IllegalArgumentException("إصدار النسخة الاحتياطية غير مدعوم.")
        }

        val settingsObject = root.optJSONObject("settings")
            ?: throw IllegalArgumentException("النسخة الاحتياطية لا تحتوي إعدادات صالحة.")
        val settings = KeyboardSettings(
            arabic = settingsObject.requiredBoolean("arabic"),
            suggestionsEnabled = settingsObject.requiredBoolean("suggestions_enabled"),
            vibrationEnabled = settingsObject.requiredBoolean("vibration_enabled"),
            soundEnabled = settingsObject.requiredBoolean("sound_enabled"),
            numberRowEnabled = settingsObject.requiredBoolean("number_row_enabled"),
            swipeTypingEnabled = if (settingsObject.has("swipe_typing_enabled")) {
                settingsObject.requiredBoolean("swipe_typing_enabled")
            } else {
                false
            },
            keyHeightDp = settingsObject.requiredInteger("key_height_dp").also {
                if (it !in 40..60) throw IllegalArgumentException("ارتفاع المفاتيح في النسخة الاحتياطية خارج النطاق.")
            },
            keyboardTheme = KeyboardThemeId.fromId(settingsObject.requiredString("keyboard_theme"))
                ?: throw IllegalArgumentException("المظهر المحدد في النسخة الاحتياطية غير معروف."),
            clipboardHistoryEnabled = settingsObject.optBoolean("clipboard_history_enabled", false),
            voiceInputEnabled = settingsObject.optBoolean("voice_input_enabled", false),
            autoCapitalizationEnabled = settingsObject.optBoolean("auto_capitalization_enabled", true),
            doubleSpacePeriodEnabled = settingsObject.optBoolean("double_space_period_enabled", true),
            diacriticsRowEnabled = settingsObject.optBoolean("diacritics_row_enabled", true),
            showKeyPopup = settingsObject.optBoolean("show_key_popup", true),
            soundVolume = settingsObject.optDouble("sound_volume", 0.4).toFloat().let {
                if (it.isFinite()) it.coerceIn(0.1f, 1f) else 0.4f
            },
            longPressDelayMs = settingsObject.optInt("long_press_delay_ms", 420).coerceIn(250, 700),
            swipeGestures = settingsObject.optJSONObject("swipe_gestures")?.let { gestureObject ->
                fun action(name: String): SwipeGestureAction =
                    SwipeGestureAction.fromId(gestureObject.optString(name)) ?: SwipeGestureAction.NONE
                SwipeGestureSettings(
                    right = action("right"),
                    left = action("left"),
                    up = action("up"),
                    down = action("down"),
                )
            } ?: SwipeGestureSettings(),
        )

        val firstRunObject = root.optJSONObject("first_run")
            ?: throw IllegalArgumentException("النسخة الاحتياطية لا تحتوي حالة الإعداد الأولي.")
        val click = firstRunObject.requiredString("click")
        if (click != "0" && click != "1" && click != "2") {
            throw IllegalArgumentException("حالة الإعداد الأولي غير صالحة.")
        }
        val firstRun = FirstRunPreferences(
            click = click,
            skipNextTime = firstRunObject.requiredBoolean("skip_next_time"),
        )

        val shortcutArray = root.optJSONArray("shortcuts")
            ?: throw IllegalArgumentException("النسخة الاحتياطية لا تحتوي قائمة الاختصارات.")
        if (shortcutArray.length() > ShortcutFileCodec.MAX_ENTRIES) {
            throw IllegalArgumentException("النسخة الاحتياطية تحتوي عدداً كبيراً من الاختصارات.")
        }

        val normalized = LinkedHashMap<String, KeyboardShortcut>()
        for (index in 0 until shortcutArray.length()) {
            val item = shortcutArray.optJSONObject(index)
                ?: throw IllegalArgumentException("يوجد سجل اختصار غير صالح في النسخة الاحتياطية.")
            val key = item.requiredString("key").trim()
            val value = item.requiredString("value")
            if (key.isEmpty() || value.isBlank()) {
                throw IllegalArgumentException("تحتوي النسخة الاحتياطية اختصاراً أو نصاً فارغاً.")
            }
            if (key.length > ShortcutFileCodec.MAX_KEY_LENGTH) {
                throw IllegalArgumentException("يوجد اختصار يتجاوز 128 حرفاً.")
            }
            if (value.length > ShortcutFileCodec.MAX_VALUE_LENGTH) {
                throw IllegalArgumentException("يوجد نص يتجاوز 4096 حرفاً.")
            }
            normalized[key.lowercase()] = KeyboardShortcut(key, value)
        }

        return AppBackupSnapshot(
            settings = settings,
            firstRun = firstRun,
            shortcuts = normalized.values.toList(),
        )
    }

    private fun JSONObject.requiredString(name: String): String {
        val value = opt(name)
        return value as? String
            ?: throw IllegalArgumentException("الحقل '$name' غير صالح في النسخة الاحتياطية.")
    }

    private fun JSONObject.requiredBoolean(name: String): Boolean {
        val value = opt(name)
        return value as? Boolean
            ?: throw IllegalArgumentException("الحقل '$name' غير صالح في النسخة الاحتياطية.")
    }

    private fun JSONObject.requiredInteger(name: String): Int {
        val value = opt(name)
        val number = value as? Number
            ?: throw IllegalArgumentException("الحقل '$name' غير صالح في النسخة الاحتياطية.")
        val converted = number.toInt()
        if (number.toDouble() != converted.toDouble()) {
            throw IllegalArgumentException("الحقل '$name' يجب أن يكون رقماً صحيحاً.")
        }
        return converted
    }
}
