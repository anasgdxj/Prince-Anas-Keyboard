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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.anasgdxj.princekeyboard.R
import com.anasgdxj.princekeyboard.data.ArabicDecorationStyle
import com.anasgdxj.princekeyboard.data.ArabicTextDecorations
import com.anasgdxj.princekeyboard.ui.components.ScreenHeader
import com.anasgdxj.princekeyboard.ui.theme.PrinceColors

@Composable
fun DecorationScreen(
    onNotify: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val clipboard = LocalClipboardManager.current
    var sourceText by rememberSaveable { mutableStateOf("") }
    var selectedStyleId by rememberSaveable { mutableStateOf(ArabicDecorationStyle.ROYAL.id) }
    val selectedStyle = remember(selectedStyleId) {
        ArabicDecorationStyle.entries.firstOrNull { it.id == selectedStyleId }
            ?: ArabicDecorationStyle.ROYAL
    }
    val decoratedText = remember(sourceText, selectedStyle) {
        ArabicTextDecorations.decorate(sourceText, selectedStyle)
    }
    val sample = stringResource(R.string.decorations_sample)
    val copiedMessage = stringResource(R.string.decorations_copied)
    val copyErrorMessage = stringResource(R.string.decorations_copy_error)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader(
            title = stringResource(R.string.decorations_title),
            onBack = onBack,
        )

        Text(
            text = stringResource(R.string.decorations_description),
            style = MaterialTheme.typography.bodyMedium,
            color = PrinceColors.Muted,
        )

        OutlinedTextField(
            value = sourceText,
            onValueChange = { sourceText = it },
            label = { Text(stringResource(R.string.decorations_input_label)) },
            placeholder = { Text(stringResource(R.string.decorations_input_placeholder)) },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("decoration_input"),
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

        Text(
            text = stringResource(R.string.decorations_styles_title),
            style = MaterialTheme.typography.titleMedium,
            color = PrinceColors.Ivory,
            fontWeight = FontWeight.SemiBold,
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ArabicTextDecorations.styles.forEach { style ->
                val selected = selectedStyle == style
                Surface(
                    color = if (selected) PrinceColors.Raised else PrinceColors.Panel,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) PrinceColors.Gold else PrinceColors.Edge,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .testTag("decoration_style_${style.id}"),
                    onClick = { selectedStyleId = style.id },
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text(
                            text = style.title,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) PrinceColors.Gold else PrinceColors.Ivory,
                        )
                        Text(
                            text = style.apply(sourceText.ifBlank { sample }),
                            style = MaterialTheme.typography.bodyLarge,
                            color = PrinceColors.Ivory,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("decoration_preview"),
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("decoration_copy_button"),
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = null,
                    )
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
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ArabicTextDecorations.diacritics.forEachIndexed { index, diacritic ->
                Surface(
                    color = PrinceColors.Raised,
                    border = BorderStroke(1.dp, PrinceColors.Edge),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .heightIn(min = 54.dp)
                        .clip(RoundedCornerShape(12.dp))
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
