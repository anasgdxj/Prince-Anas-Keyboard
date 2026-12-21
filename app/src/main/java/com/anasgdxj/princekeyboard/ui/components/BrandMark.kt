package com.anasgdxj.princekeyboard.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anasgdxj.princekeyboard.ui.theme.DisplayLatinFamily
import com.anasgdxj.princekeyboard.ui.theme.PrinceColors

/** Crisp Compose port of BrandMark: gold "A" emblem inside a midnight navy circle. */
@Composable
fun BrandMark(
    size: Dp = 48.dp,
    modifier: Modifier = Modifier,
) {
    val strokeWidth = (size.value * (6f / 256f)).coerceAtLeast(1.5f).dp
    val fontSize = (size.value * 0.6f).sp

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(PrinceColors.BrandNavy)
            .border(width = strokeWidth, color = PrinceColors.BrandGold, shape = CircleShape)
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "A",
            color = PrinceColors.BrandGold,
            fontFamily = DisplayLatinFamily,
            fontWeight = FontWeight.Bold,
            fontSize = fontSize,
            lineHeight = fontSize,
        )
    }
}
