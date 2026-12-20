package com.anasgdxj.princekeyboard.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anasgdxj.princekeyboard.R

object PrinceColors {
    val Night = Color(0xFF0D1421)
    val Panel = Color(0xFF182538)
    val Raised = Color(0xFF22334A)
    val SecondaryButton = Color(0xFF30435B)
    val Gold = Color(0xFFD6B36A)
    val GoldHover = Color(0xFFE2C482)
    val Ivory = Color(0xFFF5F0E6)
    val Muted = Color(0xFFAAB6C6)
    val Edge = Color(0xFF35445A)
    val Danger = Color(0xFFFF8D86)
    val DangerSurface = Color(0xFF2A1719)
    val DangerText = Color(0xFFFFD7D4)
    val HeroStart = Color(0xFF263A52)
    val HeroEnd = Color(0xFF0D1421)
    val BrandNavy = Color(0xFF121D30)
    val BrandGold = Color(0xFFD5B56D)
    val CeramicBorder = Color(0xFFD1D5DB)
    val DarkBoardBorder = Color(0xFF263447)
}

val ArabicSansFamily = FontFamily(
    Font(R.font.ibm_plex_sans_arabic, FontWeight.Normal),
    Font(R.font.ibm_plex_sans_arabic, FontWeight.Medium),
    Font(R.font.ibm_plex_sans_arabic, FontWeight.SemiBold),
    Font(R.font.ibm_plex_sans_arabic, FontWeight.Bold),
)

val DisplayLatinFamily = FontFamily(
    Font(R.font.dm_sans, FontWeight.Normal),
    Font(R.font.dm_sans, FontWeight.Medium),
    Font(R.font.dm_sans, FontWeight.SemiBold),
    Font(R.font.dm_sans, FontWeight.Bold),
)

val MonoFamily = FontFamily(
    Font(R.font.ibm_plex_mono, FontWeight.Normal),
    Font(R.font.ibm_plex_mono, FontWeight.Medium),
    Font(R.font.ibm_plex_mono, FontWeight.SemiBold),
)

private val PrinceColorScheme = darkColorScheme(
    primary = PrinceColors.Gold,
    onPrimary = PrinceColors.Night,
    primaryContainer = PrinceColors.Raised,
    onPrimaryContainer = PrinceColors.Gold,
    secondary = PrinceColors.SecondaryButton,
    onSecondary = PrinceColors.Ivory,
    secondaryContainer = PrinceColors.Raised,
    onSecondaryContainer = PrinceColors.Ivory,
    background = PrinceColors.Night,
    onBackground = PrinceColors.Ivory,
    surface = PrinceColors.Panel,
    onSurface = PrinceColors.Ivory,
    surfaceVariant = PrinceColors.Raised,
    onSurfaceVariant = PrinceColors.Muted,
    outline = PrinceColors.Edge,
    error = PrinceColors.Danger,
    onError = PrinceColors.Night,
)

private val PrinceTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = ArabicSansFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 34.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = ArabicSansFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 30.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = ArabicSansFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 19.sp,
        lineHeight = 26.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = ArabicSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = ArabicSansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = ArabicSansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = ArabicSansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 18.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = ArabicSansFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = ArabicSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = MonoFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 16.sp,
    ),
)

private val PrinceShapes = Shapes(
    small = RoundedCornerShape(9.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun PrinceAnasTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PrinceColorScheme,
        typography = PrinceTypography,
        shapes = PrinceShapes,
        content = content,
    )
}
