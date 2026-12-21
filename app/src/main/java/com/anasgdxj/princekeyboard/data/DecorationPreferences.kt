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

    fun setEnabled(optionIds: Collection<String>, enabled: Boolean) {
        if (optionIds.isEmpty()) return
        val disabled = preferences.getStringSet(DISABLED_IDS_KEY, emptySet()).orEmpty().toMutableSet()
        if (enabled) disabled.removeAll(optionIds.toSet()) else disabled.addAll(optionIds)
        preferences.edit().putStringSet(DISABLED_IDS_KEY, disabled).apply()
    }

    fun selectedOptionId(options: List<TextDecorationOption> = ArabicTextDecorations.options): String {
        val saved = preferences.getString(SELECTED_STYLE_ID_KEY, null)
        return options.firstOrNull { it.id == saved }?.id ?: options.firstOrNull()?.id.orEmpty()
    }

    fun setSelectedOptionId(
        optionId: String,
        options: List<TextDecorationOption> = ArabicTextDecorations.options,
    ) {
        if (options.none { it.id == optionId }) return
        preferences.edit().putString(SELECTED_STYLE_ID_KEY, optionId).apply()
    }

    fun resetAll() {
        preferences.edit().clear().apply()
    }

    companion object {
        private const val PREFERENCES_NAME = "prince_anas_decoration_preferences"
        private const val DISABLED_IDS_KEY = "disabled_style_ids"
        private const val SELECTED_STYLE_ID_KEY = "selected_style_id"
    }
}
