package com.anasgdxj.princekeyboard.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.anasgdxj.princekeyboard.R
import com.anasgdxj.princekeyboard.data.ArabicTextDecorations
import com.anasgdxj.princekeyboard.data.DecorationGroup
import com.anasgdxj.princekeyboard.data.DecorationPreferences
import com.anasgdxj.princekeyboard.ui.components.ScreenHeader
import com.anasgdxj.princekeyboard.ui.theme.PrinceColors

@Composable
fun DecorationScreen(
    onNotify: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val preferenceStore = remember(context) { DecorationPreferences(context) }
    var sourceText by rememberSaveable { mutableStateOf("") }
    val savedStyleId = remember(preferenceStore) { preferenceStore.selectedOptionId() }
    var selectedGroup by rememberSaveable {
        mutableStateOf(
            ArabicTextDecorations.options.firstOrNull { it.id == savedStyleId }?.group
                ?: DecorationGroup.GIRLS,
        )
    }
    var selectedStyleId by rememberSaveable { mutableStateOf(savedStyleId) }
    var enabledIds by remember { mutableStateOf(preferenceStore.enabledOptionIds()) }

    val groupOptions = remember(selectedGroup) { ArabicTextDecorations.optionsFor(selectedGroup) }
    val enabledOptions = groupOptions.filter { it.id in enabledIds }
    val selectedOption = enabledOptions.firstOrNull { it.id == selectedStyleId }
        ?: enabledOptions.firstOrNull()
    val decoratedText = remember(sourceText, selectedOption) {
        selectedOption?.apply(sourceText).orEmpty()
    }
    val sample = stringResource(R.string.decorations_sample)
    val copiedMessage = stringResource(R.string.decorations_copied)
    val copyErrorMessage = stringResource(R.string.decorations_copy_error)
    val clipboardEmptyMessage = stringResource(R.string.decorations_clipboard_empty)
    val resetDoneMessage = stringResource(R.string.decorations_reset_done)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader(title = stringResource(R.string.decorations_title), onBack = onBack)

        Text(
            text = stringResource(R.string.decorations_description),
            style = MaterialTheme.typography.bodyMedium,
            color = PrinceColors.Muted,
        )

        OutlinedButton(
            onClick = {
                preferenceStore.resetAll()
                enabledIds = ArabicTextDecorations.options.map { it.id }.toSet()
                selectedStyleId = ArabicTextDecorations.optionsFor(selectedGroup).firstOrNull()?.id.orEmpty()
                preferenceStore.setSelectedOptionId(selectedStyleId)
                onNotify(resetDoneMessage)
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp)
                .testTag("decorations_reset_all"),
        ) {
            Text(stringResource(R.string.decorations_reset_all))
        }

        OutlinedTextField(
            value = sourceText,
            onValueChange = { sourceText = it },
            label = { Text(stringResource(R.string.decorations_input_label)) },
            placeholder = { Text(stringResource(R.string.decorations_input_placeholder)) },
            modifier = Modifier.fillMaxWidth().testTag("decoration_input"),
            minLines = 3,
            maxLines = 6,
            shape = RoundedCornerShape(14.dp),
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = PrinceColors.Ivory),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = PrinceColors.Night,
                unfocusedContainerColor = PrinceColors.Night,
                focusedBorderColor = PrinceColors.Gold,
                unfocusedBorderColor = PrinceColors.Edge,
                focusedTextColor = PrinceColors.Ivory,
                unfocusedTextColor = PrinceColors.Ivory,
                focusedLabelColor = PrinceColors.Gold,
                unfocusedLabelColor = PrinceColors.Muted,
                cursorColor = PrinceColors.Gold,
            ),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = {
                    val pasted = clipboard.getText()?.text
                    if (pasted.isNullOrBlank()) onNotify(clipboardEmptyMessage) else sourceText = pasted
                },
                modifier = Modifier.weight(1f).heightIn(min = 46.dp),
            ) {
                Text(stringResource(R.string.decorations_paste_button))
            }
            OutlinedButton(
                onClick = { sourceText = "" },
                enabled = sourceText.isNotEmpty(),
                modifier = Modifier.weight(1f).heightIn(min = 46.dp),
            ) {
                Text(stringResource(R.string.decorations_clear_button))
            }
        }

        Text(
            text = stringResource(R.string.decorations_groups_title),
            style = MaterialTheme.typography.titleMedium,
            color = PrinceColors.Ivory,
            fontWeight = FontWeight.SemiBold,
        )

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DecorationGroup.entries.forEach { group ->
                FilterChip(
                    selected = selectedGroup == group,
                    onClick = {
                        selectedGroup = group
                        selectedStyleId = ArabicTextDecorations.optionsFor(group)
                            .firstOrNull { it.id in enabledIds }?.id.orEmpty()
                        if (selectedStyleId.isNotBlank()) {
                            preferenceStore.setSelectedOptionId(selectedStyleId)
                        }
                    },
                    label = {
                        Text(
                            stringResource(
                                when (group) {
                                    DecorationGroup.GIRLS -> R.string.decorations_group_girls
                                    DecorationGroup.BOYS -> R.string.decorations_group_boys
                                    DecorationGroup.COPY_PASTE -> R.string.decorations_group_copy_paste
                                    DecorationGroup.CLASSIC_V3 -> R.string.decorations_group_v3
                                },
                            ),
                        )
                    },
                )
            }
        }

        Text(
            text = stringResource(R.string.decorations_styles_title),
            style = MaterialTheme.typography.titleMedium,
            color = PrinceColors.Ivory,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = stringResource(R.string.decorations_toggle_hint),
            style = MaterialTheme.typography.bodySmall,
            color = PrinceColors.Muted,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = {
                    val ids = groupOptions.map { it.id }
                    preferenceStore.setEnabled(ids, true)
                    enabledIds = enabledIds + ids
                    if (selectedStyleId !in enabledIds) {
                        selectedStyleId = groupOptions.firstOrNull()?.id.orEmpty()
                    }
                    if (selectedStyleId.isNotBlank()) preferenceStore.setSelectedOptionId(selectedStyleId)
                },
                modifier = Modifier.weight(1f).heightIn(min = 44.dp),
            ) { Text(stringResource(R.string.decorations_enable_group)) }
            OutlinedButton(
                onClick = {
                    val ids = groupOptions.map { it.id }.toSet()
                    preferenceStore.setEnabled(ids, false)
                    enabledIds = enabledIds - ids
                    if (selectedStyleId in ids) {
                        selectedStyleId = ArabicTextDecorations.options.firstOrNull { it.id in enabledIds }?.id.orEmpty()
                        if (selectedStyleId.isNotBlank()) preferenceStore.setSelectedOptionId(selectedStyleId)
                    }
                },
                modifier = Modifier.weight(1f).heightIn(min = 44.dp),
            ) { Text(stringResource(R.string.decorations_disable_group)) }
        }

        if (enabledOptions.isEmpty()) {
            Surface(
                color = PrinceColors.Raised,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(R.string.decorations_no_active_styles),
                    color = PrinceColors.Muted,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(14.dp),
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            groupOptions.forEach { option ->
                val enabled = option.id in enabledIds
                val selected = selectedOption?.id == option.id
                Surface(
                    color = if (selected) PrinceColors.Raised else PrinceColors.Panel,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) PrinceColors.Gold else PrinceColors.Edge,
                    ),
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                        .testTag("decoration_style_${option.id}"),
                    onClick = {
                        if (enabled) {
                            selectedStyleId = option.id
                            preferenceStore.setSelectedOptionId(option.id)
                        }
                    },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = option.title,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) PrinceColors.Gold else PrinceColors.Ivory,
                            )
                            Text(
                                text = option.apply(sourceText.ifBlank { sample }),
                                style = MaterialTheme.typography.bodyLarge,
                                color = PrinceColors.Ivory,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        Switch(
                            checked = enabled,
                            onCheckedChange = { checked ->
                                preferenceStore.setEnabled(option.id, checked)
                                val updated = if (checked) enabledIds + option.id else enabledIds - option.id
                                enabledIds = updated
                                if (!checked && selectedStyleId == option.id) {
                                    selectedStyleId = groupOptions.firstOrNull { it.id in updated }?.id.orEmpty()
                                    if (selectedStyleId.isNotBlank()) {
                                        preferenceStore.setSelectedOptionId(selectedStyleId)
                                    }
                                } else if (checked && selectedStyleId.isBlank()) {
                                    selectedStyleId = option.id
                                    preferenceStore.setSelectedOptionId(option.id)
                                }
                            },
                        )
                    }
                }
            }
        }

        if (selectedGroup == DecorationGroup.COPY_PASTE) {
            Text(
                text = stringResource(R.string.decorations_quick_symbols),
                style = MaterialTheme.typography.titleMedium,
                color = PrinceColors.Ivory,
                fontWeight = FontWeight.SemiBold,
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ArabicTextDecorations.quickEmoticons.forEachIndexed { index, emoticon ->
                    Surface(
                        color = PrinceColors.Raised,
                        border = BorderStroke(1.dp, PrinceColors.Edge),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.heightIn(min = 44.dp).clip(RoundedCornerShape(12.dp))
                            .testTag("quick_emoticon_${index}"),
                        onClick = {
                            sourceText = if (sourceText.isBlank()) emoticon else "$sourceText $emoticon"
                        },
                    ) {
                        Text(
                            text = emoticon,
                            style = MaterialTheme.typography.bodyLarge,
                            color = PrinceColors.Gold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        }

        Surface(
            color = PrinceColors.Panel,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, PrinceColors.Edge),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(R.string.decorations_preview_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = PrinceColors.Gold,
                )
                Text(
                    text = decoratedText.ifEmpty { stringResource(R.string.decorations_empty) },
                    style = MaterialTheme.typography.bodyLarge,
                    color = PrinceColors.Ivory,
                    modifier = Modifier.fillMaxWidth().testTag("decoration_preview"),
                )
                Button(
                    onClick = {
                        try {
                            clipboard.setText(AnnotatedString(decoratedText))
                            onNotify(copiedMessage)
                        } catch (_: Exception) {
                            onNotify(copyErrorMessage)
                        }
                    },
                    enabled = decoratedText.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrinceColors.Gold,
                        contentColor = PrinceColors.Night,
                        disabledContainerColor = PrinceColors.Raised,
                        disabledContentColor = PrinceColors.Muted,
                    ),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        .testTag("decoration_copy_button"),
                ) {
                    Icon(imageVector = Icons.Default.ContentCopy, contentDescription = null)
                    Spacer(modifier = Modifier.height(0.dp))
                    Text(stringResource(R.string.decorations_copy_button))
                }
            }
        }

        Text(
            text = stringResource(R.string.decorations_diacritics_title),
            style = MaterialTheme.typography.titleMedium,
            color = PrinceColors.Ivory,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = stringResource(R.string.decorations_diacritics_hint),
            style = MaterialTheme.typography.bodySmall,
            color = PrinceColors.Muted,
        )
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ArabicTextDecorations.diacritics.forEachIndexed { index, diacritic ->
                Surface(
                    color = PrinceColors.Raised,
                    border = BorderStroke(1.dp, PrinceColors.Edge),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.heightIn(min = 54.dp).clip(RoundedCornerShape(12.dp))
                        .testTag("diacritic_${index}"),
                    onClick = {
                        sourceText = ArabicTextDecorations.appendDiacritic(sourceText, diacritic)
                    },
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = diacritic.mark,
                            style = MaterialTheme.typography.titleLarge,
                            color = PrinceColors.Gold,
                        )
                        Text(
                            text = diacritic.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = PrinceColors.Muted,
                        )
                    }
                }
            }
        }
    }
}
