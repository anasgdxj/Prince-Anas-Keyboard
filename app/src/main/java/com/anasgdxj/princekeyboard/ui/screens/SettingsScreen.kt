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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import com.anasgdxj.princekeyboard.data.KeyboardSettings
import com.anasgdxj.princekeyboard.ui.components.ScreenHeader
import com.anasgdxj.princekeyboard.ui.theme.MonoFamily
import com.anasgdxj.princekeyboard.ui.theme.PrinceColors
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    settings: KeyboardSettings,
    onUpdate: ((KeyboardSettings) -> KeyboardSettings) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader(title = stringResource(R.string.settings_title), onBack = onBack)

        ToggleSettingCard(
            title = stringResource(R.string.settings_suggestions_title),
            description = stringResource(R.string.settings_suggestions_desc),
            checked = settings.suggestionsEnabled,
            onCheckedChange = { checked -> onUpdate { it.copy(suggestionsEnabled = checked) } },
            testTag = "toggle_suggestions",
        )

        ToggleSettingCard(
            title = stringResource(R.string.settings_number_row_title),
            description = stringResource(R.string.settings_number_row_desc),
            checked = settings.numberRowEnabled,
            onCheckedChange = { checked -> onUpdate { it.copy(numberRowEnabled = checked) } },
            testTag = "toggle_number_row",
        )

        ToggleSettingCard(
            title = stringResource(R.string.settings_vibration_title),
            description = stringResource(R.string.settings_vibration_desc),
            checked = settings.vibrationEnabled,
            onCheckedChange = { checked -> onUpdate { it.copy(vibrationEnabled = checked) } },
            testTag = "toggle_vibration",
        )

        ToggleSettingCard(
            title = stringResource(R.string.settings_sound_title),
            description = stringResource(R.string.settings_sound_desc),
            checked = settings.soundEnabled,
            onCheckedChange = { checked -> onUpdate { it.copy(soundEnabled = checked) } },
            testTag = "toggle_sound",
        )

        // Key Height Slider Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = PrinceColors.Panel,
            border = BorderStroke(1.dp, PrinceColors.Edge),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.settings_key_height_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = PrinceColors.Ivory,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "${settings.keyHeightDp} dp",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFamily),
                        color = PrinceColors.Gold,
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Slider(
                    value = settings.keyHeightDp.toFloat(),
                    onValueChange = { raw ->
                        val stepped = ((raw / 2f).roundToInt() * 2).coerceIn(40, 60)
                        onUpdate { it.copy(keyHeightDp = stepped) }
                    },
                    valueRange = 40f..60f,
                    steps = 9,
                    colors = SliderDefaults.colors(
                        thumbColor = PrinceColors.Gold,
                        activeTrackColor = PrinceColors.Gold,
                        inactiveTrackColor = PrinceColors.Raised,
                        activeTickColor = PrinceColors.Night.copy(alpha = 0.25f),
                        inactiveTickColor = PrinceColors.Edge,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("key_height_slider"),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    listOf("40", "50", "60").forEach { label ->
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = PrinceColors.Muted,
                        )
                    }
                }
            }
        }

        Text(
            text = stringResource(R.string.settings_footer_note),
            style = MaterialTheme.typography.bodySmall,
            color = PrinceColors.Muted,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}

@Composable
private fun ToggleSettingCard(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = PrinceColors.Panel,
        border = BorderStroke(1.dp, PrinceColors.Edge),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onCheckedChange(!checked) },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = PrinceColors.Ivory,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = PrinceColors.Muted,
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = PrinceColors.Night,
                    checkedTrackColor = PrinceColors.Gold,
                    checkedBorderColor = PrinceColors.Gold,
                    uncheckedThumbColor = PrinceColors.Ivory,
                    uncheckedTrackColor = PrinceColors.Raised,
                    uncheckedBorderColor = PrinceColors.Edge,
                ),
                modifier = Modifier.testTag(testTag),
            )
        }
    }
}
