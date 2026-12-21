package com.anasgdxj.princekeyboard

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.XmlResourceParser
import android.os.Looper
import android.text.InputType
import android.view.inputmethod.BaseInputConnection
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import androidx.test.core.app.ApplicationProvider
import org.robolectric.Shadows
import com.anasgdxj.princekeyboard.constants.KeyboardConstants
import com.anasgdxj.princekeyboard.MainActivity
import com.anasgdxj.princekeyboard.data.AppBackupCodec
import com.anasgdxj.princekeyboard.data.ArabicTextDecorations
import com.anasgdxj.princekeyboard.data.AutotextRepository
import com.anasgdxj.princekeyboard.data.ClipboardHistoryRepository
import com.anasgdxj.princekeyboard.data.DecorationPreferences
import com.anasgdxj.princekeyboard.data.DecorationGroup
import com.anasgdxj.princekeyboard.data.FirstRunPreferences
import com.anasgdxj.princekeyboard.data.KeyboardShortcut
import com.anasgdxj.princekeyboard.data.KeyboardSettings
import com.anasgdxj.princekeyboard.data.PageId
import com.anasgdxj.princekeyboard.data.KeyboardThemeId
import com.anasgdxj.princekeyboard.data.SettingsStore
import com.anasgdxj.princekeyboard.data.ShortcutFileCodec
import com.anasgdxj.princekeyboard.data.SwipeGestureAction
import com.anasgdxj.princekeyboard.data.SwipeGestureDirection
import com.anasgdxj.princekeyboard.data.SwipeGestureSettings
import com.anasgdxj.princekeyboard.engine.ArabicFrequencyDictionary
import com.anasgdxj.princekeyboard.engine.BinaryDictionaryEngine
import com.anasgdxj.princekeyboard.engine.KeyFeedback
import com.anasgdxj.princekeyboard.ime.PrinceAnasInputMethodService
import com.anasgdxj.princekeyboard.services.UpdateCenter
import com.anasgdxj.princekeyboard.ui.screens.HomeLegacyAction
import com.android.inputmethod.latin.BinaryDictionary as NativeBinaryDictionary
import kotlinx.coroutines.runBlocking
import java.io.ByteArrayInputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.json.JSONObject
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PrinceAnasVerificationTest {

    @Test
    fun `release version comparison respects numeric and prerelease ordering`() {
        assertEquals(1, UpdateCenter.compareReleaseVersions("v1.10.0", "1.9.9"))
        assertEquals(0, UpdateCenter.compareReleaseVersions("v1.2", "1.2.0"))
        assertEquals(-1, UpdateCenter.compareReleaseVersions("1.2.0-beta.2", "1.2.0"))
        assertEquals(1, UpdateCenter.compareReleaseVersions("1.2.0-beta.10", "1.2.0-beta.2"))
        assertEquals(-1, UpdateCenter.compareReleaseVersions("1.2.0-alpha", "1.2.0-beta"))
        assertEquals(1, UpdateCenter.compareReleaseVersions("1.2.0", "1.2.0-rc.3"))
        assertEquals(0, UpdateCenter.compareReleaseVersions("not-a-version", "1.2.0"))
    }

    @Test
    fun `IME tool page intents route to decorations shortcuts and legacy settings`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val decorationIntent = Intent(context, MainActivity::class.java)
            .putExtra(MainActivity.EXTRA_OPEN_PAGE, PageId.DECORATIONS.route)
        val shortcutsIntent = Intent(context, MainActivity::class.java)
            .putExtra(MainActivity.EXTRA_OPEN_PAGE, PageId.SHORTCUTS.route)
        val settingsIntent = Intent(context, MainActivity::class.java)
            .putExtra(MainActivity.EXTRA_OPEN_SETTINGS, true)
        val unknownIntent = Intent(context, MainActivity::class.java)
            .putExtra(MainActivity.EXTRA_OPEN_PAGE, "unknown-page")

        assertEquals(PageId.DECORATIONS, MainActivity.pageFromIntent(decorationIntent))
        assertEquals(PageId.SHORTCUTS, MainActivity.pageFromIntent(shortcutsIntent))
        assertEquals(PageId.SETTINGS, MainActivity.pageFromIntent(settingsIntent))
        assertEquals(null, MainActivity.pageFromIntent(unknownIntent))
    }

    @Test
    fun `rare symbols sheet contains selectable unique characters`() {
        val symbols = KeyboardConstants.RARE_SYMBOL_ROWS.flatten()
        assertEquals(30, symbols.size)
        assertEquals(symbols.size, symbols.toSet().size)
        assertTrue(symbols.contains("∞"))
        assertTrue(symbols.contains("€"))
        assertTrue(symbols.contains("→"))
    }

    @Test
    fun `decoration preferences enable and disable a complete group atomically`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val preferences = DecorationPreferences(context)
        preferences.resetAll()
        val groupIds = ArabicTextDecorations.optionsFor(DecorationGroup.GIRLS).map { it.id }
        try {
            preferences.setEnabled(groupIds, false)
            assertTrue(preferences.enabledOptionIds().intersect(groupIds.toSet()).isEmpty())
            preferences.setEnabled(groupIds, true)
            assertTrue(groupIds.all { it in preferences.enabledOptionIds() })
        } finally {
            preferences.resetAll()
        }
    }

    @Test
    fun `live keyboard decoration applies the saved enabled style to the previous word`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val preferences = DecorationPreferences(context)
        preferences.resetAll()
        val selected = ArabicTextDecorations.options.first { it.id == "girls_01" }
        preferences.setSelectedOptionId(selected.id)

        val controller = Robolectric.buildService(PrinceAnasInputMethodService::class.java).create()
        try {
            val service = controller.get()
            val editText = EditText(context).apply {
                setText("مرحبا", android.widget.TextView.BufferType.EDITABLE)
                setSelection(text.length)
            }
            service.inputConnectionOverrideForTest = object : BaseInputConnection(editText, true) {
                override fun getEditable() = editText.text
            }
            service.setEditorInfoForTest(
                EditorInfo().apply { inputType = InputType.TYPE_CLASS_TEXT },
            )

            service.triggerDecoratePreviousWordForTest()

            assertEquals(selected.apply("مرحبا"), editText.text.toString())
            assertEquals(selected.id, preferences.selectedOptionId())
        } finally {
            preferences.resetAll()
            controller.destroy()
        }
    }

    @Test
    fun `live keyboard decoration transforms selected text without losing selection content`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val preferences = DecorationPreferences(context)
        preferences.resetAll()
        val selectedStyle = ArabicTextDecorations.options.first { it.id == "girls_01" }
        preferences.setSelectedOptionId(selectedStyle.id)
        val controller = Robolectric.buildService(PrinceAnasInputMethodService::class.java).create()
        try {
            val service = controller.get()
            val editText = EditText(context).apply {
                setText("مرحبا بالعالم", android.widget.TextView.BufferType.EDITABLE)
                setSelection(6, 13)
            }
            service.inputConnectionOverrideForTest = object : BaseInputConnection(editText, true) {
                override fun getEditable() = editText.text
            }
            service.setEditorInfoForTest(EditorInfo().apply { inputType = InputType.TYPE_CLASS_TEXT })

            service.triggerDecoratePreviousWordForTest()

            assertEquals("مرحبا ${selectedStyle.apply("بالعالم")}", editText.text.toString())
        } finally {
            preferences.resetAll()
            controller.destroy()
        }
    }

    @Test
    fun `live keyboard decoration refuses protected and non text editors`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val preferences = DecorationPreferences(context)
        preferences.resetAll()
        preferences.setSelectedOptionId("girls_01")
        val controller = Robolectric.buildService(PrinceAnasInputMethodService::class.java).create()
        try {
            val service = controller.get()
            val editText = EditText(context).apply {
                setText("secret", android.widget.TextView.BufferType.EDITABLE)
                setSelection(text.length)
            }
            service.inputConnectionOverrideForTest = object : BaseInputConnection(editText, true) {
                override fun getEditable() = editText.text
            }
            val protectedTypes = listOf(
                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD,
                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI,
                InputType.TYPE_CLASS_NUMBER,
            )
            for (type in protectedTypes) {
                editText.setText("secret", android.widget.TextView.BufferType.EDITABLE)
                editText.setSelection(editText.text.length)
                service.setEditorInfoForTest(EditorInfo().apply { inputType = type })
                service.triggerDecoratePreviousWordForTest()
                assertEquals("Protected editor inputType=$type must remain untouched", "secret", editText.text.toString())
            }
        } finally {
            preferences.resetAll()
            controller.destroy()
        }
    }

    @Test
    fun `package identity and version match requirements`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val expectedApplicationId = if (BuildConfig.DEBUG) {
            "com.anasgdxj.princekeyboard.preview"
        } else {
            "com.anasgdxj.princekeyboard"
        }
        assertEquals(expectedApplicationId, context.packageName)
        assertEquals(expectedApplicationId, BuildConfig.APPLICATION_ID)
        assertEquals(2, BuildConfig.VERSION_CODE)
        assertEquals("1.1.0", BuildConfig.VERSION_NAME)
        assertEquals("Gradle versionName and update-center version must match", BuildConfig.VERSION_NAME, KeyboardConstants.APP_VERSION)
        assertEquals("كيبورد البرنس أنس", context.getString(R.string.app_name))
        assertFalse(BuildConfig.APPLICATION_ID.contains("example"))
        assertFalse(BuildConfig.APPLICATION_ID.contains("aistudio"))
    }

    @Test
    fun `manifest declares required permissions and IME service registration`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val expectedApplicationId = if (BuildConfig.DEBUG) {
            "com.anasgdxj.princekeyboard.preview"
        } else {
            "com.anasgdxj.princekeyboard"
        }
        val pm = context.packageManager

        val pkgInfo = pm.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
        val requested = pkgInfo.requestedPermissions?.toSet().orEmpty()
        assertTrue("INTERNET permission must be declared", requested.contains(Manifest.permission.INTERNET))
        assertTrue("VIBRATE permission must be declared", requested.contains(Manifest.permission.VIBRATE))

        val component = ComponentName(context, PrinceAnasInputMethodService::class.java)
        val serviceInfo = pm.getServiceInfo(component, PackageManager.GET_META_DATA)
        assertTrue("IME service must be exported", serviceInfo.exported)
        assertEquals("android.permission.BIND_INPUT_METHOD", serviceInfo.permission)
        assertNotNull("Service metadata must be present", serviceInfo.metaData)
        assertEquals(R.xml.method, serviceInfo.metaData.getInt("android.view.im"))

        val imeIntent = Intent("android.view.InputMethod")
        val resolved = pm.queryIntentServices(imeIntent, PackageManager.GET_META_DATA)
        assertTrue(
            "InputMethod intent must resolve PrinceAnasInputMethodService",
            resolved.any {
                it.serviceInfo.packageName == expectedApplicationId &&
                    it.serviceInfo.name == PrinceAnasInputMethodService::class.java.name
            },
        )

        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        assertNotNull("InputMethodManager system service must be reachable", imm)
    }

    @Test
    fun `automatic Android backups exclude clipboard history for cloud and device transfer`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        fun exclusions(resourceId: Int, sectionAware: Boolean): Set<String> {
            val parser = context.resources.getXml(resourceId)
            val found = linkedSetOf<String>()
            var section = ""
            try {
                var eventType = parser.eventType
                while (eventType != XmlResourceParser.END_DOCUMENT) {
                    if (eventType == XmlResourceParser.START_TAG) {
                        when (parser.name) {
                            "cloud-backup", "device-transfer" -> section = parser.name
                            "exclude" -> {
                                val domain = parser.getAttributeValue(null, "domain").orEmpty()
                                val path = parser.getAttributeValue(null, "path").orEmpty()
                                found += if (sectionAware) "$section:$domain:$path" else "$domain:$path"
                            }
                        }
                    } else if (eventType == XmlResourceParser.END_TAG &&
                        (parser.name == "cloud-backup" || parser.name == "device-transfer")
                    ) {
                        section = ""
                    }
                    eventType = parser.next()
                }
            } finally {
                parser.close()
            }
            return found
        }

        assertTrue(
            "Android 11 and lower backup rules must exclude the clipboard database",
            "database:Clipboard1.db" in exclusions(R.xml.backup_rules, sectionAware = false),
        )
        assertEquals(
            setOf(
                "cloud-backup:database:Clipboard1.db",
                "device-transfer:database:Clipboard1.db",
            ),
            exclusions(R.xml.data_extraction_rules, sectionAware = true),
        )
    }

    @Test
    fun `method xml defines Arabic and English subtypes`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val parser: XmlResourceParser = context.resources.getXml(R.xml.method)
        var settingsActivity: String? = null
        val locales = mutableListOf<String>()

        var eventType = parser.eventType
        while (eventType != XmlResourceParser.END_DOCUMENT) {
            if (eventType == XmlResourceParser.START_TAG) {
                when (parser.name) {
                    "input-method" -> {
                        settingsActivity = parser.getAttributeValue(
                            "http://schemas.android.com/apk/res/android",
                            "settingsActivity",
                        )
                    }
                    "subtype" -> {
                        val locale = parser.getAttributeValue(
                            "http://schemas.android.com/apk/res/android",
                            "imeSubtypeLocale",
                        )
                        if (locale != null) locales.add(locale)
                    }
                }
            }
            eventType = parser.next()
        }
        parser.close()

        assertEquals("com.anasgdxj.princekeyboard.MainActivity", settingsActivity)
        assertTrue("Missing Arabic subtype", locales.contains("ar"))
        assertTrue("Missing English subtype", locales.contains("en_US"))
    }

    @Test
    fun `authentic binary dictionaries exist and report engine mode honestly`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dictFiles = listOf(
            "dictionaries/raw_en_binary.dict",
            "dictionaries/raw-en_en_binary.dict",
        )
        for (path in dictFiles) {
            val bytes = context.assets.open(path).use { it.readBytes() }
            assertTrue("$path should not be empty", bytes.size > 100_000)
            val magic = ((bytes[0].toInt() and 0xFF) shl 8) + (bytes[1].toInt() and 0xFF)
            assertEquals("$path magic header must be 0x78B1", 0x78B1, magic)
        }

        val engine = BinaryDictionaryEngine()
        assertTrue("BinaryDictionaryEngine must load bundled dictionaries", engine.ensureLoaded(context))
        assertEquals(NativeBinaryDictionary.isNativeLibraryLoaded(), engine.isNativeActive)
        if (!engine.isNativeActive) {
            assertTrue(
                "Host JVM fallback must report honestly: ${engine.engineModeLabel}",
                engine.engineModeLabel.contains("Fallback"),
            )
        }

        val suggestions = engine.getSuggestions("hel", listOf(listOf('h'.code), listOf('e'.code), listOf('l'.code)))
        assertTrue("Expected non-empty suggestions for 'hel'", suggestions.isNotEmpty())
        assertTrue(
            "Expected suggestions starting with 'hel': $suggestions",
            suggestions.any { it.startsWith("hel", ignoreCase = true) },
        )
        engine.close()
    }

    @Test
    fun `Arabic frequency dictionary loads locally and returns ranked prefix completions`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dictionary = ArabicFrequencyDictionary()

        assertTrue("Arabic frequency asset must load", dictionary.ensureLoaded(context))
        assertTrue("Expected approximately ten thousand Arabic MSA entries", dictionary.wordCount >= 9_000)

        val alifLam = dictionary.getSuggestions("ال")
        assertTrue("Expected common Arabic completions for 'ال': $alifLam", alifLam.contains("التي") || alifLam.contains("الذي"))
        assertTrue("Expected exact common word 'في' for prefix 'في'", dictionary.getSuggestions("في").contains("في"))
        assertTrue("Alef-hamza normalization should still find words", dictionary.getSuggestions("إل").isNotEmpty())
        assertEquals("Trailing Arabic word should be extracted", "مرحبا", ArabicFrequencyDictionary.trailingArabicWord("أهلاً مرحبا"))
        assertEquals(null, ArabicFrequencyDictionary.trailingArabicWord("hello world"))

        dictionary.close()
    }

    @Test
    fun `legacy home action list contains all nine original entries`() {
        assertEquals(9, HomeLegacyAction.entries.size)
        assertTrue(HomeLegacyAction.entries.contains(HomeLegacyAction.BUILT_IN_THEMES))
        assertTrue(HomeLegacyAction.entries.contains(HomeLegacyAction.REMOTE_KEYBOARD_THEMES))
        assertTrue(HomeLegacyAction.entries.contains(HomeLegacyAction.DYNAMIC_DEVELOPER_LINK))
        assertTrue(HomeLegacyAction.entries.contains(HomeLegacyAction.RESET_HOME_PREFERENCES))
        assertTrue(HomeLegacyAction.entries.contains(HomeLegacyAction.REMOTE_APP_CATALOG))
        assertTrue(HomeLegacyAction.entries.contains(HomeLegacyAction.REFRESH_UPDATES))
        assertTrue(HomeLegacyAction.entries.contains(HomeLegacyAction.SEND_FEEDBACK))
        assertTrue(HomeLegacyAction.entries.contains(HomeLegacyAction.PRIVACY_POLICY))
        assertTrue(HomeLegacyAction.entries.contains(HomeLegacyAction.TERMS_OF_USE))
    }

    @Test
    fun `legacy home reset clears only original home preference files and preserves keyboard settings`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = SettingsStore(context)
        val currentSettings = KeyboardSettings(
            arabic = false,
            soundEnabled = true,
            voiceInputEnabled = true,
        )
        store.saveKeyboardSettings(currentSettings)
        context.getSharedPreferences("color", Context.MODE_PRIVATE)
            .edit().putString("colour", "#ff0000").commit()
        context.getSharedPreferences("click", Context.MODE_PRIVATE)
            .edit().putString("click", "1").putBoolean("Checkbox1", true).commit()
        context.getSharedPreferences("click1", Context.MODE_PRIVATE)
            .edit().putString("click1", "1").commit()
        context.getSharedPreferences("view", Context.MODE_PRIVATE)
            .edit().putBoolean("view", true).commit()

        store.resetLegacyHomePreferences()

        listOf("color", "click", "click1", "view").forEach { name ->
            assertTrue(
                "Legacy preference file $name should be cleared",
                context.getSharedPreferences(name, Context.MODE_PRIVATE).all.isEmpty(),
            )
        }
        assertEquals("2", store.loadFirstRunPreferences().click)
        assertFalse(store.loadFirstRunPreferences().skipNextTime)
        assertEquals(currentSettings, store.loadKeyboardSettings())

        listOf("color", "click", "click1", "view", "prince_anas_keyboard_prefs")
            .forEach { name ->
                context.getSharedPreferences(name, Context.MODE_PRIVATE).edit().clear().commit()
            }
    }

    @Test
    fun `shortcut import stream is bounded before a large file is allocated`() {
        val allowed = ByteArray(ShortcutFileCodec.MAX_IMPORT_BYTES) { 0x41 }
        assertEquals(allowed.size, ShortcutFileCodec.readImportBytes(ByteArrayInputStream(allowed)).size)

        val oversized = ByteArray(ShortcutFileCodec.MAX_IMPORT_BYTES + 1) { 0x42 }
        assertThrows(IllegalArgumentException::class.java) {
            ShortcutFileCodec.readImportBytes(ByteArrayInputStream(oversized))
        }
    }

    @Test
    fun `legacy autotext database migrates into native shortcuts without deleting source`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.deleteDatabase("autotext.db")
        context.getSharedPreferences("prince_anas_autotext_prefs", Context.MODE_PRIVATE)
            .edit().clear().commit()
        val legacy = context.openOrCreateDatabase("autotext.db", Context.MODE_PRIVATE, null)
        legacy.execSQL("CREATE TABLE autotext (_id INTEGER PRIMARY KEY AUTOINCREMENT, key TEXT, value TEXT)")
        legacy.execSQL("INSERT INTO autotext (key, value) VALUES (?, ?)", arrayOf("م ص", "صلى الله عليه وسلم"))
        legacy.execSQL("INSERT INTO autotext (key, value) VALUES (?, ?)", arrayOf("بسم", "بسم الله الرحمن الرحيم"))
        legacy.close()

        val migrated = AutotextRepository(context)
        assertEquals("صلى الله عليه وسلم", migrated.findExpansion("م ص"))
        assertEquals("بسم الله الرحمن الرحيم", migrated.findExpansion("بسم"))
        assertTrue("Original legacy database must remain available", context.getDatabasePath("autotext.db").isFile)
    }

    @Test
    fun `swipe gesture directions resolve dominant drags beyond threshold`() {
        assertEquals(SwipeGestureDirection.RIGHT, SwipeGestureDirection.fromDelta(100f, 20f, 50f))
        assertEquals(SwipeGestureDirection.LEFT, SwipeGestureDirection.fromDelta(-100f, 10f, 50f))
        assertEquals(SwipeGestureDirection.UP, SwipeGestureDirection.fromDelta(10f, -100f, 50f))
        assertEquals(SwipeGestureDirection.DOWN, SwipeGestureDirection.fromDelta(10f, 100f, 50f))
        assertEquals(null, SwipeGestureDirection.fromDelta(20f, 10f, 50f))
        assertEquals(null, SwipeGestureDirection.fromDelta(80f, 80f, 50f))
        assertEquals(null, SwipeGestureDirection.fromDelta(Float.NaN, 0f, 50f))
    }

    @Test
    fun `legacy gesture labels map only known actions`() {
        assertEquals(SwipeGestureAction.DELETE_WORD, SwipeGestureAction.fromLegacyValue("حذف الكلمة"))
        assertEquals(SwipeGestureAction.OPEN_SETTINGS, SwipeGestureAction.fromLegacyValue("فتح الإعدادات"))
        assertEquals(SwipeGestureAction.MOVE_CURSOR_LEFT, SwipeGestureAction.fromLegacyValue("move_cursor_left"))
        assertEquals(SwipeGestureAction.NONE, SwipeGestureAction.fromLegacyValue("do nothing"))
        assertEquals(null, SwipeGestureAction.fromLegacyValue("toggle compact layout"))
        assertEquals(null, SwipeGestureAction.fromLegacyValue(null))
    }

    @Test
    fun `directional gesture preferences migrate from the legacy default preference file`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = SettingsStore(context)
        val legacy = context.getSharedPreferences(
            "com.anasgdxj.princekeyboard_preferences",
            Context.MODE_PRIVATE,
        )
        context.getSharedPreferences("prince_anas_keyboard_prefs", Context.MODE_PRIVATE)
            .edit().clear().commit()
        legacy.edit().clear()
            .putString("swipe_right", "حذف الكلمة")
            .putString("swipe_up", "فتح الإعدادات")
            .commit()

        val migrated = store.loadKeyboardSettings()
        assertEquals(SwipeGestureAction.DELETE_WORD, migrated.swipeGestures.right)
        assertEquals(SwipeGestureAction.OPEN_SETTINGS, migrated.swipeGestures.up)
        assertEquals(SwipeGestureAction.NONE, migrated.swipeGestures.left)

        val next = migrated.copy(
            swipeGestures = SwipeGestureSettings(
                right = SwipeGestureAction.MOVE_CURSOR_RIGHT,
                left = SwipeGestureAction.PASTE_FROM_CLIPBOARD,
                up = SwipeGestureAction.TOGGLE_CAPS_LOCK,
                down = SwipeGestureAction.HIDE_KEYBOARD,
            ),
        )
        store.saveKeyboardSettings(next)
        assertEquals(next.swipeGestures, store.loadKeyboardSettings().swipeGestures)

        legacy.edit().clear().commit()
        context.getSharedPreferences("prince_anas_keyboard_prefs", Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    @Test
    fun `app backup restores gestures and accepts older backups without gesture fields`() {
        val settings = KeyboardSettings(
            swipeGestures = SwipeGestureSettings(
                right = SwipeGestureAction.DELETE_WORD,
                left = SwipeGestureAction.MOVE_CURSOR_LEFT,
                up = SwipeGestureAction.OPEN_SETTINGS,
                down = SwipeGestureAction.PASTE_FROM_CLIPBOARD,
            ),
            autoCapitalizationEnabled = false,
            doubleSpacePeriodEnabled = false,
            diacriticsRowEnabled = false,
        )
        val encoded = AppBackupCodec.encode(
            settings = settings,
            firstRun = FirstRunPreferences(),
            shortcuts = emptyList(),
        )
        assertEquals(settings.swipeGestures, AppBackupCodec.decode(encoded).settings.swipeGestures)

        val old = JSONObject(encoded)
        val oldSettings = old.getJSONObject("settings")
        oldSettings.remove("swipe_gestures")
        oldSettings.remove("auto_capitalization_enabled")
        oldSettings.remove("double_space_period_enabled")
        oldSettings.remove("diacritics_row_enabled")
        oldSettings.remove("show_key_popup")
        oldSettings.remove("sound_volume")
        oldSettings.remove("long_press_delay_ms")
        val restoredOldBackup = AppBackupCodec.decode(old.toString())
        assertEquals(SwipeGestureSettings(), restoredOldBackup.settings.swipeGestures)
        assertTrue(restoredOldBackup.settings.autoCapitalizationEnabled)
        assertTrue(restoredOldBackup.settings.doubleSpacePeriodEnabled)
        assertTrue(restoredOldBackup.settings.diacriticsRowEnabled)
        assertTrue(restoredOldBackup.settings.showKeyPopup)
        assertEquals(0.4f, restoredOldBackup.settings.soundVolume, 0.001f)
        assertEquals(420, restoredOldBackup.settings.longPressDelayMs)
    }

    @Test
    fun `configured swipe gesture deletes the previous unicode word at the cursor`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = SettingsStore(context)
        store.saveKeyboardSettings(
            KeyboardSettings(
                swipeGestures = SwipeGestureSettings(right = SwipeGestureAction.DELETE_WORD),
            ),
        )
        val controller = Robolectric.buildService(PrinceAnasInputMethodService::class.java).create()
        val service = controller.get()
        val editText = EditText(context).apply {
            setText("سلام Anas", android.widget.TextView.BufferType.EDITABLE)
            setSelection(text.length)
        }
        service.inputConnectionOverrideForTest = object : BaseInputConnection(editText, true) {
            override fun getEditable() = editText.text
        }
        service.triggerSwipeGestureForTest(SwipeGestureDirection.RIGHT)
        assertEquals("سلام ", editText.text.toString())
        controller.destroy()
        store.saveKeyboardSettings(KeyboardSettings())
    }

    @Test
    fun `voice input preference remains opt in and survives settings persistence`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = SettingsStore(context)
        context.getSharedPreferences("prince_anas_keyboard_prefs", Context.MODE_PRIVATE)
            .edit().clear().commit()

        assertFalse(store.loadKeyboardSettings().voiceInputEnabled)
        store.saveKeyboardSettings(KeyboardSettings(voiceInputEnabled = true))
        assertTrue(store.loadKeyboardSettings().voiceInputEnabled)
        store.saveKeyboardSettings(KeyboardSettings())
        assertFalse(store.loadKeyboardSettings().voiceInputEnabled)

        context.getSharedPreferences("prince_anas_keyboard_prefs", Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    @Test
    fun `clipboard history repository reads the original notes schema and safely edits entries`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.deleteDatabase(ClipboardHistoryRepository.DATABASE_NAME)
        val oldDb = context.openOrCreateDatabase(ClipboardHistoryRepository.DATABASE_NAME, Context.MODE_PRIVATE, null)
        oldDb.execSQL("CREATE TABLE notes (note VARCHAR)")
        oldDb.execSQL("INSERT INTO notes (note) VALUES (?)", arrayOf("عبارة قديمة"))
        oldDb.close()

        val repository = ClipboardHistoryRepository(context)
        assertEquals("عبارة قديمة", repository.getRecent().first().text)
        assertTrue(repository.add("O'Brien, keyboard"))
        assertTrue(repository.add("نص أحدث"))
        assertEquals("نص أحدث", repository.getRecent().first().text)
        assertTrue(repository.getRecent().any { it.text == "O'Brien, keyboard" })

        val entry = repository.getRecent().first()
        assertTrue(repository.delete(entry.id))
        assertFalse(repository.getRecent().any { it.id == entry.id })
        repository.clear()
        assertTrue(repository.getRecent().isEmpty())
        assertFalse(repository.add("   "))
        assertFalse(repository.add("x".repeat(ClipboardHistoryRepository.MAX_TEXT_LENGTH + 1)))
        repository.close()
        context.deleteDatabase(ClipboardHistoryRepository.DATABASE_NAME)
    }

    @Test
    fun `clipboard history storage retains only the newest one hundred entries`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.deleteDatabase(ClipboardHistoryRepository.DATABASE_NAME)
        val repository = ClipboardHistoryRepository(context)

        try {
            repeat(ClipboardHistoryRepository.MAX_STORED_ITEMS + 25) { index ->
                assertTrue("Clipboard entry $index should be stored", repository.add("clipboard-$index"))
            }

            val recent = repository.getRecent(ClipboardHistoryRepository.MAX_STORED_ITEMS)
            assertEquals(ClipboardHistoryRepository.MAX_STORED_ITEMS, recent.size)
            assertEquals("clipboard-124", recent.first().text)
            assertEquals("clipboard-25", recent.last().text)
            assertFalse(recent.any { it.text == "clipboard-0" })
        } finally {
            repository.close()
            context.deleteDatabase(ClipboardHistoryRepository.DATABASE_NAME)
        }
    }

    @Test
    fun `clipboard history is disabled by default and is part of app backups`() {
        val defaultSettings = KeyboardSettings()
        assertFalse(defaultSettings.clipboardHistoryEnabled)
        assertFalse(defaultSettings.voiceInputEnabled)
        val enabled = defaultSettings.copy(
            clipboardHistoryEnabled = true,
            voiceInputEnabled = true,
        )
        val payload = AppBackupCodec.encode(
            settings = enabled,
            firstRun = FirstRunPreferences(),
            shortcuts = emptyList(),
        )
        assertTrue(AppBackupCodec.decode(payload).settings.clipboardHistoryEnabled)
        assertTrue(AppBackupCodec.decode(payload).settings.voiceInputEnabled)

        val legacyBackup = JSONObject(payload)
        legacyBackup.getJSONObject("settings").remove("clipboard_history_enabled")
        legacyBackup.getJSONObject("settings").remove("voice_input_enabled")
        assertFalse(AppBackupCodec.decode(legacyBackup.toString()).settings.clipboardHistoryEnabled)
        assertFalse(AppBackupCodec.decode(legacyBackup.toString()).settings.voiceInputEnabled)
    }

    @Test
    fun `clipboard monitoring captures opt in text only in safe editor fields`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = SettingsStore(context)
        store.saveKeyboardSettings(KeyboardSettings(clipboardHistoryEnabled = true))
        val repository = ClipboardHistoryRepository(context)
        repository.clear()

        val controller = Robolectric.buildService(PrinceAnasInputMethodService::class.java).create()
        val service = controller.get()
        val clipboard = service.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager

        service.setEditorInfoForTest(EditorInfo().apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_NORMAL
        })
        clipboard.setPrimaryClip(android.content.ClipData.newPlainText("test", "نص مسموح"))
        service.triggerClipboardCaptureForTest()
        assertTrue(service.clipboardHistoryForTest.any { it.text == "نص مسموح" })

        service.setEditorInfoForTest(EditorInfo().apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        })
        clipboard.setPrimaryClip(android.content.ClipData.newPlainText("secret", "لا تحفظني"))
        service.triggerClipboardCaptureForTest()
        assertFalse(repository.getRecent().any { it.text == "لا تحفظني" })

        controller.destroy()
        repository.clear()
        repository.close()
        store.saveKeyboardSettings(KeyboardSettings())
    }

    @Test
    fun `IME service types Arabic and English, deletes, toggles, expands shortcuts, and handles long press`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val settingsStore = SettingsStore(context)
        settingsStore.saveKeyboardSettings(
            KeyboardSettings(
                arabic = true,
                suggestionsEnabled = true,
                vibrationEnabled = false,
                soundEnabled = false,
                swipeTypingEnabled = true,
            ),
        )
        val autotextRepo = AutotextRepository(context)
        autotextRepo.save("س", "السلام عليكم ورحمة الله")

        val controller = Robolectric.buildService(PrinceAnasInputMethodService::class.java).create()
        val service = controller.get()
        val deadline = System.currentTimeMillis() + 10_000L
        while ((!service.isDictReadyForTest || !service.isArabicDictionaryReadyForTest) && System.currentTimeMillis() < deadline) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(25)
        }
        assertTrue("IME dictionaries must load (${service.engineModeForTest})", service.isDictReadyForTest)
        assertTrue("Arabic word list must load", service.isArabicDictionaryReadyForTest)

        val editText = EditText(context).apply {
            setText("", android.widget.TextView.BufferType.EDITABLE)
        }
        var lastEditorAction: Int? = null
        val ic = object : BaseInputConnection(editText, true) {
            override fun getEditable() = editText.text
            override fun performEditorAction(editorAction: Int): Boolean {
                lastEditorAction = editorAction
                return true
            }
        }
        service.inputConnectionOverrideForTest = ic

        // 1. Arabic typing + delete
        assertTrue(service.isArabicForTest)
        listOf("م", "ر", "ح", "ب", "ا").forEach { service.triggerCharacterForTest(it) }
        assertEquals("مرحبا", editText.text.toString())

        service.triggerDeleteForTest()
        assertEquals("مرحب", editText.text.toString())
        service.triggerSpaceForTest()

        // 1b. Arabic prefix suggestions from the local MSA frequency list.
        editText.setText("", android.widget.TextView.BufferType.EDITABLE)
        editText.setSelection(0)
        listOf("ا", "ل").forEach { service.triggerCharacterForTest(it) }
        val arabicCandidates = service.currentCandidatesForTest
        assertTrue(
            "Expected Arabic suggestions for 'ال': $arabicCandidates",
            arabicCandidates.contains("التي") || arabicCandidates.contains("الذي"),
        )
        val selectedArabicCandidate = arabicCandidates.first()
        service.triggerCandidateCommitForTest(selectedArabicCandidate)
        assertEquals(selectedArabicCandidate, editText.text.toString())

        // 2. Shortcut expansion on space
        editText.setText("س", android.widget.TextView.BufferType.EDITABLE)
        editText.setSelection(editText.text.length)
        service.triggerSpaceForTest()
        assertEquals("السلام عليكم ورحمة الله ", editText.text.toString())

        editText.setText("س", android.widget.TextView.BufferType.EDITABLE)
        editText.setSelection(0, 1)
        service.triggerSpaceForTest()
        assertEquals("A selected token must not be expanded", " ", editText.text.toString())

        // 3. Long-press alternates (Arabic alef forms)
        editText.setText("", android.widget.TextView.BufferType.EDITABLE)
        editText.setSelection(0)
        service.triggerLongPressAlternateForTest("ا", 0)
        service.triggerLongPressAlternateForTest("ا", 1)
        assertEquals("أإ", editText.text.toString())

        // 4. Language toggle to English + persistence
        service.triggerLanguageToggleForTest()
        assertFalse(service.isArabicForTest)
        assertFalse(settingsStore.loadKeyboardSettings().arabic)
        assertTrue("Swipe typing preference must persist", settingsStore.loadKeyboardSettings().swipeTypingEnabled)
        assertTrue("IME must load the swipe setting", service.isSwipeTypingEnabledForTest)

        // 5. English typing + dictionary suggestions + candidate commit
        editText.setText("", android.widget.TextView.BufferType.EDITABLE)
        editText.setSelection(0)
        listOf("h", "e", "l").forEach { service.triggerCharacterForTest(it) }
        assertEquals("hel", editText.text.toString())
        val candidates = service.currentCandidatesForTest
        assertTrue("Expected live English candidates for 'hel': $candidates", candidates.isNotEmpty())
        val staleCandidate = candidates.first()

        editText.setSelection(1)
        service.triggerCandidateCommitForTest(staleCandidate)
        assertEquals("A stale candidate must not be inserted after cursor movement", "hel", editText.text.toString())
        assertTrue("Moving the cursor must clear stale candidates", service.currentCandidatesForTest.isEmpty())

        editText.setText("", android.widget.TextView.BufferType.EDITABLE)
        editText.setSelection(0)
        service.triggerSwipeWordForTest("hel")
        assertEquals("Swipe path must commit the traced English letters", "hel", editText.text.toString())
        val swipeCandidates = service.currentCandidatesForTest
        assertTrue("Swipe typing must feed the English suggestion engine", swipeCandidates.isNotEmpty())
        service.triggerCandidateCommitForTest(swipeCandidates.first())
        assertEquals("Swipe suggestion must replace the traced word", swipeCandidates.first(), editText.text.toString())

        editText.setText("", android.widget.TextView.BufferType.EDITABLE)
        editText.setSelection(0)
        listOf("h", "e", "l").forEach { service.triggerCharacterForTest(it) }
        editText.setSelection(1)
        service.triggerDeleteForTest()
        assertEquals("el", editText.text.toString())
        assertTrue("Deleting outside the composing word must clear candidates", service.currentCandidatesForTest.isEmpty())

        editText.setText("", android.widget.TextView.BufferType.EDITABLE)
        editText.setSelection(0)
        listOf("h", "e", "l").forEach { service.triggerCharacterForTest(it) }
        val freshCandidate = service.currentCandidatesForTest.first()
        service.triggerCandidateCommitForTest(freshCandidate)
        assertEquals(freshCandidate, editText.text.toString())

        // 6. English long-press alternates (q -> 1, e -> 3 / é)
        editText.setText("", android.widget.TextView.BufferType.EDITABLE)
        editText.setSelection(0)
        service.triggerLongPressAlternateForTest("q", 0)
        service.triggerLongPressAlternateForTest("e", 0)
        service.triggerLongPressAlternateForTest("e", 1)
        assertEquals("13é", editText.text.toString())

        // 7. Symbols toggle
        assertFalse(service.isSymbolsForTest)
        service.triggerSymbolsToggleForTest()
        assertTrue(service.isSymbolsForTest)
        assertEquals(0, service.symbolPageForTest)
        service.triggerCharacterForTest("@")
        assertEquals("13é@", editText.text.toString())
        service.triggerSymbolsPageToggleForTest()
        assertEquals("The symbol page key must switch to the rare-symbol sheet", 1, service.symbolPageForTest)
        service.triggerCharacterForTest("∞")
        assertEquals("13é@∞", editText.text.toString())
        service.triggerSymbolsPageToggleForTest()
        assertEquals(0, service.symbolPageForTest)
        service.triggerSymbolsToggleForTest()
        assertFalse(service.isSymbolsForTest)
        assertEquals(0, service.symbolPageForTest)

        // 8. Built-in emoji keyboard category navigation and InputConnection commit.
        assertFalse(service.isEmojiModeForTest)
        service.triggerEmojiToggleForTest()
        assertTrue("Emoji toggle must show the emoji key grid", service.isEmojiModeForTest)
        assertFalse("Emoji mode must leave the symbols grid", service.isSymbolsForTest)
        assertEquals(0, service.emojiCategoryForTest)
        service.triggerEmojiCategoryForTest(2)
        assertEquals("Emoji category buttons must change the active category", 2, service.emojiCategoryForTest)
        service.triggerEmojiForTest("🐶")
        assertEquals("13é@∞🐶", editText.text.toString())
        assertTrue("Emoji grid must stay open after committing an emoji", service.isEmojiModeForTest)
        service.triggerSymbolsToggleForTest()
        assertFalse("Switching to symbols must close emoji mode", service.isEmojiModeForTest)
        assertTrue(service.isSymbolsForTest)
        service.triggerSymbolsToggleForTest()
        assertFalse(service.isSymbolsForTest)

        // 9. Surrogate pair (emoji) deletion safety
        editText.setText("a\uD83D\uDE00", android.widget.TextView.BufferType.EDITABLE)
        editText.setSelection(editText.text.length)
        service.triggerDeleteForTest()
        assertEquals("a", editText.text.toString())

        // 9. Enter key newline vs EditorInfo search action
        service.setEditorInfoForTest(EditorInfo().apply { imeOptions = EditorInfo.IME_ACTION_NONE })
        service.triggerEnterForTest()
        assertEquals("a\n", editText.text.toString())

        service.setEditorInfoForTest(EditorInfo().apply { imeOptions = EditorInfo.IME_ACTION_SEARCH })
        service.triggerEnterForTest()
        assertEquals(EditorInfo.IME_ACTION_SEARCH, lastEditorAction)

        // Cleanup
        autotextRepo.delete("س")
        controller.destroy()
    }

    @Test
    fun `password email url and numeric editors do not receive suggestions or autotext expansion`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val settingsStore = SettingsStore(context)
        settingsStore.saveKeyboardSettings(
            KeyboardSettings(
                arabic = false,
                suggestionsEnabled = true,
                vibrationEnabled = false,
                soundEnabled = false,
            ),
        )

        val repository = AutotextRepository(context)
        repository.save("secret", "SHOULD_NOT_EXPAND")
        repository.save("mail", "SHOULD_NOT_EXPAND")
        repository.save("web", "SHOULD_NOT_EXPAND")

        val controller = Robolectric.buildService(PrinceAnasInputMethodService::class.java).create()
        val service = controller.get()
        val deadline = System.currentTimeMillis() + 10_000L
        while (!service.isDictReadyForTest && System.currentTimeMillis() < deadline) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(25)
        }
        assertTrue("IME dictionaries must load before editor-policy checks", service.isDictReadyForTest)

        val editText = EditText(context).apply {
            setText("", android.widget.TextView.BufferType.EDITABLE)
        }
        service.inputConnectionOverrideForTest = object : BaseInputConnection(editText, true) {
            override fun getEditable() = editText.text
        }

        val protectedEditors = listOf(
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD to "secret",
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD to "secret",
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD to "secret",
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS to "mail",
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS to "mail",
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI to "web",
            InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD to "secret",
        )

        for ((inputType, shortcut) in protectedEditors) {
            service.setEditorInfoForTest(EditorInfo().apply { this.inputType = inputType })
            editText.setText("", android.widget.TextView.BufferType.EDITABLE)
            listOf("h", "e", "l").forEach { service.triggerCharacterForTest(it) }
            assertTrue(
                "Suggestions must be suppressed for inputType=$inputType",
                service.currentCandidatesForTest.isEmpty(),
            )

            editText.setText(shortcut, android.widget.TextView.BufferType.EDITABLE)
            editText.setSelection(editText.text.length)
            service.triggerSpaceForTest()
            assertEquals(
                "AutoText must not expand shortcut '$shortcut' for inputType=$inputType; " +
                    "storedExpansion='${repository.findExpansion(shortcut)}'; actual='${editText.text}'",
                "$shortcut ",
                editText.text.toString(),
            )
        }

        service.setEditorInfoForTest(
            EditorInfo().apply {
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            },
        )
        editText.setText("", android.widget.TextView.BufferType.EDITABLE)
        listOf("h", "e", "l").forEach { service.triggerCharacterForTest(it) }
        assertTrue("NO_SUGGESTIONS must be respected", service.currentCandidatesForTest.isEmpty())

        service.setEditorInfoForTest(
            EditorInfo().apply {
                inputType = InputType.TYPE_CLASS_TEXT
                imeOptions = EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING
            },
        )
        editText.setText("secret", android.widget.TextView.BufferType.EDITABLE)
        editText.setSelection(editText.text.length)
        service.triggerSpaceForTest()
        assertEquals(
            "NO_PERSONALIZED_LEARNING must prevent custom AutoText expansion",
            "secret ",
            editText.text.toString(),
        )

        service.setEditorInfoForTest(
            EditorInfo().apply { inputType = InputType.TYPE_CLASS_TEXT },
        )
        editText.setText("", android.widget.TextView.BufferType.EDITABLE)
        listOf("h", "e", "l").forEach { service.triggerCharacterForTest(it) }
        assertTrue(
            "Normal text fields should continue to receive English suggestions",
            service.currentCandidatesForTest.isNotEmpty(),
        )

        editText.setText("secret", android.widget.TextView.BufferType.EDITABLE)
        editText.setSelection(editText.text.length)
        service.triggerSpaceForTest()
        assertEquals("Normal text fields should retain shortcut expansion", "SHOULD_NOT_EXPAND ", editText.text.toString())

        repository.delete("secret")
        repository.delete("mail")
        repository.delete("web")
        controller.destroy()
    }

    @Test
    fun `app backup round trips settings first run state and multiline shortcuts`() {
        val settings = KeyboardSettings(
            arabic = false,
            suggestionsEnabled = false,
            vibrationEnabled = true,
            soundEnabled = true,
            numberRowEnabled = true,
            keyHeightDp = 56,
            keyboardTheme = KeyboardThemeId.CARBON,
            swipeTypingEnabled = true,
        )
        val firstRun = FirstRunPreferences(click = "1", skipNextTime = false)
        val shortcuts = listOf(
            KeyboardShortcut("sig", "Anas\nDeveloper"),
            KeyboardShortcut("mail", "hello@example.com"),
        )

        val encoded = AppBackupCodec.encode(settings, firstRun, shortcuts)
        val restored = AppBackupCodec.decode(encoded)

        assertEquals(settings, restored.settings)
        assertEquals(firstRun, restored.firstRun)
        assertEquals(shortcuts, restored.shortcuts)
    }

    @Test
    fun `app backup accepts empty shortcuts and rejects unsupported versions and oversized files`() {
        val encoded = AppBackupCodec.encode(
            settings = KeyboardSettings(),
            firstRun = FirstRunPreferences(),
            shortcuts = emptyList(),
        )
        assertTrue(AppBackupCodec.decode(encoded).shortcuts.isEmpty())
        val oldBackupSettings = JSONObject(encoded).getJSONObject("settings")
        oldBackupSettings.remove("swipe_typing_enabled")
        val oldBackup = JSONObject(encoded).apply { put("settings", oldBackupSettings) }
        assertFalse("Backups created before swipe typing must restore it as disabled", AppBackupCodec.decode(oldBackup.toString()).settings.swipeTypingEnabled)

        val invalidVersion = encoded.replace("\"version\": 1", "\"version\": 99")
        assertThrows(IllegalArgumentException::class.java) {
            AppBackupCodec.decode(invalidVersion)
        }
        assertThrows(IllegalArgumentException::class.java) {
            AppBackupCodec.decode(encoded, AppBackupCodec.MAX_BACKUP_BYTES.toLong() + 1L)
        }
        assertThrows(IllegalArgumentException::class.java) {
            AppBackupCodec.decode("not-json")
        }
    }

    @Test
    fun `app backup preserves explicit legacy return-to-setup click state`() {
        val content = AppBackupCodec.encode(
            settings = KeyboardSettings(),
            firstRun = FirstRunPreferences(click = "2", skipNextTime = false),
            shortcuts = emptyList(),
        )

        val restored = AppBackupCodec.decode(content)
        assertEquals("2", restored.firstRun.click)
        assertFalse(restored.firstRun.skipNextTime)
    }

    @Test
    fun `long press alternates cover key Arabic and English keys`() {
        assertTrue(KeyboardConstants.LONG_PRESS_ALTERNATES["ا"]?.contains("أ") == true)
        assertTrue(KeyboardConstants.LONG_PRESS_ALTERNATES["ا"]?.contains("إ") == true)
        assertTrue(KeyboardConstants.LONG_PRESS_ALTERNATES["ا"]?.contains("آ") == true)
        assertTrue(KeyboardConstants.LONG_PRESS_ALTERNATES["q"]?.contains("1") == true)
        assertTrue(KeyboardConstants.LONG_PRESS_ALTERNATES["p"]?.contains("0") == true)
        assertTrue(KeyboardConstants.LONG_PRESS_ALTERNATES["e"]?.contains("é") == true)
        assertTrue(KeyboardConstants.LONG_PRESS_ALTERNATES.values.all { it.isNotEmpty() })
    }

    @Test
    fun `verified legacy first run and numeric theme preferences migrate without deleting old data`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val currentPrefs = context.getSharedPreferences(
            "prince_anas_keyboard_prefs",
            Context.MODE_PRIVATE,
        )
        val oldFirstRun = context.getSharedPreferences("click", Context.MODE_PRIVATE)
        val oldDefault = context.getSharedPreferences(
            context.packageName + "_preferences",
            Context.MODE_PRIVATE,
        )

        currentPrefs.edit().clear().commit()
        oldFirstRun.edit().clear()
            .putString("click", "1")
            .putBoolean("Checkbox1", false)
            .commit()
        oldDefault.edit().clear()
            .putInt("pref_keyboard_layout_20100902", 15)
            .putString("external_skin", "legacy-skin-marker")
            .commit()

        val store = SettingsStore(context)
        assertEquals(
            FirstRunPreferences(click = "1", skipNextTime = false),
            store.loadFirstRunPreferences(),
        )
        assertEquals(KeyboardThemeId.CARBON, store.loadKeyboardSettings().keyboardTheme)
        assertEquals("legacy-skin-marker", oldDefault.getString("external_skin", null))
        assertEquals("1", oldFirstRun.getString("click", null))
        assertEquals(
            FirstRunPreferences(click = "1", skipNextTime = false),
            store.loadFirstRunPreferences(),
        )

        currentPrefs.edit().clear().commit()
        oldFirstRun.edit().clear().commit()
        oldDefault.edit().clear().commit()
    }

    @Test
    fun `selecting a built in theme updates legacy index and clears external skin`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val legacyDefault = context.getSharedPreferences(
            context.packageName + "_preferences",
            Context.MODE_PRIVATE,
        )
        val store = SettingsStore(context)
        val mappings = listOf(
            KeyboardThemeId.CARBON to "15",
            KeyboardThemeId.CERAMIC to "16",
            KeyboardThemeId.TWILIGHT to "17",
            KeyboardThemeId.MONOCHROME to "18",
            KeyboardThemeId.PINK to "19",
        )

        try {
            mappings.forEach { (themeId, expectedIndex) ->
                legacyDefault.edit()
                    .putString("external_skin", "previous-external-skin")
                    .commit()

                store.saveLegacyThemeSelection(themeId)

                assertEquals(expectedIndex, legacyDefault.getString("pref_keyboard_layout_20100902", null))
                assertEquals("", legacyDefault.getString("external_skin", null))
            }
        } finally {
            legacyDefault.edit().remove("pref_keyboard_layout_20100902").remove("external_skin").commit()
        }
    }

    @Test
    fun `original legacy skin indices migrate to the six Prince Anas themes`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val oldDefault = context.getSharedPreferences(
            context.packageName + "_preferences",
            Context.MODE_PRIVATE,
        )
        val currentPrefs = context.getSharedPreferences("prince_anas_keyboard_prefs", Context.MODE_PRIVATE)
        val store = SettingsStore(context)
        val expectedThemes = listOf(
            KeyboardThemeId.MIDNIGHT,
            KeyboardThemeId.MIDNIGHT,
            KeyboardThemeId.CARBON,
            KeyboardThemeId.CERAMIC,
            KeyboardThemeId.CERAMIC,
            KeyboardThemeId.CERAMIC,
        )

        try {
            for (index in 0..14) {
                currentPrefs.edit().remove("keyboard_settings").commit()
                val editor = oldDefault.edit().remove("external_skin")
                if (index % 2 == 0) {
                    editor.putInt("pref_keyboard_layout_20100902", index)
                } else {
                    editor.putString("pref_keyboard_layout_20100902", index.toString())
                }
                editor.commit()

                val expected = expectedThemes[index % expectedThemes.size]
                val migrated = store.loadKeyboardSettings()
                assertEquals("Legacy skin index $index", expected, migrated.keyboardTheme)

                val persisted = currentPrefs.getString("keyboard_settings", null)
                assertNotNull("Legacy skin index $index should be migrated once", persisted)
                assertEquals(expected.id, JSONObject(persisted!!).getString("keyboard_theme"))
            }
        } finally {
            currentPrefs.edit().remove("keyboard_settings").commit()
            oldDefault.edit()
                .remove("pref_keyboard_layout_20100902")
                .remove("external_skin")
                .commit()
        }
    }

    @Test
    fun `key feedback bounds queued click sounds during rapid typing`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val feedback = KeyFeedback(context)

        repeat(1_000) {
            feedback.trigger(soundEnabled = true, vibrationEnabled = false)
            assertTrue(
                "Rapid typing must never build an unbounded delayed-sound queue",
                feedback.pendingAudioEventsForTest <= 1,
            )
        }

        feedback.close()
        assertTrue(feedback.isClosedForTest)
    }

    @Test
    fun `key feedback closes idempotently and ignores events after close`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val feedback = KeyFeedback(context)

        feedback.close()
        feedback.close()
        feedback.trigger(soundEnabled = true, vibrationEnabled = true)

        assertTrue("Feedback executor should be closed with its owner", feedback.isClosedForTest)
    }

    @Test
    fun `requesting setup persists legacy click two without changing skip preference`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = SettingsStore(context)
        store.saveFirstRunPreferences(FirstRunPreferences(click = "1", skipNextTime = false))

        store.markSetupRequested()

        assertEquals(
            FirstRunPreferences(click = "2", skipNextTime = false),
            store.loadFirstRunPreferences(),
        )
    }

    @Test
    fun `legacy click value two keeps the explicit route back to setup`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val currentPrefs = context.getSharedPreferences(
            "prince_anas_keyboard_prefs",
            Context.MODE_PRIVATE,
        )
        val oldFirstRun = context.getSharedPreferences("click", Context.MODE_PRIVATE)

        currentPrefs.edit().clear().commit()
        oldFirstRun.edit().clear()
            .putString("click", "2")
            .putBoolean("Checkbox1", true)
            .commit()

        val migrated = SettingsStore(context).loadFirstRunPreferences()
        assertEquals(FirstRunPreferences(click = "2", skipNextTime = true), migrated)
        assertEquals("2", oldFirstRun.getString("click", null))

        currentPrefs.edit().clear().commit()
        oldFirstRun.edit().clear().commit()
    }
    @Test
    fun `shortcut repository enforces the maximum across manual saves and merged imports`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repository = AutotextRepository(context)
        val fullList = (0 until ShortcutFileCodec.MAX_ENTRIES).map { index ->
            KeyboardShortcut(key = "trigger$index", value = "Expansion $index")
        }
        repository.replaceAll(fullList)
        assertEquals(ShortcutFileCodec.MAX_ENTRIES, repository.getAll().size)

        assertThrows(IllegalArgumentException::class.java) {
            repository.save("one-too-many", "Must be rejected")
        }
        val importText = "key,value\r\nnew-trigger,New expansion\r\n"
        assertThrows(IllegalArgumentException::class.java) {
            repository.importText(importText, importText.toByteArray(Charsets.UTF_8).size.toLong())
        }
        assertEquals("The rejected writes must leave the existing shortcuts untouched", ShortcutFileCodec.MAX_ENTRIES, repository.getAll().size)
        assertEquals("Expansion 0", repository.findExpansion("trigger0"))
        assertEquals(null, repository.findExpansion("one-too-many"))
        repository.replaceAll(emptyList())
    }

    @Test
    fun `IME inserts Arabic diacritics in normal text and refuses protected editors`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = SettingsStore(context)
        store.saveKeyboardSettings(KeyboardSettings(arabic = true))
        val controller = Robolectric.buildService(PrinceAnasInputMethodService::class.java).create()
        try {
            val service = controller.get()
            val editText = EditText(context).apply {
                setText("مرحبا", android.widget.TextView.BufferType.EDITABLE)
                setSelection(text.length)
            }
            service.inputConnectionOverrideForTest = object : BaseInputConnection(editText, true) {
                override fun getEditable() = editText.text
            }
            service.setEditorInfoForTest(EditorInfo().apply { inputType = InputType.TYPE_CLASS_TEXT })
            service.triggerDiacriticForTest("\u064E")
            assertEquals("مرحبا\u064E", editText.text.toString())

            editText.setText("secret", android.widget.TextView.BufferType.EDITABLE)
            editText.setSelection(editText.text.length)
            service.setEditorInfoForTest(
                EditorInfo().apply {
                    inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
                },
            )
            service.triggerDiacriticForTest("\u064E")
            assertEquals("secret", editText.text.toString())
        } finally {
            controller.destroy()
            store.saveKeyboardSettings(KeyboardSettings())
        }
    }

    @Test
    fun `IME double space converts the prior space to period within the time window`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = SettingsStore(context)
        store.saveKeyboardSettings(
            KeyboardSettings(
                arabic = false,
                doubleSpacePeriodEnabled = true,
                soundEnabled = false,
                vibrationEnabled = false,
            ),
        )
        val controller = Robolectric.buildService(PrinceAnasInputMethodService::class.java).create()
        try {
            val service = controller.get()
            val editText = EditText(context).apply {
                setText("hello ", android.widget.TextView.BufferType.EDITABLE)
                setSelection(text.length)
            }
            service.inputConnectionOverrideForTest = object : BaseInputConnection(editText, true) {
                override fun getEditable() = editText.text
            }
            service.setEditorInfoForTest(EditorInfo().apply { inputType = InputType.TYPE_CLASS_TEXT })
            assertTrue(service.doubleSpacePeriodEnabledForTest)
            assertTrue("The IME test input connection must be active", service.hasInputConnectionForTest)
            assertEquals("hello ", service.textBeforeCursorForTest)
            service.primeLastSpaceKeyTimeForTest(android.os.SystemClock.elapsedRealtime() - 100L)
            service.triggerSpaceForTest()
            assertEquals("hello. ", editText.text.toString())
        } finally {
            controller.destroy()
            store.saveKeyboardSettings(KeyboardSettings())
        }
    }

    @Test
    fun `IME sentence auto capitalization reads the live cursor context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        SettingsStore(context).saveKeyboardSettings(KeyboardSettings(arabic = false, autoCapitalizationEnabled = true))
        val controller = Robolectric.buildService(PrinceAnasInputMethodService::class.java).create()
        try {
            val service = controller.get()
            val editText = EditText(context).apply {
                setText("hello. ", android.widget.TextView.BufferType.EDITABLE)
                setSelection(text.length)
            }
            service.inputConnectionOverrideForTest = object : BaseInputConnection(editText, true) {
                override fun getEditable() = editText.text
            }
            service.setEditorInfoForTest(EditorInfo().apply { inputType = InputType.TYPE_CLASS_TEXT })
            service.triggerAutoCapitalizationForTest()
            assertTrue(service.shiftedForTest)
        } finally {
            controller.destroy()
            SettingsStore(context).saveKeyboardSettings(KeyboardSettings())
        }
    }

    @Test
    fun `settings store and autotext repository persist correctly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val settingsStore = SettingsStore(context)
        val updated = KeyboardSettings(
            arabic = false,
            suggestionsEnabled = true,
            vibrationEnabled = true,
            soundEnabled = true,
            numberRowEnabled = true,
            keyHeightDp = 52,
            keyboardTheme = KeyboardThemeId.CARBON,
            autoCapitalizationEnabled = false,
            doubleSpacePeriodEnabled = false,
            diacriticsRowEnabled = false,
            showKeyPopup = false,
            soundVolume = 0.7f,
            longPressDelayMs = 600,
        )
        settingsStore.saveKeyboardSettings(updated)
        assertEquals(updated, settingsStore.loadKeyboardSettings())

        val repo = AutotextRepository(context)
        repo.save("س", "السلام عليكم ورحمة الله")
        assertEquals("السلام عليكم ورحمة الله", repo.findExpansion("س"))
        val csv = repo.exportCsv()
        assertTrue(csv.contains("key,value"))
        assertTrue(csv.contains("س"))
        repo.delete("س")
        assertEquals(null, repo.findExpansion("س"))
    }
}
