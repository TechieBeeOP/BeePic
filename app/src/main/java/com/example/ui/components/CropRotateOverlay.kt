package com.example.ui.components

import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ui.theme.LocalBeePicColors

/**
 * Lightweight inline Rotate & Crop editor with an "Open in External Editor" (`ACTION_EDIT`) handoff.
 */
@Composable
fun CropRotateOverlay(
    uri: Uri,
    onDismiss: () -> Unit,
    onSaveRotate: (Float) -> Unit,
    onSaveCrop: (Float, Float, Float, Float) -> Unit,
    onOpenExternalEditor: () -> Unit
) {
    val extra = LocalBeePicColors.current
    var mode by remember { mutableStateOf("rotate") }
    var rotation by remember { mutableFloatStateOf(0f) }
    var horizontalTrim by remember { mutableFloatStateOf(0.08f) }
    var verticalTrim by remember { mutableFloatStateOf(0.08f) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onDismiss) {
                Icon(BeePicIcons.Close, "Cancel", tint = Color.White)
            }
            Text(
                text = if (mode == "rotate") "Rotate" else "Crop",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White
            )
            IconButton(onClick = {
                if (mode == "rotate") {
                    if (rotation % 360f != 0f) onSaveRotate(rotation % 360f)
                    else onDismiss()
                } else {
                    onSaveCrop(
                        horizontalTrim,
                        verticalTrim,
                        1f - horizontalTrim,
                        1f - verticalTrim
                    )
                }
            }) {
                Icon(BeePicIcons.Check, "Save", tint = extra.accent)
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            AsyncImage(
                model = uri,
                contentDescription = "Edit preview",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        if (mode == "rotate") rotationZ = rotation
                    }
            )

            if (mode == "crop") {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val left = size.width * horizontalTrim
                    val top = size.height * verticalTrim
                    val cropW = size.width * (1f - horizontalTrim * 2f)
                    val cropH = size.height * (1f - verticalTrim * 2f)

                    drawRect(Color(0x88000000), Offset.Zero, Size(size.width, top))
                    drawRect(Color(0x88000000), Offset(0f, top + cropH), Size(size.width, size.height - (top + cropH)))
                    drawRect(Color(0x88000000), Offset(0f, top), Size(left, cropH))
                    drawRect(Color(0x88000000), Offset(left + cropW, top), Size(size.width - (left + cropW), cropH))

                    drawRect(
                        color = extra.accent,
                        topLeft = Offset(left, top),
                        size = Size(cropW, cropH),
                        style = Stroke(width = 3f)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF111314))
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ModeChip("Rotate", BeePicIcons.RotateRight, mode == "rotate") {
                    mode = "rotate"
                }
                ModeChip("Crop", BeePicIcons.Crop, mode == "crop") {
                    mode = "crop"
                }
                Spacer(modifier = Modifier.weight(1f))
                OutlinedButton(
                    onClick = onOpenExternalEditor,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, Color(0x66FFFFFF))
                ) {
                    Icon(
                        BeePicIcons.OpenInNew,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("External", color = Color.White, style = MaterialTheme.typography.labelMedium)
                }
            }
            Spacer(modifier = Modifier.size(12.dp))
            if (mode == "rotate") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Angle: ${rotation.toInt()}°",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                    Button(
                        onClick = { rotation = (rotation + 90f) % 360f },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = extra.accent,
                            contentColor = extra.onAccent
                        )
                    ) {
                        Icon(BeePicIcons.RotateRight, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Rotate 90°")
                    }
                }
            } else {
                Text("Horizontal trim", style = MaterialTheme.typography.labelSmall, color = Color.LightGray)
                Slider(
                    value = horizontalTrim,
                    onValueChange = { horizontalTrim = it },
                    valueRange = 0f..0.38f,
                    colors = SliderDefaults.colors(
                        thumbColor = extra.accent,
                        activeTrackColor = extra.accent
                    )
                )
                Text("Vertical trim", style = MaterialTheme.typography.labelSmall, color = Color.LightGray)
                Slider(
                    value = verticalTrim,
                    onValueChange = { verticalTrim = it },
                    valueRange = 0f..0.38f,
                    colors = SliderDefaults.colors(
                        thumbColor = extra.accent,
                        activeTrackColor = extra.accent
                    )
                )
            }
        }
    }
}

@Composable
private fun ModeChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    onClick: () -> Unit
) {
    val extra = LocalBeePicColors.current
    Row(
        modifier = Modifier
            .background(
                if (active) extra.accent else Color(0xFF1F2326),
                RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = if (active) extra.onAccent else Color.White, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(label, color = if (active) extra.onAccent else Color.White, style = MaterialTheme.typography.labelLarge)
    }
}
