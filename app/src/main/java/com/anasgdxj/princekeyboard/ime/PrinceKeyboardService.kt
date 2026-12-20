package com.anasgdxj.princekeyboard.ime

import android.inputmethodservice.InputMethodService
import android.view.View
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import com.anasgdxj.princekeyboard.ui.KeyboardSurface

class PrinceKeyboardService : InputMethodService() {
    override fun onCreateInputView(): View {
        val keyboardPreferences = getSharedPreferences("keyboard_settings", MODE_PRIVATE)

        return ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent {
                KeyboardSurface(
                    initialArabic = keyboardPreferences.getBoolean("arabic", true),
                    onLanguageChange = { arabic ->
                        keyboardPreferences.edit().putBoolean("arabic", arabic).apply()
                    },
                    onCommit = { text -> currentInputConnection?.commitText(text, 1) },
                    onDelete = { currentInputConnection?.deleteSurroundingTextInCodePoints(1, 0) },
                    onEnter = {
                        if (!sendDefaultEditorAction(true)) {
                            currentInputConnection?.commitText("\n", 1)
                        }
                    }
                )
            }
        }
    }
}
