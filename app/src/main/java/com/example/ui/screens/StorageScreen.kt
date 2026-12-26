package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.Album
import com.example.model.DesignStyle
import com.example.model.StorageBreakdown
import com.example.ui.components.BeePicIcons
import com.example.ui.components.BeePicSystemBarSync
import com.example.ui.components.BeePicTopBar
import com.example.ui.theme.LocalBeePicColors
import com.example.ui.theme.LocalDesignStyle
import com.example.util.FormatUtils
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

/**
 * 100% offline local device storage analyzer (zero cloud features).
 */
@Composable
fun StorageScreen(
    breakdown: StorageBreakdown,
    hazeState: HazeState,
    onOpenDrawer: () -> Unit,
    onRefresh: () -> Unit,
    onOpenAlbum: (Album) -> Unit,
    onOpenHidden: () -> Unit,
    onOpenExcluded: () -> Unit
) {
    val extra = LocalBeePicColors.current
    val designStyle = LocalDesignStyle.current
    val iconTint = if (designStyle == DesignStyle.MATERIAL_3) extra.onAccent
    else MaterialTheme.colorScheme.onBackground
    val statusBarDarkIcons = if (designStyle == DesignStyle.MATERIAL_3) {
        extra.accent.luminance() > 0.62f
    } else !extra.isDark

    BeePicSystemBarSync(
        darkStatusBarIcons = statusBarDarkIcons,
        darkNavBarIcons = !extra.isDark
    )

    LaunchedEffect(Unit) { onRefresh() }

    val usedBytes = (breakdown.totalDeviceBytes - breakdown.freeDeviceBytes).coerceAtLeast(0L)
    val usedRatio = if (breakdown.totalDeviceBytes > 0L) {
        (usedBytes.toFloat() / breakdown.totalDeviceBytes.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val isGlass = designStyle.usesHazeBlur

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(if (isGlass) Modifier.hazeSource(hazeState) else Modifier)
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = statusTop + 66.dp,
                    bottom = 104.dp
                )
        ) {
            // Device usage card (flat, zero shadow)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(14.dp))
                    .border(0.75.dp, extra.divider, RoundedCornerShape(14.dp))
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        Text(
                            text = "Device Storage",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${FormatUtils.formatBytes(usedBytes)} used of ${FormatUtils.formatBytes(breakdown.totalDeviceBytes)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = extra.mutedText
                        )
                    }
                    Text(
                        text = "${(usedRatio * 100).toInt()}%",
                        style = MaterialTheme.typography.headlineSmall,
                        color = extra.accent
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(extra.divider)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(usedRatio)
                            .background(extra.accent)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "${FormatUtils.formatBytes(breakdown.freeDeviceBytes)} available offline",
                    style = MaterialTheme.typography.labelSmall,
                    color = extra.mutedText
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "Media Breakdown",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(bottom = 10.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BreakdownCard(
                    icon = BeePicIcons.Photo,
                    label = "Photos",
                    count = "${breakdown.photosCount}",
                    size = FormatUtils.formatBytes(breakdown.photosBytes),
                    tint = extra.accent,
                    modifier = Modifier.weight(1f)
                )
                BreakdownCard(
                    icon = BeePicIcons.Video,
                    label = "Videos",
                    count = "${breakdown.videosCount}",
                    size = FormatUtils.formatBytes(breakdown.videosBytes),
                    tint = Color(0xFF2563EB),
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BreakdownCard(
                    icon = BeePicIcons.Gif,
                    label = "GIFs",
                    count = "${breakdown.gifsCount}",
                    size = FormatUtils.formatBytes(breakdown.gifsBytes),
                    tint = Color(0xFFF59E0B),
                    modifier = Modifier.weight(1f)
                )
                BreakdownCard(
                    icon = BeePicIcons.VisibilityOff,
                    label = "Hidden",
                    count = "${breakdown.hiddenCount}",
                    size = FormatUtils.formatBytes(breakdown.hiddenBytes),
                    tint = Color(0xFF6366F1),
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onOpenHidden)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Quick shortcuts
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(12.dp))
                    .border(0.75.dp, extra.divider, RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenExcluded)
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(BeePicIcons.FolderOff, null, tint = extra.accent, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Excluded Folders", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                    Text("Manage folders hidden from BeePic only", style = MaterialTheme.typography.bodySmall, color = extra.mutedText)
                }
            }

            if (breakdown.topAlbums.isNotEmpty()) {
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = "Largest Folders",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                breakdown.topAlbums.forEach { album ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenAlbum(album) }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = album.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${album.itemCount} items",
                                style = MaterialTheme.typography.labelSmall,
                                color = extra.mutedText
                            )
                        }
                        Text(
                            text = FormatUtils.formatBytes(album.totalSizeBytes),
                            style = MaterialTheme.typography.labelMedium,
                            color = extra.accent
                        )
                    }
                }
            }
        }

        BeePicTopBar(
            title = "Storage",
            subtitle = "On-device media overview",
            hazeState = if (isGlass) hazeState else null,
            modifier = Modifier.align(Alignment.TopCenter),
            navigationIcon = {
                IconButton(onClick = onOpenDrawer) {
                    Icon(BeePicIcons.Menu, "Open drawer", tint = iconTint)
                }
            },
            actions = {
                IconButton(onClick = onRefresh) {
                    Icon(BeePicIcons.Refresh, "Refresh storage", tint = iconTint)
                }
                IconButton(onClick = onOpenDrawer) {
                    Image(
                        painter = painterResource(R.drawable.beepic_avatar),
                        contentDescription = stringResource(R.string.beepic_logo_desc),
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                    )
                }
            }
        )
    }
}

@Composable
private fun BreakdownCard(
    icon: ImageVector,
    label: String,
    count: String,
    size: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val extra = LocalBeePicColors.current
    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(12.dp))
            .border(0.75.dp, extra.divider, RoundedCornerShape(12.dp))
            .padding(14.dp)
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = size,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
        Text(
            text = "$label · $count",
            style = MaterialTheme.typography.labelSmall,
            color = extra.mutedText
        )
    }
}
