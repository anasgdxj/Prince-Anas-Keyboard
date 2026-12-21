package com.anasgdxj.princekeyboard.ime

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.inputmethod.InputMethodManager

data class ImeSystemStatus(
    val isEnabled: Boolean,
    val isSelected: Boolean,
)

object ImeStatusHelper {
    fun getStatus(context: Context): ImeSystemStatus {
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            ?: return ImeSystemStatus(isEnabled = false, isSelected = false)

        val pkg = context.packageName
        val serviceClass = PrinceAnasInputMethodService::class.java.name
        val expectedId = "$pkg/$serviceClass"

        val isEnabled = imm.enabledInputMethodList.any { info ->
            info.packageName == pkg && info.serviceName == serviceClass
        }

        val currentDefault = try {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
        } catch (_: Exception) {
            null
        }
        val isSelected = currentDefault == expectedId ||
            currentDefault == "$pkg/.ime.PrinceAnasInputMethodService"

        return ImeSystemStatus(
            isEnabled = isEnabled,
            isSelected = isSelected,
        )
    }

    fun openInputMethodSettings(context: Context): Boolean {
        return try {
            val intent = Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun showInputMethodPicker(context: Context): Boolean {
        return try {
            val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                ?: return false
            imm.showInputMethodPicker()
            true
        } catch (_: Exception) {
            false
        }
    }
}
