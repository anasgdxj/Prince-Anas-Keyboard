package com.anasgdxj.princekeyboard.data

enum class ArabicDecorationStyle(
    val id: String,
    val title: String,
    private val prefix: String,
    private val suffix: String,
) {
    ROYAL("royal", "زخرفة ملكية", "꧁ ", " ꧂"),
    ARABIC_FRAME("arabic_frame", "إطار عربي", "『", "』"),
    FLOURISH("flourish", "زخرفة ملتفة", "༺ ", " ༻"),
    STARS("stars", "نجوم", "✦ ", " ✦"),
    DIAMOND("diamond", "إطار ماسي", "❖ ", " ❖"),
    ORNAMENT("ornament", "نقش", "۞ ", " ۞");

    fun apply(text: String): String =
        if (text.isEmpty()) text else prefix + text + suffix
}

data class ArabicDiacritic(
    val name: String,
    val mark: String,
)

object ArabicTextDecorations {
    val styles: List<ArabicDecorationStyle> = ArabicDecorationStyle.entries.toList()

    val diacritics: List<ArabicDiacritic> = listOf(
        ArabicDiacritic("فتحة", "َ"),
        ArabicDiacritic("ضمة", "ُ"),
        ArabicDiacritic("كسرة", "ِ"),
        ArabicDiacritic("سكون", "ْ"),
        ArabicDiacritic("شدة", "ّ"),
        ArabicDiacritic("تنوين فتح", "ً"),
        ArabicDiacritic("تنوين ضم", "ٌ"),
        ArabicDiacritic("تنوين كسر", "ٍ"),
        ArabicDiacritic("ألف خنجرية", "ٰ"),
        ArabicDiacritic("مدة", "ٓ"),
    )

    fun decorate(text: String, style: ArabicDecorationStyle): String =
        style.apply(text)

    fun appendDiacritic(text: String, diacritic: ArabicDiacritic): String =
        text + diacritic.mark
}
