package com.anasgdxj.princekeyboard.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.anasgdxj.princekeyboard.R
import com.anasgdxj.princekeyboard.data.KeyboardShortcut
import com.anasgdxj.princekeyboard.data.ShortcutFileCodec
import com.anasgdxj.princekeyboard.data.ToastTone
import com.anasgdxj.princekeyboard.ui.components.ScreenHeader
import com.anasgdxj.princekeyboard.ui.theme.MonoFamily
import com.anasgdxj.princekeyboard.ui.theme.PrinceColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ShortcutsScreen(
    entries: List<KeyboardShortcut>,
    onSave: (key: String, value: String, previousKey: String?) -> Unit,
    onDelete: (key: String) -> Unit,
    onImport: (content: String, byteSize: Long) -> Unit,
    onExportJson: () -> String,
    onExportCsv: () -> String,
    onNotify: (String, ToastTone) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var editorOpen by remember { mutableStateOf(false) }
    var editingKey by remember { mutableStateOf<String?>(null) }
    var keyInput by remember { mutableStateOf("") }
    var valueInput by remember { mutableStateOf("") }
    var formError by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    val filteredEntries = remember(entries, searchQuery) {
        val query = searchQuery.trim()
        if (query.isEmpty()) entries else entries.filter { entry ->
            entry.key.contains(query, ignoreCase = true) ||
                entry.value.contains(query, ignoreCase = true)
        }
    }

    val saveErrorFallback = stringResource(R.string.shortcuts_save_error)
    val importErrorFallback = stringResource(R.string.shortcuts_import_error)
    val exportJsonToast = stringResource(R.string.shortcuts_export_json_toast)
    val exportCsvToast = stringResource(R.string.shortcuts_export_csv_toast)

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            try {
                val (text, size) = withContext(Dispatchers.IO) {
                    val bytes = context.contentResolver.openInputStream(uri)?.use(ShortcutFileCodec::readImportBytes)
                        ?: throw IllegalArgumentException(importErrorFallback)
                    bytes.toString(Charsets.UTF_8) to bytes.size.toLong()
                }
                onImport(text, size)
            } catch (e: Exception) {
                onNotify(e.message ?: importErrorFallback, ToastTone.ERROR)
            }
        }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            try {
                val payload = onExportJson()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(payload.toByteArray(Charsets.UTF_8))
                    } ?: throw IllegalStateException("تعذر فتح الملف للكتابة.")
                }
                onNotify(exportJsonToast, ToastTone.NEUTRAL)
            } catch (e: Exception) {
                onNotify(e.message ?: "تعذر تصدير ملف JSON.", ToastTone.ERROR)
            }
        }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            try {
                val payload = onExportCsv()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(payload.toByteArray(Charsets.UTF_8))
                    } ?: throw IllegalStateException("تعذر فتح الملف للكتابة.")
                }
                onNotify(exportCsvToast, ToastTone.NEUTRAL)
            } catch (e: Exception) {
                onNotify(e.message ?: "تعذر تصدير ملف CSV.", ToastTone.ERROR)
            }
        }
    }

    fun openEditor(entry: KeyboardShortcut?) {
        editingKey = entry?.key
        keyInput = entry?.key.orEmpty()
        valueInput = entry?.value.orEmpty()
        formError = null
        editorOpen = true
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader(title = stringResource(R.string.shortcuts_title), onBack = onBack)

        Text(
            text = stringResource(R.string.shortcuts_description),
            style = MaterialTheme.typography.bodyLarge,
            color = PrinceColors.Muted,
        )

        Button(
            onClick = { openEditor(null) },
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = PrinceColors.Gold,
                contentColor = PrinceColors.Night,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .testTag("shortcuts_add_button"),
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.size(6.dp))
            Text(
                text = stringResource(R.string.shortcuts_add),
                style = MaterialTheme.typography.labelLarge,
            )
        }

        // Import / Export JSON / Export CSV row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ShortcutFileAction(
                label = stringResource(R.string.shortcuts_import),
                icon = {
                    Icon(
                        imageVector = Icons.Default.Upload,
                        contentDescription = null,
                        tint = PrinceColors.Gold,
                        modifier = Modifier.size(16.dp),
                    )
                },
                onClick = {
                    importLauncher.launch(
                        arrayOf("application/json", "text/csv", "text/plain", "*/*"),
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("shortcuts_import_button"),
            )

            ShortcutFileAction(
                label = stringResource(R.string.shortcuts_export_json),
                icon = {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = null,
                        tint = PrinceColors.Gold,
                        modifier = Modifier.size(16.dp),
                    )
                },
                onClick = { exportJsonLauncher.launch("prince-anas-shortcuts.json") },
                modifier = Modifier
                    .weight(1f)
                    .testTag("shortcuts_export_json_button"),
            )

            ShortcutFileAction(
                label = stringResource(R.string.shortcuts_export_csv),
                icon = {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = null,
                        tint = PrinceColors.Gold,
                        modifier = Modifier.size(16.dp),
                    )
                },
                onClick = { exportCsvLauncher.launch("prince-anas-shortcuts.csv") },
                modifier = Modifier
                    .weight(1f)
                    .testTag("shortcuts_export_csv_button"),
            )
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            label = { Text(stringResource(R.string.shortcuts_search_label)) },
            modifier = Modifier.fillMaxWidth().testTag("shortcuts_search_field"),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.shortcuts_close),
                            tint = PrinceColors.Muted,
                        )
                    }
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = PrinceColors.Panel,
                unfocusedContainerColor = PrinceColors.Panel,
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
            text = stringResource(R.string.shortcuts_count, filteredEntries.size, entries.size),
            style = MaterialTheme.typography.labelSmall,
            color = PrinceColors.Muted,
            modifier = Modifier.fillMaxWidth().testTag("shortcuts_count"),
        )

        if (filteredEntries.isEmpty() && entries.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = PrinceColors.Panel.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, PrinceColors.Edge),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
            ) {
                Text(
                    text = stringResource(R.string.shortcuts_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = PrinceColors.Muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 36.dp),
                )
            }
        } else if (filteredEntries.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = PrinceColors.Panel.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, PrinceColors.Edge),
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            ) {
                Text(
                    text = stringResource(R.string.shortcuts_no_results),
                    style = MaterialTheme.typography.bodyLarge,
                    color = PrinceColors.Muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp),
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 560.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(filteredEntries, key = { it.key }) { entry ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = PrinceColors.Panel,
                        border = BorderStroke(1.dp, PrinceColors.Edge),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("shortcut_card_${entry.key}"),
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                            Text(
                                text = entry.key,
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFamily),
                                color = PrinceColors.Gold,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = entry.value,
                                style = MaterialTheme.typography.bodyLarge,
                                color = PrinceColors.Ivory,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                TextButton(
                                    onClick = { openEditor(entry) },
                                    modifier = Modifier.testTag("shortcut_edit_${entry.key}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = null,
                                        tint = PrinceColors.Gold,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.size(4.dp))
                                    Text(
                                        text = stringResource(R.string.shortcuts_edit),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = PrinceColors.Gold,
                                    )
                                }
                                TextButton(
                                    onClick = { onDelete(entry.key) },
                                    modifier = Modifier.testTag("shortcut_delete_${entry.key}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = null,
                                        tint = PrinceColors.Danger,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.size(4.dp))
                                    Text(
                                        text = stringResource(R.string.shortcuts_delete),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = PrinceColors.Danger,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (editorOpen) {
        Dialog(onDismissRequest = { editorOpen = false }) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = PrinceColors.Panel,
                border = BorderStroke(1.dp, PrinceColors.Edge),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(
                                if (editingKey != null) R.string.shortcuts_dialog_edit
                                else R.string.shortcuts_dialog_new,
                            ),
                            style = MaterialTheme.typography.titleLarge,
                            color = PrinceColors.Ivory,
                        )
                        IconButton(onClick = { editorOpen = false }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.shortcuts_close),
                                tint = PrinceColors.Muted,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.shortcuts_key_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = PrinceColors.Muted,
                        )
                        OutlinedTextField(
                            value = keyInput,
                            onValueChange = {
                                if (it.length <= ShortcutFileCodec.MAX_KEY_LENGTH) {
                                    keyInput = it
                                    formError = null
                                }
                            },
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.shortcuts_key_placeholder),
                                    color = PrinceColors.Muted.copy(alpha = 0.6f),
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = PrinceColors.Night,
                                unfocusedContainerColor = PrinceColors.Night,
                                focusedBorderColor = PrinceColors.Gold,
                                unfocusedBorderColor = PrinceColors.Edge,
                                cursorColor = PrinceColors.Gold,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("shortcut_key_input"),
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.shortcuts_value_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = PrinceColors.Muted,
                        )
                        OutlinedTextField(
                            value = valueInput,
                            onValueChange = {
                                if (it.length <= ShortcutFileCodec.MAX_VALUE_LENGTH) {
                                    valueInput = it
                                    formError = null
                                }
                            },
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.shortcuts_value_placeholder),
                                    color = PrinceColors.Muted.copy(alpha = 0.6f),
                                )
                            },
                            minLines = 3,
                            maxLines = 5,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = PrinceColors.Night,
                                unfocusedContainerColor = PrinceColors.Night,
                                focusedBorderColor = PrinceColors.Gold,
                                unfocusedBorderColor = PrinceColors.Edge,
                                cursorColor = PrinceColors.Gold,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("shortcut_value_input"),
                        )
                    }

                    formError?.let { errorMsg ->
                        Text(
                            text = errorMsg,
                            style = MaterialTheme.typography.bodySmall,
                            color = PrinceColors.Danger,
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(
                            onClick = { editorOpen = false },
                            modifier = Modifier.testTag("shortcut_cancel_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.shortcuts_cancel),
                                style = MaterialTheme.typography.labelLarge,
                                color = PrinceColors.Muted,
                            )
                        }
                        Button(
                            onClick = {
                                try {
                                    onSave(keyInput, valueInput, editingKey)
                                    editorOpen = false
                                } catch (e: Exception) {
                                    formError = e.message ?: saveErrorFallback
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PrinceColors.Gold,
                                contentColor = PrinceColors.Night,
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("shortcut_save_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.shortcuts_save),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShortcutFileAction(
    label: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = PrinceColors.Panel,
        border = BorderStroke(1.dp, PrinceColors.Edge),
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        ) {
            icon()
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = PrinceColors.Gold,
            )
        }
    }
}
