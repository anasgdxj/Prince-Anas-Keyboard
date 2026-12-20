package com.anasgdxj.princekeyboard

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anasgdxj.princekeyboard.data.AutotextRepository
import com.anasgdxj.princekeyboard.data.KeyboardShortcut

private val Night = Color(0xFF0D1421)
private val Panel = Color(0xFF182538)
private val Raised = Color(0xFF22334A)
private val Gold = Color(0xFFD6B36A)
private val Ivory = Color(0xFFF5F0E6)
private val Muted = Color(0xFFAAB6C6)
private val Border = Color(0xFF35445A)

private data class ThemeOption(
    val id: String,
    val legacyIndex: String,
    val title: String,
    val description: String,
    val background: Color,
    val key: Color,
    val accent: Color,
    val text: Color
)

private val ThemeOptions = listOf(
    ThemeOption("midnight", "", "الليل الملكي", "كحلي عميق ولمسات ذهبية",
        Color(0xFF101827), Color(0xFF26364B), Color(0xFFD6B36A), Color(0xFFF5F0E6)),
    ThemeOption("carbon", "15", "أسود كربوني", "أسود هادئ وتباين واضح",
        Color(0xFF0D0F14), Color(0xFF161922), Color(0xFFF5B742), Color.White),
    ThemeOption("ceramic", "16", "أبيض خزفي", "سطح فاتح وأزرار ناعمة",
        Color(0xFFF0F1F4), Color.White, Color(0xFF5B6777), Color(0xFF20242B)),
    ThemeOption("twilight", "17", "ألوان الشفق", "أزرق ليلي ولمسة فيروزية",
        Color(0xFF101A26), Color(0xFF26364B), Color(0xFF416C72), Color.White),
    ThemeOption("monochrome", "18", "أبيض وأسود", "تباين بسيط وواضح",
        Color.Black, Color.White, Color(0xFFBFC4CC), Color.Black),
    ThemeOption("pink", "19", "وردي هادئ", "درجات وردية داكنة وناعمة",
        Color(0xFF21131D), Color(0xFF492738), Color(0xFF8B526B), Color(0xFFFFF4FA))
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = Night) {
                    PrinceAnasDashboard()
                }
            }
        }
    }
}

@Composable
private fun PrinceAnasDashboard() {
    val context = LocalContext.current
    val preferences = remember(context) {
        context.getSharedPreferences("keyboard_settings", Context.MODE_PRIVATE)
    }
    val repository = remember(context) { AutotextRepository(context) }
    val firstRunPreferences = remember(context) {
        context.getSharedPreferences("click", Context.MODE_PRIVATE)
    }
    var page by rememberSaveable {
        mutableStateOf(if (firstRunPreferences.getString("click", "0") == "1") "home" else "setup")
    }

    when (page) {
        "setup" -> FirstRunScreen(firstRunPreferences) { page = "home" }
        "settings" -> SettingsScreen(preferences) { page = "home" }
        "themes" -> ThemesScreen(preferences) { page = "home" }
        "languages" -> LanguagesScreen(preferences) { page = "home" }
        "shortcuts" -> ShortcutsScreen(repository) { page = "home" }
        "about" -> AboutScreen { page = "home" }
        "updates" -> UpdateCenterScreen { page = "home" }
        else -> HomeScreen(
            onSettings = { page = "settings" },
            onThemes = { page = "themes" },
            onShortcuts = { page = "shortcuts" },
            onAbout = { page = "about" },
            onUpdates = { page = "updates" },
            onLanguages = { page = "languages" }
        )
    }
}

