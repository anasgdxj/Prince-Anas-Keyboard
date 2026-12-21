package com.anasgdxj.princekeyboard.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.KeyboardCommandKey
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anasgdxj.princekeyboard.R
import com.anasgdxj.princekeyboard.constants.KeyboardConstants
import com.anasgdxj.princekeyboard.data.PageId
import com.anasgdxj.princekeyboard.ui.components.BrandMark
import com.anasgdxj.princekeyboard.ui.theme.DisplayLatinFamily
import com.anasgdxj.princekeyboard.ui.theme.PrinceColors

enum class HomeLegacyAction {
    BUILT_IN_THEMES,
    REMOTE_KEYBOARD_THEMES,
    DYNAMIC_DEVELOPER_LINK,
    RESET_HOME_PREFERENCES,
    REMOTE_APP_CATALOG,
    REFRESH_UPDATES,
    SEND_FEEDBACK,
    PRIVACY_POLICY,
    TERMS_OF_USE,
}

private enum class HomeInfoDialog {
    FEEDBACK,
    PRIVACY,
    TERMS,
}

private data class LegacyActionItem(
    val action: HomeLegacyAction,
    val titleRes: Int,
    val descriptionRes: Int,
)

private val LEGACY_HOME_ACTIONS = listOf(
    LegacyActionItem(HomeLegacyAction.BUILT_IN_THEMES, R.string.home_legacy_builtin_themes, R.string.home_legacy_builtin_themes_desc),
    LegacyActionItem(HomeLegacyAction.REMOTE_KEYBOARD_THEMES, R.string.home_legacy_keyboard_themes, R.string.home_legacy_keyboard_themes_desc),
    LegacyActionItem(HomeLegacyAction.DYNAMIC_DEVELOPER_LINK, R.string.home_legacy_external_link, R.string.home_legacy_external_link_desc),
    LegacyActionItem(HomeLegacyAction.RESET_HOME_PREFERENCES, R.string.home_legacy_reset, R.string.home_legacy_reset_desc),
    LegacyActionItem(HomeLegacyAction.REMOTE_APP_CATALOG, R.string.home_legacy_app_catalog, R.string.home_legacy_app_catalog_desc),
    LegacyActionItem(HomeLegacyAction.REFRESH_UPDATES, R.string.home_legacy_refresh, R.string.home_legacy_refresh_desc),
    LegacyActionItem(HomeLegacyAction.SEND_FEEDBACK, R.string.home_legacy_feedback, R.string.home_legacy_feedback_desc),
    LegacyActionItem(HomeLegacyAction.PRIVACY_POLICY, R.string.home_legacy_privacy, R.string.home_legacy_privacy_desc),
    LegacyActionItem(HomeLegacyAction.TERMS_OF_USE, R.string.home_legacy_terms, R.string.home_legacy_terms_desc),
)

private data class DashboardAction(
    val page: PageId,
    val titleRes: Int,
    val descRes: Int,
    val icon: ImageVector,
)

private val DASHBOARD_ACTIONS = listOf(
    DashboardAction(PageId.SETTINGS, R.string.home_settings_title, R.string.home_settings_desc, Icons.Default.Settings),
    DashboardAction(PageId.THEMES, R.string.home_themes_title, R.string.home_themes_desc, Icons.Default.Palette),
    DashboardAction(PageId.LANGUAGES, R.string.home_languages_title, R.string.home_languages_desc, Icons.Default.Translate),
    DashboardAction(PageId.DECORATIONS, R.string.home_decorations_title, R.string.home_decorations_desc, Icons.Default.AutoAwesome),
    DashboardAction(PageId.SHORTCUTS, R.string.home_shortcuts_title, R.string.home_shortcuts_desc, Icons.Default.KeyboardCommandKey),
    DashboardAction(PageId.UPDATES, R.string.home_updates_title, R.string.home_updates_desc, Icons.Default.Refresh),
    DashboardAction(PageId.ABOUT, R.string.home_about_title, R.string.home_about_desc, Icons.Default.Info),
)

