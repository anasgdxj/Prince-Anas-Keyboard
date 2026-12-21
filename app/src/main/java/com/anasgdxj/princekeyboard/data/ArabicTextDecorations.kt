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

enum class DecorationGroup(val id: String, val title: String) {
    GIRLS("girls", "بناتي"),
    BOYS("boys", "شبابي"),
    COPY_PASTE("copy_paste", "نسخ ورموز"),
    CLASSIC_V3("classic_v3", "زخارف V3"),
}

enum class DecorationTransform {
    NONE,
    ARABIC_VARIANTS,
    ARABIC_TATWEEL,
    ARABIC_FATHA,
    ARABIC_KASRA,
    ARABIC_DAMMA,
    LATIN_BOLD,
    LATIN_ITALIC,
    LATIN_BOLD_ITALIC,
    LATIN_SANS,
    LATIN_SANS_BOLD,
    LATIN_MONOSPACE,
    LATIN_CIRCLED,
    LATIN_FULLWIDTH,
}

data class TextDecorationOption(
    val id: String,
    val group: DecorationGroup,
    val title: String,
    val prefix: String,
    val suffix: String,
    val transform: DecorationTransform,
) {
    fun apply(text: String): String = ArabicTextDecorations.decorate(text, this)
}

data class ArabicDiacritic(val name: String, val mark: String)

object ArabicTextDecorations {
    private val girlsFrames = listOf(
        "୨୧ " to " ୨୧", "꒰ " to " ꒱", "♡ " to " ♡", "𐙚 " to " 𐙚",
        "✧ " to " ✧", "₊˚ " to " ˚₊", "❀ " to " ❀", "ღ " to " ღ",
        "⋆｡ " to " ｡⋆", "༄ " to " ༄", "ᥫ᭡ " to " ᥫ᭡", "꒷꒦ " to " ꒦꒷",
        "⸜ " to " ⸝", "୭ " to " ୭", "♡₊˚ " to " ˚₊♡", "🌷 " to " 🌷",
        "🦋 " to " 🦋", "⋆˚࿔ " to " 𝜗𝜚˚⋆", "ꕤ " to " ꕤ", "✿ " to " ✿",
        "ʚ " to " ɞ", "⟡ " to " ⟡", "ꔫ " to " ꔫ", "｡･:* " to " *:･｡",
    )

    private val boysFrames = listOf(
        "『 " to " 』", "【 " to " 】", "꧁ " to " ꧂", "༺ " to " ༻",
        "乂 " to " 乂", "〆 " to " 〆", "么 " to " 么", "彡 " to " 彡",
        "◥ " to " ◤", "◣ " to " ◢", "⫷ " to " ⫸", "⟦ " to " ⟧",
        "╰┈ " to " ┈╯", "⌁ " to " ⌁", "⚡ " to " ⚡", "♛ " to " ♛",
        "☬ " to " ☬", "✠ " to " ✠", "★彡 " to " 彡★", "⛧ " to " ⛧",
        "⟬ " to " ⟭", "『彡 " to " 彡』", "♜ " to " ♜", "۞ " to " ۞",
    )

    private val copyPasteFrames = listOf(
        "( " to " )", "༼ " to " ༽", "ヾ " to " ﾉ", "٩( " to " )۶",
        "૮( " to " )ა", "ʕ " to " ʔ", "（ " to " ）", "ꉂ " to " 𐤔",
        "☻ " to " ☻", "ツ " to " ツ", "ಠ " to " ಠ", "ಥ " to " ಥ",
        "ᕕ( " to " )ᕗ", "ᕦ( " to " )ᕤ", "ง( " to " )ง", "乁( " to " )ㄏ",
        "⸜( " to " )⸝", "ლ( " to " )ლ", "٩(ˊᗜˋ*)و " to "", "ദ്ദി " to "",
        "૮₍ " to " ₎ა", "꒰ঌ " to " ໒꒱", "≧ " to " ≦", "ᵔ " to " ᵔ",
    )

    private val classicV3Frames = listOf(
        "ڪ " to " ڪ", "ـ " to " ـ", "٭ " to " ٭", "۝ " to " ۝",
        "۞ " to " ۞", "۩ " to " ۩", "۫ " to " ۫", "࿐ " to " ࿐",
        "ۿ " to " ۿ", "ۣ " to " ۣ", "᭄ " to " ᭄", "𓆩 " to " 𓆪",
        "𓂀 " to " 𓂀", "⸎ " to " ⸎", "؏ " to " ؏", "ۦ " to " ۦ",
        "ٱ " to " ٱ", "ۚ " to " ۚ", "༒ " to " ༒", "۝ " to " ۝",
        "⟡ " to " ⟡", "✥ " to " ✥", "۩ " to " ۩", "۞ " to " ۞",
    )

