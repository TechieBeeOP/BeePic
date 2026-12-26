package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.data.FileOperations
import com.example.model.ExifDetails
import com.example.model.MediaItem
import com.example.model.MediaType
import com.example.model.WallpaperPreset
import com.example.ui.components.BeePicIcons
import com.example.ui.components.BeePicMenuItem
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.CropRotateOverlay
import com.example.ui.components.DeepZoomImage
import com.example.ui.components.ExifDialog
import com.example.ui.components.FolderPickerDialog
import com.example.ui.components.InlineVideoPlayer
import com.example.ui.components.TextInputDialog
import com.example.ui.theme.LocalBeePicColors
import com.example.util.FormatUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun MediaViewerScreen(
    mediaItems: List<MediaItem>,
    initialIndex: Int,
    slideshowIntervalSeconds: Int,
    onBack: () -> Unit,
    onDeleteItem: (MediaItem, () -> Unit) -> Unit,
    onMoveItem: (MediaItem, File) -> Unit,
    onCopyItem: (MediaItem, File) -> Unit,
    onRenameItem: (MediaItem, String) -> Unit,
    onOpenWallpaperCrop: (MediaItem, WallpaperPreset) -> Unit,
    onRotateSave: (MediaItem, Float, () -> Unit) -> Unit,
    onCropSave: (MediaItem, Float, Float, Float, Float, () -> Unit) -> Unit,
    onCreateFolder: (String) -> Unit,
    onLoadFolders: suspend () -> List<File>,
    onReadExif: suspend (MediaItem) -> ExifDetails
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val extra = LocalBeePicColors.current

    if (mediaItems.isEmpty()) {
        LaunchedEffect(Unit) { onBack() }
        return
    }

    val safeStart = initialIndex.coerceIn(0, mediaItems.lastIndex)
    val pagerState = rememberPagerState(initialPage = safeStart) { mediaItems.size }
    val currentItem = mediaItems[pagerState.currentPage.coerceIn(0, mediaItems.lastIndex)]

    var showOverlay by remember { mutableStateOf(true) }
    var isZoomed by remember { mutableStateOf(false) }
    var isVideoPlaying by remember { mutableStateOf(false) }
    var isSlideshowActive by remember { mutableStateOf(false) }
    var showOverflow by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var showEditor by remember { mutableStateOf(false) }
    var pickerMode by remember { mutableStateOf<String?>(null) }
    var folderList by remember { mutableStateOf<List<File>>(emptyList()) }
    var exifDetails by remember { mutableStateOf<ExifDetails?>(null) }
    var currentExifPreview by remember { mutableStateOf<ExifDetails?>(null) }
    var showWallpaperSelector by remember { mutableStateOf(false) }

    LaunchedEffect(currentItem.id) {
        currentExifPreview = onReadExif(currentItem)
    }

    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.isAppearanceLightStatusBars = false
        controller?.isAppearanceLightNavigationBars = false
        controller?.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    LaunchedEffect(showOverlay) {
        val window = (view.context as? Activity)?.window ?: return@LaunchedEffect
        val controller = WindowCompat.getInsetsController(window, view)
        if (showOverlay) controller.show(WindowInsetsCompat.Type.systemBars())
        else controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    LaunchedEffect(isSlideshowActive, slideshowIntervalSeconds, isZoomed, isVideoPlaying) {
        val window = (view.context as? Activity)?.window
        if (isSlideshowActive) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            while (isSlideshowActive) {
                delay(slideshowIntervalSeconds * 1000L)
                if (!isZoomed && !isVideoPlaying && !pagerState.isScrollInProgress && mediaItems.size > 1) {
                    val next = (pagerState.currentPage + 1) % mediaItems.size
                    pagerState.animateScrollToPage(next)
                }
            }
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    BackHandler(enabled = showEditor || isSlideshowActive) {
        if (showEditor) showEditor = false
        else if (isSlideshowActive) isSlideshowActive = false
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = !isZoomed && !showEditor,
            key = { index -> mediaItems[index].id },
            modifier = Modifier
                .fillMaxSize()
                .testTag("viewer_pager")
        ) { page ->
            val item = mediaItems[page]
            val isCurrent = page == pagerState.currentPage

            when (item.type) {
                MediaType.VIDEO -> {
                    InlineVideoPlayer(
                        uri = item.uri,
                        isCurrentPage = isCurrent,
                        controlsVisible = showOverlay,
                        onSingleTap = { showOverlay = !showOverlay },
                        onPlaybackStateChanged = { playing ->
                            if (isCurrent) isVideoPlaying = playing
                        }
                    )
                }
                MediaType.GIF, MediaType.IMAGE -> {
                    DeepZoomImage(
                        uri = item.uri,
                        displayName = item.displayName,
                        isGif = item.type == MediaType.GIF,
                        isCurrentPage = isCurrent,
                        onSingleTap = { showOverlay = !showOverlay },
                        onZoomStateChange = { zoomed ->
                            if (isCurrent) isZoomed = zoomed
                        }
                    )
                }
            }
        }

        // Top Bar: Back, truncated filename, Edit (pencil), Delete, native Share, ⋮ menu
        AnimatedVisibility(
            visible = showOverlay && !showEditor,
            enter = fadeIn(tween(140)),
            exit = fadeOut(tween(120)),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xB8000000))
                    .statusBarsPadding()
                    .padding(horizontal = 2.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("viewer_back_button")
                ) {
                    Icon(BeePicIcons.ArrowBack, "Back", tint = Color.White)
                }
                Text(
                    text = currentItem.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        if (currentItem.type == MediaType.VIDEO) {
                            FileOperations.openExternalEditor(context, currentItem)
                        } else {
                            showEditor = true
                        }
                    },
                    modifier = Modifier.testTag("viewer_edit_button")
                ) {
                    Icon(BeePicIcons.Edit, "Edit", tint = Color.White)
                }
                IconButton(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier.testTag("viewer_delete_button")
                ) {
                    Icon(BeePicIcons.Delete, "Delete", tint = Color.White)
                }
                IconButton(
                    onClick = { FileOperations.shareItems(context, listOf(currentItem)) },
                    modifier = Modifier.testTag("viewer_share_button")
                ) {
                    Icon(BeePicIcons.Share, "Share", tint = Color.White)
                }
                Box {
                    IconButton(onClick = { showOverflow = true }) {
                        Icon(BeePicIcons.MoreVert, "More", tint = Color.White)
                    }
                    DropdownMenu(
                        expanded = showOverflow,
                        onDismissRequest = { showOverflow = false },
                        containerColor = extra.dialogSurface,
                        border = BorderStroke(1.dp, extra.dialogBorder)
                    ) {
                        BeePicMenuItem(
                            text = if (isSlideshowActive) "Stop Slideshow" else "Slideshow",
                            icon = BeePicIcons.Slideshow,
                            onClick = {
                                showOverflow = false
                                isSlideshowActive = !isSlideshowActive
                                if (isSlideshowActive) showOverlay = false
                            }
                        )
                        if (currentItem.type != MediaType.VIDEO) {
                            BeePicMenuItem(
                                text = "Set as",
                                icon = BeePicIcons.Wallpaper,
                                onClick = {
                                    showOverflow = false
                                    showWallpaperSelector = true
                                }
                            )
                        }
                        BeePicMenuItem(
                            text = "Move to",
                            icon = BeePicIcons.MoveTo,
                            onClick = {
                                showOverflow = false
                                scope.launch {
                                    folderList = onLoadFolders()
                                    pickerMode = "move"
                                }
                            }
                        )
                        BeePicMenuItem(
                            text = "Copy to",
                            icon = BeePicIcons.Copy,
                            onClick = {
                                showOverflow = false
                                scope.launch {
                                    folderList = onLoadFolders()
                                    pickerMode = "copy"
                                }
                            }
                        )
                        BeePicMenuItem(
                            text = "Rename",
                            icon = BeePicIcons.Rename,
                            onClick = {
                                showOverflow = false
                                showRenameDialog = true
                            }
                        )
                        if (currentItem.type == MediaType.IMAGE) {
                            BeePicMenuItem(
                                text = "Rotate 90°",
                                icon = BeePicIcons.RotateRight,
                                onClick = {
                                    showOverflow = false
                                    onRotateSave(currentItem, 90f) {}
                                }
                            )
                        }
                        if (currentExifPreview?.latitude != null && currentExifPreview?.longitude != null) {
                            BeePicMenuItem(
                                text = "Show in map",
                                icon = BeePicIcons.LocationOn,
                                onClick = {
                                    showOverflow = false
                                    val lat = currentExifPreview?.latitude ?: return@BeePicMenuItem
                                    val lon = currentExifPreview?.longitude ?: return@BeePicMenuItem
                                    val uri = Uri.parse("geo:$lat,$lon?q=$lat,$lon")
                                    try {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                                    } catch (_: Exception) {
                                    }
                                }
                            )
                        }
                        HorizontalDivider(color = extra.divider)
                        BeePicMenuItem(
                            text = "Details",
                            icon = BeePicIcons.Info,
                            onClick = {
                                showOverflow = false
                                scope.launch { exifDetails = onReadExif(currentItem) }
                            }
                        )
                    }
                }
            }
        }

        // Bottom-left `i` info strip showing resolution & formatted date/time
        AnimatedVisibility(
            visible = showOverlay && !showEditor,
            enter = fadeIn(tween(140)),
            exit = fadeOut(tween(120)),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .navigationBarsPadding()
                .padding(start = 14.dp, bottom = 14.dp, end = 14.dp)
        ) {
            val resLabel = currentExifPreview?.resolution?.takeIf { it != "Unknown" }
                ?: if (currentItem.width > 0 && currentItem.height > 0) "${currentItem.width} × ${currentItem.height}"
                else currentItem.type.name
            val dateLabel = FormatUtils.formatDateTime(currentItem.dateTaken)

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xB30E1113))
                    .border(0.75.dp, Color(0x3DFFFFFF), RoundedCornerShape(18.dp))
                    .clickable {
                        scope.launch { exifDetails = onReadExif(currentItem) }
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("viewer_info_strip"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = BeePicIcons.Info,
                    contentDescription = "Details",
                    tint = extra.accent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "$resLabel  ·  ${pagerState.currentPage + 1}/${mediaItems.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        maxLines = 1
                    )
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xD9FFFFFF),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (showEditor) {
            CropRotateOverlay(
                uri = currentItem.uri,
                onDismiss = { showEditor = false },
                onSaveRotate = { degrees ->
                    onRotateSave(currentItem, degrees) { showEditor = false }
                },
                onSaveCrop = { l, t, r, b ->
                    onCropSave(currentItem, l, t, r, b) { showEditor = false }
                },
                onOpenExternalEditor = {
                    FileOperations.openExternalEditor(context, currentItem)
                }
            )
        }
    }

    if (showDeleteConfirm) {
        ConfirmDeleteDialog(
            count = 1,
            onDismiss = { showDeleteConfirm = false },
            onConfirm = {
                onDeleteItem(currentItem) {
                    if (mediaItems.size <= 1) onBack()
                }
            }
        )
    }

    if (showRenameDialog) {
        TextInputDialog(
            title = "Rename File",
            label = "New name (without extension)",
            initialValue = File(currentItem.displayName).nameWithoutExtension,
            confirmLabel = "Rename",
            onDismiss = { showRenameDialog = false },
            onConfirm = { newName -> onRenameItem(currentItem, newName) }
        )
    }

    pickerMode?.let { mode ->
        FolderPickerDialog(
            title = if (mode == "move") "Move to Folder" else "Copy to Folder",
            folders = folderList,
            onCreateNewFolder = { showNewFolderDialog = true },
            onDismiss = { pickerMode = null },
            onSelect = { dir ->
                if (mode == "move") onMoveItem(currentItem, dir)
                else onCopyItem(currentItem, dir)
            }
        )
    }

    if (showNewFolderDialog) {
        TextInputDialog(
            title = "Create New Folder",
            label = "Folder name",
            confirmLabel = "Create",
            onDismiss = { showNewFolderDialog = false },
            onConfirm = { name ->
                onCreateFolder(name)
                scope.launch { folderList = onLoadFolders() }
            }
        )
    }

    exifDetails?.let { details ->
        ExifDialog(details = details, onDismiss = { exifDetails = null })
    }

    if (showWallpaperSelector) {
        WallpaperFrameSelectorDialog(
            onDismiss = { showWallpaperSelector = false },
            onSelectPreset = { preset -> onOpenWallpaperCrop(currentItem, preset) },
            onSystemSetAs = { FileOperations.openSystemSetAs(context, currentItem) }
        )
    }
}
