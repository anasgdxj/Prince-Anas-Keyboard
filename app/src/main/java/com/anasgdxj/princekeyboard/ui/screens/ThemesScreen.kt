package com.anasgdxj.princekeyboard.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.anasgdxj.princekeyboard.R
import com.anasgdxj.princekeyboard.constants.KeyboardConstants
import com.anasgdxj.princekeyboard.data.KeyboardThemeId
import com.anasgdxj.princekeyboard.data.ThemeOption
import com.anasgdxj.princekeyboard.ui.components.ScreenHeader
import com.anasgdxj.princekeyboard.ui.theme.MonoFamily
import com.anasgdxj.princekeyboard.ui.theme.PrinceColors

@Composable
fun ThemesScreen(
    selectedThemeId: KeyboardThemeId,
    onSelect: (KeyboardThemeId) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ScreenHeader(title = stringResource(R.string.themes_title), onBack = onBack)

        Text(
            text = stringResource(R.string.themes_description),
            style = MaterialTheme.typography.bodyLarge,
            color = PrinceColors.Muted,
        )

        KeyboardConstants.THEME_OPTIONS.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                pair.forEach { option ->
                    ThemeOptionCard(
                        option = option,
                        active = selectedThemeId == option.id,
                        onClick = { onSelect(option.id) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ThemeOptionCard(
    option: ThemeOption,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (active) PrinceColors.Raised else PrinceColors.Panel,
        border = BorderStroke(
            width = if (active) 2.dp else 1.dp,
            color = if (active) PrinceColors.Gold else PrinceColors.Edge,
        ),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("theme_card_${option.id.id}"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = option.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = PrinceColors.Ivory,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = option.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = PrinceColors.Muted,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    if (active) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = PrinceColors.Gold,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    Text(
                        text = stringResource(if (active) R.string.themes_active else R.string.themes_choose),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (active) PrinceColors.Gold else PrinceColors.Muted,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                listOf(option.background, option.key, option.accent, option.text).forEach { swatch ->
                    Box(
                        modifier = Modifier
                            .width(26.dp)
                            .height(14.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(swatch)
                            .border(
                                width = 1.dp,
                                color = PrinceColors.Edge.copy(alpha = 0.8f),
                                shape = RoundedCornerShape(5.dp),
                            ),
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                if (option.legacyIndex.isNotEmpty()) {
                    Text(
                        text = "#${option.legacyIndex}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFamily),
                        color = PrinceColors.Muted,
                    )
                }
            }
        }
    }
}
