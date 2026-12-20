package com.anasgdxj.princekeyboard.ui

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anasgdxj.princekeyboard.engine.LatinImeKeyPosition
import com.anasgdxj.princekeyboard.engine.LatinImeProximityLayout
import com.anasgdxj.princekeyboard.engine.buildLatinImeProximityLayout
import kotlin.math.roundToInt

private data class KeyboardPalette(
    val background: Color,
    val key: Color,
    val accent: Color,
    val text: Color,
    val candidate: Color
)

private fun palette(themeId: String): KeyboardPalette = when (themeId) {
    "carbon" -> KeyboardPalette(Color(0xFF0D0F14), Color(0xFF20242D),
        Color(0xFFF5B742), Color.White, Color(0xFF343944))
    "ceramic" -> KeyboardPalette(Color(0xFFF0F1F4), Color.White,
        Color(0xFF5B6777), Color(0xFF20242B), Color(0xFFDCE1E8))
    "twilight" -> KeyboardPalette(Color(0xFF101A26), Color(0xFF26364B),
        Color(0xFF66B6B0), Color.White, Color(0xFF304D5A))
    else -> KeyboardPalette(Color(0xFF101827), Color(0xFF26364B),
        Color(0xFFD6B36A), Color(0xFFF5F0E6), Color(0xFF35465E))
}

private val EnglishRows = listOf(
    listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
    listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
    listOf("z", "x", "c", "v", "b", "n", "m")
)
private val ArabicRows = listOf(
    listOf("ض", "ص", "ث", "ق", "ف", "غ", "ع", "ه", "خ", "ح", "ج"),
    listOf("ش", "س", "ي", "ب", "ل", "ا", "ت", "ن", "م", "ك"),
    listOf("ئ", "ء", "ؤ", "ر", "لا", "ى", "ة", "و", "ز", "ظ")
)
private val SymbolRows = listOf(
    listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
    listOf("@", "#", "$", "%", "&", "-", "+", "(", ")"),
    listOf("*", "\"", "'", ":", ";", "!", "?")
)

