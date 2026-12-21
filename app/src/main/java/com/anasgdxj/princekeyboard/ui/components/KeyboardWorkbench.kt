package com.anasgdxj.princekeyboard.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anasgdxj.princekeyboard.R
import com.anasgdxj.princekeyboard.constants.KeyboardConstants
import com.anasgdxj.princekeyboard.data.KeyboardSettings
import com.anasgdxj.princekeyboard.engine.ArabicFrequencyDictionary
import com.anasgdxj.princekeyboard.engine.BinaryDictionaryEngine
import com.anasgdxj.princekeyboard.engine.KeyFeedback
import com.anasgdxj.princekeyboard.engine.TypingBehavior
import com.anasgdxj.princekeyboard.engine.LatinImeKeyPosition
import com.anasgdxj.princekeyboard.engine.buildLatinImeProximityLayout
import com.anasgdxj.princekeyboard.ui.theme.MonoFamily
import com.anasgdxj.princekeyboard.ui.theme.PrinceColors
import kotlinx.coroutines.delay

@Composable
fun KeyboardWorkbench(
    settings: KeyboardSettings,
    text: String,
    onTextChange: (String) -> Unit,
    onLanguageChange: (Boolean) -> Unit,
    onFindExpansion: (String) -> String?,
    onNotify: (String) -> Unit,
    onOpenDecorations: () -> Unit,
    onOpenShortcuts: () -> Unit,
    dictReady: Boolean,
    arabicDictReady: Boolean,
    arabicDictionary: ArabicFrequencyDictionary,
    dictionaryEngine: BinaryDictionaryEngine,
    keyFeedback: KeyFeedback,
    focusSignal: Long,
    modifier: Modifier = Modifier,
) {
    var arabic by remember { mutableStateOf(settings.arabic) }
    var shifted by remember { mutableStateOf(false) }
    var symbols by remember { mutableStateOf(false) }
    var symbolPage by remember { mutableStateOf(0) }
    var emojiMode by remember { mutableStateOf(false) }
    var emojiCategory by remember { mutableStateOf(0) }
    var candidates by remember { mutableStateOf<List<String>>(emptyList()) }
    var typedCodes by remember { mutableStateOf<List<List<Int>>>(emptyList()) }
    var typedWord by remember { mutableStateOf("") }
    var copied by remember { mutableStateOf(false) }
    var lastExpansion by remember { mutableStateOf<String?>(null) }
    var lastSpaceAtMillis by remember { mutableStateOf(Long.MIN_VALUE) }
    var boardSize by remember { mutableStateOf(IntSize.Zero) }

    val focusRequester = remember { FocusRequester() }
    val clipboardManager = LocalClipboardManager.current

    LaunchedEffect(settings.arabic) {
        arabic = settings.arabic
        typedCodes = emptyList()
        typedWord = ""
        candidates = emptyList()
    }

    LaunchedEffect(settings.autoCapitalizationEnabled, arabic, text) {
        if (arabic) {
            shifted = false
        } else if (settings.autoCapitalizationEnabled) {
            shifted = TypingBehavior.shouldAutoCapitalize(text)
        }
    }

    LaunchedEffect(settings.suggestionsEnabled, dictReady, arabicDictReady, arabic) {
        if (!settings.suggestionsEnabled || typedWord.isEmpty() || symbols) {
            candidates = emptyList()
        } else if (arabic && arabicDictReady) {
            candidates = arabicDictionary.getSuggestions(typedWord)
        } else if (!arabic && dictReady) {
            candidates = dictionaryEngine.getSuggestions(typedWord, typedCodes)
        } else {
            candidates = emptyList()
        }
    }

    LaunchedEffect(focusSignal) {
        if (focusSignal > 0L) {
            delay(150L)
            try {
                focusRequester.requestFocus()
            } catch (_: Exception) {
                // Ignore focus race if view not attached.
            }
        }
    }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1800L)
            copied = false
        }
    }

    val theme = KeyboardConstants.getThemeOption(settings.keyboardTheme)
    val safeKeyHeightDp = settings.keyHeightDp.coerceIn(40, 60)

    val proximityLayout = remember(
        boardSize.width,
        boardSize.height,
        arabic,
        symbols,
        emojiMode,
        safeKeyHeightDp,
        settings.numberRowEnabled,
    ) {
        if (boardSize.width <= 0 || boardSize.height <= 0 || arabic || symbols || emojiMode) {
            null
        } else {
            val hPad = 4
            val vPad = 8
            val hGap = 3
            val vGap = 5
            val candidateHeight = 36
            val rowOffset = if (settings.numberRowEnabled) 1 else 0
            val positions = mutableListOf<LatinImeKeyPosition>()

            KeyboardConstants.ENGLISH_ROWS.forEachIndexed { rowIndex, row ->
                val usableWidth = (boardSize.width - 2 * hPad - (row.size - 1) * hGap)
                    .coerceAtLeast(row.size)
                val keyWidth = (usableWidth / row.size).coerceAtLeast(1)
                row.forEachIndexed { keyIndex, letter ->
                    positions.add(
                        LatinImeKeyPosition(
                            charCode = letter[0].code,
                            centerX = hPad + keyIndex * (keyWidth + hGap) + keyWidth / 2,
                            centerY = vPad + candidateHeight + vGap +
                                (rowIndex + rowOffset) * (safeKeyHeightDp + vGap) +
                                safeKeyHeightDp / 2,
                            width = keyWidth,
                            height = safeKeyHeightDp,
                        ),
                    )
                }
            }
            buildLatinImeProximityLayout(boardSize.width, boardSize.height, positions)
        }
    }

    LaunchedEffect(proximityLayout) {
        dictionaryEngine.updateProximityLayout(proximityLayout)
    }

    fun clearComposing() {
        typedCodes = emptyList()
        typedWord = ""
    }

    fun refreshSuggestions(word: String, codes: List<List<Int>>) {
        candidates = when {
            !settings.suggestionsEnabled || word.isEmpty() -> emptyList()
            arabic && arabicDictReady -> arabicDictionary.getSuggestions(word)
            arabic -> emptyList()
            dictReady -> dictionaryEngine.getSuggestions(word, codes)
            else -> emptyList()
        }
    }

    fun handleCharacterKey(output: String, rowIndex: Int, keyIndex: Int, rowCount: Int) {
        lastSpaceAtMillis = 0L
        keyFeedback.trigger(settings.soundEnabled, settings.vibrationEnabled, settings.soundVolume)
        lastExpansion = null
        onTextChange(text + output)

        val isArabicLetter = arabic && !symbols && output.isNotEmpty() &&
            output.all(ArabicFrequencyDictionary::isArabicLetter)
        val isLatinLetter = output.length == 1 && output[0].isLetter() && output[0].code in 65..122
        if (isArabicLetter && settings.suggestionsEnabled) {
            val nextWord = typedWord + output
            typedWord = nextWord
            typedCodes = emptyList()
            refreshSuggestions(nextWord, emptyList())
        } else if (isLatinLetter && settings.suggestionsEnabled && !arabic && !symbols) {
            val lowerCode = output[0].lowercaseChar().code
            val alternatives = if (proximityLayout != null && boardSize.width > 0) {
                val hPad = 4
                val vPad = 8
                val hGap = 3
                val vGap = 5
                val candidateHeight = 36
                val rowOffset = if (settings.numberRowEnabled) 1 else 0
                val usableWidth = (boardSize.width - 2 * hPad - (rowCount - 1) * hGap)
                    .coerceAtLeast(rowCount)
                val keyWidth = (usableWidth / rowCount).coerceAtLeast(1)
                val x = hPad + keyIndex * (keyWidth + hGap) + keyWidth / 2
                val y = vPad + candidateHeight + vGap +
                    (rowIndex + rowOffset) * (safeKeyHeightDp + vGap) + safeKeyHeightDp / 2
                proximityLayout.proximityCodesAt(x, y, lowerCode)
            } else {
                listOf(lowerCode)
            }
            val nextWord = typedWord + output
            val nextCodes = typedCodes + listOf(alternatives)
            typedWord = nextWord
            typedCodes = nextCodes
            refreshSuggestions(nextWord, nextCodes)
        } else {
            clearComposing()
            candidates = emptyList()
        }
    }

    fun handleSpace() {
        keyFeedback.trigger(settings.soundEnabled, settings.vibrationEnabled, settings.soundVolume)
        val beforeCursor = if (text.length > 256) text.takeLast(256) else text
        val shortcut = Regex("\\S+$").find(beforeCursor)?.value.orEmpty()
        val expansion = if (shortcut.isNotEmpty()) onFindExpansion(shortcut) else null
        val now = System.currentTimeMillis()
        val convertToPeriod = expansion == null && TypingBehavior.shouldConvertDoubleSpaceToPeriod(
            beforeCursor = beforeCursor,
            lastSpaceAtMillis = lastSpaceAtMillis,
            nowMillis = now,
            enabled = settings.doubleSpacePeriodEnabled,
            hasSelection = false,
        )

        val updatedBeforeSpace = when {
            expansion != null -> {
                val preview = if (expansion.length > 36) expansion.take(36) + "…" else expansion
                lastExpansion = "$shortcut → $preview"
                text.dropLast(shortcut.length) + expansion
            }
            convertToPeriod -> {
                lastExpansion = null
                text.dropLast(1) + "."
            }
            else -> {
                lastExpansion = null
                text
            }
        }

        lastSpaceAtMillis = if (expansion == null && !convertToPeriod) now else 0L
        onTextChange("$updatedBeforeSpace ")

        val previousWord = Regex("[A-Za-z]+$").find(updatedBeforeSpace.trimEnd())?.value.orEmpty()
        clearComposing()
        candidates = if (!arabic && settings.suggestionsEnabled && previousWord.isNotEmpty() && dictReady) {
            dictionaryEngine.getBigrams(previousWord)
        } else {
            emptyList()
        }
    }

    fun handleCandidateCommit(candidate: String) {
        keyFeedback.trigger(settings.soundEnabled, settings.vibrationEnabled, settings.soundVolume)
        val updated = if (typedWord.isNotEmpty() && text.endsWith(typedWord)) {
            text.dropLast(typedWord.length) + candidate
        } else {
            "$text$candidate "
        }
        onTextChange(updated)
        clearComposing()
        candidates = if (!arabic && settings.suggestionsEnabled && dictReady) {
            dictionaryEngine.getBigrams(candidate)
        } else {
            emptyList()
        }
    }

    fun handleDelete() {
        keyFeedback.trigger(settings.soundEnabled, settings.vibrationEnabled, settings.soundVolume)
        lastExpansion = null
        if (text.isEmpty()) return

        val lastCodePoint = Character.codePointBefore(text, text.length)
        val charCount = Character.charCount(lastCodePoint)
        onTextChange(text.dropLast(charCount))

        if (typedWord.isNotEmpty()) {
            val lastTypedCodePoint = Character.codePointBefore(typedWord, typedWord.length)
            val nextWord = typedWord.dropLast(Character.charCount(lastTypedCodePoint))
            val nextCodes = if (arabic) emptyList() else typedCodes.dropLast(1)
            typedWord = nextWord
            typedCodes = nextCodes
            refreshSuggestions(nextWord, nextCodes)
        } else {
            candidates = emptyList()
        }
    }

    fun handleEnter() {
        keyFeedback.trigger(settings.soundEnabled, settings.vibrationEnabled, settings.soundVolume)
        lastExpansion = null
        onTextChange("$text\n")
        clearComposing()
        candidates = emptyList()
    }

    fun handleToggleLanguage() {
        keyFeedback.trigger(settings.soundEnabled, settings.vibrationEnabled, settings.soundVolume)
        val nextArabic = !arabic
        arabic = nextArabic
        symbols = false
        emojiMode = false
        emojiCategory = 0
        shifted = false
        clearComposing()
        candidates = emptyList()
        onLanguageChange(nextArabic)
    }

    val copiedToast = stringResource(R.string.workbench_copied_toast)
    val copyErrorToast = stringResource(R.string.workbench_copy_error)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = PrinceColors.Panel,
        border = BorderStroke(1.dp, PrinceColors.Edge),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.workbench_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = PrinceColors.Ivory,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${theme.title} · ${if (arabic) "العربية" else "English"} · ${safeKeyHeightDp}dp",
                        style = MaterialTheme.typography.bodySmall,
                        color = PrinceColors.Muted,
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val hasText = text.isNotEmpty()
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = PrinceColors.Raised,
                        border = BorderStroke(1.dp, PrinceColors.Edge),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .alpha(if (hasText) 1f else 0.45f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = hasText) {
                                try {
                                    clipboardManager.setText(AnnotatedString(text))
                                    copied = true
                                    onNotify(copiedToast)
                                } catch (_: Exception) {
                                    onNotify(copyErrorToast)
                                }
                            }
                            .testTag("workbench_copy_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = if (copied) Icons.Default.Check else Icons.Default.ContentCopy,
                                contentDescription = stringResource(R.string.workbench_copy_cd),
                                tint = if (copied) PrinceColors.Gold else PrinceColors.Muted,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = stringResource(
                                    if (copied) R.string.workbench_copied else R.string.workbench_copy,
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = PrinceColors.Ivory,
                            )
                        }
                    }

                    val clearCd = stringResource(R.string.workbench_clear_cd)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = PrinceColors.Raised,
                        border = BorderStroke(1.dp, PrinceColors.Edge),
                        modifier = Modifier
                            .size(48.dp)
                            .alpha(if (hasText) 1f else 0.45f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = hasText) {
                                onTextChange("")
                                clearComposing()
                                candidates = emptyList()
                                lastExpansion = null
                            }
                            .semantics { contentDescription = clearCd }
                            .testTag("workbench_clear_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.RestartAlt,
                                contentDescription = null,
                                tint = PrinceColors.Muted,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            CompositionLocalProvider(
                LocalLayoutDirection provides if (arabic) LayoutDirection.Rtl else LayoutDirection.Ltr,
            ) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { value ->
                        onTextChange(value)
                        val match = if (arabic) {
                            ArabicFrequencyDictionary.trailingArabicWord(value)
                        } else {
                            Regex("[A-Za-z]+$").find(value)?.value
                        }
                        if (match != null && settings.suggestionsEnabled) {
                            typedWord = match
                            val fallbackCodes = if (arabic) emptyList() else match.lowercase().map { listOf(it.code) }
                            typedCodes = fallbackCodes
                            refreshSuggestions(match, fallbackCodes)
                        } else {
                            clearComposing()
                            candidates = emptyList()
                        }
                    },
                    placeholder = {
                        Text(
                            text = stringResource(
                                if (arabic) R.string.workbench_placeholder_ar
                                else R.string.workbench_placeholder_en,
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = PrinceColors.Muted.copy(alpha = 0.65f),
                        )
                    },
                    minLines = 3,
                    maxLines = 5,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = PrinceColors.Ivory),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = PrinceColors.Night,
                        unfocusedContainerColor = PrinceColors.Night,
                        focusedBorderColor = PrinceColors.Gold,
                        unfocusedBorderColor = PrinceColors.Edge,
                        cursorColor = PrinceColors.Gold,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .testTag("workbench_text_input"),
                )
            }

            lastExpansion?.let { expanded ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.workbench_expanded_prefix),
                        style = MaterialTheme.typography.bodySmall,
                        color = PrinceColors.Gold,
                    )
                    Text(
                        text = expanded,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFamily),
                        color = PrinceColors.Gold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            KeyboardSurface(
                settings = settings,
                arabic = arabic,
                shifted = shifted,
                symbols = symbols,
                symbolPage = symbolPage,
                emojiMode = emojiMode,
                emojiCategory = emojiCategory,
                candidates = candidates,
                dictReady = if (arabic) arabicDictReady else dictReady,
                onBoardSizeChanged = { boardSize = it },
                onCharacterKey = { output, rowIndex, keyIndex, rowCount ->
                    handleCharacterKey(output, rowIndex, keyIndex, rowCount)
                },
                onDiacriticClick = { mark -> handleCharacterKey(mark, 0, 0, KeyboardConstants.ARABIC_DIACRITICS.size) },
                onCandidateClick = { candidate -> handleCandidateCommit(candidate) },
                onOpenDecorations = onOpenDecorations,
                onOpenShortcuts = onOpenShortcuts,
                onSwipeWord = { word ->
                    if (settings.swipeTypingEnabled && !arabic && settings.suggestionsEnabled && dictReady) {
                        keyFeedback.trigger(settings.soundEnabled, settings.vibrationEnabled, settings.soundVolume)
                        lastExpansion = null
                        onTextChange(text + word)
                        typedWord = word
                        typedCodes = word.map { listOf(it.code) }
                        refreshSuggestions(word, typedCodes)
                    }
                },
                onShiftClick = {
                    keyFeedback.trigger(settings.soundEnabled, settings.vibrationEnabled, settings.soundVolume)
                    shifted = !shifted
                },
                onSymbolsClick = {
                    keyFeedback.trigger(settings.soundEnabled, settings.vibrationEnabled, settings.soundVolume)
                    symbols = !symbols
                    symbolPage = 0
                    emojiMode = false
                    shifted = false
                    clearComposing()
                    candidates = emptyList()
                },
                onSymbolPageToggle = {
                    if (symbols) {
                        keyFeedback.trigger(settings.soundEnabled, settings.vibrationEnabled, settings.soundVolume)
                        symbolPage = if (symbolPage == 0) 1 else 0
                        clearComposing()
                        candidates = emptyList()
                    }
                },
                onEmojiToggle = {
                    keyFeedback.trigger(settings.soundEnabled, settings.vibrationEnabled, settings.soundVolume)
                    emojiMode = !emojiMode
                    symbols = false
                    symbolPage = 0
                    shifted = false
                    clearComposing()
                    candidates = emptyList()
                },
                onEmojiCategoryChange = { index ->
                    if (index in KeyboardConstants.EMOJI_CATEGORIES.indices) emojiCategory = index
                },
                onEmojiClick = { emoji ->
                    if (emoji in KeyboardConstants.EMOJI_CATEGORIES.flatMap { it.allEmojis }) {
                        keyFeedback.trigger(settings.soundEnabled, settings.vibrationEnabled, settings.soundVolume)
                        lastExpansion = null
                        onTextChange(text + emoji)
                        clearComposing()
                        candidates = emptyList()
                    }
                },
                onLanguageClick = { handleToggleLanguage() },
                onSpaceClick = { handleSpace() },
                onDeleteClick = { handleDelete() },
                onEnterClick = { handleEnter() },
            )

            Text(
                text = "${stringResource(R.string.workbench_dict_note)}\n${dictionaryEngine.engineModeLabel}",
                style = MaterialTheme.typography.bodySmall,
                color = PrinceColors.Muted,
                lineHeight = 18.sp,
            )
        }
    }
}
