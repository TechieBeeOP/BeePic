package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.R
import com.example.model.AlbumSortField
import com.example.model.DesignStyle
import com.example.model.SortDirection
import com.example.model.ThemeAccent
import com.example.model.ThemeMode
import com.example.model.UserSettings
import com.example.model.VideoFolderSummary
import com.example.ui.components.BeePicDialogSurface
import com.example.ui.components.BeePicIcons
import com.example.ui.components.BeePicSystemBarSync
import com.example.ui.components.BeePicTopBar
import com.example.ui.components.SortAlbumsDialog
import com.example.ui.components.TextInputDialog
import com.example.ui.theme.LocalBeePicColors
import com.example.ui.theme.LocalDesignStyle
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.contrastOnColor
import com.example.util.FormatUtils
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: UserSettings,
    videoFolders: List<VideoFolderSummary>,
    hasAllFilesAccess: Boolean,
    hazeState: HazeState,
    showBackButton: Boolean = false,
    onBackOrOpenDrawer: () -> Unit,
    onOpenExcludedFolders: () -> Unit,
    onRefreshVideoFolders: () -> Unit,
    onDesignStyleChange: (DesignStyle) -> Unit,
    onAccentChange: (ThemeAccent) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onDarkEmeraldNavChange: (Boolean) -> Unit,
    onExternalExplorerChange: (Boolean) -> Unit,
    onAddIncludedPath: (String) -> Unit,
    onRemoveIncludedPath: (String) -> Unit,
    onIncludeVideosChange: (Boolean) -> Unit,
    onToggleHiddenVideoFolder: (String) -> Unit,
    onAlbumSortChange: (AlbumSortField, SortDirection) -> Unit,
    onNumericalSortingChange: (Boolean) -> Unit,
    onHorizontalNavigationChange: (Boolean) -> Unit,
    onAlbumColsChange: (Int) -> Unit,
    onMediaColsChange: (Int) -> Unit,
    onSlideshowIntervalChange: (Int) -> Unit,
    onEnableVault: (String, Boolean) -> Unit,
    onDisableVault: () -> Unit,
    onBiometricToggle: (Boolean) -> Unit
) {
    val context = LocalContext.current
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

    var showSetPinDialog by remember { mutableStateOf(false) }
    var showSortDialog by remember { mutableStateOf(false) }
    var showHideVideoDialog by remember { mutableStateOf(false) }
    var showIncludedDialog by remember { mutableStateOf(false) }
    var showAddIncludedInput by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { onRefreshVideoFolders() }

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
                    bottom = if (showBackButton) 32.dp else 108.dp
                )
        ) {
            // 1. Design Style Toggle
            SectionHeader("Design Style")
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DesignStyle.entries.forEach { style ->
                    val selected = settings.designStyle == style
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onDesignStyleChange(style) }
                            .testTag("design_style_${style.id}"),
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) extra.accent.copy(alpha = 0.14f)
                        else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 0.75.dp,
                            color = if (selected) extra.accent else extra.divider
                        ),
                        tonalElevation = 0.dp,
                        shadowElevation = 0.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = style.label,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = style.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extra.mutedText
                                )
                            }
                            if (selected) {
                                Spacer(modifier = Modifier.width(10.dp))
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .background(extra.accent, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(BeePicIcons.Check, "Selected", tint = extra.onAccent, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // 2. 10 Curated Theme Color Palettes
            SectionHeader("Theme Color (10 Palettes)")
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ThemeAccent.entries.forEach { accent ->
                    val swatch = Color(accent.hex)
                    val selected = settings.accent == accent
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(64.dp)
                            .clickable { onAccentChange(accent) }
                            .testTag("accent_swatch_${accent.id}")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(swatch)
                                .then(
                                    if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.onBackground, CircleShape)
                                    else Modifier.border(1.dp, extra.divider, CircleShape)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(BeePicIcons.Check, accent.label, tint = contrastOnColor(swatch), modifier = Modifier.size(20.dp))
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = accent.label.substringBefore(" "),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) MaterialTheme.colorScheme.onBackground else extra.mutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // 3. Appearance / AMOLED Dark Mode
            SectionHeader("Appearance & Dark Mode")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ThemeMode.entries.forEach { mode ->
                    val selected = settings.themeMode == mode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) extra.accent else MaterialTheme.colorScheme.surfaceContainer)
                            .border(0.75.dp, if (selected) extra.accent else extra.divider, RoundedCornerShape(10.dp))
                            .clickable { onThemeModeChange(mode) }
                            .testTag("theme_mode_${mode.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (selected) extra.onAccent else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            SettingsSwitchRow(
                title = "Dark emerald floating nav bar",
                subtitle = "Semi-transparent emerald bottom bar tint in Dark & AMOLED modes",
                checked = settings.darkEmeraldNav,
                onCheckedChange = onDarkEmeraldNavChange,
                testTag = "setting_dark_emerald_nav"
            )

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = extra.divider)
            Spacer(modifier = Modifier.height(16.dp))

            // 4. Albums Settings (exact requested section!)
            SectionHeader("Albums Settings")

            SettingsSwitchRow(
                title = "External file explorer",
                subtitle = "Shortcut to system explorer (Android 11+ requires All Files Access or SAF)",
                checked = settings.externalFileExplorer,
                onCheckedChange = onExternalExplorerChange,
                testTag = "setting_external_explorer"
            )
            SettingsLinkRow(
                title = "Included folders",
                subtitle = if (settings.includedPaths.isEmpty()) "None added · auto-indexed from MediaStore"
                else "${settings.includedPaths.size} custom folder(s) included",
                onClick = { showIncludedDialog = true },
                testTag = "setting_included_folders"
            )
            SettingsLinkRow(
                title = "Excluded folders",
                subtitle = "${settings.excludedPaths.size} folder(s) hidden from BeePic only",
                onClick = onOpenExcludedFolders,
                testTag = "setting_excluded_folders"
            )
            SettingsSwitchRow(
                title = "Include videos",
                subtitle = "Show video files and video-only albums inside BeePic",
                checked = settings.includeVideos,
                onCheckedChange = onIncludeVideosChange,
                testTag = "setting_include_videos"
            )
            // Directly under "Include videos" — one-tap app-level video folder hiding (ZERO .nomedia!)
            SettingsLinkRow(
                title = "Hide video folders",
                subtitle = if (settings.hiddenVideoFolders.isEmpty()) {
                    "Hide specific video folders in BeePic only (external players unaffected)"
                } else {
                    "${settings.hiddenVideoFolders.size} video folder(s) hidden in BeePic only"
                },
                onClick = {
                    onRefreshVideoFolders()
                    showHideVideoDialog = true
                },
                testTag = "setting_hide_video_folders"
            )
            SettingsLinkRow(
                title = "Display order",
                subtitle = "${settings.albumSortField.label} · ${settings.albumSortDirection.label}",
                onClick = { showSortDialog = true },
                testTag = "setting_display_order"
            )
            SettingsSwitchRow(
                title = "Numerical sorting names",
                subtitle = "Sort IMG_2 before IMG_10 naturally",
                checked = settings.numericalSorting,
                onCheckedChange = onNumericalSortingChange,
                testTag = "setting_numerical_sort"
            )
            SettingsSwitchRow(
                title = "Horizontal navigation",
                subtitle = "Browse Albums as a horizontal swipe strip",
                checked = settings.horizontalNavigation,
                onCheckedChange = onHorizontalNavigationChange,
                testTag = "setting_horizontal_nav"
            )

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = extra.divider)
            Spacer(modifier = Modifier.height(16.dp))

            // 5. Grid & Slideshow
            SectionHeader("Grid & Slideshow")
            SliderSettingRow("Albums Columns", "${settings.albumColumns}", settings.albumColumns.toFloat(), 2f..4f, 1) {
                onAlbumColsChange(it.toInt())
            }
            SliderSettingRow("Media Grid Columns", "${settings.mediaColumns}", settings.mediaColumns.toFloat(), 2f..6f, 3) {
                onMediaColsChange(it.toInt())
            }
            SliderSettingRow("Slideshow Interval", "${settings.slideshowIntervalSeconds}s", settings.slideshowIntervalSeconds.toFloat(), 2f..15f, 12) {
                onSlideshowIntervalChange(it.toInt())
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = extra.divider)
            Spacer(modifier = Modifier.height(16.dp))

            // 6. Hidden Folders Vault Lock
            SectionHeader("Hidden Folders Vault Lock")
            SettingsSwitchRow(
                title = "Require PIN for Hidden Folders",
                subtitle = if (settings.vaultEnabled) "Enabled (salted local hash)" else "Disabled by default",
                checked = settings.vaultEnabled,
                onCheckedChange = { enable ->
                    if (enable) showSetPinDialog = true else onDisableVault()
                }
            )
            if (settings.vaultEnabled) {
                SettingsSwitchRow(
                    title = "Biometric Unlock",
                    subtitle = "Use fingerprint or face to open vault",
                    checked = settings.biometricEnabled,
                    onCheckedChange = onBiometricToggle
                )
                TextButton(onClick = { showSetPinDialog = true }) {
                    Text("Change Vault PIN", color = extra.accent)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = extra.divider)
            Spacer(modifier = Modifier.height(16.dp))

            // 7. Storage Access
            SectionHeader("Storage Access")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("All Files Access", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        text = if (hasAllFilesAccess) "Granted — full folder ops & .nomedia enabled"
                        else "Not granted — consent mode only",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (hasAllFilesAccess) SuccessGreen else extra.mutedText
                    )
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    TextButton(onClick = {
                        val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                            data = Uri.parse("package:${context.packageName}")
                        }
                        try {
                            context.startActivity(intent)
                        } catch (_: Exception) {
                            context.startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
                        }
                    }) {
                        Text(if (hasAllFilesAccess) "Manage" else "Grant", color = extra.accent)
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 8. About BeePic
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(14.dp))
                    .border(0.75.dp, extra.divider, RoundedCornerShape(14.dp))
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(R.drawable.beepic_logo),
                    contentDescription = stringResource(R.string.beepic_logo_desc),
                    modifier = Modifier.size(56.dp)
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("BeePic Gallery", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text("v2.0.0 · Offline-First · Zero Cloud / Ads", style = MaterialTheme.typography.labelSmall, color = extra.mutedText)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text("Package: bee.pic", style = MaterialTheme.typography.labelSmall, color = extra.accent)
                }
            }
        }

        BeePicTopBar(
            title = stringResource(R.string.settings_title),
            hazeState = if (isGlass) hazeState else null,
            modifier = Modifier.align(Alignment.TopCenter),
            navigationIcon = {
                IconButton(
                    onClick = onBackOrOpenDrawer,
                    modifier = Modifier.testTag("settings_nav_button")
                ) {
                    Icon(
                        imageVector = if (showBackButton) BeePicIcons.ArrowBack
                        else BeePicIcons.Menu,
                        contentDescription = if (showBackButton) "Back" else "Menu",
                        tint = iconTint
                    )
                }
            },
            actions = {
                if (!showBackButton) {
                    IconButton(onClick = onBackOrOpenDrawer) {
                        Image(
                            painter = painterResource(R.drawable.beepic_avatar),
                            contentDescription = "Open menu",
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                        )
                    }
                }
            }
        )
    }

    if (showSortDialog) {
        SortAlbumsDialog(
            currentField = settings.albumSortField,
            currentDirection = settings.albumSortDirection,
            onDismiss = { showSortDialog = false },
            onApply = onAlbumSortChange
        )
    }

    if (showHideVideoDialog) {
        HideVideoFoldersDialog(
            folders = videoFolders,
            hiddenPaths = settings.hiddenVideoFolders,
            onToggle = onToggleHiddenVideoFolder,
            onDismiss = { showHideVideoDialog = false }
        )
    }

    if (showIncludedDialog) {
        IncludedFoldersDialog(
            includedPaths = settings.includedPaths,
            onAddClick = { showAddIncludedInput = true },
            onRemove = onRemoveIncludedPath,
            onDismiss = { showIncludedDialog = false }
        )
    }

    if (showAddIncludedInput) {
        TextInputDialog(
            title = "Add Included Folder",
            label = "Absolute folder path",
            initialValue = "/storage/emulated/0/Pictures/",
            confirmLabel = "Add",
            onDismiss = { showAddIncludedInput = false },
            onConfirm = onAddIncludedPath
        )
    }

    if (showSetPinDialog) {
        SetPinDialog(
            title = if (settings.vaultEnabled) "Change Vault PIN" else "Enable Vault PIN",
            onDismiss = { showSetPinDialog = false },
            onConfirm = { newPin -> onEnableVault(newPin, settings.biometricEnabled) }
        )
    }
}

