package com.anasgdxj.princekeyboard.ime

import com.anasgdxj.princekeyboard.R

import android.inputmethodservice.InputMethodService
import android.Manifest
import android.content.ClipboardManager
import android.content.ClipDescription
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.widget.Toast
import android.view.KeyEvent
import android.view.View
import android.text.InputType
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.anasgdxj.princekeyboard.constants.KeyboardConstants
import com.anasgdxj.princekeyboard.data.AutotextRepository
import com.anasgdxj.princekeyboard.data.ClipboardHistoryEntry
import com.anasgdxj.princekeyboard.data.ClipboardHistoryRepository
import com.anasgdxj.princekeyboard.data.ArabicTextDecorations
import com.anasgdxj.princekeyboard.data.DecorationPreferences
import com.anasgdxj.princekeyboard.data.KeyboardSettings
import com.anasgdxj.princekeyboard.data.SettingsStore
import com.anasgdxj.princekeyboard.data.SwipeGestureAction
import com.anasgdxj.princekeyboard.data.SwipeGestureDirection
import com.anasgdxj.princekeyboard.engine.ArabicFrequencyDictionary
import com.anasgdxj.princekeyboard.engine.BinaryDictionaryEngine
import com.anasgdxj.princekeyboard.engine.KeyFeedback
import com.anasgdxj.princekeyboard.engine.TypingBehavior
import com.anasgdxj.princekeyboard.engine.LatinImeKeyPosition
import com.anasgdxj.princekeyboard.engine.LatinImeProximityLayout
import com.anasgdxj.princekeyboard.engine.buildLatinImeProximityLayout
import com.anasgdxj.princekeyboard.MainActivity
import com.anasgdxj.princekeyboard.data.PageId
import com.anasgdxj.princekeyboard.ui.components.KeyboardSurface
import com.anasgdxj.princekeyboard.ui.theme.PrinceAnasTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * System-wide Android [InputMethodService] backed by Jetpack Compose UI,
 * authentic LatinIME Format v1 binary dictionaries, proximity-grid typo correction,
 * and autotext shortcut expansion over [InputConnection].
 */
