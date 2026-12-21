package com.anasgdxj.princekeyboard.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.anasgdxj.princekeyboard.R
import com.anasgdxj.princekeyboard.data.AppBackupCodec
import com.anasgdxj.princekeyboard.data.KeyboardSettings
import com.anasgdxj.princekeyboard.data.ToastTone
import com.anasgdxj.princekeyboard.engine.KeyFeedback
import com.anasgdxj.princekeyboard.data.SwipeGestureAction
import com.anasgdxj.princekeyboard.ui.components.ScreenHeader
import com.anasgdxj.princekeyboard.ui.theme.MonoFamily
import com.anasgdxj.princekeyboard.ui.theme.PrinceColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    settings: KeyboardSettings,
    onUpdate: ((KeyboardSettings) -> KeyboardSettings) -> Unit,
    onExportBackup: () -> String,
    onImportBackup: (String, Long) -> Unit,
    onNotify: (String, ToastTone) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val keyFeedback = remember(context) { KeyFeedback(context) }
    DisposableEffect(keyFeedback) {
        onDispose { keyFeedback.close() }
    }
    val backupExportedToast = stringResource(R.string.settings_backup_exported)
    val backupExportError = stringResource(R.string.settings_backup_export_error)
    val backupImportError = stringResource(R.string.settings_backup_import_error)
    var pendingBackupContent by remember { mutableStateOf<String?>(null) }
    var pendingBackupShortcutCount by remember { mutableStateOf(0) }
    var audioPermissionGranted by remember(context) {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO,
            ) == PackageManager.PERMISSION_GRANTED,
        )
    }
    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        audioPermissionGranted = granted
        onUpdate { it.copy(voiceInputEnabled = granted) }
        if (!granted) {
            onNotify(
                context.getString(R.string.settings_voice_permission_denied),
                ToastTone.ERROR,
            )
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            try {
                val payload = onExportBackup()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { output ->
                        output.write(payload.toByteArray(Charsets.UTF_8))
                    } ?: throw IllegalStateException("تعذر فتح ملف النسخة الاحتياطية للكتابة.")
                }
                onNotify(backupExportedToast, ToastTone.NEUTRAL)
            } catch (error: Exception) {
                onNotify(error.message ?: backupExportError, ToastTone.ERROR)
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            try {
                val preview = withContext(Dispatchers.IO) {
                    val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
                        val output = java.io.ByteArrayOutputStream()
                        val buffer = ByteArray(8 * 1024)
                        var total = 0
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            total += count
                            if (total > AppBackupCodec.MAX_BACKUP_BYTES) {
                                throw IllegalArgumentException("حجم النسخة الاحتياطية يتجاوز 2 ميغابايت.")
                            }
                            output.write(buffer, 0, count)
                        }
                        output.toByteArray()
                    } ?: throw IllegalArgumentException(backupImportError)
                    val content = bytes.toString(Charsets.UTF_8)
                    val validated = AppBackupCodec.decode(content, bytes.size.toLong())
                    content to validated.shortcuts.size
                }
                pendingBackupContent = preview.first
                pendingBackupShortcutCount = preview.second
            } catch (error: Exception) {
                onNotify(error.message ?: backupImportError, ToastTone.ERROR)
            }
        }
    }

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
            title = stringResource(R.string.settings_key_popup_title),
            description = stringResource(R.string.settings_key_popup_desc),
            checked = settings.showKeyPopup,
            onCheckedChange = { checked -> onUpdate { it.copy(showKeyPopup = checked) } },
            testTag = "toggle_key_press_popup",
        )

        ToggleSettingCard(
            title = stringResource(R.string.settings_auto_capitalization_title),
            description = stringResource(R.string.settings_auto_capitalization_desc),
            checked = settings.autoCapitalizationEnabled,
            onCheckedChange = { checked -> onUpdate { it.copy(autoCapitalizationEnabled = checked) } },
            testTag = "toggle_auto_capitalization",
        )

        ToggleSettingCard(
            title = stringResource(R.string.settings_double_space_period_title),
            description = stringResource(R.string.settings_double_space_period_desc),
            checked = settings.doubleSpacePeriodEnabled,
            onCheckedChange = { checked -> onUpdate { it.copy(doubleSpacePeriodEnabled = checked) } },
            testTag = "toggle_double_space_period",
        )

        ToggleSettingCard(
            title = stringResource(R.string.settings_diacritics_row_title),
            description = stringResource(R.string.settings_diacritics_row_desc),
            checked = settings.diacriticsRowEnabled,
            onCheckedChange = { checked -> onUpdate { it.copy(diacriticsRowEnabled = checked) } },
            testTag = "toggle_diacritics_row",
        )

        ToggleSettingCard(
            title = stringResource(R.string.settings_swipe_typing_title),
            description = stringResource(R.string.settings_swipe_typing_desc),
            checked = settings.swipeTypingEnabled,
            onCheckedChange = { checked -> onUpdate { it.copy(swipeTypingEnabled = checked) } },
            testTag = "toggle_swipe_typing",
        )

        ToggleSettingCard(
            title = stringResource(R.string.settings_voice_input_title),
            description = stringResource(R.string.settings_voice_input_desc),
            checked = settings.voiceInputEnabled && audioPermissionGranted,
            onCheckedChange = { checked ->
                if (!checked) {
                    onUpdate { it.copy(voiceInputEnabled = false) }
                } else if (audioPermissionGranted) {
                    onUpdate { it.copy(voiceInputEnabled = true) }
                } else {
                    audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            },
            testTag = "toggle_voice_input",
        )

        ToggleSettingCard(
            title = stringResource(R.string.settings_clipboard_history_title),
            description = stringResource(R.string.settings_clipboard_history_desc),
            checked = settings.clipboardHistoryEnabled,
            onCheckedChange = { checked -> onUpdate { it.copy(clipboardHistoryEnabled = checked) } },
            testTag = "toggle_clipboard_history",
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

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = PrinceColors.Panel,
            border = BorderStroke(1.dp, PrinceColors.Edge),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.settings_long_press_delay_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = PrinceColors.Ivory,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "${settings.longPressDelayMs} ms",
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFamily),
                    color = PrinceColors.Gold,
                    modifier = Modifier.fillMaxWidth().testTag("long_press_delay_value"),
                )
                Slider(
                    value = settings.longPressDelayMs.coerceIn(250, 700).toFloat(),
                    onValueChange = { raw ->
                        val stepped = (250 + ((raw - 250f) / 50f).roundToInt() * 50)
                            .coerceIn(250, 700)
                        onUpdate { it.copy(longPressDelayMs = stepped) }
                    },
                    valueRange = 250f..700f,
                    steps = 8,
                    colors = SliderDefaults.colors(
                        thumbColor = PrinceColors.Gold,
                        activeTrackColor = PrinceColors.Gold,
                        inactiveTrackColor = PrinceColors.Raised,
                        activeTickColor = PrinceColors.Night.copy(alpha = 0.25f),
                        inactiveTickColor = PrinceColors.Edge,
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("long_press_delay_slider"),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("250 ms", style = MaterialTheme.typography.labelSmall, color = PrinceColors.Muted)
                    Text("700 ms", style = MaterialTheme.typography.labelSmall, color = PrinceColors.Muted)
                }
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.settings_sound_volume_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = PrinceColors.Ivory,
                    )
                    Text(
                        text = "${(settings.soundVolume.coerceIn(0.1f, 1f) * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFamily),
                        color = PrinceColors.Gold,
                    )
                }
                Slider(
                    value = settings.soundVolume.coerceIn(0.1f, 1f),
                    onValueChange = { raw ->
                        val stepped = (raw * 10f).roundToInt() / 10f
                        onUpdate { it.copy(soundVolume = stepped.coerceIn(0.1f, 1f)) }
                    },
                    valueRange = 0.1f..1f,
                    steps = 8,
                    colors = SliderDefaults.colors(
                        thumbColor = PrinceColors.Gold,
                        activeTrackColor = PrinceColors.Gold,
                        inactiveTrackColor = PrinceColors.Raised,
                        activeTickColor = PrinceColors.Night.copy(alpha = 0.25f),
                        inactiveTickColor = PrinceColors.Edge,
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("sound_volume_slider"),
                )
                OutlinedButton(
                    onClick = {
                        keyFeedback.trigger(
                            soundEnabled = true,
                            vibrationEnabled = false,
                            volume = settings.soundVolume,
                        )
                    },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = PrinceColors.Gold),
                    border = BorderStroke(1.dp, PrinceColors.Edge),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp).testTag("sound_test_button"),
                ) {
                    Text(stringResource(R.string.settings_sound_test))
                }
            }
        }

        Text(
            text = stringResource(R.string.settings_gestures_title),
            style = MaterialTheme.typography.titleLarge,
            color = PrinceColors.Ivory,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = stringResource(R.string.settings_gestures_description),
            style = MaterialTheme.typography.bodySmall,
            color = PrinceColors.Muted,
        )
        SwipeGesturePicker(
            title = stringResource(R.string.settings_gesture_right),
            action = settings.swipeGestures.right,
            onSelect = { value -> onUpdate { it.copy(swipeGestures = it.swipeGestures.copy(right = value)) } },
        )
        SwipeGesturePicker(
            title = stringResource(R.string.settings_gesture_left),
            action = settings.swipeGestures.left,
            onSelect = { value -> onUpdate { it.copy(swipeGestures = it.swipeGestures.copy(left = value)) } },
        )
        SwipeGesturePicker(
            title = stringResource(R.string.settings_gesture_up),
            action = settings.swipeGestures.up,
            onSelect = { value -> onUpdate { it.copy(swipeGestures = it.swipeGestures.copy(up = value)) } },
        )
        SwipeGesturePicker(
            title = stringResource(R.string.settings_gesture_down),
            action = settings.swipeGestures.down,
            onSelect = { value -> onUpdate { it.copy(swipeGestures = it.swipeGestures.copy(down = value)) } },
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

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = PrinceColors.Panel,
            border = BorderStroke(1.dp, PrinceColors.Edge),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(R.string.settings_backup_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = PrinceColors.Ivory,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = stringResource(R.string.settings_backup_description),
                    style = MaterialTheme.typography.bodySmall,
                    color = PrinceColors.Muted,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = { exportBackupLauncher.launch("prince-anas-keyboard-backup.json") },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PrinceColors.Gold,
                            contentColor = PrinceColors.Night,
                        ),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("settings_backup_export"),
                    ) {
                        Text(stringResource(R.string.settings_backup_export))
                    }
                    OutlinedButton(
                        onClick = { importBackupLauncher.launch(arrayOf("application/json", "text/*")) },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = PrinceColors.Ivory),
                        border = BorderStroke(1.dp, PrinceColors.Edge),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("settings_backup_import"),
                    ) {
                        Text(stringResource(R.string.settings_backup_import))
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

    if (pendingBackupContent != null) {
        AlertDialog(
            onDismissRequest = {
                pendingBackupContent = null
                pendingBackupShortcutCount = 0
            },
            title = {
                Text(
                    text = stringResource(R.string.settings_backup_confirm_title),
                    color = PrinceColors.Ivory,
                )
            },
            text = {
                Text(
                    text = stringResource(
                        R.string.settings_backup_confirm_message,
                        pendingBackupShortcutCount,
                    ),
                    color = PrinceColors.Muted,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val content = pendingBackupContent ?: return@TextButton
                        pendingBackupContent = null
                        pendingBackupShortcutCount = 0
                        try {
                            onImportBackup(content, content.toByteArray(Charsets.UTF_8).size.toLong())
                        } catch (error: Exception) {
                            onNotify(error.message ?: backupImportError, ToastTone.ERROR)
                        }
                    },
                ) {
                    Text(
                        text = stringResource(R.string.settings_backup_confirm),
                        color = PrinceColors.Gold,
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        pendingBackupContent = null
                        pendingBackupShortcutCount = 0
                    },
                ) {
                    Text(
                        text = stringResource(R.string.settings_backup_cancel),
                        color = PrinceColors.Muted,
                    )
                }
            },
            containerColor = PrinceColors.Panel,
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

@Composable
private fun SwipeGesturePicker(
    title: String,
    action: SwipeGestureAction,
    onSelect: (SwipeGestureAction) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = PrinceColors.Panel,
        border = BorderStroke(1.dp, PrinceColors.Edge),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = PrinceColors.Ivory,
                fontWeight = FontWeight.SemiBold,
            )
            Box {
                OutlinedButton(
                    onClick = { expanded = true },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
                    border = BorderStroke(1.dp, PrinceColors.Edge),
                ) {
                    Text(
                        text = stringResource(action.labelResource()),
                        color = PrinceColors.Ivory,
                    )
                }
                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                ) {
                    SwipeGestureAction.entries.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(stringResource(option.labelResource())) },
                            onClick = {
                                expanded = false
                                onSelect(option)
                            },
                        )
                    }
                }
            }
        }
    }
}

