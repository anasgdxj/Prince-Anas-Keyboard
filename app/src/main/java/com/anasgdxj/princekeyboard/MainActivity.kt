package com.anasgdxj.princekeyboard

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.anasgdxj.princekeyboard.constants.KeyboardConstants
import com.anasgdxj.princekeyboard.data.PageId
import com.anasgdxj.princekeyboard.data.ToastTone
import com.anasgdxj.princekeyboard.ui.MainUiState
import com.anasgdxj.princekeyboard.ui.MainViewModel
import com.anasgdxj.princekeyboard.ui.components.KeyboardWorkbench
import com.anasgdxj.princekeyboard.ui.components.ToastBanner
import com.anasgdxj.princekeyboard.ui.screens.AboutScreen
import com.anasgdxj.princekeyboard.ui.screens.DecorationScreen
import com.anasgdxj.princekeyboard.ui.screens.HomeScreen
import com.anasgdxj.princekeyboard.ui.screens.HomeLegacyAction
import com.anasgdxj.princekeyboard.ui.screens.LanguagesScreen
import com.anasgdxj.princekeyboard.ui.screens.SettingsScreen
import com.anasgdxj.princekeyboard.ui.screens.SetupScreen
import com.anasgdxj.princekeyboard.ui.screens.ShortcutsScreen
import com.anasgdxj.princekeyboard.ui.screens.ThemesScreen
import com.anasgdxj.princekeyboard.ui.screens.UpdateCenterScreen
import com.anasgdxj.princekeyboard.ui.theme.MonoFamily
import com.anasgdxj.princekeyboard.ui.theme.PrinceAnasTheme
import com.anasgdxj.princekeyboard.ui.theme.PrinceColors
import kotlinx.coroutines.launch

private val TOP_NAV_ITEMS = listOf(
    PageId.HOME to R.string.nav_home,
    PageId.SETTINGS to R.string.nav_settings,
    PageId.THEMES to R.string.nav_themes,
    PageId.LANGUAGES to R.string.home_languages_title,
    PageId.DECORATIONS to R.string.home_decorations_title,
    PageId.SHORTCUTS to R.string.nav_shortcuts,
    PageId.UPDATES to R.string.nav_updates,
)

class MainActivity : ComponentActivity() {
    companion object {
        const val EXTRA_OPEN_SETTINGS = "com.anasgdxj.princekeyboard.extra.OPEN_SETTINGS"
        const val EXTRA_OPEN_PAGE = "com.anasgdxj.princekeyboard.extra.OPEN_PAGE"

        internal fun pageFromIntent(source: Intent?): PageId? {
            val requestedPage = source?.getStringExtra(EXTRA_OPEN_PAGE)
                ?.let { route -> PageId.entries.firstOrNull { it.route == route } }
            return requestedPage ?: if (source?.getBooleanExtra(EXTRA_OPEN_SETTINGS, false) == true) {
                PageId.SETTINGS
            } else {
                null
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        navigateToRequestedPage(intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            PrinceAnasTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    PrinceAnasApp()
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        navigateToRequestedPage(intent)
    }

    private fun navigateToRequestedPage(source: Intent?) {
        pageFromIntent(source)?.let { page ->
            ViewModelProvider(this)[MainViewModel::class.java].navigateTo(page)
        }
    }
}

@Composable
private fun PrinceAnasApp(viewModel: MainViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current

    LaunchedEffect(state.focusWorkbenchSignal) {
        if (state.focusWorkbenchSignal > 0L) {
            scope.launch {
                scrollState.animateScrollTo(scrollState.maxValue)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PrinceColors.Night)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar matching App.tsx sticky header
            TopStudioBar(
                currentPage = state.currentPage,
                onNavigate = viewModel::navigateTo,
                onTryKeyboard = viewModel::requestFocusWorkbench,
            )

            // Main Adaptive Content Area
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                val isWide = maxWidth >= 840.dp

                if (isWide) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 24.dp, vertical = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(20.dp),
                        ) {
                            ActiveScreenContent(
                                state = state,
                                viewModel = viewModel,
                            )
                            AppFooter(onOpenGithub = { uriHandler.openUri(KeyboardConstants.GITHUB_REPO_URL) })
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                        ) {
                            KeyboardWorkbench(
                                settings = state.settings,
                                text = state.sampleText,
                                onTextChange = viewModel::setSampleText,
                                onLanguageChange = viewModel::selectLanguage,
                                onFindExpansion = viewModel::findShortcutExpansion,
                                onNotify = { msg -> viewModel.notify(msg) },
                                onOpenDecorations = { viewModel.navigateTo(PageId.DECORATIONS) },
                                onOpenShortcuts = { viewModel.navigateTo(PageId.SHORTCUTS) },
                                dictReady = state.dictReady,
                                arabicDictReady = state.arabicDictReady,
                                arabicDictionary = viewModel.arabicDictionary,
                                dictionaryEngine = viewModel.dictionaryEngine,
                                keyFeedback = viewModel.keyFeedback,
                                focusSignal = state.focusWorkbenchSignal,
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState)
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                            ActiveScreenContent(
                                state = state,
                                viewModel = viewModel,
                            )
                        }

                        Box(modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                            KeyboardWorkbench(
                                settings = state.settings,
                                text = state.sampleText,
                                onTextChange = viewModel::setSampleText,
                                onLanguageChange = viewModel::selectLanguage,
                                onFindExpansion = viewModel::findShortcutExpansion,
                                onNotify = { msg -> viewModel.notify(msg) },
                                onOpenDecorations = { viewModel.navigateTo(PageId.DECORATIONS) },
                                onOpenShortcuts = { viewModel.navigateTo(PageId.SHORTCUTS) },
                                dictReady = state.dictReady,
                                arabicDictReady = state.arabicDictReady,
                                arabicDictionary = viewModel.arabicDictionary,
                                dictionaryEngine = viewModel.dictionaryEngine,
                                keyFeedback = viewModel.keyFeedback,
                                focusSignal = state.focusWorkbenchSignal,
                            )
                        }

                        AppFooter(
                            onOpenGithub = { uriHandler.openUri(KeyboardConstants.GITHUB_REPO_URL) },
                            modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
                        )
                    }
                }
            }
        }

