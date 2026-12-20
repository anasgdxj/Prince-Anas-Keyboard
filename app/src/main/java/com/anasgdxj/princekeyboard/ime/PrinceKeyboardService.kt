package com.anasgdxj.princekeyboard.ime

import android.inputmethodservice.InputMethodService
import android.view.View
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import com.anasgdxj.princekeyboard.engine.LatinImeCandidate
import com.anasgdxj.princekeyboard.engine.LatinImeProximityLayout
import com.anasgdxj.princekeyboard.engine.LegacyLatinImeDictionaryAssets
import com.anasgdxj.princekeyboard.engine.LegacyLatinImeEngine
import com.anasgdxj.princekeyboard.ui.KeyboardSurface

class PrinceKeyboardService : InputMethodService() {
    private var dictionaryEngines: List<LegacyLatinImeEngine> = emptyList()

    override fun onCreateInputView(): View {
        val keyboardPreferences = getSharedPreferences("keyboard_settings", MODE_PRIVATE)
        val engines = ensureDictionaryEngines()

        return ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent {
                var candidatesState by remember { mutableStateOf(emptyList<String>()) }
                val typedCodes = remember { mutableListOf<IntArray>() }
                val typedX = remember { mutableListOf<Int>() }
                val typedY = remember { mutableListOf<Int>() }

                fun clearComposingState() {
                    typedCodes.clear()
                    typedX.clear()
                    typedY.clear()
                }

                fun updateTypedSuggestions(): List<String> {
                    if (typedCodes.isEmpty()) return emptyList()
                    val codes = typedCodes.map(IntArray::copyOf)
                    val x = typedX.toIntArray()
                    val y = typedY.toIntArray()
                    return engines
                        .flatMap { engine ->
                            runCatching { engine.getSuggestions(codes, x, y) }
                                .getOrDefault(emptyList())
                        }
                        .filter { it.text.isNotBlank() }
                        .distinctBy { it.text.lowercase() }
                        .sortedByDescending(LatinImeCandidate::frequency)
                        .take(5)
                        .map(LatinImeCandidate::text)
                }

                KeyboardSurface(
                    initialArabic = keyboardPreferences.getBoolean("arabic", true),
                    candidates = candidatesState,
                    onCandidateCommit = { candidate ->
                        val connection = currentInputConnection
                        if (typedCodes.isNotEmpty()) {
                            connection?.deleteSurroundingTextInCodePoints(typedCodes.size, 0)
                            connection?.commitText(candidate, 1)
                        } else {
                            connection?.commitText("$candidate ", 1)
                        }
                        clearComposingState()
                        candidatesState = emptyList()
                    },
                    onLanguageChange = { arabic ->
                        keyboardPreferences.edit().putBoolean("arabic", arabic).apply()
                        clearComposingState()
                        candidatesState = emptyList()
                    },
                    onProximityLayout = { layout: LatinImeProximityLayout? ->
                        if (layout == null) {
                            engines.forEach { engine ->
                                runCatching { engine.close() }
                            }
                            return@KeyboardSurface
                        }
                        engines.forEach { engine ->
                            runCatching { engine.configureProximity(layout) }
                        }
                    },
                    onCharacterCommit = { text, x, y ->
                        val connection = currentInputConnection
                        val character = text.singleOrNull()
                        if (character != null && character in 'a'..'z' || character != null && character in 'A'..'Z') {
                            val layout = getActiveProximityLayout()
                            if (layout != null) {
                                val primaryCode = character.lowercaseChar().code
                                typedCodes.add(layout.proximityCodesAt(x, y, primaryCode))
                                typedX.add(x)
                                typedY.add(y)
                                connection?.commitText(text, 1)
                                candidatesState = updateTypedSuggestions()
                            } else {
                                connection?.commitText(text, 1)
                                clearComposingState()
                                candidatesState = emptyList()
                            }
                        } else {
                            connection?.commitText(text, 1)
                            clearComposingState()
                            candidatesState = emptyList()
                        }
                    },
                    onCommit = { text ->
                        val connection = currentInputConnection
                        if (text == " ") {
                            val previousWord = connection
                                ?.getTextBeforeCursor(128, 0)
                                ?.toString()
                                ?.trimEnd()
                                ?.takeLastWhile { it in 'A'..'Z' || it in 'a'..'z' }
                                .orEmpty()
                            val nextWords = if (previousWord.isNotEmpty()) {
                                engines.flatMap { engine ->
                                    runCatching { engine.getBigrams(previousWord) }
                                        .getOrDefault(emptyList())
                                }
                                    .filter { it.text.isNotBlank() }
                                    .distinctBy { it.text.lowercase() }
                                    .sortedByDescending(LatinImeCandidate::frequency)
                                    .take(5)
                                    .map(LatinImeCandidate::text)
                            } else {
                                emptyList()
                            }
                            connection?.commitText(text, 1)
                            clearComposingState()
                            candidatesState = nextWords
                        } else {
                            connection?.commitText(text, 1)
                            clearComposingState()
                            candidatesState = emptyList()
                        }
                    },
                    onDelete = {
                        currentInputConnection?.deleteSurroundingTextInCodePoints(1, 0)
                        if (typedCodes.isNotEmpty()) {
                            typedCodes.removeAt(typedCodes.lastIndex)
                            typedX.removeAt(typedX.lastIndex)
                            typedY.removeAt(typedY.lastIndex)
                            candidatesState = updateTypedSuggestions()
                        } else {
                            candidatesState = emptyList()
                        }
                    },
                    onEnter = {
                        if (!sendDefaultEditorAction(true)) {
                            currentInputConnection?.commitText("\n", 1)
                        }
                        clearComposingState()
                        candidatesState = emptyList()
                    }
                )
            }
        }
    }

    override fun onDestroy() {
        dictionaryEngines.forEach { engine -> engine.close() }
        dictionaryEngines = emptyList()
        super.onDestroy()
    }

    private fun getActiveProximityLayout(): LatinImeProximityLayout? = activeProximityLayout

    private var activeProximityLayout: LatinImeProximityLayout? = null

    private fun ensureDictionaryEngines(): List<LegacyLatinImeEngine> {
        if (dictionaryEngines.isNotEmpty()) return dictionaryEngines

        val engines = runCatching {
            val files = LegacyLatinImeDictionaryAssets.install(this)
            listOf(files.primary, files.secondary).mapNotNull { file ->
                val engine = LegacyLatinImeEngine()
                val opened = runCatching { engine.openDictionary(file) }.getOrDefault(false)
                if (opened) engine else {
                    engine.close()
                    null
                }
            }
        }.getOrDefault(emptyList())

        dictionaryEngines = engines
        return engines
    }
}