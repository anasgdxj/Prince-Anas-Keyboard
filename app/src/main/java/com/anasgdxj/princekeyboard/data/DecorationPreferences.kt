package com.anasgdxj.princekeyboard.data

import android.content.Context
import android.content.SharedPreferences

class DecorationPreferences(context: Context) {
    private val preferences: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun enabledOptionIds(options: List<TextDecorationOption> = ArabicTextDecorations.options): Set<String> {
        val disabled = preferences.getStringSet(DISABLED_IDS_KEY, emptySet()).orEmpty()
        return options.asSequence().map { it.id }.filterNot { it in disabled }.toSet()
    }

    fun setEnabled(optionId: String, enabled: Boolean) {
        val disabled = preferences.getStringSet(DISABLED_IDS_KEY, emptySet()).orEmpty().toMutableSet()
        if (enabled) disabled.remove(optionId) else disabled.add(optionId)
        preferences.edit().putStringSet(DISABLED_IDS_KEY, disabled).apply()
    }

    fun resetAll() {
        preferences.edit().remove(DISABLED_IDS_KEY).apply()
    }

    companion object {
        private const val PREFERENCES_NAME = "prince_anas_decoration_preferences"
        private const val DISABLED_IDS_KEY = "disabled_style_ids"
    }
}
