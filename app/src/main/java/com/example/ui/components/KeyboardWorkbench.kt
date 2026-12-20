package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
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
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.constants.KeyboardConstants
import com.example.data.KeyboardSettings
import com.example.data.KeyboardThemeId
import com.example.engine.BinaryDictionaryEngine
import com.example.engine.KeyFeedback
import com.example.engine.LatinImeKeyPosition
import com.example.engine.buildLatinImeProximityLayout
import com.example.ui.theme.MonoFamily
import com.example.ui.theme.PrinceColors
import kotlinx.coroutines.delay

@Composable
fun KeyboardWorkbench(
    settings: KeyboardSettings,
    text: String,
    onTextChange: (String) -> Unit,
    onLanguageChange: (Boolean) -> Unit,
    onFindExpansion: (String) -> String?,
    onNotify: (String) -> Unit,
    dictReady: Boolean,
    dictionaryEngine: BinaryDictionaryEngine,
    keyFeedback: KeyFeedback,
    focusSignal: Long,
    modifier: Modifier = Modifier,
) {
    var arabic by remember { mutableStateOf(settings.arabic) }
    var shifted by remember { mutableStateOf(false) }
    var symbols by remember { mutableStateOf(false) }
    var candidates by remember { mutableStateOf<List<String>>(emptyList()) }
    var typedCodes by remember { mutableStateOf<List<List<Int>>>(emptyList()) }
    var typedWord by remember { mutableStateOf("") }
    var copied by remember { mutableStateOf(false) }
    var lastExpansion by remember { mutableStateOf<String?>(null) }
    var boardSize by remember { mutableStateOf(IntSize.Zero) }

    val focusRequester = remember { FocusRequester() }
    val clipboardManager = LocalClipboardManager.current

    LaunchedEffect(settings.arabic) {
        arabic = settings.arabic
        typedCodes = emptyList()
        typedWord = ""
        candidates = emptyList()
    }

    LaunchedEffect(settings.suggestionsEnabled, dictReady) {
        if (!settings.suggestionsEnabled || !dictReady) {
            candidates = emptyList()
        } else if (typedWord.isNotEmpty() && !arabic && !symbols) {
            candidates = dictionaryEngine.getSuggestions(typedWord, typedCodes)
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
        safeKeyHeightDp,
        settings.numberRowEnabled,
    ) {
        if (boardSize.width <= 0 || boardSize.height <= 0 || arabic || symbols) {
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

    val rows = when {
        symbols -> KeyboardConstants.SYMBOL_ROWS
        arabic -> KeyboardConstants.ARABIC_ROWS
        else -> KeyboardConstants.ENGLISH_ROWS
    }
    val digits = if (arabic) KeyboardConstants.ARABIC_DIGITS else KeyboardConstants.LATIN_DIGITS

    fun clearComposing() {
        typedCodes = emptyList()
        typedWord = ""
    }

    fun refreshSuggestions(word: String, codes: List<List<Int>>) {
        candidates = if (!settings.suggestionsEnabled || word.isEmpty() || !dictReady) {
            emptyList()
        } else {
            dictionaryEngine.getSuggestions(word, codes)
        }
    }

    fun handleCharacterKey(output: String, rowIndex: Int, keyIndex: Int, rowCount: Int) {
        keyFeedback.trigger(settings.soundEnabled, settings.vibrationEnabled)
        lastExpansion = null
        onTextChange(text + output)

        val isLatinLetter = output.length == 1 && output[0].isLetter() && output[0].code in 65..122
        if (isLatinLetter && settings.suggestionsEnabled && !arabic && !symbols) {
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
        keyFeedback.trigger(settings.soundEnabled, settings.vibrationEnabled)
        val beforeCursor = if (text.length > 256) text.takeLast(256) else text
        val shortcut = Regex("\\S+$").find(beforeCursor)?.value.orEmpty()
        val expansion = if (shortcut.isNotEmpty()) onFindExpansion(shortcut) else null

        val updatedBeforeSpace = if (expansion != null) {
            val preview = if (expansion.length > 36) expansion.take(36) + "…" else expansion
            lastExpansion = "$shortcut → $preview"
            text.dropLast(shortcut.length) + expansion
        } else {
            lastExpansion = null
            text
        }

        onTextChange("$updatedBeforeSpace ")

        val previousWord = Regex("[A-Za-z]+$").find(updatedBeforeSpace.trimEnd())?.value.orEmpty()
        clearComposing()
        candidates = if (settings.suggestionsEnabled && previousWord.isNotEmpty() && dictReady) {
            dictionaryEngine.getBigrams(previousWord)
        } else {
            emptyList()
        }
    }

    fun handleCandidateCommit(candidate: String) {
        keyFeedback.trigger(settings.soundEnabled, settings.vibrationEnabled)
        val updated = if (typedWord.isNotEmpty() && text.endsWith(typedWord)) {
            text.dropLast(typedWord.length) + candidate
        } else {
            "$text$candidate "
        }
        onTextChange(updated)
        clearComposing()
        candidates = if (settings.suggestionsEnabled && dictReady) {
            dictionaryEngine.getBigrams(candidate)
        } else {
            emptyList()
        }
    }

    fun handleDelete() {
        keyFeedback.trigger(settings.soundEnabled, settings.vibrationEnabled)
        lastExpansion = null
        if (text.isEmpty()) return

        val lastCodePoint = Character.codePointBefore(text, text.length)
        val charCount = Character.charCount(lastCodePoint)
        onTextChange(text.dropLast(charCount))

        if (typedWord.isNotEmpty()) {
            val nextWord = typedWord.dropLast(1)
            val nextCodes = typedCodes.dropLast(1)
            typedWord = nextWord
            typedCodes = nextCodes
            refreshSuggestions(nextWord, nextCodes)
        } else {
            candidates = emptyList()
        }
    }

    fun handleEnter() {
        keyFeedback.trigger(settings.soundEnabled, settings.vibrationEnabled)
        lastExpansion = null
        onTextChange("$text\n")
        clearComposing()
        candidates = emptyList()
    }

    fun handleToggleLanguage() {
        keyFeedback.trigger(settings.soundEnabled, settings.vibrationEnabled)
        val nextArabic = !arabic
        arabic = nextArabic
        symbols = false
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
            // Workbench Header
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

            // Live Input Preview Box
            CompositionLocalProvider(
                LocalLayoutDirection provides if (arabic) LayoutDirection.Rtl else LayoutDirection.Ltr,
            ) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { value ->
                        onTextChange(value)
                        val match = Regex("[A-Za-z]+$").find(value)?.value
                        if (match != null && settings.suggestionsEnabled && !arabic && dictReady) {
                            typedWord = match
                            val fallbackCodes = match.lowercase().map { listOf(it.code) }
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

            // Interactive Keyboard Surface (always LTR key order)
            val boardBorder = if (settings.keyboardTheme == KeyboardThemeId.CERAMIC) {
                PrinceColors.CeramicBorder
            } else {
                PrinceColors.DarkBoardBorder
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(theme.background)
                        .border(1.dp, boardBorder, RoundedCornerShape(14.dp))
                        .padding(start = 6.dp, end = 6.dp, top = 8.dp, bottom = 6.dp)
                        .onSizeChanged { boardSize = it },
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    // Candidate Strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 38.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (!arabic && !symbols && settings.suggestionsEnabled && candidates.isNotEmpty()) {
                            candidates.take(5).forEachIndexed { idx, candidate ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(theme.candidate)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = ripple(),
                                        ) { handleCandidateCommit(candidate) }
                                        .padding(horizontal = 4.dp)
                                        .testTag("candidate_chip_$idx"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = candidate,
                                        color = theme.accent,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(36.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = stringResource(
                                        when {
                                            arabic -> R.string.workbench_strip_ar
                                            symbols -> R.string.workbench_strip_symbols
                                            !settings.suggestionsEnabled -> R.string.workbench_strip_off
                                            dictReady -> R.string.workbench_strip_ready
                                            else -> R.string.workbench_strip_loading
                                        },
                                    ),
                                    color = theme.text.copy(alpha = 0.6f),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    // Optional Number Row
                    if (settings.numberRowEnabled && !symbols) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            digits.forEachIndexed { index, digit ->
                                KeyCap(
                                    label = digit,
                                    height = safeKeyHeightDp.dp,
                                    backgroundColor = theme.key,
                                    textColor = theme.text,
                                    fontSize = 15,
                                    onClick = { handleCharacterKey(digit, -1, index, digits.size) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("key_digit_$index"),
                                )
                            }
                        }
                    }

                    // Letter / Symbol Rows
                    rows.forEachIndexed { rowIndex, row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            row.forEachIndexed { keyIndex, key ->
                                val output = if (!arabic && !symbols && shifted) {
                                    key.uppercase()
                                } else {
                                    key
                                }
                                KeyCap(
                                    label = output,
                                    height = safeKeyHeightDp.dp,
                                    backgroundColor = theme.key,
                                    textColor = theme.text,
                                    fontSize = 16,
                                    onClick = {
                                        handleCharacterKey(output, rowIndex, keyIndex, row.size)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("key_${rowIndex}_$keyIndex"),
                                )
                            }
                        }
                    }

                    // Bottom Control Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        val shiftCd = stringResource(R.string.workbench_key_shift_cd)
                        KeyCap(
                            label = "⇧",
                            height = safeKeyHeightDp.dp,
                            backgroundColor = if (shifted) theme.accent else theme.candidate,
                            textColor = if (shifted) theme.background else theme.accent,
                            fontSize = 16,
                            onClick = {
                                keyFeedback.trigger(settings.soundEnabled, settings.vibrationEnabled)
                                shifted = !shifted
                            },
                            modifier = Modifier
                                .weight(1f)
                                .semantics { contentDescription = shiftCd }
                                .testTag("key_shift"),
                        )

                        KeyCap(
                            label = if (symbols) "ABC" else "؟123",
                            height = safeKeyHeightDp.dp,
                            backgroundColor = theme.key,
                            textColor = theme.text,
                            fontSize = 12,
                            onClick = {
                                keyFeedback.trigger(settings.soundEnabled, settings.vibrationEnabled)
                                symbols = !symbols
                                shifted = false
                                clearComposing()
                                candidates = emptyList()
                            },
                            modifier = Modifier
                                .weight(1.3f)
                                .testTag("key_symbols"),
                        )

                        val langCd = stringResource(R.string.workbench_key_lang_cd)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(safeKeyHeightDp.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(theme.candidate)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = ripple(),
                                ) { handleToggleLanguage() }
                                .semantics { contentDescription = langCd }
                                .testTag("key_language"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.Language,
                                contentDescription = null,
                                tint = theme.accent,
                                modifier = Modifier.size(18.dp),
                            )
                        }

                        KeyCap(
                            label = stringResource(R.string.workbench_key_space),
                            height = safeKeyHeightDp.dp,
                            backgroundColor = theme.key,
                            textColor = theme.text,
                            fontSize = 13,
                            onClick = { handleSpace() },
                            modifier = Modifier
                                .weight(3.8f)
                                .testTag("key_space"),
                        )

                        val deleteCd = stringResource(R.string.workbench_key_delete_cd)
                        Box(
                            modifier = Modifier
                                .weight(1.2f)
                                .height(safeKeyHeightDp.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(theme.candidate)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = ripple(),
                                ) { handleDelete() }
                                .semantics { contentDescription = deleteCd }
                                .testTag("key_delete"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Backspace,
                                contentDescription = null,
                                tint = theme.accent,
                                modifier = Modifier.size(18.dp),
                            )
                        }

                        val enterCd = stringResource(R.string.workbench_key_enter_cd)
                        Box(
                            modifier = Modifier
                                .weight(1.2f)
                                .height(safeKeyHeightDp.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(theme.candidate)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = ripple(),
                                ) { handleEnter() }
                                .semantics { contentDescription = enterCd }
                                .testTag("key_enter"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardReturn,
                                contentDescription = null,
                                tint = theme.accent,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            // Dictionary footer note
            Text(
                text = stringResource(R.string.workbench_dict_note),
                style = MaterialTheme.typography.bodySmall,
                color = PrinceColors.Muted,
                lineHeight = 18.sp,
            )
        }
    }
}

@Composable
private fun KeyCap(
    label: String,
    height: Dp,
    backgroundColor: androidx.compose.ui.graphics.Color,
    textColor: androidx.compose.ui.graphics.Color,
    fontSize: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(9.dp))
            .background(backgroundColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(),
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = fontSize.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}
