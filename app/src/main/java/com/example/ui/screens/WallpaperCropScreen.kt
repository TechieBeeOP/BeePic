package com.example.ui.screens

import android.net.Uri
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.model.MediaItem
import com.example.model.WallpaperPreset
import com.example.model.WallpaperTarget
import com.example.ui.components.BeePicDialogSurface
import com.example.ui.components.BeePicIcons
import com.example.ui.components.BeePicSystemBarSync
import com.example.ui.theme.LocalBeePicColors

/**
 * QuickPic-style Wallpaper Frame Selector dialog (NO instant auto-apply).
 * Offers `1080×2400` Portrait, `4800×2400` Scrollable Wide, and System `Set as...`.
 */
@Composable
fun WallpaperFrameSelectorDialog(
    onDismiss: () -> Unit,
    onSelectPreset: (WallpaperPreset) -> Unit,
    onSystemSetAs: () -> Unit
) {
    val extra = LocalBeePicColors.current
    Dialog(onDismissRequest = onDismiss) {
        BeePicDialogSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(vertical = 14.dp)) {
                Text(
                    text = "Set as Wallpaper",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                )
                Text(
                    text = "Choose a frame to preview and crop before applying.",
                    style = MaterialTheme.typography.bodySmall,
                    color = extra.mutedText,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = extra.divider)

                WallpaperPresetOptionRow(
                    icon = BeePicIcons.Smartphone,
                    title = "Portrait (${WallpaperPreset.PORTRAIT.label})",
                    subtitle = WallpaperPreset.PORTRAIT.subtitle,
                    onClick = {
                        onDismiss()
                        onSelectPreset(WallpaperPreset.PORTRAIT)
                    },
                    testTag = "wallpaper_preset_portrait"
                )
                WallpaperPresetOptionRow(
                    icon = BeePicIcons.PanoramaWide,
                    title = "Scrollable Wide (${WallpaperPreset.SCROLLABLE_WIDE.label})",
                    subtitle = WallpaperPreset.SCROLLABLE_WIDE.subtitle,
                    onClick = {
                        onDismiss()
                        onSelectPreset(WallpaperPreset.SCROLLABLE_WIDE)
                    },
                    testTag = "wallpaper_preset_wide"
                )
                HorizontalDivider(color = extra.divider)
                WallpaperPresetOptionRow(
                    icon = BeePicIcons.OpenInNew,
                    title = "System \"Set as...\"",
                    subtitle = "Use Android wallpaper or contact photo picker",
                    onClick = {
                        onDismiss()
                        onSystemSetAs()
                    },
                    testTag = "wallpaper_preset_system"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, extra.dialogOutline),
                        modifier = Modifier.height(44.dp)
                    ) {
                        Text("Cancel", color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }
    }
}

@Composable
private fun WallpaperPresetOptionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    val extra = LocalBeePicColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = extra.accent,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = extra.mutedText
            )
        }
    }
}

/**
 * Dedicated Preview & Crop/Merge screen for wallpapers.
 * Users pan/zoom inside the target frame mask, pick Home / Lock / Both, and tap `Done` to apply via `WallpaperManager`.
 */
