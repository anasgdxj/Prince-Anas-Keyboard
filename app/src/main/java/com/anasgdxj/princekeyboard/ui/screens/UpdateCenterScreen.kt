package com.anasgdxj.princekeyboard.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anasgdxj.princekeyboard.R
import com.anasgdxj.princekeyboard.constants.KeyboardConstants
import com.anasgdxj.princekeyboard.ui.UpdateCenterUiState
import com.anasgdxj.princekeyboard.ui.components.ScreenHeader
import com.anasgdxj.princekeyboard.ui.theme.DisplayLatinFamily
import com.anasgdxj.princekeyboard.ui.theme.MonoFamily
import com.anasgdxj.princekeyboard.ui.theme.PrinceColors
import java.util.Locale

@Composable
fun UpdateCenterScreen(
    state: UpdateCenterUiState,
    onCheck: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val uriHandler = LocalUriHandler.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ScreenHeader(title = stringResource(R.string.updates_title), onBack = onBack)

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = PrinceColors.Panel,
            border = BorderStroke(1.dp, PrinceColors.Edge),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = stringResource(R.string.brand_latin_full),
                    fontFamily = DisplayLatinFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.8.sp,
                    color = PrinceColors.Gold,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "${stringResource(R.string.updates_installed_label)} ${KeyboardConstants.APP_VERSION}",
                    style = MaterialTheme.typography.titleLarge,
                    color = PrinceColors.Ivory,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.updates_intro),
                    style = MaterialTheme.typography.bodySmall,
                    color = PrinceColors.Muted,
                )
            }
        }

        Button(
            onClick = onCheck,
            enabled = !state.checking,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = PrinceColors.Gold,
                contentColor = PrinceColors.Night,
                disabledContainerColor = PrinceColors.Gold.copy(alpha = 0.6f),
                disabledContentColor = PrinceColors.Night,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .testTag("updates_check_button"),
        ) {
            if (state.checking) {
                CircularProgressIndicator(
                    color = PrinceColors.Night,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp),
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(modifier = Modifier.size(8.dp))
            Text(
                text = stringResource(
                    if (state.checking) R.string.updates_checking else R.string.updates_check_button,
                ),
                style = MaterialTheme.typography.labelLarge,
            )
        }

        Text(
            text = state.status,
            style = MaterialTheme.typography.bodySmall,
            color = PrinceColors.Muted,
            modifier = Modifier.padding(horizontal = 4.dp),
        )

        state.latestRelease?.let { release ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = PrinceColors.Panel,
                border = BorderStroke(1.dp, PrinceColors.Edge),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.updates_latest_header),
                        style = MaterialTheme.typography.labelMedium,
                        color = PrinceColors.Gold,
                    )
                    Text(
                        text = release.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = PrinceColors.Ivory,
                    )
                    Text(
                        text = release.tagName,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFamily),
                        color = PrinceColors.Muted,
                    )
                    Text(
                        text = release.apkAssetName ?: stringResource(R.string.updates_no_apk),
                        style = MaterialTheme.typography.bodySmall,
                        color = PrinceColors.Muted,
                    )
                    release.apkAssetSize?.let { size ->
                        val sizeMb = String.format(Locale.US, "%.2f", size / (1024.0 * 1024.0))
                        Text(
                            text = "حجم APK: $sizeMb MB",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFamily),
                            color = PrinceColors.Muted,
                        )
                    }
                    if (release.summary.isNotEmpty()) {
                        Text(
                            text = release.summary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = PrinceColors.Ivory,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    release.apkAssetUrl?.let { apkUrl ->
                        Button(
                            onClick = { uriHandler.openUri(apkUrl) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PrinceColors.Gold,
                                contentColor = PrinceColors.Night,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("updates_download_apk_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.updates_download_apk),
                                style = MaterialTheme.typography.labelLarge,
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }

                    Button(
                        onClick = { uriHandler.openUri(release.pageUrl) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PrinceColors.SecondaryButton,
                            contentColor = PrinceColors.Ivory,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("updates_open_release_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.updates_open_release),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = PrinceColors.Panel,
            border = BorderStroke(1.dp, PrinceColors.Edge),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.updates_telegram_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = PrinceColors.Ivory,
                )
                Text(
                    text = KeyboardConstants.TELEGRAM_HANDLE,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFamily),
                    color = PrinceColors.Gold,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Button(
                    onClick = { uriHandler.openUri(KeyboardConstants.TELEGRAM_URL) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrinceColors.SecondaryButton,
                        contentColor = PrinceColors.Ivory,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("updates_telegram_button"),
                ) {
                    Text(
                        text = stringResource(R.string.updates_open_telegram),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }

        Text(
            text = stringResource(R.string.updates_disclaimer),
            style = MaterialTheme.typography.bodySmall,
            color = PrinceColors.Muted,
            lineHeight = 18.sp,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}
