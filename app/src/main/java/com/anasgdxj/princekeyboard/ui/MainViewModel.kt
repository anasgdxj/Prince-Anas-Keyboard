package com.anasgdxj.princekeyboard.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.anasgdxj.princekeyboard.constants.KeyboardConstants
import com.anasgdxj.princekeyboard.data.AppBackupCodec
import com.anasgdxj.princekeyboard.data.AutotextRepository
import com.anasgdxj.princekeyboard.data.FirstRunPreferences
import com.anasgdxj.princekeyboard.data.KeyboardSettings
import com.anasgdxj.princekeyboard.data.KeyboardShortcut
import com.anasgdxj.princekeyboard.data.KeyboardThemeId
import com.anasgdxj.princekeyboard.data.PageId
import com.anasgdxj.princekeyboard.data.PublishedRelease
import com.anasgdxj.princekeyboard.data.SettingsStore
import com.anasgdxj.princekeyboard.data.ToastMessage
import com.anasgdxj.princekeyboard.data.ToastTone
import com.anasgdxj.princekeyboard.engine.ArabicFrequencyDictionary
import com.anasgdxj.princekeyboard.engine.BinaryDictionaryEngine
import com.anasgdxj.princekeyboard.engine.KeyFeedback
import com.anasgdxj.princekeyboard.services.UpdateCenter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class UpdateCenterUiState(
    val checking: Boolean = false,
    val status: String = "لم يتم التحقق من وجود إصدار أحدث في هذه الجلسة.",
    val latestRelease: PublishedRelease? = null,
)