@Composable
fun WallpaperCropScreen(
    item: MediaItem,
    initialPreset: WallpaperPreset,
    isApplying: Boolean,
    onBack: () -> Unit,
    onApply: (
        preset: WallpaperPreset,
        target: WallpaperTarget,
        leftFrac: Float,
        topFrac: Float,
        rightFrac: Float,
        bottomFrac: Float
    ) -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val extra = LocalBeePicColors.current

    BeePicSystemBarSync(
        darkStatusBarIcons = false,
        darkNavBarIcons = false
    )

    var preset by remember { mutableStateOf(initialPreset) }
    var target by remember { mutableStateOf(WallpaperTarget.BOTH) }
    var zoom by remember(preset) { mutableFloatStateOf(1f) }
    var panOffset by remember(preset) { mutableStateOf(Offset.Zero) }

    val imageRequest = remember(item.uri) {
        ImageRequest.Builder(context)
            .data(item.uri)
            .size(2400)
            .allowHardware(true)
            .crossfade(false)
            .build()
    }

    val srcWidth = item.width.takeIf { it > 0 }?.toFloat() ?: 1080f
    val srcHeight = item.height.takeIf { it > 0 }?.toFloat() ?: 1920f
    val srcAspect = (srcWidth / srcHeight).coerceIn(0.25f, 4f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                enabled = !isApplying,
                modifier = Modifier.testTag("wallpaper_crop_back")
            ) {
                Icon(BeePicIcons.ArrowBack, "Cancel", tint = Color.White)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Preview & Crop",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                Text(
                    text = "${preset.label} · ${item.displayName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xB3FFFFFF),
                    maxLines = 1
                )
            }
            if (isApplying) {
                Box(
                    modifier = Modifier.size(48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = extra.accent,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // Interactive Crop Frame Viewport
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            val maxW = with(density) { maxWidth.toPx() }
            val footerReservePx = with(density) { 148.dp.toPx() }
            val maxH = (with(density) { maxHeight.toPx() } - footerReservePx).coerceAtLeast(160f)

            // Fit target wallpaper frame neatly inside available viewport above footer panel
            val frameAspect = preset.aspectRatio
            val frameW: Float
            val frameH: Float
            if (maxW / maxH > frameAspect) {
                frameH = maxH * 0.92f
                frameW = frameH * frameAspect
            } else {
                frameW = maxW * 0.96f
                frameH = frameW / frameAspect
            }

            // Image base size guaranteed to cover the crop frame completely at zoom = 1
            val baseImgW: Float
            val baseImgH: Float
            if (srcAspect > frameAspect) {
                baseImgH = frameH
                baseImgW = baseImgH * srcAspect
            } else {
                baseImgW = frameW
                baseImgH = baseImgW / srcAspect
            }

            val scaledImgW = baseImgW * zoom
            val scaledImgH = baseImgH * zoom
            val maxPanX = ((scaledImgW - frameW) / 2f).coerceAtLeast(0f)
            val maxPanY = ((scaledImgH - frameH) / 2f).coerceAtLeast(0f)
            val clampedX = panOffset.x.coerceIn(-maxPanX, maxPanX)
            val clampedY = panOffset.y.coerceIn(-maxPanY, maxPanY)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 148.dp)
                    .pointerInput(preset, frameW, frameH, baseImgW, baseImgH) {
                        detectTransformGestures { _, pan, gestureZoom, _ ->
                            val nextZoom = (zoom * gestureZoom).coerceIn(1f, 4f)
                            val nextScaledW = baseImgW * nextZoom
                            val nextScaledH = baseImgH * nextZoom
                            val nextMaxX = ((nextScaledW - frameW) / 2f).coerceAtLeast(0f)
                            val nextMaxY = ((nextScaledH - frameH) / 2f).coerceAtLeast(0f)
                            zoom = nextZoom
                            panOffset = Offset(
                                (panOffset.x + pan.x).coerceIn(-nextMaxX, nextMaxX),
                                (panOffset.y + pan.y).coerceIn(-nextMaxY, nextMaxY)
                            )
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = imageRequest,
                    contentDescription = "Wallpaper crop preview",
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier
                        .size(
                            width = with(density) { baseImgW.toDp() },
                            height = with(density) { baseImgH.toDp() }
                        )
                        .graphicsLayer {
                            scaleX = zoom
                            scaleY = zoom
                            translationX = clampedX
                            translationY = clampedY
                        }
                )

                // Darkened outside scrim + crisp target frame border + rule-of-thirds guides
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val left = (size.width - frameW) / 2f
                    val top = (size.height - frameH) / 2f
                    val scrim = Color(0xA6000000)

                    drawRect(scrim, Offset.Zero, Size(size.width, top))
                    drawRect(scrim, Offset(0f, top + frameH), Size(size.width, size.height - (top + frameH)))
                    drawRect(scrim, Offset(0f, top), Size(left, frameH))
                    drawRect(scrim, Offset(left + frameW, top), Size(size.width - (left + frameW), frameH))

                    // Subtle thirds grid inside frame
                    val guideColor = Color(0x40FFFFFF)
                    for (i in 1..2) {
                        val gx = left + frameW * (i / 3f)
                        val gy = top + frameH * (i / 3f)
                        drawLine(guideColor, Offset(gx, top), Offset(gx, top + frameH), strokeWidth = 1f)
                        drawLine(guideColor, Offset(left, gy), Offset(left + frameW, gy), strokeWidth = 1f)
                    }

                    // Crisp frame outline
                    drawRect(
                        color = extra.accent,
                        topLeft = Offset(left, top),
                        size = Size(frameW, frameH),
                        style = Stroke(width = 3f)
                    )
                }
            }

            // Bottom Controls Panel captures the exact normalized crop rect on Done
            val leftFrac = (((scaledImgW - frameW) / 2f - clampedX) / scaledImgW).coerceIn(0f, 0.99f)
            val topFrac = (((scaledImgH - frameH) / 2f - clampedY) / scaledImgH).coerceIn(0f, 0.99f)
            val rightFrac = (leftFrac + (frameW / scaledImgW)).coerceIn(leftFrac + 0.01f, 1f)
            val bottomFrac = (topFrac + (frameH / scaledImgH)).coerceIn(topFrac + 0.01f, 1f)

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
            ) {
                // Hidden zero-height holder — controls live cleanly in the footer below
                WallpaperActionFooterHolder(
                    onCaptureReady = {
                        onApply(preset, target, leftFrac, topFrac, rightFrac, bottomFrac)
                    },
                    preset = preset,
                    onPresetChange = {
                        preset = it
                        zoom = 1f
                        panOffset = Offset.Zero
                    },
                    target = target,
                    onTargetChange = { target = it },
                    isApplying = isApplying,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun WallpaperActionFooterHolder(
    preset: WallpaperPreset,
    onPresetChange: (WallpaperPreset) -> Unit,
    target: WallpaperTarget,
    onTargetChange: (WallpaperTarget) -> Unit,
    isApplying: Boolean,
    onCaptureReady: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalBeePicColors.current
    val shape = RoundedCornerShape(20.dp)

    Column(
        modifier = modifier
            .clip(shape)
            .background(Color(0xE0111316))
            .border(1.dp, Color(0x33FFFFFF), shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Preset switcher (`1080 × 2400` / `4800 × 2400`)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            WallpaperPreset.entries.forEach { option ->
                val active = preset == option
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) extra.accent.copy(alpha = 0.25f) else Color(0x14FFFFFF))
                        .border(
                            1.dp,
                            if (active) extra.accent else Color(0x26FFFFFF),
                            RoundedCornerShape(12.dp)
                        )
                        .clickable { onPresetChange(option) }
                        .testTag("crop_preset_${option.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = option.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (active) Color.White else Color(0xB3FFFFFF),
                        maxLines = 1
                    )
                }
            }
        }

        // Target selector (`Home` / `Lock` / `Both`) + Done button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WallpaperTarget.entries.forEach { option ->
                val active = target == option
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) Color.White else Color(0x1AFFFFFF))
                        .clickable { onTargetChange(option) }
                        .testTag("wallpaper_target_${option.label.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = option.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (active) Color(0xFF111827) else Color.White,
                        maxLines = 1
                    )
                }
            }
            Spacer(modifier = Modifier.width(4.dp))
            Button(
                onClick = onCaptureReady,
                enabled = !isApplying,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = extra.accent,
                    contentColor = extra.onAccent
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("wallpaper_done_button")
            ) {
                Icon(BeePicIcons.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Done", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