@Composable
private fun FirstRunScreen(
    preferences: android.content.SharedPreferences,
    onContinue: () -> Unit
) {
    val context = LocalContext.current
    var skipNextTime by rememberSaveable {
        mutableStateOf(preferences.getBoolean("Checkbox1", true))
    }

    ScreenFrame("إعداد لوحة المفاتيح", null) {
        Column(
            modifier = Modifier.fillMaxWidth()
                .background(
                    Brush.linearGradient(listOf(Color(0xFF263A52), Night)),
                    RoundedCornerShape(26.dp)
                )
                .border(1.dp, Border, RoundedCornerShape(26.dp))
                .padding(22.dp)
        ) {
            Text("PRINCE ANAS", color = Gold, fontSize = 12.sp,
                fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
            Text("مرحباً بك في كيبورد البرنس أنس", color = Ivory,
                fontSize = 24.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 14.dp))
            Text("فعّل لوحة المفاتيح من إعدادات Android ثم اخترها من قائمة الإدخال.",
                color = Muted, fontSize = 13.sp, lineHeight = 20.sp,
                modifier = Modifier.padding(top = 8.dp))
        }
        Button(
            onClick = {
                runCatching {
                    context.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
                }.onFailure {
                    Toast.makeText(context, "تعذر فتح إعدادات لوحة المفاتيح.", Toast.LENGTH_LONG).show()
                }
            },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Night)
        ) {
            Text("فتح إعدادات لوحات المفاتيح", fontWeight = FontWeight.Bold)
        }
        OutlinedButton(
            onClick = {
                runCatching {
                    context.getSystemService(InputMethodManager::class.java)?.showInputMethodPicker()
                }.onFailure {
                    Toast.makeText(context, "تعذر عرض قائمة لوحات المفاتيح.", Toast.LENGTH_LONG).show()
                }
            },
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("اختيار كيبورد البرنس أنس", color = Ivory)
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(checked = skipNextTime, onCheckedChange = { skipNextTime = it })
            Text("لا تعرض هذه الصفحة عند فتح التطبيق لاحقاً", color = Muted, fontSize = 12.sp)
        }
        Button(
            onClick = {
                preferences.edit()
                    .putString("click", if (skipNextTime) "1" else "0")
                    .putBoolean("Checkbox1", skipNextTime)
                    .apply()
                onContinue()
            },
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Raised, contentColor = Ivory)
        ) {
            Text("متابعة إلى لوحة التحكم", fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun HomeScreen(
    onSettings: () -> Unit,
    onThemes: () -> Unit,
    onShortcuts: () -> Unit,
    onAbout: () -> Unit,
    onUpdates: () -> Unit,
    onLanguages: () -> Unit
) {
    val context = LocalContext.current
    var quickTestText by rememberSaveable { mutableStateOf("") }
    val focusRequester = remember { androidx.compose.ui.focus.FocusRequester() }
    val keyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    ScreenFrame("الرئيسية", null) {
        Column(
            modifier = Modifier.fillMaxWidth()
                .background(Brush.linearGradient(listOf(Color(0xFF263A52), Night)),
                    RoundedCornerShape(26.dp))
                .border(1.dp, Border, RoundedCornerShape(26.dp))
                .padding(22.dp)
        ) {
            Text("PRINCE ANAS", color = Gold, fontSize = 12.sp,
                fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
            Spacer(Modifier.height(12.dp))
            Text("كيبورد البرنس أنس", color = Ivory, fontSize = 27.sp,
                fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text("لوحة مفاتيح عربية وإنجليزية", color = Muted, fontSize = 14.sp)
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = {
                    runCatching {
                        context.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
                    }.onFailure {
                        Toast.makeText(context, "تعذر فتح إعدادات لوحة المفاتيح.", Toast.LENGTH_LONG).show()
                    }
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Night)
            ) {
                Text("تفعيل لوحة المفاتيح", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(9.dp))
            OutlinedButton(
                onClick = {
                    runCatching {
                        context.getSystemService(InputMethodManager::class.java)?.showInputMethodPicker()
                    }.onFailure {
                        Toast.makeText(context, "تعذر عرض قائمة لوحات المفاتيح.", Toast.LENGTH_LONG).show()
                    }
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("اختيار كيبورد البرنس أنس", color = Ivory)
            }
        }

        Text(
            "تجربة كتابة مباشرة",
            color = Ivory,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 18.dp, bottom = 7.dp)
        )
        OutlinedTextField(
            value = quickTestText,
            onValueChange = { quickTestText = it },
            modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
            label = { Text("اكتب هنا لتجربة لوحة المفاتيح") },
            minLines = 1,
            maxLines = 3,
            shape = RoundedCornerShape(14.dp)
        )
        Button(
            onClick = {
                runCatching {
                    focusRequester.requestFocus()
                    keyboardController?.show()
                }.onFailure {
                    Toast.makeText(context, "تعذر فتح لوحة المفاتيح للتجربة.", Toast.LENGTH_LONG).show()
                }
            },
            modifier = Modifier.fillMaxWidth().padding(top = 7.dp).height(48.dp),
            shape = RoundedCornerShape(13.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Raised, contentColor = Ivory)
        ) {
            Text("تجربة الكيبورد الآن")
        }

        Text("إدارة لوحة المفاتيح", color = Ivory, fontSize = 17.sp,
            fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 22.dp, bottom = 9.dp))
        DashboardAction("إعدادات الكتابة", "الاقتراحات، الاهتزاز، الصوت وارتفاع الأزرار", "⚙", onSettings)
        DashboardAction("معرض المظاهر", "ستة مظاهر مدمجة مع توافق الثيمات القديمة", "◈", onThemes)
        DashboardAction("اللغات والزخرفة", "اختيار لغة بداية لوحة المفاتيح", "文", onLanguages)
        DashboardAction("اختصارات النصوص", "إضافة وتعديل وحذف اختصارات الكتابة", "⌘", onShortcuts)
        DashboardAction("مركز التحديثات", "إصدار التطبيق والقنوات الرسمية وسجل الإصدارات", "↻", onUpdates)
        DashboardAction("حول التطبيق", "قنوات البرنس أنس والتحديثات الرسمية", "ⓘ", onAbout)

        Text(
            "قناة التحديثات الرسمية على Telegram",
            color = Gold,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp)
                .clickable { openExternal(context, "https://t.me/PrinceAnasApp_Official") }
        )
    }
}

@Composable
private fun DashboardAction(title: String, description: String, symbol: String, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp).clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = Panel),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, Border)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(42.dp).background(Raised, CircleShape), contentAlignment = Alignment.Center) {
                Text(symbol, color = Gold, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            }
            Column(Modifier.weight(1f).padding(start = 13.dp)) {
                Text(title, color = Ivory, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(description, color = Muted, fontSize = 11.sp)
            }
            Text("‹", color = Gold, fontSize = 25.sp)
        }
    }
}