@Composable
fun KeyboardSurface(
    initialArabic: Boolean,
    candidates: List<String>,
    themeId: String,
    keyHeightDp: Float,
    numberRowEnabled: Boolean,
    hapticsEnabled: Boolean,
    onCandidateCommit: (String) -> Unit,
    onLanguageChange: (Boolean) -> Unit,
    onProximityLayout: (LatinImeProximityLayout?) -> Unit,
    onCharacterCommit: (String, Int, Int) -> Unit,
    onCommit: (String) -> Unit,
    onDelete: () -> Unit,
    onEnter: () -> Unit
) {
    var arabic by remember(initialArabic) { mutableStateOf(initialArabic) }
    var shifted by remember { mutableStateOf(false) }
    var symbols by remember { mutableStateOf(false) }
    var keyboardSize by remember { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current
    val localView = LocalView.current
    val colors = palette(themeId)
    val safeKeyHeight = keyHeightDp.coerceIn(40f, 60f)

    fun buildProximityLayout(width: Int, height: Int): LatinImeProximityLayout? {
        if (width <= 0 || height <= 0 || arabic || symbols) return null
        val hPad = (4.dp.value * density.density).roundToInt()
        val vPad = (8.dp.value * density.density).roundToInt()
        val hGap = (3.dp.value * density.density).roundToInt()
        val vGap = (5.dp.value * density.density).roundToInt()
        val keyHeight = (safeKeyHeight * density.density).roundToInt()
        val candidateHeight = (36.dp.value * density.density).roundToInt()
        val rowOffset = if (numberRowEnabled) 1 else 0
        val positions = buildList {
            EnglishRows.forEachIndexed { rowIndex, row ->
                val usableWidth = (width - 2 * hPad - (row.size - 1) * hGap).coerceAtLeast(row.size)
                val keyWidth = (usableWidth / row.size).coerceAtLeast(1)
                row.forEachIndexed { keyIndex, letter ->
                    add(
                        LatinImeKeyPosition(
                            charCode = letter.single().code,
                            centerX = hPad + keyIndex * (keyWidth + hGap) + keyWidth / 2,
                            centerY = vPad + candidateHeight + vGap +
                                (rowIndex + rowOffset) * (keyHeight + vGap) + keyHeight / 2,
                            width = keyWidth,
                            height = keyHeight
                        )
                    )
                }
            }
        }
        return buildLatinImeProximityLayout(width, height, positions)
    }

    fun keyCenter(rowIndex: Int, keyIndex: Int, rowSize: Int, numberOffset: Boolean = true): Pair<Int, Int> {
        val hPad = (4.dp.value * density.density).roundToInt()
        val vPad = (8.dp.value * density.density).roundToInt()
        val hGap = (3.dp.value * density.density).roundToInt()
        val vGap = (5.dp.value * density.density).roundToInt()
        val keyHeight = (safeKeyHeight * density.density).roundToInt()
        val candidateHeight = (36.dp.value * density.density).roundToInt()
        val rowOffset = if (numberOffset && numberRowEnabled && !symbols) 1 else 0
        val usableWidth = (keyboardSize.width - 2 * hPad - (rowSize - 1) * hGap).coerceAtLeast(rowSize)
        val keyWidth = (usableWidth / rowSize).coerceAtLeast(1)
        val x = hPad + keyIndex * (keyWidth + hGap) + keyWidth / 2
        val y = vPad + candidateHeight + vGap +
            (rowIndex + rowOffset) * (keyHeight + vGap) + keyHeight / 2
        return x to y
    }

    fun keyDimensions(rowSize: Int): Pair<Int, Int> {
        val hPad = (4.dp.value * density.density).roundToInt()
        val hGap = (3.dp.value * density.density).roundToInt()
        val usableWidth = (keyboardSize.width - 2 * hPad - (rowSize - 1) * hGap)
            .coerceAtLeast(rowSize)
        val width = (usableWidth / rowSize).coerceAtLeast(1)
        val height = (safeKeyHeight * density.density).roundToInt().coerceAtLeast(1)
        return width to height
    }

    val rows = when {
        symbols -> SymbolRows
        arabic -> ArabicRows
        else -> EnglishRows
    }

    LaunchedEffect(keyboardSize, arabic, symbols, safeKeyHeight, numberRowEnabled) {
        onProximityLayout(buildProximityLayout(keyboardSize.width, keyboardSize.height))
    }

    Column(
        modifier = Modifier.fillMaxWidth()
            .onSizeChanged { size ->
                keyboardSize = size
            }
            .background(colors.background)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (!arabic && !symbols && candidates.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().height(36.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                candidates.take(5).forEach { candidate ->
                    Button(
                        onClick = {
                            if (hapticsEnabled) localView.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            onCandidateCommit(candidate)
                        },
                        modifier = Modifier.weight(1f).height(36.dp),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.candidate,
                            contentColor = colors.accent
                        )
                    ) {
                        Text(candidate, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                    }
                }
            }
        } else {
            Box(Modifier.fillMaxWidth().height(36.dp), contentAlignment = Alignment.Center) {
                Text(
                    if (arabic) "لوحة البرنس أنس" else if (symbols) "الأرقام والرموز" else "اكتب لتظهر الاقتراحات",
                    color = colors.text.copy(alpha = 0.55f), fontSize = 11.sp
                )
            }
        }

        if (numberRowEnabled && !symbols) {
            val digits = if (arabic) listOf("١", "٢", "٣", "٤", "٥", "٦", "٧", "٨", "٩", "٠")
                else listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                digits.forEachIndexed { index, digit ->
                    KeyboardKey(digit, Modifier.weight(1f), colors, safeKeyHeight, hapticsEnabled) { touch ->
                        val (centerX, centerY) = keyCenter(0, index, digits.size, numberOffset = false)
                        val (width, height) = keyDimensions(digits.size)
                        val x = centerX + touch.x.roundToInt() - width / 2
                        val y = centerY + touch.y.roundToInt() - height / 2
                        onCharacterCommit(digit, x, y)
                    }
                }
            }
        }

        rows.forEachIndexed { rowIndex, row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                row.forEachIndexed { keyIndex, key ->
                    val output = if (!arabic && !symbols && shifted) key.uppercase() else key
                    KeyboardKey(output, Modifier.weight(1f), colors, safeKeyHeight, hapticsEnabled) { touch ->
                        val (centerX, centerY) = keyCenter(rowIndex, keyIndex, row.size)
                        val (width, height) = keyDimensions(row.size)
                        val x = centerX + touch.x.roundToInt() - width / 2
                        val y = centerY + touch.y.roundToInt() - height / 2
                        onCharacterCommit(output, x, y)
                    }
                }
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            KeyboardKey("⇧", Modifier.weight(1f), colors, safeKeyHeight, hapticsEnabled, accent = true) {
                shifted = !shifted
            }
            KeyboardKey(if (symbols) "ABC" else "؟123", Modifier.weight(1.2f),
                colors, safeKeyHeight, hapticsEnabled) {
                symbols = !symbols
                shifted = false
                onProximityLayout(buildProximityLayout(keyboardSize.width, keyboardSize.height))
            }
            KeyboardKey("🌐", Modifier.weight(1f), colors, safeKeyHeight, hapticsEnabled, accent = true) {
                arabic = !arabic
                symbols = false
                shifted = false
                onLanguageChange(arabic)
                onProximityLayout(buildProximityLayout(keyboardSize.width, keyboardSize.height))
            }
            KeyboardKey("مسافة", Modifier.weight(4f), colors, safeKeyHeight, hapticsEnabled) {
                onCommit(" ")
            }
            KeyboardKey("⌫", Modifier.weight(1.2f), colors, safeKeyHeight, hapticsEnabled, accent = true, onClick = { onDelete() })
            KeyboardKey("↵", Modifier.weight(1.2f), colors, safeKeyHeight, hapticsEnabled, accent = true, onClick = { onEnter() })
        }
    }
}

@Composable
private fun KeyboardKey(
    label: String,
    modifier: Modifier,
    colors: KeyboardPalette,
    keyHeightDp: Float,
    hapticsEnabled: Boolean,
    accent: Boolean = false,
    onClick: (Offset) -> Unit
) {
    val view = LocalView.current
    var keySize by remember { mutableStateOf(IntSize.Zero) }
    val shape = RoundedCornerShape(9.dp)
    val containerColor = if (accent) colors.candidate else colors.key
    val contentColor = if (accent) colors.accent else colors.text

    Box(
        modifier = modifier
            .height(keyHeightDp.dp)
            .onSizeChanged { keySize = it }
            .clip(shape)
            .background(containerColor)
            .pointerInput(hapticsEnabled, keyHeightDp) {
                detectTapGestures { touch ->
                    if (hapticsEnabled) {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    }
                    onClick(touch)
                }
            }
            .semantics {
                role = Role.Button
                onClick(label = label) {
                    if (hapticsEnabled) {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    }
                    onClick(Offset(keySize.width / 2f, keySize.height / 2f))
                    true
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = contentColor,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}