    private val frameMap = mapOf(
        DecorationGroup.GIRLS to girlsFrames,
        DecorationGroup.BOYS to boysFrames,
        DecorationGroup.COPY_PASTE to copyPasteFrames,
        DecorationGroup.CLASSIC_V3 to classicV3Frames,
    )

    private val arabicVariants = mapOf(
        'ك' to 'ڪ', 'ي' to 'ۍ', 'ا' to 'ٱ', 'ل' to 'ݪ', 'ر' to 'ࢪ',
        'د' to 'ډ', 'ه' to 'ہ', 'ف' to 'ڤ', 'و' to 'ۅ', 'ة' to 'ۃ',
        'ق' to 'ڧ', 'ب' to 'ٻ', 'ج' to 'چ', 'ن' to 'ڼ', 'س' to 'ڛ',
        'ت' to 'ټ', 'ح' to 'ځ', 'ز' to 'ژ', 'ى' to 'ۑ',
    )

    private val latinRanges = mapOf(
        DecorationTransform.LATIN_BOLD to (0x1D400 to 0x1D41A),
        DecorationTransform.LATIN_ITALIC to (0x1D434 to 0x1D44E),
        DecorationTransform.LATIN_BOLD_ITALIC to (0x1D468 to 0x1D482),
        DecorationTransform.LATIN_SANS to (0x1D5A0 to 0x1D5BA),
        DecorationTransform.LATIN_SANS_BOLD to (0x1D5D4 to 0x1D5EE),
        DecorationTransform.LATIN_MONOSPACE to (0x1D670 to 0x1D68A),
        DecorationTransform.LATIN_CIRCLED to (0x24B6 to 0x24D0),
    )

    val styles: List<ArabicDecorationStyle> = ArabicDecorationStyle.entries.toList()

    val options: List<TextDecorationOption> = DecorationGroup.entries.flatMap { group ->
        frameMap.getValue(group).mapIndexed { index, frame ->
            val transform = when (group) {
                DecorationGroup.CLASSIC_V3 -> when (index % 6) {
                    0, 3 -> DecorationTransform.ARABIC_VARIANTS
                    1 -> DecorationTransform.ARABIC_TATWEEL
                    2 -> DecorationTransform.ARABIC_FATHA
                    4 -> DecorationTransform.LATIN_BOLD
                    else -> DecorationTransform.LATIN_ITALIC
                }
                DecorationGroup.COPY_PASTE -> when (index % 8) {
                    0 -> DecorationTransform.NONE
                    1 -> DecorationTransform.LATIN_BOLD
                    2 -> DecorationTransform.ARABIC_VARIANTS
                    3 -> DecorationTransform.LATIN_ITALIC
                    4 -> DecorationTransform.ARABIC_TATWEEL
                    5 -> DecorationTransform.LATIN_MONOSPACE
                    6 -> DecorationTransform.ARABIC_KASRA
                    else -> DecorationTransform.LATIN_CIRCLED
                }
                else -> when (index % 8) {
                    0 -> DecorationTransform.ARABIC_VARIANTS
                    1 -> DecorationTransform.LATIN_BOLD
                    2 -> DecorationTransform.ARABIC_TATWEEL
                    3 -> DecorationTransform.LATIN_ITALIC
                    4 -> DecorationTransform.ARABIC_FATHA
                    5 -> DecorationTransform.LATIN_BOLD_ITALIC
                    6 -> DecorationTransform.NONE
                    else -> DecorationTransform.LATIN_SANS_BOLD
                }
            }
            TextDecorationOption(
                id = "${group.id}_${(index + 1).toString().padStart(2, '0')}",
                group = group,
                title = "نمط ${index + 1}",
                prefix = frame.first,
                suffix = frame.second,
                transform = transform,
            )
        }
    }