class PrinceAnasInputMethodService :
    InputMethodService(),
    LifecycleOwner,
    ViewModelStoreOwner,
    SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override val lifecycle: Lifecycle
        get() = lifecycleRegistry

    override val viewModelStore: ViewModelStore
        get() = store

    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    private lateinit var settingsStore: SettingsStore
    private lateinit var autotextRepository: AutotextRepository
    private lateinit var clipboardHistoryRepository: ClipboardHistoryRepository
    private lateinit var dictionaryEngine: BinaryDictionaryEngine
    private val arabicDictionary = ArabicFrequencyDictionary()
    private lateinit var keyFeedback: KeyFeedback

    private var settingsState by mutableStateOf(KeyboardSettings())
    private var arabicState by mutableStateOf(true)
    private var shiftedState by mutableStateOf(false)
    private var symbolsState by mutableStateOf(false)
    private var symbolPageState by mutableStateOf(0)
    private var emojiState by mutableStateOf(false)
    private var emojiCategoryState by mutableStateOf(0)
    private var clipboardModeState by mutableStateOf(false)
    private var clipboardHistoryState by mutableStateOf<List<ClipboardHistoryEntry>>(emptyList())
    private var clipboardManager: ClipboardManager? = null
    private var clipboardListenerRegistered = false
    private var speechRecognizer: SpeechRecognizer? = null
    private var voiceListeningState by mutableStateOf(false)
    private val clipboardListener = ClipboardManager.OnPrimaryClipChangedListener {
        captureClipboardHistory()
    }
    private var dictReadyState by mutableStateOf(false)
    private var arabicDictionaryReadyState by mutableStateOf(false)
    private var candidatesState by mutableStateOf<List<String>>(emptyList())
    private var boardSizeState by mutableStateOf(IntSize.Zero)

    private var typedWord = ""
    private var typedCodes: List<List<Int>> = emptyList()
    private var proximityLayout: LatinImeProximityLayout? = null
    private var currentEditorInfo: EditorInfo? = null
    private var lastSpaceKeyTimeMillis = Long.MIN_VALUE

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)

        settingsStore = SettingsStore(applicationContext)
        autotextRepository = AutotextRepository(applicationContext)
        clipboardHistoryRepository = ClipboardHistoryRepository(applicationContext)
        dictionaryEngine = BinaryDictionaryEngine()
        keyFeedback = KeyFeedback(applicationContext)

        settingsState = settingsStore.loadKeyboardSettings()
        arabicState = settingsState.arabic

        serviceScope.launch {
            dictReadyState = dictionaryEngine.ensureLoaded(applicationContext)
        }
        serviceScope.launch {
            arabicDictionaryReadyState = arabicDictionary.ensureLoaded(applicationContext)
        }
    }

    override fun onCreateInputView(): View {
        val decorView = window?.window?.decorView
        decorView?.setViewTreeLifecycleOwner(this)
        decorView?.setViewTreeViewModelStoreOwner(this)
        decorView?.setViewTreeSavedStateRegistryOwner(this)

        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)

        return ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnLifecycleDestroyed(lifecycle))
            setViewTreeLifecycleOwner(this@PrinceAnasInputMethodService)
            setViewTreeViewModelStoreOwner(this@PrinceAnasInputMethodService)
            setViewTreeSavedStateRegistryOwner(this@PrinceAnasInputMethodService)

            setContent {
                PrinceAnasTheme {
                    val activeSettings = settingsState
                    val activeArabic = arabicState
                    val activeSymbols = symbolsState
                    val activeSymbolPage = symbolPageState
                    val activeEmoji = emojiState
                    val activeEmojiCategory = emojiCategoryState
                    val activeClipboardMode = clipboardModeState
                    val activeClipboardHistory = clipboardHistoryState
                    val activeVoiceListening = voiceListeningState
                    val boardSize = boardSizeState

                    androidx.compose.runtime.LaunchedEffect(
                        boardSize.width,
                        boardSize.height,
                        activeArabic,
                        activeSymbols,
                        activeEmoji,
                        activeSettings.keyHeightDp,
                        activeSettings.numberRowEnabled,
                    ) {
                        val built = buildProximity(
                            width = boardSize.width,
                            height = boardSize.height,
                            arabic = activeArabic,
                            symbols = activeSymbols || activeEmoji,
                            keyHeightDp = activeSettings.keyHeightDp,
                            numberRowEnabled = activeSettings.numberRowEnabled,
                        )
                        proximityLayout = built
                        dictionaryEngine.updateProximityLayout(built)
                    }

                    KeyboardSurface(
                        settings = activeSettings,
                        arabic = activeArabic,
                        shifted = shiftedState,
                        symbols = activeSymbols,
                        symbolPage = activeSymbolPage,
                        emojiMode = activeEmoji,
                        emojiCategory = activeEmojiCategory,
                        clipboardMode = activeClipboardMode,
                        clipboardButtonVisible = true,
                        voiceButtonVisible = true,
                        voiceListening = activeVoiceListening,
                        clipboardItems = activeClipboardHistory,
                        canUseDiacritics = canApplyTextFormatting(),
                        candidates = candidatesState,
                        dictReady = if (activeArabic) arabicDictionaryReadyState else dictReadyState,
                        applyOuterBorder = false,
                        onBoardSizeChanged = { boardSizeState = it },
                        onCharacterKey = { output, rowIndex, keyIndex, rowCount ->
                            handleCharacterKey(output, rowIndex, keyIndex, rowCount)
                        },
                        onCandidateClick = { candidate -> handleCandidateCommit(candidate) },
                        onSwipeWord = { word -> handleSwipeWord(word) },
                        onSwipeGesture = { direction -> handleSwipeGesture(direction) },
                        onShiftClick = {
                            triggerFeedback()
                            shiftedState = !shiftedState
                        },
                        onSymbolsClick = { handleSymbolsToggle() },
                        onSymbolPageToggle = { handleSymbolsPageToggle() },
                        onEmojiToggle = { handleEmojiToggle() },
                        onEmojiClick = { emoji -> handleEmojiClick(emoji) },
                        onEmojiCategoryChange = { index -> handleEmojiCategoryChange(index) },
                        onClipboardToggle = { handleClipboardToggle() },
                        onVoiceClick = { handleVoiceToggle() },
                        onClipboardItemClick = { entry -> handleClipboardEntryClick(entry) },
                        onClipboardItemLongPress = { id -> handleClipboardEntryLongPress(id) },
                        onDiacriticClick = { value -> handleDiacriticKey(value) },
                        onOpenDecorations = { openAppPage(PageId.DECORATIONS) },
                        onDecoratePreviousWord = { handleDecoratePreviousWord() },
                        onOpenShortcuts = { openAppPage(PageId.SHORTCUTS) },
                        onLanguageClick = { handleLanguageToggle() },
                        onSpaceClick = { handleSpaceKey() },
                        onDeleteClick = { handleDeleteKey() },
                        onEnterClick = { handleEnterKey() },
                        modifier = Modifier.navigationBarsPadding(),
                    )
                }
            }
        }
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        currentEditorInfo = info
        stopVoiceRecognition()
        val latest = settingsStore.loadKeyboardSettings()
        settingsState = latest
        arabicState = latest.arabic
        shiftedState = false
        lastSpaceKeyTimeMillis = Long.MIN_VALUE
        symbolsState = false
        symbolPageState = 0
        emojiState = false
        emojiCategoryState = 0
        clipboardModeState = false
        clearComposing()
        startClipboardMonitoring()
        refreshAutoCapitalization()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        stopVoiceRecognition()
        stopClipboardMonitoring()
        clipboardModeState = false
        lastSpaceKeyTimeMillis = 0L
        clearComposing()
    }

    override fun onWindowShown() {
        super.onWindowShown()
        if (lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.CREATED) &&
            lifecycleRegistry.currentState != Lifecycle.State.RESUMED
        ) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }
    }

    override fun onWindowHidden() {
        super.onWindowHidden()
        if (lifecycleRegistry.currentState == Lifecycle.State.RESUMED) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        }
    }

    override fun onDestroy() {
        stopVoiceRecognition()
        stopClipboardMonitoring()
        if (::clipboardHistoryRepository.isInitialized) clipboardHistoryRepository.close()
        serviceScope.cancel()
        if (::dictionaryEngine.isInitialized) {
            dictionaryEngine.close()
        }
        arabicDictionary.close()
        if (::keyFeedback.isInitialized) {
            keyFeedback.close()
        }
        if (lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        }
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        store.clear()
        super.onDestroy()
    }

    internal var inputConnectionOverrideForTest: InputConnection? = null
    internal val currentCandidatesForTest: List<String> get() = candidatesState
    internal val isArabicForTest: Boolean get() = arabicState
    internal val isSymbolsForTest: Boolean get() = symbolsState
    internal val symbolPageForTest: Int get() = symbolPageState
    internal val isEmojiModeForTest: Boolean get() = emojiState
    internal val emojiCategoryForTest: Int get() = emojiCategoryState
    internal val isShiftedForTest: Boolean get() = shiftedState
    internal val isDictReadyForTest: Boolean get() = dictReadyState
    internal val isArabicDictionaryReadyForTest: Boolean get() = arabicDictionaryReadyState
    internal val isSwipeTypingEnabledForTest: Boolean get() = settingsState.swipeTypingEnabled
    internal val clipboardHistoryForTest: List<ClipboardHistoryEntry> get() = clipboardHistoryState
    internal val isVoiceListeningForTest: Boolean get() = voiceListeningState
    internal val engineModeForTest: String get() = dictionaryEngine.engineModeLabel

    internal fun activeConnection(): InputConnection? =
        inputConnectionOverrideForTest ?: currentInputConnection

    internal suspend fun ensureDictionariesLoadedForTest(): Boolean {
        val loaded = dictionaryEngine.ensureLoaded(applicationContext)
        dictReadyState = loaded
        return loaded
    }

    internal fun setEditorInfoForTest(info: EditorInfo?) {
        currentEditorInfo = info
    }

    internal fun triggerCharacterForTest(output: String) {
        handleCharacterKey(output, 0, 0, 10)
    }

    internal fun triggerSpaceForTest() = handleSpaceKey()
    internal fun primeLastSpaceKeyTimeForTest(value: Long) { lastSpaceKeyTimeMillis = value }
    internal val doubleSpacePeriodEnabledForTest: Boolean get() = settingsState.doubleSpacePeriodEnabled
    internal val textBeforeCursorForTest: String get() = activeConnection()?.getTextBeforeCursor(256, 0)?.toString().orEmpty()
    internal val hasInputConnectionForTest: Boolean get() = activeConnection() != null
    internal fun triggerAutoCapitalizationForTest() = refreshAutoCapitalization()
    internal fun triggerDiacriticForTest(value: String) = handleDiacriticKey(value)
    internal val shiftedForTest: Boolean get() = shiftedState
    internal fun triggerDeleteForTest() = handleDeleteKey()
    internal fun triggerEnterForTest() = handleEnterKey()
    internal fun triggerLanguageToggleForTest() = handleLanguageToggle()
    internal fun triggerSymbolsToggleForTest() = handleSymbolsToggle()
    internal fun triggerSymbolsPageToggleForTest() = handleSymbolsPageToggle()
    internal fun triggerEmojiToggleForTest() = handleEmojiToggle()
    internal fun triggerEmojiForTest(value: String) = handleEmojiClick(value)
    internal fun triggerEmojiCategoryForTest(index: Int) = handleEmojiCategoryChange(index)
    internal fun triggerDecoratePreviousWordForTest() = handleDecoratePreviousWord()
    internal fun triggerCandidateCommitForTest(candidate: String) = handleCandidateCommit(candidate)
    internal fun triggerSwipeWordForTest(word: String) = handleSwipeWord(word)
    internal fun triggerSwipeGestureForTest(direction: SwipeGestureDirection) = handleSwipeGesture(direction)
    internal fun triggerClipboardCaptureForTest() = captureClipboardHistory()
    internal fun triggerClipboardToggleForTest() = handleClipboardToggle()
    internal fun triggerVoiceToggleForTest() = handleVoiceToggle()
    internal fun triggerLongPressAlternateForTest(baseKey: String, index: Int = 0) {
        val alt = KeyboardConstants.LONG_PRESS_ALTERNATES[baseKey.lowercase()]?.getOrNull(index) ?: return
        handleCharacterKey(alt, 0, 0, 10)
    }

    private fun handleVoiceToggle() {
        if (voiceListeningState) {
            stopVoiceRecognition()
            return
        }
        if (!isSafeClipboardEditor()) {
            showVoiceMessage(R.string.voice_input_unsupported_field)
            return
        }
        if (!settingsState.voiceInputEnabled) {
            showVoiceMessage(R.string.voice_input_enable_in_settings)
            openAppSettings()
            return
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            showVoiceMessage(R.string.voice_input_permission_required)
            openAppSettings()
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            showVoiceMessage(R.string.voice_input_unavailable)
            return
        }

        val recognizer = try {
            SpeechRecognizer.createSpeechRecognizer(this)
        } catch (_: Exception) {
            showVoiceMessage(R.string.voice_input_start_failed)
            return
        }
        speechRecognizer = recognizer
        voiceListeningState = true
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                if (speechRecognizer === recognizer) voiceListeningState = true
            }

            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() = Unit

            override fun onError(error: Int) {
                if (speechRecognizer !== recognizer) return
                speechRecognizer = null
                voiceListeningState = false
                try {
                    recognizer.destroy()
                } catch (_: Exception) {
                    // Ignore recognizer cleanup failures.
                }
                showVoiceMessage(
                    when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH,
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> R.string.voice_input_no_speech
                        SpeechRecognizer.ERROR_NETWORK,
                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT,
                        SpeechRecognizer.ERROR_SERVER -> R.string.voice_input_network_error
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> R.string.voice_input_permission_required
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> R.string.voice_input_busy
                        else -> R.string.voice_input_failed
                    },
                )
            }

            override fun onResults(results: Bundle?) {
                if (speechRecognizer !== recognizer) return
                speechRecognizer = null
                voiceListeningState = false
                try {
                    recognizer.destroy()
                } catch (_: Exception) {
                    // Ignore recognizer cleanup failures.
                }
                if (!settingsState.voiceInputEnabled || !isSafeClipboardEditor()) return
                val recognized = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (recognized.isEmpty()) {
                    showVoiceMessage(R.string.voice_input_no_speech)
                    return
                }
                val connection = activeConnection() ?: return
                clearComposing()
                triggerFeedback()
                connection.commitText(recognized, 1)
            }

            override fun onPartialResults(partialResults: Bundle?) = Unit
            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })

        val recognitionIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
            )
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE,
                if (arabicState) "ar" else "en-US",
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, if (arabicState) "ar" else "en-US")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, packageName)
        }
        try {
            recognizer.startListening(recognitionIntent)
        } catch (_: Exception) {
            stopVoiceRecognition()
            showVoiceMessage(R.string.voice_input_start_failed)
        }
    }

    private fun stopVoiceRecognition() {
        val recognizer = speechRecognizer
        speechRecognizer = null
        voiceListeningState = false
        if (recognizer != null) {
            try {
                recognizer.cancel()
            } catch (_: Exception) {
                // Ignore recognizer cancellation during IME lifecycle changes.
            }
            try {
                recognizer.destroy()
            } catch (_: Exception) {
                // Ignore recognizer cleanup failures.
            }
        }
    }

    private fun showVoiceMessage(messageRes: Int) {
        try {
            Toast.makeText(this, messageRes, Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
            // A toast failure must never affect text input.
        }
    }

    private fun startClipboardMonitoring() {
        stopClipboardMonitoring()
        if (!settingsState.clipboardHistoryEnabled || !isSafeClipboardEditor()) {
            clipboardHistoryState = emptyList()
            return
        }
        val manager = getSystemService(CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        clipboardManager = manager
        try {
            manager.addPrimaryClipChangedListener(clipboardListener)
            clipboardListenerRegistered = true
            clipboardHistoryState = clipboardHistoryRepository.getRecent()
            captureClipboardHistory()
        } catch (_: Exception) {
            clipboardListenerRegistered = false
        }
    }

    private fun stopClipboardMonitoring() {
        val manager = clipboardManager
        if (manager != null && clipboardListenerRegistered) {
            try {
                manager.removePrimaryClipChangedListener(clipboardListener)
            } catch (_: Exception) {
                // Listener removal is best effort during IME shutdown.
            }
        }
        clipboardListenerRegistered = false
        clipboardManager = null
    }

    private fun captureClipboardHistory() {
        if (!settingsState.clipboardHistoryEnabled || !isSafeClipboardEditor()) return
        val manager = clipboardManager ?: (getSystemService(CLIPBOARD_SERVICE) as? ClipboardManager)
            ?: return
        val clip = try {
            manager.primaryClip
        } catch (_: Exception) {
            null
        } ?: return
        if (clip.itemCount <= 0) return
        if (!clip.description.hasMimeType(ClipDescription.MIMETYPE_TEXT_PLAIN) &&
            !clip.description.hasMimeType(ClipDescription.MIMETYPE_TEXT_HTML)
        ) return
        val text = try {
            clip.getItemAt(0).coerceToText(this)?.toString()
        } catch (_: Exception) {
            null
        } ?: return
        if (clipboardHistoryRepository.add(text)) {
            clipboardHistoryState = clipboardHistoryRepository.getRecent()
        }
    }

    private fun isSafeClipboardEditor(): Boolean {
        val inputType = currentEditorInfo?.inputType ?: return false
        if ((inputType and InputType.TYPE_MASK_CLASS) != InputType.TYPE_CLASS_TEXT) return false
        val variation = inputType and InputType.TYPE_MASK_VARIATION
        return variation !in setOf(
            InputType.TYPE_TEXT_VARIATION_PASSWORD,
            InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,
            InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD,
            InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
            InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS,
            InputType.TYPE_TEXT_VARIATION_URI,
        )
    }

    private fun handleClipboardToggle() {
        if (!isSafeClipboardEditor()) return
        if (!settingsState.clipboardHistoryEnabled) {
            openAppSettings()
            return
        }
        clipboardModeState = !clipboardModeState
        if (clipboardModeState) {
            symbolsState = false
            emojiState = false
            clipboardHistoryState = clipboardHistoryRepository.getRecent()
        }
    }

    private fun handleClipboardEntryClick(entry: ClipboardHistoryEntry) {
        if (!settingsState.clipboardHistoryEnabled || !isSafeClipboardEditor()) return
        val connection = activeConnection() ?: return
        triggerFeedback()
        clearComposing()
        connection.commitText(entry.text, 1)
    }

    private fun handleClipboardEntryLongPress(entryId: Long) {
        if (!settingsState.clipboardHistoryEnabled || !isSafeClipboardEditor()) return
        clipboardHistoryRepository.delete(entryId)
        clipboardHistoryState = clipboardHistoryRepository.getRecent()
    }

    private fun openAppSettings() = openAppPage(PageId.SETTINGS)

    private fun openAppPage(page: PageId) {
        try {
            requestHideSelf(0)
            startActivity(
                Intent(this, MainActivity::class.java).apply {
                    addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TOP or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP,
                    )
                    putExtra(MainActivity.EXTRA_OPEN_PAGE, page.route)
                },
            )
        } catch (_: Exception) {
            // Ignore host restrictions; do not crash the active IME.
        }
    }

    private fun handleSwipeGesture(direction: SwipeGestureDirection) {
        when (settingsState.swipeGestures.actionFor(direction)) {
            SwipeGestureAction.NONE -> Unit
            SwipeGestureAction.DELETE_WORD -> deleteWordBeforeCursor()
            SwipeGestureAction.OPEN_SETTINGS -> {
                openAppSettings()
            }
            SwipeGestureAction.HIDE_KEYBOARD -> requestHideSelf(0)
            SwipeGestureAction.PASTE_FROM_CLIPBOARD -> pasteClipboardText()
            SwipeGestureAction.ACCEPT_SUGGESTION -> candidatesState.firstOrNull()?.let(::handleCandidateCommit)
            SwipeGestureAction.NEXT_LANGUAGE,
            SwipeGestureAction.PREVIOUS_LANGUAGE -> handleLanguageToggle()
            SwipeGestureAction.MOVE_CURSOR_RIGHT -> sendDownUpKeyEvents(KeyEvent.KEYCODE_DPAD_RIGHT)
            SwipeGestureAction.MOVE_CURSOR_LEFT -> sendDownUpKeyEvents(KeyEvent.KEYCODE_DPAD_LEFT)
            SwipeGestureAction.MOVE_CURSOR_UP -> sendDownUpKeyEvents(KeyEvent.KEYCODE_DPAD_UP)
            SwipeGestureAction.MOVE_CURSOR_DOWN -> sendDownUpKeyEvents(KeyEvent.KEYCODE_DPAD_DOWN)
            SwipeGestureAction.TOGGLE_SYMBOLS -> handleSymbolsToggle()
            SwipeGestureAction.TOGGLE_CAPS_LOCK -> {
                triggerFeedback()
                shiftedState = !shiftedState
            }
            SwipeGestureAction.START_VOICE -> handleVoiceToggle()
        }
    }

    private fun deleteWordBeforeCursor() {
        val connection = activeConnection() ?: return
        val beforeCursor = connection.getTextBeforeCursor(512, 0)?.toString().orEmpty()
        if (beforeCursor.isEmpty()) return
        var end = beforeCursor.length
        while (end > 0) {
            val cp = Character.codePointBefore(beforeCursor, end)
            if (!Character.isWhitespace(cp)) break
            end -= Character.charCount(cp)
        }
        var start = end
        while (start > 0) {
            val cp = Character.codePointBefore(beforeCursor, start)
            if (Character.isWhitespace(cp)) break
            start -= Character.charCount(cp)
        }
        val deleteCount = beforeCursor.length - start
        if (deleteCount > 0) {
            triggerFeedback()
            connection.beginBatchEdit()
            try {
                connection.deleteSurroundingText(deleteCount, 0)
            } finally {
                connection.endBatchEdit()
            }
        }
        clearComposing()
    }

    private fun pasteClipboardText() {
        val connection = activeConnection() ?: return
        if (!isSafeClipboardEditor()) return
        val clipboard = getSystemService(CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        val clip = clipboard.primaryClip ?: return
        if (clip.itemCount <= 0) return
        val value = try {
            clip.getItemAt(0).coerceToText(this)?.toString()
        } catch (_: Exception) {
            null
        } ?: return
        if (value.isEmpty()) return
        triggerFeedback()
        clearComposing()
        connection.commitText(value, 1)
    }

    private fun handleSymbolsToggle() {
        triggerFeedback()
        symbolsState = !symbolsState
        symbolPageState = 0
        emojiState = false
        clipboardModeState = false
        shiftedState = false
        clearComposing()
    }

    private fun handleSymbolsPageToggle() {
        if (!symbolsState) return
        triggerFeedback()
        symbolPageState = if (symbolPageState == 0) 1 else 0
        clearComposing()
    }

    private fun handleEmojiToggle() {
        triggerFeedback()
        emojiState = !emojiState
        symbolsState = false
        symbolPageState = 0
        clipboardModeState = false
        shiftedState = false
        clearComposing()
    }

    private fun handleEmojiCategoryChange(index: Int) {
        if (index in KeyboardConstants.EMOJI_CATEGORIES.indices) {
            emojiCategoryState = index
        }
    }

    private fun handleEmojiClick(value: String) {
        if (value !in KeyboardConstants.EMOJI_CATEGORIES.flatMap { it.allEmojis }) return
        val ic = activeConnection() ?: return
        triggerFeedback()
        clearComposing()
        candidatesState = emptyList()
        ic.commitText(value, 1)
    }

    private fun triggerFeedback() {
        keyFeedback.trigger(
            soundEnabled = settingsState.soundEnabled,
            vibrationEnabled = settingsState.vibrationEnabled,
            volume = settingsState.soundVolume,
        )
    }

    private fun clearComposing() {
        typedWord = ""
        typedCodes = emptyList()
        candidatesState = emptyList()
    }

    private fun canApplyTextFormatting(): Boolean {
        val info = currentEditorInfo ?: return false
        val inputType = info.inputType
        if ((inputType and InputType.TYPE_MASK_CLASS) != InputType.TYPE_CLASS_TEXT) return false
        val variation = inputType and InputType.TYPE_MASK_VARIATION
        return variation !in setOf(
            InputType.TYPE_TEXT_VARIATION_PASSWORD,
            InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,
            InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD,
            InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
            InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS,
            InputType.TYPE_TEXT_VARIATION_URI,
            InputType.TYPE_TEXT_VARIATION_FILTER,
        )
    }

    private fun refreshAutoCapitalization() {
        if (!settingsState.autoCapitalizationEnabled || arabicState || symbolsState || emojiState ||
            !canApplyTextFormatting()
        ) return
        val beforeCursor = activeConnection()?.getTextBeforeCursor(256, 0)?.toString() ?: return
        shiftedState = TypingBehavior.shouldAutoCapitalize(beforeCursor)
    }

    private fun handleDiacriticKey(value: String) {
        if (KeyboardConstants.ARABIC_DIACRITICS.none { it.output == value }) return
        if (!arabicState || symbolsState || emojiState || !canApplyTextFormatting()) return
        val connection = activeConnection() ?: return
        triggerFeedback()
        if (connection.commitText(value, 1)) {
            clearComposing()
            lastSpaceKeyTimeMillis = 0L
        }
    }

    private fun shouldShowSuggestionsForEditor(): Boolean {
        if (!settingsState.suggestionsEnabled) return false
        val info = currentEditorInfo ?: return true
        val inputType = info.inputType
        if ((inputType and InputType.TYPE_MASK_CLASS) != InputType.TYPE_CLASS_TEXT) return false
        if ((inputType and InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS) != 0) return false
        if ((inputType and InputType.TYPE_TEXT_FLAG_AUTO_COMPLETE) != 0) return false

        val variation = inputType and InputType.TYPE_MASK_VARIATION
        return variation !in setOf(
            InputType.TYPE_TEXT_VARIATION_PASSWORD,
            InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,
            InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD,
            InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
            InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS,
            InputType.TYPE_TEXT_VARIATION_URI,
            InputType.TYPE_TEXT_VARIATION_FILTER,
        )
    }

    private fun shouldExpandAutoTextForEditor(): Boolean {
        val info = currentEditorInfo ?: return true
        val inputType = info.inputType
        if ((inputType and InputType.TYPE_MASK_CLASS) != InputType.TYPE_CLASS_TEXT) return false
        if ((inputType and InputType.TYPE_MASK_VARIATION) != InputType.TYPE_TEXT_VARIATION_NORMAL) return false
        if ((inputType and InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS) != 0) return false
        if ((inputType and InputType.TYPE_TEXT_FLAG_AUTO_COMPLETE) != 0) return false
        return (info.imeOptions and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING) == 0
    }

    private fun refreshSuggestions() {
        if (!shouldShowSuggestionsForEditor() || typedWord.isEmpty()) {
            candidatesState = emptyList()
        } else if (arabicState) {
            candidatesState = if (arabicDictionaryReadyState) {
                arabicDictionary.getSuggestions(typedWord)
            } else {
                emptyList()
            }
        } else {
            candidatesState = if (dictReadyState) {
                dictionaryEngine.getSuggestions(typedWord, typedCodes)
            } else {
                emptyList()
            }
        }
    }

    private fun handleDecoratePreviousWord() {
        val info = currentEditorInfo
        val inputType = info?.inputType ?: run {
            showDecorationMessage("لا يمكن تطبيق الزخرفة في هذا الحقل.")
            return
        }
        if ((inputType and InputType.TYPE_MASK_CLASS) != InputType.TYPE_CLASS_TEXT) {
            showDecorationMessage("الزخرفة متاحة في حقول النص العادية فقط.")
            return
        }
        val variation = inputType and InputType.TYPE_MASK_VARIATION
        if (variation in setOf(
                InputType.TYPE_TEXT_VARIATION_PASSWORD,
                InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,
                InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD,
                InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
                InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS,
                InputType.TYPE_TEXT_VARIATION_URI,
                InputType.TYPE_TEXT_VARIATION_FILTER,
            )
        ) {
            showDecorationMessage("لن تُستخدم الزخرفة في الحقول الحساسة.")
            return
        }

        val connection = activeConnection() ?: return
        val selectedText = connection.getSelectedText(0)?.toString()
        val hasSelection = !selectedText.isNullOrEmpty()
        val beforeCursor = if (hasSelection) "" else {
            connection.getTextBeforeCursor(1024, 0)?.toString().orEmpty()
        }
        val word = selectedText ?: Regex("[\\p{L}\\p{M}\\p{N}]+$").find(beforeCursor)?.value
        if (word.isNullOrBlank()) {
            showDecorationMessage("حدد نصاً أو ضع المؤشر بعد الكلمة التي تريد زخرفتها.")
            return
        }

        val preferences = DecorationPreferences(applicationContext)
        val enabledIds = preferences.enabledOptionIds()
        val selectedId = preferences.selectedOptionId()
        val option = ArabicTextDecorations.options.firstOrNull {
            it.id == selectedId && it.id in enabledIds
        } ?: ArabicTextDecorations.options.firstOrNull { it.id in enabledIds }
        if (option == null) {
            showDecorationMessage("فعّل نمط زخرفة واحداً على الأقل من صفحة الزخرفة.")
            return
        }

        val decorated = option.apply(word)
        var replaced = false
        connection.beginBatchEdit()
        try {
            if (hasSelection) {
                replaced = connection.commitText(decorated, 1)
            } else if (connection.deleteSurroundingText(word.length, 0)) {
                replaced = connection.commitText(decorated, 1)
                if (!replaced) connection.commitText(word, 1)
            }
        } finally {
            connection.endBatchEdit()
        }

        if (replaced) {
            clearComposing()
            triggerFeedback()
            showDecorationMessage(
                if (hasSelection) "تم تطبيق الزخرفة على النص المحدد." else "تم تطبيق الزخرفة على الكلمة الأخيرة.",
            )
        } else {
            showDecorationMessage("تعذر تطبيق الزخرفة؛ لم يتغير النص.")
        }
    }

    private fun showDecorationMessage(message: String) {
        try {
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
            // A notification failure must never affect text input.
        }
    }

    private fun handleCharacterKey(output: String, rowIndex: Int, keyIndex: Int, rowCount: Int) {
        triggerFeedback()
        val ic = activeConnection() ?: return
        ic.commitText(output, 1)

        lastSpaceKeyTimeMillis = 0L
        val isArabicLetter = arabicState && !symbolsState && output.isNotEmpty() &&
            output.all(ArabicFrequencyDictionary::isArabicLetter)
        val isLatinLetter = output.length == 1 && output[0].isLetter() && output[0].code in 65..122
        if (!arabicState && !symbolsState && settingsState.autoCapitalizationEnabled &&
            canApplyTextFormatting()
        ) {
            when {
                isLatinLetter -> shiftedState = false
                output in setOf(".", "!", "?", "؟", "\n") -> shiftedState = true
            }
        }
        if (isArabicLetter && shouldShowSuggestionsForEditor()) {
            typedWord += output
            typedCodes = emptyList()
            refreshSuggestions()
        } else if (isLatinLetter && shouldShowSuggestionsForEditor() && !arabicState && !symbolsState) {
            val lowerCode = output[0].lowercaseChar().code
            val layout = proximityLayout
            val alternatives = if (layout != null && boardSizeState.width > 0) {
                val safeKeyHeightDp = settingsState.keyHeightDp.coerceIn(40, 60)
                val hPad = 4
                val vPad = 8
                val hGap = 3
                val vGap = 5
                val candidateHeight = 36
                val rowOffset = if (settingsState.numberRowEnabled) 1 else 0
                val usableWidth = (boardSizeState.width - 2 * hPad - (rowCount - 1) * hGap)
                    .coerceAtLeast(rowCount)
                val keyWidth = (usableWidth / rowCount).coerceAtLeast(1)
                val x = hPad + keyIndex * (keyWidth + hGap) + keyWidth / 2
                val y = vPad + candidateHeight + vGap +
                    (rowIndex + rowOffset) * (safeKeyHeightDp + vGap) + safeKeyHeightDp / 2
                layout.proximityCodesAt(x, y, lowerCode)
            } else {
                listOf(lowerCode)
            }
            typedWord += output
            typedCodes = typedCodes + listOf(alternatives)
            refreshSuggestions()
        } else {
            clearComposing()
        }
    }

    private fun handleSwipeWord(word: String) {
        val normalized = word.lowercase()
        if (!settingsState.swipeTypingEnabled || arabicState || symbolsState ||
            normalized.length !in 3..32 || normalized.any { it !in 'a'..'z' } ||
            !shouldShowSuggestionsForEditor()
        ) return
        val ic = activeConnection() ?: return
        triggerFeedback()
        if (!ic.commitText(normalized, 1)) {
            clearComposing()
            return
        }
        typedWord = normalized
        typedCodes = normalized.map { listOf(it.code) }
        refreshSuggestions()
    }

    private fun handleSpaceKey() {
        triggerFeedback()
        val ic = activeConnection() ?: return
        val beforeCursor = ic.getTextBeforeCursor(256, 0)?.toString().orEmpty()
        val hasSelection = !ic.getSelectedText(0).isNullOrEmpty()
        val shortcut = Regex("\\S+$").find(beforeCursor)?.value.orEmpty()
        val expansion = if (!hasSelection && shortcut.isNotEmpty() && shouldExpandAutoTextForEditor()) {
            autotextRepository.findExpansion(shortcut)
        } else {
            null
        }

        val now = android.os.SystemClock.elapsedRealtime()
        val convertToPeriod = expansion == null && TypingBehavior.shouldConvertDoubleSpaceToPeriod(
            beforeCursor = beforeCursor,
            lastSpaceAtMillis = lastSpaceKeyTimeMillis,
            nowMillis = now,
            enabled = settingsState.doubleSpacePeriodEnabled,
            hasSelection = hasSelection,
        )

        val updatedBeforeSpace = when {
            expansion != null -> {
                ic.beginBatchEdit()
                try {
                    ic.deleteSurroundingText(shortcut.length, 0)
                    ic.commitText("$expansion ", 1)
                } finally {
                    ic.endBatchEdit()
                }
                beforeCursor.dropLast(shortcut.length) + expansion
            }
            convertToPeriod -> {
                var converted = false
                ic.beginBatchEdit()
                try {
                    converted = ic.deleteSurroundingText(1, 0)
                    if (converted) {
                        ic.commitText(". ", 1)
                    } else {
                        ic.commitText(" ", 1)
                    }
                } finally {
                    ic.endBatchEdit()
                }
                if (converted) beforeCursor.dropLast(1) + ". " else beforeCursor
            }
            else -> {
                ic.commitText(" ", 1)
                beforeCursor
            }
        }
        lastSpaceKeyTimeMillis = if (expansion == null && !hasSelection && !convertToPeriod) now else 0L

        val previousWord = Regex("[A-Za-z]+$").find(updatedBeforeSpace.trimEnd())?.value.orEmpty()
        typedWord = ""
        typedCodes = emptyList()
        candidatesState = if (!arabicState && shouldShowSuggestionsForEditor() && previousWord.isNotEmpty() && dictReadyState) {
            dictionaryEngine.getBigrams(previousWord)
        } else {
            emptyList()
        }
    }

    private fun handleCandidateCommit(candidate: String) {
        triggerFeedback()
        if (!shouldShowSuggestionsForEditor()) {
            clearComposing()
            return
        }
        val ic = activeConnection() ?: return
        ic.beginBatchEdit()
        try {
            if (typedWord.isNotEmpty()) {
                val hasSelection = !ic.getSelectedText(0).isNullOrEmpty()
                val beforeCursor = ic.getTextBeforeCursor(typedWord.length, 0)?.toString().orEmpty()
                if (hasSelection || beforeCursor != typedWord) {
                    clearComposing()
                    return
                }
                ic.deleteSurroundingText(typedWord.length, 0)
                ic.commitText(candidate, 1)
            } else {
                ic.commitText("$candidate ", 1)
            }
        } finally {
            ic.endBatchEdit()
        }

        typedWord = ""
        typedCodes = emptyList()
        candidatesState = if (!arabicState && shouldShowSuggestionsForEditor() && dictReadyState) {
            dictionaryEngine.getBigrams(candidate)
        } else {
            emptyList()
        }
    }

    private fun handleDeleteKey() {
        triggerFeedback()
        val ic = activeConnection() ?: return
        val hasSelection = !ic.getSelectedText(0).isNullOrEmpty()
        val composingMatchesCursor = typedWord.isNotEmpty() &&
            !hasSelection &&
            ic.getTextBeforeCursor(typedWord.length, 0)?.toString() == typedWord

        deleteLastCodePoint(ic)

        if (composingMatchesCursor) {
            val lastCodePoint = Character.codePointBefore(typedWord, typedWord.length)
            typedWord = typedWord.dropLast(Character.charCount(lastCodePoint))
            if (arabicState) {
                typedCodes = emptyList()
            } else {
                typedCodes = typedCodes.dropLast(1)
            }
            refreshSuggestions()
        } else {
            clearComposing()
        }
        lastSpaceKeyTimeMillis = 0L
        refreshAutoCapitalization()
    }

    private fun deleteLastCodePoint(ic: InputConnection) {
        val selected = ic.getSelectedText(0)
        if (!selected.isNullOrEmpty()) {
            ic.commitText("", 1)
            return
        }
        val before = ic.getTextBeforeCursor(2, 0)?.toString()
        if (!before.isNullOrEmpty()) {
            val cp = Character.codePointBefore(before, before.length)
            ic.deleteSurroundingText(Character.charCount(cp), 0)
        } else {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
        }
    }

    private fun handleEnterKey() {
        triggerFeedback()
        val ic = activeConnection() ?: return
        clearComposing()
        val info = currentEditorInfo
        val actionId = info?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_NONE
        val noEnterAction = info != null && (info.imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0
        val canPerformAction = !noEnterAction && actionId != EditorInfo.IME_ACTION_NONE &&
            actionId != EditorInfo.IME_ACTION_UNSPECIFIED

        if (canPerformAction) {
            if (!ic.performEditorAction(actionId)) {
                sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER)
            }
        } else {
            ic.commitText("\n", 1)
            if (!arabicState && settingsState.autoCapitalizationEnabled && canApplyTextFormatting()) {
                shiftedState = true
            }
        }
    }

    private fun handleLanguageToggle() {
        triggerFeedback()
        val nextArabic = !arabicState
        arabicState = nextArabic
        symbolsState = false
        emojiState = false
        emojiCategoryState = 0
        clipboardModeState = false
        shiftedState = false
        clearComposing()
        val nextSettings = settingsState.copy(arabic = nextArabic)
        settingsState = nextSettings
        settingsStore.saveKeyboardSettings(nextSettings)
        lastSpaceKeyTimeMillis = 0L
        refreshAutoCapitalization()
    }

    private fun buildProximity(
        width: Int,
        height: Int,
        arabic: Boolean,
        symbols: Boolean,
        keyHeightDp: Int,
        numberRowEnabled: Boolean,
    ): LatinImeProximityLayout? {
        if (width <= 0 || height <= 0 || arabic || symbols) return null
        val safeKeyHeightDp = keyHeightDp.coerceIn(40, 60)
        val hPad = 4
        val vPad = 8
        val hGap = 3
        val vGap = 5
        val candidateHeight = 36
        val rowOffset = if (numberRowEnabled) 1 else 0
        val positions = mutableListOf<LatinImeKeyPosition>()

        KeyboardConstants.ENGLISH_ROWS.forEachIndexed { rowIndex, row ->
            val usableWidth = (width - 2 * hPad - (row.size - 1) * hGap).coerceAtLeast(row.size)
            val keyWidth = (usableWidth / row.size).coerceAtLeast(1)
            row.forEachIndexed { keyIndex, letter ->
                positions.add(
                    LatinImeKeyPosition(
                        charCode = letter[0].code,
                        centerX = hPad + keyIndex * (keyWidth + hGap) + keyWidth / 2,
                        centerY = vPad + candidateHeight + vGap +
                            (rowIndex + rowOffset) * (safeKeyHeightDp + vGap) +
                            safeKeyHeightDp / 2,
                        width = keyWidth,
                        height = safeKeyHeightDp,
                    ),
                )
            }
        }
        return buildLatinImeProximityLayout(width, height, positions)
    }
}