@Composable
private fun SettingsScreen(preferences: android.content.SharedPreferences, onBack: () -> Unit) {
    var suggestions by remember { mutableStateOf(preferences.getBoolean("suggestions_enabled", true)) }
    var vibration by remember { mutableStateOf(preferences.getBoolean("vibration_enabled", false)) }
    var sound by remember { mutableStateOf(preferences.getBoolean("sound_enabled", false)) }
    var numberRow by remember { mutableStateOf(preferences.getBoolean("number_row_enabled", false)) }
    var keyHeight by remember {
        mutableFloatStateOf(preferences.getFloat("key_height_dp", 47f).coerceIn(40f, 60f))
    }

    ScreenFrame("إعدادات الكتابة", onBack) {
        SettingToggle("التصحيح والاقتراحات", "اقتراح الكلمات أثناء الكتابة وبعد المسافة",
            suggestions) {
            suggestions = it
            preferences.edit().putBoolean("suggestions_enabled", it).apply()
        }
        SettingToggle("صف الأرقام", "إظهار الأرقام فوق صف الحروف", numberRow) {
            numberRow = it
            preferences.edit().putBoolean("number_row_enabled", it).apply()
        }
        SettingToggle("اهتزاز المفاتيح", "استجابة لمسية عند الضغط", vibration) {
            vibration = it
            preferences.edit().putBoolean("vibration_enabled", it).apply()
        }
        SettingToggle("صوت المفاتيح", "استخدام صوت الضغط الخاص بالنظام", sound) {
            sound = it
            preferences.edit().putBoolean("sound_enabled", it).apply()
        }
        Text("ارتفاع الأزرار: ${keyHeight.toInt()} dp", color = Ivory,
            fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 22.dp, bottom = 6.dp))
        Slider(
            value = keyHeight,
            onValueChange = {
                keyHeight = it
                preferences.edit().putFloat("key_height_dp", it).apply()
            },
            valueRange = 40f..60f,
            steps = 9
        )
        Text("تُحفظ الإعدادات تلقائياً وتُطبّق عند فتح لوحة المفاتيح التالية.",
            color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
    }
}

