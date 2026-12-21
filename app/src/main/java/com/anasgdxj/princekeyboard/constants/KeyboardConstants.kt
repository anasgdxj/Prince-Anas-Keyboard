package com.anasgdxj.princekeyboard.constants

import androidx.compose.ui.graphics.Color
import com.anasgdxj.princekeyboard.data.KeyboardThemeId
import com.anasgdxj.princekeyboard.data.ThemeOption

data class EmojiCategoryOption(
    val id: String,
    val title: String,
    val icon: String,
    val rows: List<List<String>>,
) {
    val allEmojis: List<String> get() = rows.flatten()
}

data class ArabicDiacriticOption(
    val id: String,
    val label: String,
    val output: String,
    val accessibilityLabel: String,
)

object KeyboardConstants {
    val ARABIC_DIACRITICS: List<ArabicDiacriticOption> = listOf(
        ArabicDiacriticOption("fatha", "َ", "\u064E", "فتحة"),
        ArabicDiacriticOption("fathatan", "ً", "\u064B", "تنوين فتح"),
        ArabicDiacriticOption("damma", "ُ", "\u064F", "ضمة"),
        ArabicDiacriticOption("dammatan", "ٌ", "\u064C", "تنوين ضم"),
        ArabicDiacriticOption("kasra", "ِ", "\u0650", "كسرة"),
        ArabicDiacriticOption("kasratan", "ٍ", "\u064D", "تنوين كسر"),
        ArabicDiacriticOption("sukun", "ْ", "\u0652", "سكون"),
        ArabicDiacriticOption("shadda", "ّ", "\u0651", "شدة"),
        ArabicDiacriticOption("tatweel", "ـ", "\u0640", "تطويل"),
        ArabicDiacriticOption("salawat", "ﷺ", "ﷺ", "صلى الله عليه وسلم"),
    )
    const val APP_VERSION = "1.1.0"
    const val DISPLAY_APPLICATION_ID = "com.anasgdxj.princekeyboard"

    const val TELEGRAM_URL = "https://t.me/PrinceAnasApp_Official"
    const val TELEGRAM_HANDLE = "PrinceAnasApp_Official"
    const val INSTAGRAM_URL = "https://instagram.com/anasgdxj"
    const val INSTAGRAM_HANDLE = "anasgdxj"
    const val YOUTUBE_URL = "https://youtube.com/@anasgdxj"
    const val YOUTUBE_HANDLE = "@anasgdxj"
    const val GITHUB_REPO_URL = "https://github.com/anasgdxj/Prince-Anas-Keyboard"

    val THEME_OPTIONS: List<ThemeOption> = listOf(
        ThemeOption(
            id = KeyboardThemeId.MIDNIGHT,
            legacyIndex = "",
            title = "الليل الملكي",
            description = "كحلي عميق ولمسات ذهبية",
            background = Color(0xFF101827),
            key = Color(0xFF26364B),
            accent = Color(0xFFD6B36A),
            text = Color(0xFFF5F0E6),
            candidate = Color(0xFF35465E),
        ),
        ThemeOption(
            id = KeyboardThemeId.CARBON,
            legacyIndex = "15",
            title = "أسود كربوني",
            description = "أسود هادئ وتباين واضح",
            background = Color(0xFF0D0F14),
            key = Color(0xFF20242D),
            accent = Color(0xFFF5B742),
            text = Color(0xFFFFFFFF),
            candidate = Color(0xFF343944),
        ),
        ThemeOption(
            id = KeyboardThemeId.CERAMIC,
            legacyIndex = "16",
            title = "أبيض خزفي",
            description = "سطح فاتح وأزرار ناعمة",
            background = Color(0xFFF0F1F4),
            key = Color(0xFFFFFFFF),
            accent = Color(0xFF5B6777),
            text = Color(0xFF20242B),
            candidate = Color(0xFFDCE1E8),
        ),
        ThemeOption(
            id = KeyboardThemeId.TWILIGHT,
            legacyIndex = "17",
            title = "ألوان الشفق",
            description = "أزرق ليلي ولمسة فيروزية",
            background = Color(0xFF101A26),
            key = Color(0xFF26364B),
            accent = Color(0xFF416C72),
            text = Color(0xFFFFFFFF),
            candidate = Color(0xFF304D5A),
        ),
        ThemeOption(
            id = KeyboardThemeId.MONOCHROME,
            legacyIndex = "18",
            title = "أبيض وأسود",
            description = "تباين بسيط وواضح",
            background = Color(0xFF000000),
            key = Color(0xFFFFFFFF),
            accent = Color(0xFFBFC4CC),
            text = Color(0xFF000000),
            candidate = Color(0xFFE5E7EB),
        ),
        ThemeOption(
            id = KeyboardThemeId.PINK,
            legacyIndex = "19",
            title = "وردي هادئ",
            description = "درجات وردية داكنة وناعمة",
            background = Color(0xFF21131D),
            key = Color(0xFF492738),
            accent = Color(0xFF8B526B),
            text = Color(0xFFFFF4FA),
            candidate = Color(0xFF5F3548),
        ),
    )