data class MainUiState(
    val currentPage: PageId = PageId.SETUP,
    val settings: KeyboardSettings = KeyboardSettings(),
    val skipSetupNextTime: Boolean = true,
    val sampleText: String = "",
    val dictReady: Boolean = false,
    val arabicDictReady: Boolean = false,
    val shortcuts: List<KeyboardShortcut> = emptyList(),
    val updateState: UpdateCenterUiState = UpdateCenterUiState(),
    val toast: ToastMessage? = null,
    val focusWorkbenchSignal: Long = 0L,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsStore = SettingsStore(application)
    private val autotextRepository = AutotextRepository(application)
    val dictionaryEngine = BinaryDictionaryEngine()
    val arabicDictionary = ArabicFrequencyDictionary()
    val keyFeedback = KeyFeedback(application)

    private var toastSeq = 0L

    private val _uiState = MutableStateFlow(
        run {
            val firstRun = settingsStore.loadFirstRunPreferences()
            MainUiState(
                currentPage = if (firstRun.click == "1") PageId.HOME else PageId.SETUP,
                settings = settingsStore.loadKeyboardSettings(),
                skipSetupNextTime = firstRun.skipNextTime,
                shortcuts = autotextRepository.getAll(),
            )
        },
    )
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val loaded = dictionaryEngine.ensureLoaded(application.applicationContext)
            _uiState.update { it.copy(dictReady = loaded) }
        }
        viewModelScope.launch {
            val loaded = arabicDictionary.ensureLoaded(application.applicationContext)
            _uiState.update { it.copy(arabicDictReady = loaded) }
        }
    }

    fun navigateTo(page: PageId) {
        _uiState.update { it.copy(currentPage = page) }
    }

    fun requestFocusWorkbench() {
        _uiState.update { it.copy(focusWorkbenchSignal = it.focusWorkbenchSignal + 1L) }
    }

    fun notify(message: String, tone: ToastTone = ToastTone.NEUTRAL) {
        toastSeq += 1L
        _uiState.update {
            it.copy(toast = ToastMessage(id = toastSeq, message = message, tone = tone))
        }
    }

    fun dismissToast() {
        _uiState.update { it.copy(toast = null) }
    }

    fun updateSettings(transform: (KeyboardSettings) -> KeyboardSettings) {
        _uiState.update { state ->
            val next = transform(state.settings)
            settingsStore.saveKeyboardSettings(next)
            state.copy(settings = next)
        }
    }

    fun selectTheme(themeId: KeyboardThemeId) {
        settingsStore.saveLegacyThemeSelection(themeId)
        updateSettings { it.copy(keyboardTheme = themeId) }
        notify("تم تطبيق المظهر.")
    }

    fun selectLanguage(arabic: Boolean) {
        updateSettings { it.copy(arabic = arabic) }
        notify(if (arabic) "تم تعيين العربية لغة بداية." else "تم تعيين English لغة بداية.")
    }

    fun setSkipSetupNextTime(skip: Boolean) {
        _uiState.update { it.copy(skipSetupNextTime = skip) }
    }

    fun resetLegacyHomePreferences() {
        settingsStore.resetLegacyHomePreferences()
        _uiState.update {
            it.copy(
                currentPage = PageId.SETUP,
                skipSetupNextTime = false,
            )
        }
        notify("أُعيدت تهيئة شاشة البداية. بقيت إعدادات الكتابة والاختصارات كما هي.")
    }

    fun openSetup() {
        settingsStore.markSetupRequested()
        navigateTo(PageId.SETUP)
    }

    fun completeSetup() {
        val skip = _uiState.value.skipSetupNextTime
        settingsStore.saveFirstRunPreferences(
            FirstRunPreferences(
                click = if (skip) "1" else "0",
                skipNextTime = skip,
            ),
        )
        navigateTo(PageId.HOME)
    }

    fun setSampleText(text: String) {
        _uiState.update { it.copy(sampleText = text) }
    }

    fun findShortcutExpansion(key: String): String? = autotextRepository.findExpansion(key)

    fun saveShortcut(key: String, value: String, previousKey: String?) {
        val updated = autotextRepository.save(key, value, previousKey)
        _uiState.update { it.copy(shortcuts = updated) }
        notify("تم حفظ الاختصار.")
    }

    fun deleteShortcut(key: String) {
        val updated = autotextRepository.delete(key)
        _uiState.update { it.copy(shortcuts = updated) }
        notify("تم حذف الاختصار.")
    }

    fun importShortcuts(content: String, byteSize: Long) {
        val (count, entries) = autotextRepository.importText(content, byteSize)
        _uiState.update { it.copy(shortcuts = entries) }
        notify("تم استيراد $count اختصاراً.")
    }

    fun exportShortcutsJson(): String = autotextRepository.exportJson()

    fun exportShortcutsCsv(): String = autotextRepository.exportCsv()

    fun exportAppBackup(): String = AppBackupCodec.encode(
        settings = _uiState.value.settings,
        firstRun = settingsStore.loadFirstRunPreferences().copy(
            skipNextTime = _uiState.value.skipSetupNextTime,
        ),
        shortcuts = autotextRepository.getAll(),
    )

    fun importAppBackup(content: String, byteSize: Long) {
        val backup = AppBackupCodec.decode(content, byteSize)
        val restoredShortcuts = autotextRepository.replaceAll(backup.shortcuts)
        settingsStore.saveKeyboardSettings(backup.settings)
        settingsStore.saveFirstRunPreferences(backup.firstRun)
        _uiState.update {
            it.copy(
                currentPage = if (backup.firstRun.click == "1") PageId.HOME else PageId.SETUP,
                settings = backup.settings,
                skipSetupNextTime = backup.firstRun.skipNextTime,
                shortcuts = restoredShortcuts,
            )
        }
        notify("تمت استعادة الإعدادات و${restoredShortcuts.size} اختصاراً.")
    }

    override fun onCleared() {
        dictionaryEngine.close()
        arabicDictionary.close()
        keyFeedback.close()
        super.onCleared()
    }

    fun checkForUpdates() {
        if (_uiState.value.updateState.checking) return
        _uiState.update {
            it.copy(
                updateState = it.updateState.copy(
                    checking = true,
                    status = "جارٍ الاتصال بـ GitHub...",
                ),
            )
        }
        viewModelScope.launch {
            try {
                val release = UpdateCenter.fetchLatestRelease()
                val status = if (release == null) {
                    "لا يوجد إصدار عام منشور حالياً في مستودع GitHub."
                } else {
                    when {
                        UpdateCenter.compareReleaseVersions(
                            release.tagName,
                            KeyboardConstants.APP_VERSION,
                        ) > 0 -> "يتوفر إصدار أحدث: ${release.tagName}"
                        UpdateCenter.compareReleaseVersions(
                            release.tagName,
                            KeyboardConstants.APP_VERSION,
                        ) == 0 -> "هذا هو الإصدار المنشور المطابق للإصدار المثبّت."
                        else -> "آخر إصدار منشور أقدم من الإصدار المثبّت؛ لا تُجرِ خفضاً للإصدار."
                    }
                }
                _uiState.update {
                    it.copy(
                        updateState = UpdateCenterUiState(
                            checking = false,
                            status = status,
                            latestRelease = release,
                        ),
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        updateState = UpdateCenterUiState(
                            checking = false,
                            status = e.message ?: "تعذر فحص التحديثات.",
                            latestRelease = null,
                        ),
                    )
                }
            }
        }
    }
}