@Composable
fun HomeScreen(
    onNavigate: (PageId) -> Unit,
    onFocusKeyboard: () -> Unit,
    onOpenSetup: () -> Unit,
    onLegacyAction: (HomeLegacyAction) -> Unit,
    onResetLegacyPreferences: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uriHandler = LocalUriHandler.current
    var showLegacyActions by remember { mutableStateOf(false) }
    var showResetConfirmation by remember { mutableStateOf(false) }
    var infoDialog by remember { mutableStateOf<HomeInfoDialog?>(null) }

    val selectLegacyAction: (HomeLegacyAction) -> Unit = { action ->
        showLegacyActions = false
        when (action) {
            HomeLegacyAction.RESET_HOME_PREFERENCES -> showResetConfirmation = true
            HomeLegacyAction.SEND_FEEDBACK -> infoDialog = HomeInfoDialog.FEEDBACK
            HomeLegacyAction.PRIVACY_POLICY -> infoDialog = HomeInfoDialog.PRIVACY
            HomeLegacyAction.TERMS_OF_USE -> infoDialog = HomeInfoDialog.TERMS
            else -> onLegacyAction(action)
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // Hero Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(PrinceColors.HeroStart, PrinceColors.HeroEnd),
                    ),
                )
                .border(1.dp, PrinceColors.Edge, RoundedCornerShape(24.dp))
                .padding(22.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.brand_latin),
                            fontFamily = DisplayLatinFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.6.sp,
                            color = PrinceColors.Gold,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineLarge,
                            color = PrinceColors.Ivory,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.brand_subtitle),
                            style = MaterialTheme.typography.bodyLarge,
                            color = PrinceColors.Muted,
                        )
                    }
                    Spacer(modifier = Modifier.size(12.dp))
                    BrandMark(size = 52.dp)
                    IconButton(
                        onClick = { showLegacyActions = true },
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("home_legacy_actions_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = stringResource(R.string.home_legacy_actions_title),
                            tint = PrinceColors.Gold,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = onFocusKeyboard,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PrinceColors.Gold,
                            contentColor = PrinceColors.Night,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .testTag("home_try_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.action_try_keyboard_now),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }

                    OutlinedButton(
                        onClick = onOpenSetup,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, PrinceColors.Edge),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = PrinceColors.Ivory,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .testTag("home_setup_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.action_open_setup),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }

        // Management Grid
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = stringResource(R.string.home_manage_title),
                style = MaterialTheme.typography.titleMedium,
                color = PrinceColors.Ivory,
                fontWeight = FontWeight.Bold,
            )

            DASHBOARD_ACTIONS.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    pair.forEach { action ->
                        DashboardActionCard(
                            action = action,
                            onClick = { onNavigate(action.page) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // Official Telegram link
        Row(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable { uriHandler.openUri(KeyboardConstants.TELEGRAM_URL) }
                .padding(horizontal = 4.dp)
                .testTag("home_telegram_link"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.home_telegram_cta),
                style = MaterialTheme.typography.labelLarge,
                color = PrinceColors.Gold,
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                contentDescription = null,
                tint = PrinceColors.Gold,
                modifier = Modifier.size(16.dp),
            )
        }
    }

    if (showLegacyActions) {
        AlertDialog(
            onDismissRequest = { showLegacyActions = false },
            title = { Text(stringResource(R.string.home_legacy_actions_title)) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 440.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LEGACY_HOME_ACTIONS.forEach { item ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = PrinceColors.Panel,
                            border = BorderStroke(1.dp, PrinceColors.Edge),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectLegacyAction(item.action) }
                                .testTag("home_legacy_action_${item.action.name.lowercase()}"),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Text(
                                    text = stringResource(item.titleRes),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = PrinceColors.Ivory,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = stringResource(item.descriptionRes),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PrinceColors.Muted,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLegacyActions = false }) {
                    Text(stringResource(R.string.home_legacy_actions_close))
                }
            },
        )
    }

    if (showResetConfirmation) {
        AlertDialog(
            onDismissRequest = { showResetConfirmation = false },
            title = { Text(stringResource(R.string.home_legacy_reset_confirm_title)) },
            text = { Text(stringResource(R.string.home_legacy_reset_confirm_desc)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetConfirmation = false
                        onResetLegacyPreferences()
                    },
                ) {
                    Text(stringResource(R.string.home_legacy_reset_confirm_button))
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirmation = false }) {
                    Text(stringResource(R.string.home_legacy_actions_close))
                }
            },
        )
    }

    val activeInfoDialog = infoDialog
    if (activeInfoDialog != null) {
        val titleRes = when (activeInfoDialog) {
            HomeInfoDialog.FEEDBACK -> R.string.home_legacy_feedback_title
            HomeInfoDialog.PRIVACY -> R.string.home_legacy_privacy_title
            HomeInfoDialog.TERMS -> R.string.home_legacy_terms_title
        }
        val bodyRes = when (activeInfoDialog) {
            HomeInfoDialog.FEEDBACK -> R.string.home_legacy_feedback_body
            HomeInfoDialog.PRIVACY -> R.string.home_legacy_privacy_body
            HomeInfoDialog.TERMS -> R.string.home_legacy_terms_body
        }
        AlertDialog(
            onDismissRequest = { infoDialog = null },
            title = { Text(stringResource(titleRes)) },
            text = {
                Text(
                    text = stringResource(bodyRes),
                    modifier = Modifier
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    style = MaterialTheme.typography.bodyMedium,
                    color = PrinceColors.Ivory,
                )
            },
            confirmButton = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (activeInfoDialog == HomeInfoDialog.FEEDBACK) {
                        TextButton(
                            onClick = {
                                infoDialog = null
                                try {
                                    uriHandler.openUri(KeyboardConstants.TELEGRAM_URL)
                                } catch (_: Exception) {
                                    // External app launch can be unavailable on restricted devices.
                                }
                            },
                        ) {
                            Text(stringResource(R.string.home_legacy_feedback_channel))
                        }
                    }
                    TextButton(onClick = { infoDialog = null }) {
                        Text(stringResource(R.string.home_legacy_actions_close))
                    }
                }
            },
        )
    }
}

@Composable
private fun DashboardActionCard(
    action: DashboardAction,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = PrinceColors.Panel,
        border = BorderStroke(1.dp, PrinceColors.Edge),
        modifier = modifier
            .heightIn(min = 84.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("home_action_${action.page.route}"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(PrinceColors.Raised),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = action.icon,
                    contentDescription = null,
                    tint = PrinceColors.Gold,
                    modifier = Modifier.size(20.dp),
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(action.titleRes),
                    style = MaterialTheme.typography.titleMedium,
                    color = PrinceColors.Ivory,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(action.descRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = PrinceColors.Muted,
                    lineHeight = 16.sp,
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = PrinceColors.Gold,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
