package com.anasgdxj.princekeyboard.ime

import android.inputmethodservice.InputMethodService
import android.media.AudioManager
import android.view.View
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import com.anasgdxj.princekeyboard.data.AutotextRepository
import com.anasgdxj.princekeyboard.engine.LatinImeCandidate
import com.anasgdxj.princekeyboard.engine.LatinImeProximityLayout
import com.anasgdxj.princekeyboard.engine.LegacyLatinImeDictionaryAssets
import com.anasgdxj.princekeyboard.engine.LegacyLatinImeEngine
import com.anasgdxj.princekeyboard.ui.KeyboardSurface

class PrinceKeyboardService : InputMethodService() {
    private var dictionaryEngines: List<LegacyLatinImeEngine> = emptyList()
    private var activeProximityLayout: LatinImeProximityLayout? = null
    private val autotextRepository by lazy(LazyThreadSafetyMode.NONE) { AutotextRepository(this) }

    override fun onCreateInputView(): View {
        val preferences = getSharedPreferences("keyboard_settings", MODE_PRIVATE)
        val engines = ensureDictionaryEngines()
        val audioManager = getSystemService(AudioManager::class.java)

        return ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent {
                var candidatesState by remember { mutableStateOf(emptyList<String>()) }
                val typedCodes = remember { mutableListOf<IntArray>() }
                val typedX = remember { mutableListOf<Int>() }
                val typedY = remember { mutableListOf<Int>() }
                val suggestionsEnabled = preferences.getBoolean("suggestions_enabled", true)
                val soundEnabled = preferences.getBoolean("sound_enabled", false)

                fun playKeySound() {
                    if (soundEnabled) {
                        runCatching { audioManager?.playSoundEffect(AudioManager.FX_KEY_CLICK) }
                    }
                }

                fun clearTypedState() {
                    typedCodes.clear()
                    typedX.clear()
                    typedY.clear()
                }

                fun updateTypedSuggestions(): List<String> {
                    if (!suggestionsEnabled || typedCodes.isEmpty()) return emptyList()
                    val codeSnapshot = typedCodes.map { it.copyOf() }
                    val xSnapshot = typedX.toIntArray()
                    val ySnapshot = typedY.toIntArray()
                    return engines.flatMap { engine ->
                        runCatching { engine.getSuggestions(codeSnapshot, xSnapshot, ySnapshot) }
                            .getOrDefault(emptyList())
                    }.filter { it.text.isNotBlank() }
                        .distinctBy { it.text.lowercase() }
                        .sortedByDescending(LatinImeCandidate::frequency)
                        .take(5)
                        .map(LatinImeCandidate::text)
                }

                KeyboardSurface(
                    initialArabic = preferences.getBoolean("arabic", true),
                    candidates = candidatesState,
                    themeId = preferences.getString("keyboard_theme", "midnight") ?: "midnight",
                    keyHeightDp = preferences.getFloat("key_height_dp", 47f).coerceIn(40f, 60f),
                    numberRowEnabled = preferences.getBoolean("number_row_enabled", false),
                    hapticsEnabled = preferences.getBoolean("vibration_enabled", false),
                    onCandidateCommit = { candidate ->
                        playKeySound()
                        val connection = currentInputConnection
                        if (typedCodes.isNotEmpty()) {
                            connection?.deleteSurroundingTextInCodePoints(typedCodes.size, 0)
                            connection?.commitText(candidate, 1)
                        } else {
                            connection?.commitText("$candidate ", 1)
                        }
                        clearTypedState()
                        candidatesState = emptyList()
                    },
                    onLanguageChange = { arabic ->
                        preferences.edit().putBoolean("arabic", arabic).apply()
                        clearTypedState()
                        candidatesState = emptyList()
                    },
                    onProximityLayout = { layout ->
                        activeProximityLayout = layout
                        if (layout != null) {
                            engines.forEach { engine -> runCatching { engine.configureProximity(layout) } }
                        }
                    },
                    onCharacterCommit = { text, x, y ->
                        playKeySound()
                        val character = text.singleOrNull()
                        val isLatinLetter = character?.let { it in 'a'..'z' || it in 'A'..'Z' } == true
                        val connection = currentInputConnection
                        if (isLatinLetter && suggestionsEnabled) {
                            val layout = activeProximityLayout
                            if (layout != null) {
                                typedCodes.add(layout.proximityCodesAt(x, y, character!!.lowercaseChar().code))
                                typedX.add(x)
                                typedY.add(y)
                                connection?.commitText(text, 1)
                                candidatesState = updateTypedSuggestions()
                            } else {
                                connection?.commitText(text, 1)
                                clearTypedState()
                                candidatesState = emptyList()
                            }
                        } else {
                            connection?.commitText(text, 1)
                            clearTypedState()
                            candidatesState = emptyList()
                        }
                    },
                    onCommit = { text ->
                        playKeySound()
                        val connection = currentInputConnection
                        if (text == " ") {
                            val beforeCursor = connection?.getTextBeforeCursor(256, 0)?.toString().orEmpty()
                            val shortcut = beforeCursor.takeLastWhile { !it.isWhitespace() }
                            val expansion = if (shortcut.isNotEmpty()) {
                                runCatching { autotextRepository.findExpansion(shortcut) }.getOrNull()
                            } else null

                            var textBeforeSpace = beforeCursor
                            if (!expansion.isNullOrEmpty()) {
                                val codePoints = shortcut.codePointCount(0, shortcut.length)
                                connection?.deleteSurroundingTextInCodePoints(codePoints, 0)
                                connection?.commitText(expansion, 1)
                                textBeforeSpace = beforeCursor.dropLast(shortcut.length) + expansion
                            }

                            val previousWord = textBeforeSpace.trimEnd()
                                .takeLastWhile { it in 'A'..'Z' || it in 'a'..'z' }
                            val nextWords = if (suggestionsEnabled && previousWord.isNotEmpty()) {
                                engines.flatMap { engine ->
                                    runCatching { engine.getBigrams(previousWord) }
                                        .getOrDefault(emptyList())
                                }.filter { it.text.isNotBlank() }
                                    .distinctBy { it.text.lowercase() }
                                    .sortedByDescending(LatinImeCandidate::frequency)
                                    .take(5)
                                    .map(LatinImeCandidate::text)
                            } else emptyList()

                            connection?.commitText(text, 1)
                            clearTypedState()
                            candidatesState = nextWords
                        } else {
                            connection?.commitText(text, 1)
                            clearTypedState()
                            candidatesState = emptyList()
                        }
                    },
                    onDelete = {
                        playKeySound()
                        currentInputConnection?.deleteSurroundingTextInCodePoints(1, 0)
                        if (typedCodes.isNotEmpty()) {
                            typedCodes.removeAt(typedCodes.lastIndex)
                            typedX.removeAt(typedX.lastIndex)
                            typedY.removeAt(typedY.lastIndex)
                            candidatesState = updateTypedSuggestions()
                        } else candidatesState = emptyList()
                    },
                    onEnter = {
                        playKeySound()
                        if (!sendDefaultEditorAction(true)) currentInputConnection?.commitText("\n", 1)
                        clearTypedState()
                        candidatesState = emptyList()
                    }
                )
            }
        }
    }

    override fun onDestroy() {
        activeProximityLayout = null
        dictionaryEngines.forEach { it.close() }
        dictionaryEngines = emptyList()
        super.onDestroy()
    }

    private fun ensureDictionaryEngines(): List<LegacyLatinImeEngine> {
        if (dictionaryEngines.isNotEmpty()) return dictionaryEngines
        val loaded = runCatching {
            val files = LegacyLatinImeDictionaryAssets.install(this)
            listOf(files.primary, files.secondary).mapNotNull { file ->
                val engine = LegacyLatinImeEngine()
                if (runCatching { engine.openDictionary(file) }.getOrDefault(false)) engine
                else {
                    engine.close()
                    null
                }
            }
        }.getOrDefault(emptyList())
        dictionaryEngines = loaded
        return loaded
    }
}
