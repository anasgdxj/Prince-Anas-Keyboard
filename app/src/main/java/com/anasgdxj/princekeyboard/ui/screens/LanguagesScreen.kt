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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.anasgdxj.princekeyboard.ui.components.ScreenHeader
import com.anasgdxj.princekeyboard.ui.theme.PrinceColors

@Composable
fun LanguagesScreen(
    arabicDefault: Boolean,
    onSelect: (Boolean) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val options = listOf(
        Triple(true, R.string.languages_arabic_label, R.string.languages_arabic_detail),
        Triple(false, R.string.languages_english_label, R.string.languages_english_detail),
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ScreenHeader(title = stringResource(R.string.languages_title), onBack = onBack)

        Text(
            text = stringResource(R.string.languages_description),
            style = MaterialTheme.typography.bodyLarge,
            color = PrinceColors.Muted,
        )

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            options.forEach { (isArabic, labelRes, detailRes) ->
                val selected = arabicDefault == isArabic
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (selected) PrinceColors.Raised else PrinceColors.Panel,
                    border = BorderStroke(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) PrinceColors.Gold else PrinceColors.Edge,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 72.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onSelect(isArabic) }
                        .testTag(if (isArabic) "language_option_ar" else "language_option_en"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .border(
                                    width = 2.dp,
                                    color = if (selected) PrinceColors.Gold else PrinceColors.Muted,
                                    shape = CircleShape,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(PrinceColors.Gold),
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(labelRes),
                                style = MaterialTheme.typography.titleMedium,
                                color = PrinceColors.Ivory,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(detailRes),
                                style = MaterialTheme.typography.bodySmall,
                                color = PrinceColors.Muted,
                            )
                        }

                        if (selected) {
                            Text(
                                text = stringResource(R.string.languages_start_badge),
                                style = MaterialTheme.typography.labelMedium,
                                color = PrinceColors.Gold,
                            )
                        }
                    }
                }
            }
        }

        Text(
            text = stringResource(R.string.languages_note),
            style = MaterialTheme.typography.bodySmall,
            color = PrinceColors.Muted,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}
