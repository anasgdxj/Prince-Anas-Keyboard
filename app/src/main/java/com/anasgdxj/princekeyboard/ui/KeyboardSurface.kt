package com.anasgdxj.princekeyboard.ui

import androidx.compose.foundation.background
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import com.anasgdxj.princekeyboard.engine.LatinImeKeyPosition
import com.anasgdxj.princekeyboard.engine.LatinImeProximityLayout
import com.anasgdxj.princekeyboard.engine.buildLatinImeProximityLayout
import kotlin.math.roundToInt

private val Background = Color(0xFF101827)
private val Key = Color(0xFF26364B)
private val Accent = Color(0xFFD6B36A)
private val TextColor = Color(0xFFF5F0E6)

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

@Composable
fun KeyboardSurface(
    initialArabic: Boolean,
    candidates: List<String>,
    onCandidateCommit: (String) -> Unit,
    onLanguageChange: (Boolean) -> Unit,
    onProximityLayout: (LatinImeProximityLayout?) -> Unit,
    onCharacterCommit: (String, Int, Int) -> Unit,
    onCommit: (String) -> Unit,
    onDelete: () -> Unit,
    onEnter: () -> Unit
) {
    var arabic by remember { mutableStateOf(initialArabic) }
    var shifted by remember { mutableStateOf(false) }
    var keyboardSize by remember { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current

    fun proximityLayoutForCurrentSize(): LatinImeProximityLayout? {
        if (keyboardSize.width <= 0 || keyboardSize.height <= 0) return null
        val rows = EnglishRows
        val horizontalPadding = (4.dp.value * density.density).roundToInt()
        val verticalPadding = (8.dp.value * density.density).roundToInt()
        val horizontalGap = (3.dp.value * density.density).roundToInt()
        val verticalGap = (5.dp.value * density.density).roundToInt()
        val keyHeight = (47.dp.value * density.density).roundToInt()
        val candidateHeight = (36.dp.value * density.density).roundToInt()
        val keyPositions = buildList {
            rows.forEachIndexed { rowIndex, row ->
                val usableWidth = (keyboardSize.width - 2 * horizontalPadding -
                    (row.size - 1) * horizontalGap).coerceAtLeast(row.size)
                val keyWidth = (usableWidth / row.size).coerceAtLeast(1)
                row.forEachIndexed { keyIndex, value ->
                    add(
                        LatinImeKeyPosition(
                            charCode = value.single().code,
                            centerX = horizontalPadding + keyIndex * (keyWidth + horizontalGap) + keyWidth / 2,
                            centerY = verticalPadding + candidateHeight + verticalGap +
                                rowIndex * (keyHeight + verticalGap) + keyHeight / 2,
                            width = keyWidth,
                            height = keyHeight
                        )
                    )
                }
            }
        }
        return buildLatinImeProximityLayout(keyboardSize.width, keyboardSize.height, keyPositions)
    }

    fun keyCenter(rowIndex: Int, keyIndex: Int, rowSize: Int): Pair<Int, Int> {
        val horizontalPadding = (4.dp.value * density.density).roundToInt()
        val verticalPadding = (8.dp.value * density.density).roundToInt()
        val horizontalGap = (3.dp.value * density.density).roundToInt()
        val verticalGap = (5.dp.value * density.density).roundToInt()
        val keyHeight = (47.dp.value * density.density).roundToInt()
        val candidateHeight = (36.dp.value * density.density).roundToInt()
        val usableWidth = (keyboardSize.width - 2 * horizontalPadding -
            (rowSize - 1) * horizontalGap).coerceAtLeast(rowSize)
        val keyWidth = (usableWidth / rowSize).coerceAtLeast(1)
        val x = horizontalPadding + keyIndex * (keyWidth + horizontalGap) + keyWidth / 2
        val y = verticalPadding + candidateHeight + verticalGap +
            rowIndex * (keyHeight + verticalGap) + keyHeight / 2
        return x to y
    }

    val rows = if (arabic) ArabicRows else EnglishRows

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .onSizeChanged { size ->
                keyboardSize = size
                onProximityLayout(
                    if (arabic) null else proximityLayoutForCurrentSize()
                )
            }
            .background(Background)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (!arabic && candidates.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth().height(36.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                candidates.take(5).forEach { candidate ->
                    Button(
                        onClick = { onCandidateCommit(candidate) },
                        modifier = Modifier.weight(1f).height(36.dp),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF35465E),
                            contentColor = Accent
                        )
                    ) {
                        Text(candidate, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier.fillMaxWidth().height(36.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (arabic) "لوحة البرنس أنس" else "اكتب لتظهر الاقتراحات",
                    color = Color(0xFF7F8CA0),
                    fontSize = 11.sp
                )
            }
        }

        rows.forEachIndexed { rowIndex, row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                row.forEachIndexed { keyIndex, key ->
                    KeyboardKey(
                        label = if (!arabic && shifted) key.uppercase() else key,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            val (x, y) = keyCenter(rowIndex, keyIndex, row.size)
                            val output = if (!arabic && shifted) key.uppercase() else key
                            onCharacterCommit(output, x, y)
                        }
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            KeyboardKey("⇧", Modifier.weight(1f), accent = true) { shifted = !shifted }
            KeyboardKey("؟123", Modifier.weight(1.2f)) { onCommit(if (arabic) "؟" else "?") }
            KeyboardKey("🌐", Modifier.weight(1f), accent = true) {
                val nextArabic = !arabic
                arabic = nextArabic
                shifted = false
                onLanguageChange(nextArabic)
                onProximityLayout(if (nextArabic) null else proximityLayoutForCurrentSize())
            }
            KeyboardKey("مسافة", Modifier.weight(4f)) { onCommit(" ") }
            KeyboardKey("⌫", Modifier.weight(1.2f), accent = true, onClick = onDelete)
            KeyboardKey("↵", Modifier.weight(1.2f), accent = true, onClick = onEnter)
        }
    }
}

@Composable
private fun KeyboardKey(
    label: String,
    modifier: Modifier = Modifier,
    accent: Boolean = false,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(47.dp),
        shape = RoundedCornerShape(9.dp),
        contentPadding = PaddingValues(0.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (accent) Color(0xFF42516A) else Key,
            contentColor = if (accent) Accent else TextColor
        )
    ) {
        Text(label, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}