        ToastBanner(
            toast = state.toast,
            onDismiss = viewModel::dismissToast,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
        )
    }
}

@Composable
private fun TopStudioBar(
    currentPage: PageId,
    onNavigate: (PageId) -> Unit,
    onTryKeyboard: () -> Unit,
) {
    Surface(
        color = PrinceColors.Night.copy(alpha = 0.96f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 60.dp)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    color = PrinceColors.Ivory,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onNavigate(PageId.HOME) }
                        .padding(vertical = 8.dp, horizontal = 4.dp)
                        .testTag("top_brand_button"),
                )

                Button(
                    onClick = onTryKeyboard,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrinceColors.Gold,
                        contentColor = PrinceColors.Night,
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("top_try_keyboard_button"),
                ) {
                    Text(
                        text = stringResource(R.string.action_try_keyboard),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            // Compact top navigation tab strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TOP_NAV_ITEMS.forEach { (page, labelRes) ->
                    val active = currentPage == page
                    Column(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onNavigate(page) }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("nav_tab_${page.route}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = stringResource(labelRes),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) PrinceColors.Ivory else PrinceColors.Muted,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .height(2.dp)
                                .widthIn(min = 24.dp)
                                .background(
                                    if (active) PrinceColors.Gold else PrinceColors.Night.copy(alpha = 0f),
                                    RoundedCornerShape(1.dp),
                                ),
                        )
                    }
                }
            }

            HorizontalDivider(color = PrinceColors.Edge, thickness = 1.dp)
        }
    }
}

