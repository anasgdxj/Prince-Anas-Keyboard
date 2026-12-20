package com.anasgdxj.princekeyboard.ime

import android.inputmethodservice.InputMethodService
import android.view.View
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import com.anasgdxj.princekeyboard.engine.LegacyLatinImeDictionaryAssets
import com.anasgdxj.princekeyboard.engine.LegacyLatinImeEngine
import com.anasgdxj.princekeyboard.ui.KeyboardSurface

class PrinceKeyboardService : InputMethodService() {
    private var dictionaryEngine: LegacyLatinImeEngine? = null

    override fun onCreateInputView(): View {
        val keyboardPreferences = getSharedPreferences("keyboard_settings", MODE_PRIVATE)
        val engine = ensureDictionaryEngine()

        return ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent {
                var candidatesState by remember { mutableStateOf(emptyList<String>()) }
                KeyboardSurface(
                    initialArabic = keyboardPreferences.getBoolean("arabic", true),
                    candidates = candidatesState,
                    onCandidateCommit = { candidate ->
                        currentInputConnection?.let { connection ->
                            connection.deleteSurroundingTextInCodePoints(1, 0)
                            connection.commitText("$candidate ", 1)
                        }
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
                            val suggestions = if (engine != null && previousWord.isNotEmpty()) {
                                runCatching { engine.getBigrams(previousWord) }
                                    .getOrDefault(emptyList())
                                    .map { it.text }
                                    .distinct()
                                    .take(5)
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
        dictionaryEngine?.close()
        dictionaryEngine = null
        super.onDestroy()
    }

    private fun ensureDictionaryEngine(): LegacyLatinImeEngine? {
        dictionaryEngine?.let { if (it.hasDictionary) return it }
        return runCatching {
            val files = LegacyLatinImeDictionaryAssets.install(this)
            LegacyLatinImeEngine().also { engine ->
                check(engine.openDictionary(files.primary)) {
                    "Unable to open the verified LatinIME English dictionary"
                }
                dictionaryEngine?.close()
                dictionaryEngine = engine
            }
        }.getOrNull()
    }
}