@Composable
private fun HideVideoFoldersDialog(
    folders: List<VideoFolderSummary>,
    hiddenPaths: Set<String>,
    onToggle: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val extra = LocalBeePicColors.current
    Dialog(onDismissRequest = onDismiss) {
        BeePicDialogSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(vertical = 16.dp)) {
                Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                    Text("Hide Video Folders", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Hides videos only inside BeePic. No .nomedia files are created—other video players remain unaffected.",
                        style = MaterialTheme.typography.bodySmall,
                        color = extra.mutedText
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = extra.divider)
                if (folders.isEmpty()) {
                    Text(
                        text = "No folders with videos found on device.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = extra.mutedText,
                        modifier = Modifier.padding(20.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 380.dp)
                    ) {
                        items(folders, key = { it.folderPath }) { folder ->
                            val isHidden = hiddenPaths.contains(folder.folderPath)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onToggle(folder.folderPath) }
                                    .padding(horizontal = 18.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AsyncImage(
                                    model = folder.coverUri,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .background(extra.thumbnailPlaceholder)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = folder.folderName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${folder.videoCount} video(s) · ${FormatUtils.formatBytes(folder.totalSizeBytes)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = extra.mutedText
                                    )
                                }
                                IconButton(
                                    onClick = { onToggle(folder.folderPath) },
                                    modifier = Modifier.testTag("toggle_video_folder_${folder.folderName}")
                                ) {
                                    Icon(
                                        imageVector = if (isHidden) BeePicIcons.VideocamOff else BeePicIcons.Video,
                                        contentDescription = if (isHidden) "Unhide videos" else "Hide videos",
                                        tint = if (isHidden) Color(0xFFEF4444) else extra.accent
                                    )
                                }
                            }
                        }
                    }
                }
                HorizontalDivider(color = extra.divider)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("Done", color = extra.accent) }
                }
            }
        }
    }
}