@Composable
private fun SettingToggle(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
        colors = CardDefaults.cardColors(containerColor = Panel),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Border)
    ) {
        Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = 12.dp)) {
                Text(title, color = Ivory, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text(description, color = Muted, fontSize = 11.sp)
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

@Composable
@Composable
private fun ThemesScreen(preferences: android.content.SharedPreferences, onBack: () -> Unit) {
    val context = LocalContext.current
    val legacyPreferences = remember(context) {
        android.preference.PreferenceManager.getDefaultSharedPreferences(context)
    }
    val legacyTheme = legacyPreferences.getString("pref_keyboard_layout_20100902", null)
    val legacyThemeId = when (legacyTheme) {
        "15" -> "carbon"
        "16" -> "ceramic"
        "17" -> "twilight"
        "18" -> "monochrome"
        "19" -> "pink"
        else -> "midnight"
    }
    var selected by remember {
        mutableStateOf(preferences.getString("keyboard_theme", null) ?: legacyThemeId)
    }
    ScreenFrame("معرض المظاهر", onBack) {
        Text(
            "ستة مظاهر مدمجة. تُحفظ الاختيارات في إعدادات التطبيق ومفتاح الثيم القديم للتوافق.",
            color = Muted, fontSize = 13.sp, lineHeight = 19.sp,
            modifier = Modifier.padding(bottom = 12.dp)
        )
        ThemeOptions.forEach { option ->
            val active = selected == option.id
            Card(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).clickable {
                    selected = option.id
                    preferences.edit().putString("keyboard_theme", option.id).apply()
                    if (option.legacyIndex.isNotBlank()) {
                        legacyPreferences.edit()
                            .putString("pref_keyboard_layout_20100902", option.legacyIndex)
                            .putString("external_skin", "")
                            .apply()
                    }
                },
                colors = CardDefaults.cardColors(containerColor = if (active) Raised else Panel),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(if (active) 2.dp else 1.dp, if (active) Gold else Border)
            ) {
                Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(option.title, color = Ivory, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(option.description, color = Muted, fontSize = 11.sp)
                        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            listOf(option.background, option.key, option.accent, option.text).forEach { color ->
                                Box(Modifier.size(36.dp, 12.dp).background(color, RoundedCornerShape(8.dp))
                                    .border(1.dp, Border, RoundedCornerShape(8.dp)))
                            }
                        }
                    }
                    Text(if (active) "مفعّل" else "اختيار", color = if (active) Gold else Ivory,
                        fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun LanguagesScreen(
    preferences: android.content.SharedPreferences,
    onBack: () -> Unit
) {
    var arabicDefault by remember {
        mutableStateOf(preferences.getBoolean("arabic", true))
    }
    ScreenFrame("اللغات والزخرفة", onBack) {
        Text(
            "اختر لغة البداية. يمكن التبديل بين العربية والإنجليزية من زر 🌐 داخل لوحة المفاتيح.",
            color = Muted,
            fontSize = 13.sp,
            lineHeight = 19.sp,
            modifier = Modifier.padding(bottom = 12.dp)
        )
        listOf(
            true to "العربية",
            false to "English"
        ).forEach { option ->
            val selected = arabicDefault == option.first
            Card(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).clickable {
                    arabicDefault = option.first
                    preferences.edit().putBoolean("arabic", option.first).apply()
                },
                colors = CardDefaults.cardColors(containerColor = if (selected) Raised else Panel),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) Gold else Border)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = selected,
                        onClick = {
                            arabicDefault = option.first
                            preferences.edit().putBoolean("arabic", option.first).apply()
                        }
                    )
                    Text(
                        option.second,
                        color = Ivory,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        modifier = Modifier.padding(start = 10.dp)
                    )
                    Spacer(Modifier.weight(1f))
                    if (selected) Text("لغة البداية", color = Gold, fontSize = 11.sp)
                }
            }
        }
        Text(
            "المحرك الأصلي المتاح حالياً يتضمن تخطيط العربية والإنجليزية فقط. لا تتوفر بعد حزم لغات إضافية أو خطوط زخرفية مستقلة.",
            color = Muted,
            fontSize = 12.sp,
            lineHeight = 18.sp,
            modifier = Modifier.padding(top = 12.dp)
        )
    }
}