    val quickEmoticons: List<String> = listOf(
        "(⁠•⁠‿⁠•⁠)", "¯\\_(ツ)_/¯", "(づ｡◕‿‿◕｡)づ", "ಥ_ಥ", "(ง'̀-'́)ง",
        "ᕦ(ò_óˇ)ᕤ", "(｡♥‿♥｡)", "(づ￣ ³￣)づ", "(¬‿¬)", "(ﾉ◕ヮ◕)ﾉ*:･ﾟ✧",
        "ʕ•ᴥ•ʔ", "(☞ﾟヮﾟ)☞", "☜(ﾟヮﾟ☜)", "(╯°□°）╯︵ ┻━┻",
        "┬─┬ノ( º _ ºノ)", "(ಥ﹏ಥ)", "(•̀ᴗ•́)و", "ᕙ(⇀‸↼‶)ᕗ",
        "(づ◡﹏◡)づ", "٩(˘◡˘)۶", "ᵔᴥᵔ", "ಠ_ಠ", "(๑˃̵ᴗ˂̵)و",
        "༼ つ ◕_◕ ༽つ", "(っ◔◡◔)っ ♥",
    )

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

    fun optionsFor(group: DecorationGroup): List<TextDecorationOption> =
        options.filter { it.group == group }

    fun decorate(text: String, option: TextDecorationOption): String {
        if (text.isEmpty()) return ""
        val transformed = when (option.transform) {
            DecorationTransform.NONE -> text
            DecorationTransform.ARABIC_VARIANTS -> mapArabicVariants(text)
            DecorationTransform.ARABIC_TATWEEL -> addArabicTatweel(text)
            DecorationTransform.ARABIC_FATHA -> addArabicMark(text, "َ")
            DecorationTransform.ARABIC_KASRA -> addArabicMark(text, "ِ")
            DecorationTransform.ARABIC_DAMMA -> addArabicMark(text, "ُ")
            else -> mapLatinAlphabet(text, option.transform)
        }
        return option.prefix + transformed + option.suffix
    }

    fun decorate(text: String, style: ArabicDecorationStyle): String = style.apply(text)

    fun appendDiacritic(text: String, diacritic: ArabicDiacritic): String {
        if (text.isEmpty()) return text
        val lastArabicLetter = text.indexOfLast(::isArabicLetter)
        if (lastArabicLetter < 0) return text + diacritic.mark

        val trailingText = text.substring(lastArabicLetter + 1)
        if (trailingText.any { it.isLetterOrDigit() && !isCombiningMark(it) }) {
            return text + diacritic.mark
        }

        var insertionIndex = lastArabicLetter + 1
        while (insertionIndex < text.length && isCombiningMark(text[insertionIndex])) {
            insertionIndex += 1
        }
        return text.substring(0, insertionIndex) + diacritic.mark + text.substring(insertionIndex)
    }

    private fun isCombiningMark(char: Char): Boolean = when (Character.getType(char)) {
        Character.NON_SPACING_MARK.toInt(),
        Character.COMBINING_SPACING_MARK.toInt(),
        Character.ENCLOSING_MARK.toInt() -> true
        else -> false
    }

    private fun mapArabicVariants(text: String): String = buildString {
        text.forEach { char -> append(arabicVariants[char] ?: char) }
    }

    private fun addArabicTatweel(text: String): String = buildString {
        for (index in text.indices) {
            val current = text[index]
            append(current)
            val hasNext = index + 1 < text.length
            if (hasNext && isArabicLetter(current) && isArabicLetter(text[index + 1]) &&
                current !in setOf('ا', 'أ', 'إ', 'آ', 'د', 'ذ', 'ر', 'ز', 'و', 'ة', 'ى')
            ) {
                append('ـ')
            }
        }
    }

    private fun addArabicMark(text: String, mark: String): String = buildString {
        text.forEach { char ->
            append(char)
            if (isArabicLetter(char)) append(mark)
        }
    }

    private fun isArabicLetter(char: Char): Boolean {
        val code = char.code
        return char.isLetter() && (
            code in 0x0621..0x064A ||
                code in 0x066E..0x06D3 ||
                code in 0x0750..0x077F ||
                code in 0x08A0..0x08FF
            )
    }

    private fun mapLatinAlphabet(text: String, transform: DecorationTransform): String {
        if (transform == DecorationTransform.LATIN_FULLWIDTH) {
            return text.map { char ->
                if (char in '!'..'~') (char.code + 0xFEE0).toChar() else char
            }.joinToString("")
        }
        val range = latinRanges[transform] ?: return text
        return buildString {
            text.codePoints().forEach { codePoint ->
                when {
                    codePoint in 0x41..0x5A -> appendCodePoint(range.first + (codePoint - 0x41))
                    codePoint in 0x61..0x7A -> appendCodePoint(range.second + (codePoint - 0x61))
                    else -> appendCodePoint(codePoint)
                }
            }
        }
    }
}
