package com.anasgdxj.princekeyboard.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anasgdxj.princekeyboard.R
import com.anasgdxj.princekeyboard.constants.KeyboardConstants
import com.anasgdxj.princekeyboard.ui.components.BrandMark
import com.anasgdxj.princekeyboard.ui.components.ScreenHeader
import com.anasgdxj.princekeyboard.ui.theme.DisplayLatinFamily
import com.anasgdxj.princekeyboard.ui.theme.MonoFamily
import com.anasgdxj.princekeyboard.ui.theme.PrinceColors

private data class SocialLinkItem(
    val titleRes: Int,
    val subtitle: String,
    val url: String,
    val testTag: String,
)

private val SOCIAL_LINKS = listOf(
    SocialLinkItem(
        titleRes = R.string.home_telegram_cta,
        subtitle = KeyboardConstants.TELEGRAM_HANDLE,
        url = KeyboardConstants.TELEGRAM_URL,
        testTag = "about_telegram_link",
    ),
    SocialLinkItem(
        titleRes = R.string.about_instagram,
        subtitle = KeyboardConstants.INSTAGRAM_HANDLE,
        url = KeyboardConstants.INSTAGRAM_URL,
        testTag = "about_instagram_link",
    ),
    SocialLinkItem(
        titleRes = R.string.about_youtube,
        subtitle = KeyboardConstants.YOUTUBE_HANDLE,
        url = KeyboardConstants.YOUTUBE_URL,
        testTag = "about_youtube_link",
    ),
)

@Composable
fun AboutScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val uriHandler = LocalUriHandler.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ScreenHeader(title = stringResource(R.string.about_title), onBack = onBack)

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = PrinceColors.Panel,
            border = BorderStroke(1.dp, PrinceColors.Edge),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                BrandMark(size = 64.dp)
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.brand_latin),
                    fontFamily = DisplayLatinFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.4.sp,
                    color = PrinceColors.Gold,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineMedium,
                    color = PrinceColors.Ivory,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.about_description),
                    style = MaterialTheme.typography.bodyLarge,
                    color = PrinceColors.Muted,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "${KeyboardConstants.DISPLAY_APPLICATION_ID} · v${KeyboardConstants.APP_VERSION}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFamily),
                    color = PrinceColors.Muted,
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SOCIAL_LINKS.forEach { link ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = PrinceColors.Panel,
                    border = BorderStroke(1.dp, PrinceColors.Edge),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { uriHandler.openUri(link.url) }
                        .testTag(link.testTag),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(link.titleRes),
                                style = MaterialTheme.typography.titleMedium,
                                color = PrinceColors.Ivory,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = link.subtitle,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFamily),
                                color = PrinceColors.Gold,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            tint = PrinceColors.Muted,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}
