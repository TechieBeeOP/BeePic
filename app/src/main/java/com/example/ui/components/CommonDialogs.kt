package com.example.ui.components

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.model.Album
import com.example.model.AlbumSortField
import com.example.model.ExifDetails
import com.example.model.MediaSortField
import com.example.model.SortDirection
import com.example.ui.theme.DangerRed
import com.example.ui.theme.LocalBeePicColors
import com.example.util.FormatUtils
import java.io.File

@Composable
fun beePicTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = MaterialTheme.colorScheme.onSurface,
    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
    focusedBorderColor = LocalBeePicColors.current.accent,
    unfocusedBorderColor = LocalBeePicColors.current.dialogOutline,
    focusedLabelColor = LocalBeePicColors.current.accent,
    unfocusedLabelColor = LocalBeePicColors.current.mutedText,
    cursorColor = LocalBeePicColors.current.accent
)

@Composable
fun beePicRadioColors() = RadioButtonDefaults.colors(
    selectedColor = LocalBeePicColors.current.accent,
    unselectedColor = LocalBeePicColors.current.radioUnselected
)

@Composable
private fun DialogCancelButton(
    onClick: () -> Unit,
    label: String = "Cancel"
) {
    val extra = LocalBeePicColors.current
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, extra.dialogOutline),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        modifier = Modifier.height(44.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun SortDirectionChipRow(
    selectedDir: SortDirection,
    onSelect: (SortDirection) -> Unit
) {
    val extra = LocalBeePicColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SortDirection.entries.forEach { dir ->
            val active = selectedDir == dir
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (active) extra.accent
                        else if (extra.isDark) Color(0xFF1F252B)
                        else MaterialTheme.colorScheme.surfaceContainer
                    )
                    .border(
                        width = 1.dp,
                        color = if (active) extra.accent else extra.dialogOutline,
                        shape = RoundedCornerShape(10.dp)
                    )
                    .clickable { onSelect(dir) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = dir.label,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (active) extra.onAccent else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun SortAlbumsDialog(
    currentField: AlbumSortField,
    currentDirection: SortDirection,
    onDismiss: () -> Unit,
    onApply: (AlbumSortField, SortDirection) -> Unit
) {
    val extra = LocalBeePicColors.current
    var selectedField by remember { mutableStateOf(currentField) }
    var selectedDir by remember { mutableStateOf(currentDirection) }

    Dialog(onDismissRequest = onDismiss) {
        BeePicDialogSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "Sort Albums",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(10.dp))
                AlbumSortField.entries.forEach { field ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedField = field }
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedField == field,
                            onClick = { selectedField = field },
                            colors = beePicRadioColors()
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = field.label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = extra.divider)
                SortDirectionChipRow(selectedDir = selectedDir, onSelect = { selectedDir = it })
                Spacer(modifier = Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DialogCancelButton(onClick = onDismiss)
                    Spacer(modifier = Modifier.width(10.dp))
                    Button(
                        onClick = {
                            onApply(selectedField, selectedDir)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = extra.accent,
                            contentColor = extra.onAccent
                        ),
                        modifier = Modifier
                            .height(44.dp)
                            .testTag("apply_sort_button")
                    ) {
                        Text("Apply", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
fun SortMediaDialog(
    currentField: MediaSortField,
    currentDirection: SortDirection,
    onDismiss: () -> Unit,
    onApply: (MediaSortField, SortDirection) -> Unit
) {
    val extra = LocalBeePicColors.current
    var selectedField by remember { mutableStateOf(currentField) }
    var selectedDir by remember { mutableStateOf(currentDirection) }

    Dialog(onDismissRequest = onDismiss) {
        BeePicDialogSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "Sort Media",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(10.dp))
                MediaSortField.entries.forEach { field ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedField = field }
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedField == field,
                            onClick = { selectedField = field },
                            colors = beePicRadioColors()
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = field.label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = extra.divider)
                SortDirectionChipRow(selectedDir = selectedDir, onSelect = { selectedDir = it })
                Spacer(modifier = Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DialogCancelButton(onClick = onDismiss)
                    Spacer(modifier = Modifier.width(10.dp))
                    Button(
                        onClick = {
                            onApply(selectedField, selectedDir)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = extra.accent,
                            contentColor = extra.onAccent
                        ),
                        modifier = Modifier
                            .height(44.dp)
                            .testTag("apply_media_sort_button")
                    ) {
                        Text("Apply", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
fun TextInputDialog(
    title: String,
    label: String,
    initialValue: String = "",
    confirmLabel: String = "Save",
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val extra = LocalBeePicColors.current
    var text by remember { mutableStateOf(initialValue) }

    Dialog(onDismissRequest = onDismiss) {
        BeePicDialogSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(14.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text(label) },
                    singleLine = true,
                    colors = beePicTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_text_input")
                )
                Spacer(modifier = Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DialogCancelButton(onClick = onDismiss)
                    Spacer(modifier = Modifier.width(10.dp))
                    Button(
                        onClick = {
                            if (text.isNotBlank()) {
                                onConfirm(text.trim())
                                onDismiss()
                            }
                        },
                        enabled = text.isNotBlank(),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = extra.accent,
                            contentColor = extra.onAccent,
                            disabledContainerColor = extra.dialogOutline.copy(alpha = 0.45f),
                            disabledContentColor = extra.mutedText
                        ),
                        modifier = Modifier
                            .height(44.dp)
                            .testTag("dialog_confirm_button")
                    ) {
                        Text(confirmLabel, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
fun BatchRenameDialog(
    itemCount: Int,
    onDismiss: () -> Unit,
    onConfirm: (String, Int) -> Unit
) {
    val extra = LocalBeePicColors.current
    var prefix by remember { mutableStateOf("IMG") }
    var startStr by remember { mutableStateOf("1") }

    Dialog(onDismissRequest = onDismiss) {
        BeePicDialogSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "Batch Rename ($itemCount items)",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Preview: ${prefix.ifBlank { "IMG" }}_${
                        String.format("%03d", startStr.toIntOrNull() ?: 1)
                    }.jpg",
                    style = MaterialTheme.typography.labelMedium,
                    color = extra.accent
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = prefix,
                    onValueChange = { prefix = it },
                    label = { Text("Prefix") },
                    singleLine = true,
                    colors = beePicTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = startStr,
                    onValueChange = { startStr = it.filter(Char::isDigit).take(5) },
                    label = { Text("Starting Number") },
                    singleLine = true,
                    colors = beePicTextFieldColors(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DialogCancelButton(onClick = onDismiss)
                    Spacer(modifier = Modifier.width(10.dp))
                    Button(
                        onClick = {
                            onConfirm(prefix.trim().ifBlank { "IMG" }, startStr.toIntOrNull() ?: 1)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = extra.accent,
                            contentColor = extra.onAccent
                        ),
                        modifier = Modifier.height(44.dp)
                    ) {
                        Text("Rename", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
fun ConfirmDeleteDialog(
    count: Int,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val extra = LocalBeePicColors.current
    Dialog(onDismissRequest = onDismiss) {
        BeePicDialogSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = if (count == 1) "Delete item?" else "Delete $count items?",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Files will be permanently removed from device storage.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = extra.mutedText
                )
                Spacer(modifier = Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DialogCancelButton(onClick = onDismiss)
                    Spacer(modifier = Modifier.width(10.dp))
                    Button(
                        onClick = {
                            onConfirm()
                            onDismiss()
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DangerRed,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .height(44.dp)
                            .testTag("confirm_delete_button")
                    ) {
                        Text("Delete", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
fun FolderPickerDialog(
    title: String,
    folders: List<File>,
    onCreateNewFolder: () -> Unit,
    onDismiss: () -> Unit,
    onSelect: (File) -> Unit
) {
    val extra = LocalBeePicColors.current
    Dialog(onDismissRequest = onDismiss) {
        BeePicDialogSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(vertical = 16.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    TextButton(onClick = onCreateNewFolder) {
                        Icon(
                            imageVector = BeePicIcons.FolderNew,
                            contentDescription = "New Folder",
                            tint = extra.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("New", color = extra.accent, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                HorizontalDivider(color = extra.divider)
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                ) {
                    items(folders, key = { it.absolutePath }) { dir ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .clickable {
                                    onSelect(dir)
                                    onDismiss()
                                }
                                .padding(horizontal = 20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = BeePicIcons.Folder,
                                contentDescription = null,
                                tint = extra.accent,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = dir.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = dir.parent ?: dir.absolutePath,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extra.mutedText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = extra.divider)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    DialogCancelButton(onClick = onDismiss)
                }
            }
        }
    }
}

@Composable
fun ExifDialog(
    details: ExifDetails,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val extra = LocalBeePicColors.current

    Dialog(onDismissRequest = onDismiss) {
        BeePicDialogSurface(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                Text(
                    text = "Details & EXIF",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(14.dp))

                InfoRow("Filename", details.fileName)
                InfoRow("Path", details.fullPath)
                InfoRow("File Size", details.sizeFormatted)
                InfoRow(
                    "Resolution",
                    if (details.megapixels.isNotEmpty()) "${details.resolution} (${details.megapixels})"
                    else details.resolution
                )
                InfoRow("Type", details.mimeType)
                details.durationFormatted?.let { InfoRow("Duration", it) }
                InfoRow("Date Taken", details.dateTaken)
                InfoRow("Modified", details.dateModified)
                details.cameraMakeModel?.let { InfoRow("Camera", it) }
                details.exposureInfo?.let { InfoRow("Exposure", it) }
                details.focalLength?.let { InfoRow("Focal Length", it) }
                details.orientation?.let { InfoRow("Orientation", it) }

                if (details.latitude != null && details.longitude != null) {
                    val coords = FormatUtils.formatCoordinates(details.latitude, details.longitude)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                extra.accent.copy(alpha = 0.16f),
                                RoundedCornerShape(10.dp)
                            )
                            .clickable {
                                val uri = Uri.parse("geo:${details.latitude},${details.longitude}?q=${details.latitude},${details.longitude}")
                                val intent = Intent(Intent.ACTION_VIEW, uri)
                                try {
                                    context.startActivity(intent)
                                } catch (_: Exception) {
                                    // No maps app available
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = BeePicIcons.LocationOn,
                            contentDescription = "Open GPS location",
                            tint = extra.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = coords,
                            style = MaterialTheme.typography.labelMedium,
                            color = extra.accent
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = extra.accent,
                            contentColor = extra.onAccent
                        )
                    ) {
                        Text("Close", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun AlbumInfoDialog(
    album: Album,
    onDismiss: () -> Unit
) {
    val extra = LocalBeePicColors.current
    Dialog(onDismissRequest = onDismiss) {
        BeePicDialogSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = album.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(12.dp))
                InfoRow("Items", "${album.itemCount}")
                InfoRow("Total Size", FormatUtils.formatBytes(album.totalSizeBytes))
                InfoRow("Folder Path", album.folderPath)
                InfoRow("Last Modified", FormatUtils.formatDateTime(album.latestDateModified))
                InfoRow("Status", if (album.isHidden) "Hidden (.nomedia)" else "Visible")
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = extra.accent,
                            contentColor = extra.onAccent
                        )
                    ) {
                        Text("Close", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    val extra = LocalBeePicColors.current
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = extra.mutedText
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
