package com.anasgdxj.princekeyboard.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Background = Color(0xFF101827)
private val Key = Color(0xFF26364B)
private val Accent = Color(0xFFD6B36A)
private val TextColor = Color(0xFFF5F0E6)

@Composable
fun KeyboardSurface(
    initialArabic: Boolean,
    candidates: List<String>,
    onCandidateCommit: (String) -> Unit,
    onLanguageChange: (Boolean) -> Unit,
    onCommit: (String) -> Unit,
    onDelete: () -> Unit,
    onEnter: () -> Unit
) {
    var arabic by remember { mutableStateOf(initialArabic) }
    var shifted by remember { mutableStateOf(false) }

    val rows = if (arabic) {
        listOf(
            listOf("ض", "ص", "ث", "ق", "ف", "غ", "ع", "ه", "خ", "ح", "ج"),
            listOf("ش", "س", "ي", "ب", "ل", "ا", "ت", "ن", "م", "ك"),
            listOf("ئ", "ء", "ؤ", "ر", "لا", "ى", "ة", "و", "ز", "ظ")
        )
    } else {
        listOf(
            listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
            listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
            listOf("z", "x", "c", "v", "b", "n", "m")
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Background)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (!arabic && candidates.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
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
        }
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                row.forEach { key ->
                    KeyboardKey(
                        label = if (!arabic && shifted) key.uppercase() else key,
                        modifier = Modifier.weight(1f),
                        onClick = { onCommit(if (!arabic && shifted) key.uppercase() else key) }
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
                arabic = !arabic
                shifted = false
                onLanguageChange(arabic)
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
