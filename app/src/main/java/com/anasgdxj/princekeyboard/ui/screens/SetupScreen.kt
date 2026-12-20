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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.anasgdxj.princekeyboard.R
import com.anasgdxj.princekeyboard.ime.ImeStatusHelper
import com.anasgdxj.princekeyboard.ui.components.BrandMark
import com.anasgdxj.princekeyboard.ui.theme.DisplayLatinFamily
import com.anasgdxj.princekeyboard.ui.theme.PrinceColors

@Composable
fun SetupScreen(
    skipNextTime: Boolean,
    onSkipChange: (Boolean) -> Unit,
    onContinue: () -> Unit,
    onFocusKeyboard: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var imeStatus by remember { mutableStateOf(ImeStatusHelper.getStatus(context)) }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                imeStatus = ImeStatusHelper.getStatus(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val enabledToast = stringResource(R.string.setup_toast_enabled)
    val readyToast = stringResource(R.string.setup_toast_ready)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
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
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    BrandMark(size = 48.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.brand_latin),
                            fontFamily = DisplayLatinFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.4.sp,
                            color = PrinceColors.Gold,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.setup_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = PrinceColors.Ivory,
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.setup_description),
                    style = MaterialTheme.typography.bodyLarge,
                    color = PrinceColors.Muted,
                )

                // Live Android IME status indicators
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusLine(
                        done = imeStatus.isEnabled,
                        text = stringResource(
                            if (imeStatus.isEnabled) R.string.setup_status_enabled
                            else R.string.setup_status_not_enabled,
                        ),
                    )
                    StatusLine(
                        done = imeStatus.isSelected,
                        text = stringResource(
                            if (imeStatus.isSelected) R.string.setup_status_selected
                            else R.string.setup_status_not_selected,
                        ),
                    )
                }
            }
        }

        Button(
            onClick = {
                val opened = ImeStatusHelper.openInputMethodSettings(context)
                if (opened) {
                    onNotify(enabledToast)
                } else {
                    onFocusKeyboard()
                }
            },
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = PrinceColors.Gold,
                contentColor = PrinceColors.Night,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("setup_enable_button"),
        ) {
            Icon(
                imageVector = Icons.Default.Keyboard,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.size(8.dp))
            Text(
                text = stringResource(R.string.setup_enable_try),
                style = MaterialTheme.typography.labelLarge,
            )
        }

        OutlinedButton(
            onClick = {
                val opened = ImeStatusHelper.showInputMethodPicker(context)
                if (opened) {
                    onNotify(readyToast)
                } else {
                    onFocusKeyboard()
                }
            },
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, PrinceColors.Edge),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = PrinceColors.Ivory),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .testTag("setup_select_button"),
        ) {
            Icon(
                imageVector = Icons.Default.TouchApp,
                contentDescription = null,
                tint = PrinceColors.Gold,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.size(8.dp))
            Text(
                text = stringResource(R.string.setup_select_keyboard),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable { onSkipChange(!skipNextTime) }
                .padding(horizontal = 4.dp)
                .testTag("setup_skip_row"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Checkbox(
                checked = skipNextTime,
                onCheckedChange = onSkipChange,
                colors = CheckboxDefaults.colors(
                    checkedColor = PrinceColors.Gold,
                    checkmarkColor = PrinceColors.Night,
                    uncheckedColor = PrinceColors.Edge,
                ),
            )
            Text(
                text = stringResource(R.string.setup_skip_next_time),
                style = MaterialTheme.typography.bodyLarge,
                color = PrinceColors.Muted,
            )
        }

        Button(
            onClick = onContinue,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = PrinceColors.Raised,
                contentColor = PrinceColors.Ivory,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .testTag("setup_continue_button"),
        ) {
            Text(
                text = stringResource(R.string.setup_continue),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun StatusLine(
    done: Boolean,
    text: String,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = PrinceColors.Night.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, if (done) PrinceColors.Gold.copy(alpha = 0.5f) else PrinceColors.Edge),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = if (done) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (done) PrinceColors.Gold else PrinceColors.Muted,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = if (done) PrinceColors.Ivory else PrinceColors.Muted,
            )
        }
    }
}
