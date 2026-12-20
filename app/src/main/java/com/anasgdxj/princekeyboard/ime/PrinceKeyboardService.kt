package com.anasgdxj.princekeyboard.ime

import android.inputmethodservice.InputMethodService
import android.view.View
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.platform.setContent
import com.anasgdxj.princekeyboard.ui.KeyboardSurface

class PrinceKeyboardService : InputMethodService() {
    override fun onCreateInputView(): View {
        return ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent {
                KeyboardSurface(
                    onCommit = { text -> currentInputConnection?.commitText(text, 1) },
                    onDelete = { currentInputConnection?.deleteSurroundingTextInCodePoints(1, 0) },
                    onEnter = { currentInputConnection?.commitText("\n", 1) }
                )
            }
        }
    }
}
