package com.anasgdxj.princekeyboard.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.KeyboardCommandKey
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import com.anasgdxj.princekeyboard.R
import com.anasgdxj.princekeyboard.constants.KeyboardConstants
import com.anasgdxj.princekeyboard.data.KeyboardSettings
import com.anasgdxj.princekeyboard.data.ClipboardHistoryEntry
import com.anasgdxj.princekeyboard.data.SwipeGestureAction
import com.anasgdxj.princekeyboard.data.SwipeGestureDirection
import com.anasgdxj.princekeyboard.data.KeyboardThemeId
import com.anasgdxj.princekeyboard.ui.theme.PrinceColors

/**
 * Shared Jetpack Compose keyboard surface used by BOTH the in-app preview workbench
 * and the real system-wide [com.anasgdxj.princekeyboard.ime.PrinceAnasInputMethodService].
 * Includes long-press alternate character pickers for Arabic variants/diacritics and English digits/accents.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun KeyboardSurface(
    settings: KeyboardSettings,
    arabic: Boolean,
    shifted: Boolean,
    symbols: Boolean,
    symbolPage: Int = 0,
    emojiMode: Boolean = false,
    emojiCategory: Int = 0,
    clipboardMode: Boolean = false,
    clipboardButtonVisible: Boolean = false,
    voiceButtonVisible: Boolean = false,
    voiceListening: Boolean = false,
    clipboardItems: List<ClipboardHistoryEntry> = emptyList(),
    canUseDiacritics: Boolean = true,
    candidates: List<String>,
    dictReady: Boolean,
    onBoardSizeChanged: (IntSize) -> Unit = {},
    onCharacterKey: (output: String, rowIndex: Int, keyIndex: Int, rowCount: Int) -> Unit,
    onCandidateClick: (String) -> Unit,
    onShiftClick: () -> Unit,
    onSymbolsClick: () -> Unit,
    onSymbolPageToggle: () -> Unit = {},
    onEmojiToggle: () -> Unit = {},
    onEmojiClick: (String) -> Unit = {},
    onEmojiCategoryChange: (Int) -> Unit = {},
    onClipboardToggle: () -> Unit = {},
    onVoiceClick: () -> Unit = {},
    onClipboardItemClick: (ClipboardHistoryEntry) -> Unit = {},
    onClipboardItemLongPress: (Long) -> Unit = {},
    onDiacriticClick: (String) -> Unit = {},
    onOpenDecorations: () -> Unit = {},
    onDecoratePreviousWord: () -> Unit = onOpenDecorations,
    onOpenShortcuts: () -> Unit = {},
    onLanguageClick: () -> Unit,
    onSpaceClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onEnterClick: () -> Unit,
    onSwipeWord: (String) -> Unit = {},
    onSwipeGesture: (SwipeGestureDirection) -> Unit = {},
    applyOuterBorder: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val theme = KeyboardConstants.getThemeOption(settings.keyboardTheme)
    val safeKeyHeightDp = settings.keyHeightDp.coerceIn(40, 60)
    val inheritedViewConfiguration = LocalViewConfiguration.current
    val keyboardViewConfiguration = remember(inheritedViewConfiguration, settings.longPressDelayMs) {
        object : androidx.compose.ui.platform.ViewConfiguration by inheritedViewConfiguration {
            override val longPressTimeoutMillis: Long = settings.longPressDelayMs.coerceIn(250, 700).toLong()
        }
    }
    val rows = when {
        emojiMode -> KeyboardConstants.EMOJI_CATEGORIES.getOrNull(emojiCategory.coerceIn(0, KeyboardConstants.EMOJI_CATEGORIES.lastIndex))?.rows.orEmpty()
        symbols -> if (symbolPage == 1) KeyboardConstants.RARE_SYMBOL_ROWS else KeyboardConstants.SYMBOL_ROWS
        arabic -> KeyboardConstants.ARABIC_ROWS
        else -> KeyboardConstants.ENGLISH_ROWS
    }
    val digits = if (arabic) KeyboardConstants.ARABIC_DIGITS else KeyboardConstants.LATIN_DIGITS

    val boardBorder = if (settings.keyboardTheme == KeyboardThemeId.CERAMIC) {
        PrinceColors.CeramicBorder
    } else {
        PrinceColors.DarkBoardBorder
    }

    val shape = if (applyOuterBorder) RoundedCornerShape(14.dp) else RoundedCornerShape(0.dp)

    val swipeKeyCenters = remember { mutableStateMapOf<Char, Offset>() }
    var swipeBoardOrigin by remember { mutableStateOf(Offset.Zero) }
    val swipeRadiusPx = with(LocalDensity.current) { 48.dp.toPx() }
    val latestOnSwipeWord by rememberUpdatedState(onSwipeWord)
    val latestOnSwipeGesture by rememberUpdatedState(onSwipeGesture)
    val swipeDirectionThresholdPx = with(LocalDensity.current) { 64.dp.toPx() }
    val canSwipeType = settings.swipeTypingEnabled && !arabic && !symbols && !emojiMode
    val canRunSwipeGestures = settings.swipeGestures.hasActiveActions()
    val decoratePreviousLabel = stringResource(R.string.workbench_key_decorate_previous_cd)
    val openDecorationsLabel = stringResource(R.string.workbench_key_open_decorations_cd)
    val shortcutsDescription = stringResource(R.string.workbench_key_shortcuts_cd)
    val moreSymbolsDescription = stringResource(R.string.workbench_key_more_symbols_cd)

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Ltr,
        LocalViewConfiguration provides keyboardViewConfiguration,
    ) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .clip(shape)
                .background(theme.background)
                .then(
                    if (applyOuterBorder) Modifier.border(1.dp, boardBorder, shape) else Modifier,
                )
                .padding(start = 6.dp, end = 6.dp, top = 8.dp, bottom = 6.dp)
                .onSizeChanged(onBoardSizeChanged)
                .onGloballyPositioned { swipeBoardOrigin = it.positionInRoot() }
                .then(
                    if (canSwipeType || canRunSwipeGestures) {
                        Modifier.pointerInput(
                            settings.swipeTypingEnabled,
                            settings.swipeGestures,
                            arabic,
                            symbols,
                            emojiMode,
                            swipeDirectionThresholdPx,
                        ) {
                            val visited = StringBuilder()
                            var startPosition = Offset.Zero
                            var endPosition = Offset.Zero
                            fun appendNearest(position: Offset) {
                                if (!canSwipeType) return
                                val rootPoint = swipeBoardOrigin + position
                                val nearest = swipeKeyCenters.entries.minByOrNull { entry ->
                                    val dx = entry.value.x - rootPoint.x
                                    val dy = entry.value.y - rootPoint.y
                                    dx * dx + dy * dy
                                } ?: return
                                val dx = nearest.value.x - rootPoint.x
                                val dy = nearest.value.y - rootPoint.y
                                if (dx * dx + dy * dy <= swipeRadiusPx * swipeRadiusPx &&
                                    (visited.isEmpty() || visited.last() != nearest.key)
                                ) visited.append(nearest.key)
                            }
                            detectDragGestures(
                                onDragStart = { position ->
                                    visited.clear()
                                    startPosition = position
                                    endPosition = position
                                    appendNearest(position)
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    endPosition = change.position
                                    appendNearest(change.position)
                                },
                                onDragEnd = {
                                    val word = visited.toString()
                                    visited.clear()
                                    if (word.length >= 3) {
                                        latestOnSwipeWord(word)
                                    } else {
                                        val direction = SwipeGestureDirection.fromDelta(
                                            deltaX = endPosition.x - startPosition.x,
                                            deltaY = endPosition.y - startPosition.y,
                                            thresholdPx = swipeDirectionThresholdPx,
                                        )
                                        if (direction != null &&
                                            settings.swipeGestures.actionFor(direction) != SwipeGestureAction.NONE
                                        ) latestOnSwipeGesture(direction)
                                    }
                                },
                                onDragCancel = { visited.clear() },
                            )
                        }
                    } else Modifier,
                ),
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
                if (clipboardMode) {
                    if (clipboardItems.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxWidth().height(36.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.workbench_strip_clipboard_empty),
                                color = theme.text,
                                fontSize = 12.sp,
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            clipboardItems.forEach { entry ->
                                Surface(
                                    color = theme.candidate,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .widthIn(max = 160.dp)
                                        .height(36.dp)
                                        .combinedClickable(
                                            onClick = { onClipboardItemClick(entry) },
                                            onLongClick = { onClipboardItemLongPress(entry.id) },
                                        )
                                        .testTag("clipboard_entry_${entry.id}"),
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 10.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = entry.text,
                                            color = theme.accent,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else if (emojiMode) {
                    KeyboardConstants.EMOJI_CATEGORIES.forEachIndexed { index, category ->
                        val selected = index == emojiCategory
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) theme.accent else theme.candidate)
                                .clickable { onEmojiCategoryChange(index) }
                                .semantics { contentDescription = category.title }
                                .testTag("emoji_category_$index"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = category.icon,
                                color = if (selected) theme.background else theme.text,
                                fontSize = 18.sp,
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .weight(0.72f)
                            .height(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(theme.candidate)
                            .combinedClickable(
                                interactionSource = interactionSource,
                                indication = ripple(),
                                onClickLabel = decoratePreviousLabel,
                                onLongClickLabel = openDecorationsLabel,
                                onClick = onDecoratePreviousWord,
                                onLongClick = onOpenDecorations,
                            )
                            .semantics { contentDescription = decoratePreviousLabel }
                            .testTag("key_open_decorations"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = theme.accent,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(0.72f)
                            .height(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(theme.candidate)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(),
                                onClick = onOpenShortcuts,
                            )
                            .semantics { contentDescription = shortcutsDescription }
                            .testTag("key_open_shortcuts"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.KeyboardCommandKey,
                            contentDescription = null,
                            tint = theme.accent,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    if (!symbols && settings.suggestionsEnabled && candidates.isNotEmpty()) {
                        candidates.take(4).forEachIndexed { idx, candidate ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(theme.candidate)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = ripple(),
                                    ) { onCandidateClick(candidate) }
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
                                .weight(3.0f)
                                .height(36.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(
                                    when {
                                        symbols -> R.string.workbench_strip_symbols
                                        !settings.suggestionsEnabled -> R.string.workbench_strip_off
                                        arabic && dictReady -> R.string.workbench_strip_ar_ready
                                        arabic -> R.string.workbench_strip_loading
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
            }

            // Arabic diacritics strip, restored from the original keyboard's quick-access row.
            if (canUseDiacritics && settings.diacriticsRowEnabled && arabic &&
                !symbols && !emojiMode && !clipboardMode
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 1.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    KeyboardConstants.ARABIC_DIACRITICS.forEach { option ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(30.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(theme.candidate)
                                .clickable { onDiacriticClick(option.output) }
                                .semantics { contentDescription = option.accessibilityLabel }
                                .testTag("diacritic_" + option.id),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = option.label,
                                color = theme.accent,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }

            // Optional Number Row
            if (settings.numberRowEnabled && !symbols && !emojiMode) {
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
                            accentColor = theme.accent,
                            popupBackground = theme.candidate,
                            showKeyPopup = settings.showKeyPopup,
                            fontSize = 15,
                            alternates = emptyList(),
                            onClick = { onCharacterKey(digit, -1, index, digits.size) },
                            onAlternateSelected = {},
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
                        val output = if (!emojiMode && !arabic && !symbols && shifted) {
                            key.uppercase()
                        } else {
                            key
                        }
                        val alternates = if (symbols || emojiMode) {
                            emptyList()
                        } else {
                            KeyboardConstants.LONG_PRESS_ALTERNATES[key.lowercase()].orEmpty()
                        }
                        val hintLabel = if (!emojiMode && !symbols && !arabic && rowIndex == 0 && alternates.isNotEmpty()) {
                            alternates.first()
                        } else {
                            null
                        }

                        KeyCap(
                            label = output,
                            hintLabel = hintLabel,
                            height = safeKeyHeightDp.dp,
                            backgroundColor = theme.key,
                            textColor = theme.text,
                            accentColor = theme.accent,
                            popupBackground = theme.candidate,
                            showKeyPopup = settings.showKeyPopup,
                            fontSize = 16,
                            alternates = alternates,
                            onClick = {
                                if (emojiMode) onEmojiClick(output)
                                else onCharacterKey(output, rowIndex, keyIndex, row.size)
                            },
                            onAlternateSelected = { alt ->
                                val committed = if (!arabic && !symbols && shifted && alt.length == 1 && alt[0].isLetter()) {
                                    alt.uppercase()
                                } else {
                                    alt
                                }
                                onCharacterKey(committed, rowIndex, keyIndex, row.size)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .then(
                                    if (!emojiMode && !arabic && !symbols && key.length == 1 && key[0] in 'a'..'z') {
                                        Modifier.onGloballyPositioned { coordinates ->
                                            val position = coordinates.positionInRoot()
                                            swipeKeyCenters[key[0]] = Offset(
                                                position.x + coordinates.size.width / 2f,
                                                position.y + coordinates.size.height / 2f,
                                            )
                                        }
                                    } else Modifier,
                                )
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
                if (emojiMode) {
                    KeyCap(
                        label = "ABC",
                        height = safeKeyHeightDp.dp,
                        backgroundColor = theme.accent,
                        textColor = theme.background,
                        accentColor = theme.accent,
                        popupBackground = theme.candidate,
                            showKeyPopup = settings.showKeyPopup,
                        fontSize = 12,
                        alternates = emptyList(),
                        onClick = onEmojiToggle,
                        onAlternateSelected = {},
                        modifier = Modifier.weight(1f).testTag("key_emoji_back"),
                    )
                } else {
                    val shiftCd = stringResource(R.string.workbench_key_shift_cd)
                    KeyCap(
                        label = "⇧",
                        height = safeKeyHeightDp.dp,
                        backgroundColor = if (shifted) theme.accent else theme.candidate,
                        textColor = if (shifted) theme.background else theme.accent,
                        accentColor = theme.accent,
                        popupBackground = theme.candidate,
                            showKeyPopup = settings.showKeyPopup,
                        fontSize = 16,
                        alternates = emptyList(),
                        onClick = onShiftClick,
                        onAlternateSelected = {},
                        modifier = Modifier
                            .weight(1f)
                            .semantics { contentDescription = shiftCd }
                            .testTag("key_shift"),
                    )
                }

                KeyCap(
                    label = if (symbols) "ABC" else "؟123",
                    height = safeKeyHeightDp.dp,
                    backgroundColor = theme.key,
                    textColor = theme.text,
                    accentColor = theme.accent,
                    popupBackground = theme.candidate,
                            showKeyPopup = settings.showKeyPopup,
                    fontSize = 12,
                    alternates = emptyList(),
                    onClick = onSymbolsClick,
                    onAlternateSelected = {},
                    modifier = Modifier.weight(1.2f).testTag("key_symbols"),
                )

                if (symbols) {
                    KeyCap(
                        label = if (symbolPage == 0) "⋯" else "123",
                        height = safeKeyHeightDp.dp,
                        backgroundColor = theme.candidate,
                        textColor = theme.accent,
                        accentColor = theme.accent,
                        popupBackground = theme.candidate,
                            showKeyPopup = settings.showKeyPopup,
                        fontSize = 13,
                        alternates = emptyList(),
                        onClick = onSymbolPageToggle,
                        onAlternateSelected = {},
                        modifier = Modifier.weight(0.75f)
                            .semantics { contentDescription = moreSymbolsDescription }
                            .testTag("key_more_symbols"),
                    )
                }

                if (!emojiMode) {
                    KeyCap(
                        label = "☺",
                        height = safeKeyHeightDp.dp,
                        backgroundColor = theme.key,
                        textColor = theme.text,
                        accentColor = theme.accent,
                        popupBackground = theme.candidate,
                            showKeyPopup = settings.showKeyPopup,
                        fontSize = 19,
                        alternates = emptyList(),
                        onClick = onEmojiToggle,
                        onAlternateSelected = {},
                        modifier = Modifier.weight(0.8f).testTag("key_emoji_toggle"),
                    )
                }

                if (!emojiMode && clipboardButtonVisible) {
                    KeyCap(
                        label = if (clipboardMode) "ABC" else "📋",
                        height = safeKeyHeightDp.dp,
                        backgroundColor = if (clipboardMode) theme.accent else theme.key,
                        textColor = if (clipboardMode) theme.background else theme.text,
                        accentColor = theme.accent,
                        popupBackground = theme.candidate,
                            showKeyPopup = settings.showKeyPopup,
                        fontSize = 16,
                        alternates = emptyList(),
                        onClick = onClipboardToggle,
                        onAlternateSelected = {},
                        modifier = Modifier.weight(0.8f).testTag("key_clipboard"),
                    )
                }

                if (!emojiMode && voiceButtonVisible) {
                    KeyCap(
                        label = if (voiceListening) "■" else "🎙",
                        height = safeKeyHeightDp.dp,
                        backgroundColor = if (voiceListening) theme.accent else theme.key,
                        textColor = if (voiceListening) theme.background else theme.text,
                        accentColor = theme.accent,
                        popupBackground = theme.candidate,
                            showKeyPopup = settings.showKeyPopup,
                        fontSize = 17,
                        alternates = emptyList(),
                        onClick = onVoiceClick,
                        onAlternateSelected = {},
                        modifier = Modifier.weight(0.8f).testTag("key_voice_input"),
                    )
                }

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
                            onClick = onLanguageClick,
                        )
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
                    accentColor = theme.accent,
                    popupBackground = theme.candidate,
                            showKeyPopup = settings.showKeyPopup,
                    fontSize = 13,
                    alternates = emptyList(),
                    onClick = onSpaceClick,
                    onAlternateSelected = {},
                    modifier = Modifier
                        .weight(if (emojiMode) 3.9f else 3.1f)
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
                            onClick = onDeleteClick,
                        )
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
                            onClick = onEnterClick,
                        )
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
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun KeyCap(
    label: String,
    height: Dp,
    backgroundColor: Color,
    textColor: Color,
    accentColor: Color,
    popupBackground: Color,
    showKeyPopup: Boolean = true,
    fontSize: Int,
    alternates: List<String>,
    onClick: () -> Unit,
    onAlternateSelected: (String) -> Unit,
    hintLabel: String? = null,
    modifier: Modifier = Modifier,
) {
    var showPopup by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val previewOffsetY = with(LocalDensity.current) { -(height.roundToPx() + 8.dp.roundToPx()) }

    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .clip(RoundedCornerShape(9.dp))
                .background(backgroundColor)
                .combinedClickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(),
                    onClick = onClick,
                    onLongClick = if (alternates.isNotEmpty()) {
                        {
                            if (alternates.size == 1) {
                                onAlternateSelected(alternates.first())
                            } else {
                                showPopup = true
                            }
                        }
                    } else {
                        null
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (hintLabel != null) {
                Text(
                    text = hintLabel,
                    color = textColor.copy(alpha = 0.45f),
                    fontSize = 9.sp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 2.dp, end = 4.dp),
                )
            }
            Text(
                text = label,
                color = textColor,
                fontSize = fontSize.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }

        if (showKeyPopup && isPressed && !showPopup) {
            Popup(
                alignment = Alignment.TopCenter,
                offset = IntOffset(0, previewOffsetY),
                onDismissRequest = {},
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = popupBackground,
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.65f)),
                    shadowElevation = 10.dp,
                    modifier = Modifier.testTag("key_press_popup_$label"),
                ) {
                    Text(
                        text = label,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        color = textColor,
                        fontSize = (fontSize + 12).coerceAtMost(34).sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }
        }

        if (showPopup && alternates.isNotEmpty()) {
            Popup(
                alignment = Alignment.TopCenter,
                offset = IntOffset(0, -140),
                onDismissRequest = { showPopup = false },
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = popupBackground,
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.65f)),
                    shadowElevation = 8.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        alternates.forEach { alt ->
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(backgroundColor)
                                    .clickable {
                                        showPopup = false
                                        onAlternateSelected(alt)
                                    }
                                    .testTag("popup_alt_$alt"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = alt,
                                    color = textColor,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