@Composable
private fun IncludedFoldersDialog(
    includedPaths: Set<String>,
    onAddClick: () -> Unit,
    onRemove: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val extra = LocalBeePicColors.current
    Dialog(onDismissRequest = onDismiss) {
        BeePicDialogSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(vertical = 16.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Included Folders", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                    TextButton(onClick = onAddClick) {
                        Icon(BeePicIcons.Add, null, tint = extra.accent, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add", color = extra.accent)
                    }
                }
                HorizontalDivider(color = extra.divider)
                if (includedPaths.isEmpty()) {
                    Text(
                        text = "No extra folders added. MediaStore folders are loaded automatically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = extra.mutedText,
                        modifier = Modifier.padding(20.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp)
                    ) {
                        items(includedPaths.sorted(), key = { it }) { path ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(BeePicIcons.Folder, null, tint = extra.accent)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = path,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { onRemove(path) }) {
                                    Icon(BeePicIcons.Delete, "Remove", tint = extra.mutedText)
                                }
                            }
                        }
                    }
                }
                HorizontalDivider(color = extra.divider)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("Close", color = extra.accent) }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    val extra = LocalBeePicColors.current
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        color = extra.accent,
        modifier = Modifier.padding(bottom = 10.dp)
    )
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String? = null
) {
    val extra = LocalBeePicColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = extra.mutedText)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = extra.accent)
        )
    }
}

@Composable
private fun SettingsLinkRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String? = null
) {
    val extra = LocalBeePicColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = extra.mutedText)
        }
        Icon(BeePicIcons.ChevronRight, null, tint = extra.mutedText, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun SliderSettingRow(
    label: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    onValueChange: (Float) -> Unit
) {
    val extra = LocalBeePicColors.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(valueLabel, style = MaterialTheme.typography.labelMedium, color = extra.accent)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            steps = steps,
            colors = SliderDefaults.colors(thumbColor = extra.accent, activeTrackColor = extra.accent)
        )
    }
}
