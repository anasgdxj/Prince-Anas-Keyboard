package com.anasgdxj.princekeyboard.engine

/**
 * Deterministic typing rules shared by the system IME and the in-app keyboard workbench.
 */
object TypingBehavior {
    const val DOUBLE_SPACE_TIMEOUT_MILLIS = 450L

    fun shouldAutoCapitalize(beforeCursor: CharSequence?): Boolean {
        val text = beforeCursor?.toString() ?: return false
        if (text.isBlank()) return true
        val lastNonWhitespaceIndex = text.indexOfLast { !it.isWhitespace() }
        val trailingWhitespace = text.substring(lastNonWhitespaceIndex + 1)
        return trailingWhitespace.contains('\n') ||
            text[lastNonWhitespaceIndex] in ".!?؟"
    }

    fun shouldConvertDoubleSpaceToPeriod(
        beforeCursor: CharSequence?,
        lastSpaceAtMillis: Long,
        nowMillis: Long,
        enabled: Boolean,
        hasSelection: Boolean,
    ): Boolean {
        if (!enabled || hasSelection || lastSpaceAtMillis == Long.MIN_VALUE || nowMillis < lastSpaceAtMillis) {
            return false
        }
        if (nowMillis - lastSpaceAtMillis > DOUBLE_SPACE_TIMEOUT_MILLIS) return false
        val text = beforeCursor?.toString() ?: return false
        if (text.lastOrNull() != ' ') return false
        val preceding = text.dropLast(1).lastOrNull() ?: return false
        return !preceding.isWhitespace() && preceding !in ".!?؟"
    }
}