@Composable
private fun ShortcutsScreen(repository: AutotextRepository, onBack: () -> Unit) {
    val context = LocalContext.current
    var entries by remember { mutableStateOf(runCatching { repository.getAll() }.getOrDefault(emptyList())) }
    var editorVisible by remember { mutableStateOf(false) }
    var editingKey by remember { mutableStateOf<String?>(null) }
    var keyText by remember { mutableStateOf("") }
    var valueText by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    fun reload() {
        entries = runCatching { repository.getAll() }.getOrDefault(emptyList())
    }

    fun beginEdit(entry: KeyboardShortcut?) {
        editingKey = entry?.key
        keyText = entry?.key.orEmpty()
        valueText = entry?.value.orEmpty()
        errorText = null
        editorVisible = true
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val stream = context.contentResolver.openInputStream(uri)
                    ?: throw IllegalStateException("تعذر قراءة الملف المحدد.")
                repository.importFrom(stream)
            }.onSuccess { count ->
                reload()
                Toast.makeText(context, "تم استيراد " + count + " اختصاراً.", Toast.LENGTH_LONG).show()
            }.onFailure { error ->
                Toast.makeText(
                    context,
                    error.message ?: "تعذر استيراد الملف.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
    val jsonExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            runCatching {
                val output = context.contentResolver.openOutputStream(uri, "wt")
                    ?: throw IllegalStateException("تعذر فتح الملف للكتابة.")
                output.use { it.write(repository.exportJson().toByteArray(Charsets.UTF_8)) }
            }.onSuccess {
                Toast.makeText(context, "تم تصدير ملف JSON.", Toast.LENGTH_SHORT).show()
            }.onFailure { error ->
                Toast.makeText(context, error.message ?: "تعذر التصدير.", Toast.LENGTH_LONG).show()
            }
        }
    }
    val csvExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            runCatching {
                val output = context.contentResolver.openOutputStream(uri, "wt")
                    ?: throw IllegalStateException("تعذر فتح الملف للكتابة.")
                output.use { it.write(repository.exportCsv().toByteArray(Charsets.UTF_8)) }
            }.onSuccess {
                Toast.makeText(context, "تم تصدير ملف CSV.", Toast.LENGTH_SHORT).show()
            }.onFailure { error ->
                Toast.makeText(context, error.message ?: "تعذر التصدير.", Toast.LENGTH_LONG).show()
            }
        }
    }

    ScreenFrame("اختصارات النصوص", onBack) {
        Text("اكتب اختصاراً قصيراً ونصاً كاملاً؛ عند كتابة الاختصار ثم المسافة يستبدله الكيبورد بالنص المحفوظ.",
            color = Muted, fontSize = 12.sp, lineHeight = 18.sp,
            modifier = Modifier.padding(bottom = 12.dp))
        Button(onClick = { beginEdit(null) }, modifier = Modifier.fillMaxWidth().height(48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Night),
            shape = RoundedCornerShape(13.dp)) {
            Text("إضافة اختصار", fontWeight = FontWeight.Bold)
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TextButton(onClick = {
                importLauncher.launch(arrayOf("application/json", "text/csv", "text/plain", "text/*"))
            }, modifier = Modifier.weight(1f)) {
                Text("استيراد", color = Gold)
            }
            TextButton(onClick = {
                jsonExportLauncher.launch("prince-anas-shortcuts.json")
            }, modifier = Modifier.weight(1f)) {
                Text("JSON", color = Gold)
            }
            TextButton(onClick = {
                csvExportLauncher.launch("prince-anas-shortcuts.csv")
            }, modifier = Modifier.weight(1f)) {
                Text("CSV", color = Gold)
            }
        }
        if (entries.isEmpty()) {
            Text("لا توجد اختصارات محفوظة حتى الآن.", color = Muted, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 35.dp))
        }
        entries.forEach { entry ->
            Card(Modifier.fillMaxWidth().padding(top = 8.dp),
                colors = CardDefaults.cardColors(containerColor = Panel),
                shape = RoundedCornerShape(15.dp), border = BorderStroke(1.dp, Border)) {
                Column(Modifier.fillMaxWidth().padding(14.dp)) {
                    Text(entry.key, color = Gold, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(entry.value, color = Ivory, fontSize = 13.sp, lineHeight = 19.sp)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { beginEdit(entry) }) { Text("تعديل", color = Gold) }
                        TextButton(onClick = {
                            runCatching { repository.delete(entry.key) }
                                .onSuccess { reload() }
                                .onFailure {
                                    Toast.makeText(context, "تعذر حذف الاختصار.", Toast.LENGTH_LONG).show()
                                }
                        }) { Text("حذف", color = Color(0xFFFF8D86)) }
                    }
                }
            }
        }
    }

    if (editorVisible) {
        AlertDialog(
            onDismissRequest = { editorVisible = false },
            containerColor = Panel,
            titleContentColor = Ivory,
            textContentColor = Muted,
            title = { Text(if (editingKey == null) "اختصار جديد" else "تعديل الاختصار") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = keyText, onValueChange = { keyText = it; errorText = null },
                        label = { Text("الاختصار") }, singleLine = true)
                    OutlinedTextField(value = valueText, onValueChange = { valueText = it; errorText = null },
                        label = { Text("النص الكامل") }, minLines = 3)
                    errorText?.let { Text(it, color = Color(0xFFFF8D86), fontSize = 12.sp) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    runCatching {
                        repository.save(keyText, valueText, editingKey)
                    }.onSuccess {
                        reload()
                        editorVisible = false
                        Toast.makeText(context, "تم حفظ الاختصار.", Toast.LENGTH_SHORT).show()
                    }.onFailure { errorText = it.message ?: "تعذر حفظ الاختصار." }
                }) { Text("حفظ", color = Gold) }
            },
            dismissButton = {
                TextButton(onClick = { editorVisible = false }) { Text("إلغاء", color = Muted) }
            }
        )
    }
}