    fun getThemeOption(themeId: KeyboardThemeId): ThemeOption =
        THEME_OPTIONS.firstOrNull { it.id == themeId } ?: THEME_OPTIONS.first()

    fun legacyIndexToThemeId(legacyIndex: String?): KeyboardThemeId {
        val originalIndex = legacyIndex?.toIntOrNull()
        if (originalIndex != null && originalIndex in 0..14) {
            return when (originalIndex % 6) {
                0, 1 -> KeyboardThemeId.MIDNIGHT
                2 -> KeyboardThemeId.CARBON
                3, 4, 5 -> KeyboardThemeId.CERAMIC
                else -> KeyboardThemeId.MIDNIGHT
            }
        }

        return when (legacyIndex) {
            "15" -> KeyboardThemeId.CARBON
            "16" -> KeyboardThemeId.CERAMIC
            "17" -> KeyboardThemeId.TWILIGHT
            "18" -> KeyboardThemeId.MONOCHROME
            "19" -> KeyboardThemeId.PINK
            else -> KeyboardThemeId.MIDNIGHT
        }
    }

    val ENGLISH_ROWS: List<List<String>> = listOf(
        listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
        listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
        listOf("z", "x", "c", "v", "b", "n", "m"),
    )

    val ARABIC_ROWS: List<List<String>> = listOf(
        listOf("ض", "ص", "ث", "ق", "ف", "غ", "ع", "ه", "خ", "ح", "ج"),
        listOf("ش", "س", "ي", "ب", "ل", "ا", "ت", "ن", "م", "ك"),
        listOf("ئ", "ء", "ؤ", "ر", "لا", "ى", "ة", "و", "ز", "ظ"),
    )

    val SYMBOL_ROWS: List<List<String>> = listOf(
        listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
        listOf("@", "#", "$", "%", "&", "-", "+", "(", ")"),
        listOf("*", "\"", "'", ":", ";", "!", "?"),
    )

    val RARE_SYMBOL_ROWS: List<List<String>> = listOf(
        listOf("§", "¶", "•", "…", "‰", "°", "′", "″", "©", "®"),
        listOf("™", "€", "£", "¥", "¢", "∞", "≈", "≠", "±", "√"),
        listOf("∑", "π", "Ω", "µ", "×", "÷", "≤", "≥", "←", "→"),
    )