@Composable
private fun ActiveScreenContent(
    state: MainUiState,
    viewModel: MainViewModel,
) {
    Crossfade(targetState = state.currentPage, label = "screen_crossfade") { page ->
        when (page) {
            PageId.SETUP -> SetupScreen(
                skipNextTime = state.skipSetupNextTime,
                onSkipChange = viewModel::setSkipSetupNextTime,
                onContinue = viewModel::completeSetup,
                onFocusKeyboard = viewModel::requestFocusWorkbench,
                onNotify = { msg -> viewModel.notify(msg) },
            )
            PageId.HOME -> HomeScreen(
                onNavigate = viewModel::navigateTo,
                onFocusKeyboard = viewModel::requestFocusWorkbench,
                onOpenSetup = viewModel::openSetup,
                onResetLegacyPreferences = viewModel::resetLegacyHomePreferences,
                onLegacyAction = { action ->
                    when (action) {
                        HomeLegacyAction.BUILT_IN_THEMES ->
                            viewModel.navigateTo(PageId.THEMES)
                        HomeLegacyAction.REMOTE_KEYBOARD_THEMES ->
                            viewModel.notify(
                                "متجر حزم الثيمات القديم غير متاح؛ خادم التنزيل السابق لا يستجيب. يمكنك استخدام المظاهر الستة المدمجة من شاشة المظاهر.",
                                ToastTone.ERROR,
                            )
                        HomeLegacyAction.DYNAMIC_DEVELOPER_LINK ->
                            viewModel.notify(
                                "الرابط الخارجي القديم كان يُحمّل من الخادم السابق، ولا توجد وجهة موثوقة محفوظة حالياً.",
                                ToastTone.ERROR,
                            )
                        HomeLegacyAction.RESET_HOME_PREFERENCES ->
                            viewModel.resetLegacyHomePreferences()
                        HomeLegacyAction.REMOTE_APP_CATALOG ->
                            viewModel.notify(
                                "كتالوج التطبيقات القديم غير متاح لأن خدمة قاعدة البيانات السابقة لا تستجيب.",
                                ToastTone.ERROR,
                            )
                        HomeLegacyAction.REFRESH_UPDATES ->
                            viewModel.navigateTo(PageId.UPDATES)
                        HomeLegacyAction.SEND_FEEDBACK,
                        HomeLegacyAction.PRIVACY_POLICY,
                        HomeLegacyAction.TERMS_OF_USE -> Unit
                    }
                },
            )
            PageId.SETTINGS -> SettingsScreen(
                settings = state.settings,
                onUpdate = viewModel::updateSettings,
                onExportBackup = viewModel::exportAppBackup,
                onImportBackup = viewModel::importAppBackup,
                onNotify = viewModel::notify,
                onBack = { viewModel.navigateTo(PageId.HOME) },
            )
            PageId.THEMES -> ThemesScreen(
                selectedThemeId = state.settings.keyboardTheme,
                onSelect = viewModel::selectTheme,
                onBack = { viewModel.navigateTo(PageId.HOME) },
            )
            PageId.DECORATIONS -> DecorationScreen(
                onNotify = { message -> viewModel.notify(message) },
                onBack = { viewModel.navigateTo(PageId.HOME) },
            )
            PageId.LANGUAGES -> LanguagesScreen(
                arabicDefault = state.settings.arabic,
                onSelect = viewModel::selectLanguage,
                onBack = { viewModel.navigateTo(PageId.HOME) },
            )
            PageId.SHORTCUTS -> ShortcutsScreen(
                entries = state.shortcuts,
                onSave = viewModel::saveShortcut,
                onDelete = viewModel::deleteShortcut,
                onImport = viewModel::importShortcuts,
                onExportJson = viewModel::exportShortcutsJson,
                onExportCsv = viewModel::exportShortcutsCsv,
                onNotify = viewModel::notify,
                onBack = { viewModel.navigateTo(PageId.HOME) },
            )
            PageId.UPDATES -> UpdateCenterScreen(
                state = state.updateState,
                onCheck = viewModel::checkForUpdates,
                onBack = { viewModel.navigateTo(PageId.HOME) },
            )
            PageId.ABOUT -> AboutScreen(
                onBack = { viewModel.navigateTo(PageId.HOME) },
            )
        }
    }
}

@Composable
private fun AppFooter(
    onOpenGithub: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        HorizontalDivider(color = PrinceColors.Edge.copy(alpha = 0.7f), thickness = 1.dp)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Prince Anas Keyboard · v${KeyboardConstants.APP_VERSION}",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFamily),
            color = PrinceColors.Muted,
        )
        Surface(
            color = PrinceColors.Night,
            border = BorderStroke(0.dp, PrinceColors.Night),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onOpenGithub)
                .padding(horizontal = 8.dp)
                .testTag("footer_github_link"),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "GitHub · anasgdxj/Prince-Anas-Keyboard",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFamily),
                    color = PrinceColors.Gold,
                )
            }
        }
    }
}
