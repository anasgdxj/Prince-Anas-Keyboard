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
                KeyboardSurface(
                    initialArabic = keyboardPreferences.getBoolean("arabic", true),
                    candidates = candidatesState,
                    onCandidateCommit = { candidate ->
                        // The cursor is already after the separator inserted by the space key.
                        // Insert the next word and its trailing separator without deleting that gap.
                        currentInputConnection?.commitText("$candidate ", 1)
                        candidatesState = emptyList()
                    },
                    onLanguageChange = { arabic ->
                        keyboardPreferences.edit().putBoolean("arabic", arabic).apply()
                        candidatesState = emptyList()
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
                            val suggestions = if (engines.isNotEmpty() && previousWord.isNotEmpty()) {
                                engines
                                    .flatMap { engine ->
                                        runCatching { engine.getBigrams(previousWord) }
                                            .getOrDefault(emptyList())
                                    }
                                    .groupBy(LatinImeCandidate::text)
                                    .map { (_, matches) -> matches.maxByOrNull(LatinImeCandidate::frequency)!! }
                                    .sortedByDescending(LatinImeCandidate::frequency)
                                    .take(5)
                                    .map(LatinImeCandidate::text)
                            } else {
                                emptyList()
                            }
                            connection?.commitText(text, 1)
                            candidatesState = suggestions
                        } else {
                            connection?.commitText(text, 1)
                            candidatesState = emptyList()
                        }
                    },
                    onDelete = {
                        currentInputConnection?.deleteSurroundingTextInCodePoints(1, 0)
                        candidatesState = emptyList()
                    },
                    onEnter = {
                        if (!sendDefaultEditorAction(true)) {
                            currentInputConnection?.commitText("\n", 1)
                        }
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