@Composable
private fun AboutScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    ScreenFrame("حول التطبيق", onBack) {
        Column(
            modifier = Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(22.dp))
                .border(1.dp, Border, RoundedCornerShape(22.dp)).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("PRINCE ANAS", color = Gold, fontSize = 12.sp,
                fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
            Text("كيبورد البرنس أنس", color = Ivory, fontSize = 23.sp,
                fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp))
            Text("لوحة مفاتيح عربية وإنجليزية بمحرك اقتراحات محلي.",
                color = Muted, textAlign = TextAlign.Center, fontSize = 13.sp,
                lineHeight = 20.sp, modifier = Modifier.padding(top = 7.dp))
        }
        ExternalAction("قناة التحديثات الرسمية على Telegram", "PrinceAnasApp_Official") {
            openExternal(context, "https://t.me/PrinceAnasApp_Official")
        }
        ExternalAction("Instagram", "anasgdxj") { openExternal(context, "https://instagram.com/anasgdxj") }
        ExternalAction("YouTube", "@anasgdxj") { openExternal(context, "https://youtube.com/@anasgdxj") }
    }
}

@Composable
private fun ExternalAction(title: String, subtitle: String, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().padding(top = 8.dp).clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = Panel),
        shape = RoundedCornerShape(15.dp), border = BorderStroke(1.dp, Border)) {
        Column(Modifier.padding(15.dp)) {
            Text(title, color = Ivory, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(subtitle, color = Gold, fontSize = 11.sp)
        }
    }
}

@Composable
private fun ScreenFrame(
    title: String,
    onBack: (() -> Unit)?,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().background(Night).verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 18.dp)
    ) {
        Row(Modifier.fillMaxWidth().padding(bottom = 17.dp), verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) {
                TextButton(onClick = onBack) { Text("رجوع", color = Gold) }
            } else {
                Spacer(Modifier.size(56.dp))
            }
            Text(title, color = Ivory, fontSize = 20.sp, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            Spacer(Modifier.size(56.dp))
        }
        content()
    }
}

private fun openExternal(context: Context, url: String) {
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
        .onFailure {
            Toast.makeText(context, "تعذر فتح الرابط على هذا الجهاز.", Toast.LENGTH_LONG).show()
        }
}
