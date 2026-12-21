package com.anasgdxj.princekeyboard.engine

/**
 * Deterministic typing rules shared by the system IME and the in-app keyboard workbench.
 */
object TypingBehavior {
    const val DOUBLE_SPACE_TIMEOUT_MILLIS = 450L

    private val sentenceBoundary = Regex("[.!?؟\\n]\\s+$")

    fun shouldAutoCapitalize(beforeCursor: CharSequence?): Boolean {
        val text = beforeCursor?.toString() ?: return false
        return text.isBlank() || sentenceBoundary.containsMatchIn(text)
    }

    fun shouldConvertDoubleSpaceToPeriod(
        beforeCursor: CharSequence?,
        lastSpaceAtMillis: Long,
        nowMillis: Long,
        enabled: Boolean,
        hasSelection: Boolean,
    ): Boolean {
        if (!enabled || hasSelection || lastSpaceAtMillis <= 0L || nowMillis < lastSpaceAtMillis) {
            return false
        }
        if (nowMillis - lastSpaceAtMillis > DOUBLE_SPACE_TIMEOUT_MILLIS) return false
        val text = beforeCursor?.toString() ?: return false
        if (text.lastOrNull() != ' ') return false
        val preceding = text.dropLast(1).lastOrNull() ?: return false
        return !preceding.isWhitespace() && preceding !in ".!?؟"
    }
}