    val EMOJI_CATEGORIES: List<EmojiCategoryOption> = listOf(
        EmojiCategoryOption(
            id = "smileys",
            title = "الوجوه",
            icon = "😀",
            rows = listOf(
                listOf("😀", "😃", "😄", "😁", "😆", "😅", "😂", "🙂", "🙃"),
                listOf("😉", "😊", "😇", "🥰", "😍", "🤩", "😘", "😗", "😚"),
                listOf("😋", "😛", "😜", "🤪", "😝", "🤑", "🤗", "🤭", "🤔"),
                listOf("🫡", "😐", "😑", "😶", "🙄", "😏", "😣", "🥳", "😎"),
            ),
        ),
        EmojiCategoryOption(
            id = "people",
            title = "الأشخاص",
            icon = "👋",
            rows = listOf(
                listOf("👋", "🤚", "🖐", "✋", "🖖", "👌", "🤌", "🤏", "✌"),
                listOf("🤞", "🫰", "🤟", "🤘", "🤙", "👈", "👉", "👆", "👇"),
                listOf("☝", "👍", "👎", "✊", "👊", "🤛", "🤜", "👏", "🙌"),
                listOf("👐", "🤲", "🤝", "🙏", "💪", "🦾", "🦿", "🫶", "👀"),
            ),
        ),
        EmojiCategoryOption(
            id = "animals",
            title = "الحيوانات",
            icon = "🐶",
            rows = listOf(
                listOf("🐶", "🐱", "🐭", "🐹", "🐰", "🦊", "🐻", "🐼", "🐨"),
                listOf("🐯", "🦁", "🐮", "🐷", "🐸", "🐵", "🙈", "🙉", "🙊"),
                listOf("🐔", "🐧", "🐦", "🐤", "🦆", "🦅", "🦉", "🦇", "🐺"),
                listOf("🐗", "🐴", "🦄", "🐝", "🦋", "🐌", "🐞", "🐜", "🐢"),
            ),
        ),
        EmojiCategoryOption(
            id = "food",
            title = "الطعام",
            icon = "🍎",
            rows = listOf(
                listOf("🍏", "🍎", "🍐", "🍊", "🍋", "🍌", "🍉", "🍇", "🍓"),
                listOf("🫐", "🍈", "🍒", "🍑", "🥭", "🍍", "🥥", "🥝", "🍅"),
                listOf("🥑", "🍆", "🥔", "🥕", "🌽", "🌶", "🥒", "🥬", "🥦"),
                listOf("🍞", "🥐", "🥨", "🧀", "🥚", "🍳", "🥞", "🧇", "🥓"),
            ),
        ),
        EmojiCategoryOption(
            id = "travel",
            title = "السفر",
            icon = "🚗",
            rows = listOf(
                listOf("🚗", "🚕", "🚙", "🚌", "🚎", "🏎", "🚓", "🚑", "🚒"),
                listOf("🚲", "🛵", "🏍", "🚂", "🚆", "🚇", "✈", "🛫", "🛬"),
                listOf("🚀", "🛸", "🚁", "⛵", "🚤", "🛳", "🚢", "⚓", "⛽"),
                listOf("🏠", "🏡", "🏢", "🏙", "🌉", "🌄", "🏖", "🏕", "🗺"),
            ),
        ),
        EmojiCategoryOption(
            id = "activities",
            title = "الأنشطة والرموز",
            icon = "⚽",
            rows = listOf(
                listOf("⚽", "🏀", "🏈", "⚾", "🎾", "🏐", "🏉", "🎱", "🏓"),
                listOf("🏸", "🥊", "🥋", "🛹", "🏆", "🥇", "🥈", "🥉", "🎖"),
                listOf("🎮", "🕹", "🎲", "♟", "🎯", "🎳", "🎤", "🎧", "🎼"),
                listOf("💖", "💛", "💚", "💙", "💜", "🖤", "🤍", "🤎", "💯"),
            ),
        ),
    )

    val ARABIC_DIGITS: List<String> = listOf("١", "٢", "٣", "٤", "٥", "٦", "٧", "٨", "٩", "٠")
    val LATIN_DIGITS: List<String> = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")

    val LONG_PRESS_ALTERNATES: Map<String, List<String>> = mapOf(
        // Arabic letter variants & diacritics
        "ا" to listOf("أ", "إ", "آ", "ء", "ٱ"),
        "ه" to listOf("ة"),
        "ت" to listOf("ة"),
        "ي" to listOf("ى", "ئ", "ي"),
        "و" to listOf("ؤ"),
        "ك" to listOf("گ", "ک"),
        "ج" to listOf("چ"),
        "ف" to listOf("ڤ"),
        "ب" to listOf("پ"),
        "ض" to listOf("َ", "ً"),
        "ص" to listOf("ُ", "ٌ"),
        "ث" to listOf("ِ", "ٍ"),
        "ق" to listOf("ّ", "ْ"),
        // English row-1 digits and common accents
        "q" to listOf("1"),
        "w" to listOf("2"),
        "e" to listOf("3", "é", "è", "ê"),
        "r" to listOf("4"),
        "t" to listOf("5"),
        "y" to listOf("6"),
        "u" to listOf("7", "ú", "ù", "û"),
        "i" to listOf("8", "í", "ì", "î"),
        "o" to listOf("9", "ó", "ò", "ô"),
        "p" to listOf("0"),
        "a" to listOf("á", "à", "â", "ä"),
        "s" to listOf("ß"),
        "c" to listOf("ç"),
        "n" to listOf("ñ"),
    )
}