@androidx.annotation.StringRes
private fun SwipeGestureAction.labelResource(): Int = when (this) {
    SwipeGestureAction.NONE -> R.string.gesture_action_none
    SwipeGestureAction.DELETE_WORD -> R.string.gesture_action_delete_word
    SwipeGestureAction.OPEN_SETTINGS -> R.string.gesture_action_open_settings
    SwipeGestureAction.HIDE_KEYBOARD -> R.string.gesture_action_hide_keyboard
    SwipeGestureAction.PASTE_FROM_CLIPBOARD -> R.string.gesture_action_paste
    SwipeGestureAction.ACCEPT_SUGGESTION -> R.string.gesture_action_accept_suggestion
    SwipeGestureAction.NEXT_LANGUAGE -> R.string.gesture_action_next_language
    SwipeGestureAction.PREVIOUS_LANGUAGE -> R.string.gesture_action_previous_language
    SwipeGestureAction.MOVE_CURSOR_RIGHT -> R.string.gesture_action_cursor_right
    SwipeGestureAction.MOVE_CURSOR_LEFT -> R.string.gesture_action_cursor_left
    SwipeGestureAction.MOVE_CURSOR_UP -> R.string.gesture_action_cursor_up
    SwipeGestureAction.MOVE_CURSOR_DOWN -> R.string.gesture_action_cursor_down
    SwipeGestureAction.TOGGLE_SYMBOLS -> R.string.gesture_action_toggle_symbols
    SwipeGestureAction.TOGGLE_CAPS_LOCK -> R.string.gesture_action_caps_lock
    SwipeGestureAction.START_VOICE -> R.string.gesture_action_start_voice
}
