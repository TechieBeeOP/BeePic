package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.FileOperations
import com.example.model.Album
import com.example.model.DesignStyle
import com.example.model.ExifDetails
import com.example.model.MediaItem
import com.example.model.MediaSortField
import com.example.model.MediaType
import com.example.model.SortDirection
import com.example.model.UserSettings
import com.example.model.WallpaperPreset
import com.example.ui.components.BatchRenameDialog
import com.example.ui.components.BeePicFastScrollbar
import com.example.ui.components.BeePicIcons
import com.example.ui.components.BeePicMenuItem
import com.example.ui.components.BeePicSystemBarSync
import com.example.ui.components.BeePicTopBar
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.ExifDialog
import com.example.ui.components.FolderPickerDialog
import com.example.ui.components.SortMediaDialog
import com.example.ui.components.TextInputDialog
import com.example.ui.theme.LocalBeePicColors
import com.example.ui.theme.LocalDesignStyle
import com.example.util.FormatUtils
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.max
import kotlin.math.min

@Composable
fun MediaGridScreen(
    album: Album,
    mediaItems: List<MediaItem>,
    selectedIds: Set<Long>,
    settings: UserSettings,
    searchQuery: String,
    isLoading: Boolean,
    onBack: () -> Unit,
    onMediaClick: (Int) -> Unit,
    onToggleSelect: (Long) -> Unit,
    onSetSelectionSet: (Set<Long>) -> Unit,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    onSearchChange: (String) -> Unit,
    onSortChange: (MediaSortField, SortDirection) -> Unit,
    onColumnsChange: (Int) -> Unit,
    onMoveItems: (List<MediaItem>, File) -> Unit,
    onCopyItems: (List<MediaItem>, File) -> Unit,
    onDeleteItems: (List<MediaItem>) -> Unit,
    onRotateItems: (List<MediaItem>) -> Unit,
    onRenameItem: (MediaItem, String) -> Unit,
    onBatchRename: (List<MediaItem>, String, Int) -> Unit,
    onOpenWallpaperCrop: (MediaItem, WallpaperPreset) -> Unit,
    onHideToggleFolder: (Album) -> Unit,
    onCreateFolder: (String) -> Unit,
    onLoadFolders: suspend () -> List<File>,
    onReadExif: suspend (MediaItem) -> ExifDetails
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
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

    val gridState = rememberLazyGridState()
    val isSelecting = selectedIds.isNotEmpty()
    val selectedItems = remember(selectedIds, mediaItems) {
        mediaItems.filter { selectedIds.contains(it.id) }
    }

    var searchExpanded by remember { mutableStateOf(searchQuery.isNotEmpty()) }
    var showSortDialog by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showSelectionMenu by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showRenameSingle by remember { mutableStateOf(false) }
    var showBatchRename by remember { mutableStateOf(false) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var pickerMode by remember { mutableStateOf<String?>(null) }
    var folderList by remember { mutableStateOf<List<File>>(emptyList()) }
    var exifDetails by remember { mutableStateOf<ExifDetails?>(null) }
    var wallpaperTargetItem by remember { mutableStateOf<MediaItem?>(null) }
    var pinchAccum by remember { mutableFloatStateOf(1f) }
    val gridHazeState = rememberHazeState()
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val isGlass = designStyle.usesHazeBlur

    // Drag-to-Select + smooth edge auto-scroll state
    var dragStartIndex by remember { mutableIntStateOf(-1) }
    var autoScrollSpeed by remember { mutableFloatStateOf(0f) }
    var dragInitialSelection by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var dragAddingMode by remember { mutableStateOf(true) }
    val autoScrollEdgePx = with(density) { 80.dp.toPx() }
    val maxAutoScrollPx = with(density) { 26.dp.toPx() }

    LaunchedEffect(autoScrollSpeed) {
        if (autoScrollSpeed != 0f) {
            while (autoScrollSpeed != 0f) {
                gridState.scrollBy(autoScrollSpeed)
                delay(16L)
            }
        }
    }

    fun findItemIndexAt(x: Float, y: Float): Int {
        val hit = gridState.layoutInfo.visibleItemsInfo.find { info ->
            x >= info.offset.x && x <= info.offset.x + info.size.width &&
                y >= info.offset.y && y <= info.offset.y + info.size.height
        }
        return hit?.index ?: -1
    }

    BackHandler(enabled = isSelecting || searchExpanded) {
        if (isSelecting) onClearSelection()
        else if (searchExpanded) {
            searchExpanded = false
            onSearchChange("")
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (isGlass) Modifier.hazeSource(gridHazeState) else Modifier)
                .background(MaterialTheme.colorScheme.background)
                .padding(top = if (isGlass) 0.dp else statusTop + 56.dp)
                .pointerInput(settings.mediaColumns) {
                    detectTransformGestures { _, _, zoom, _ ->
                        if (dragStartIndex == -1 && kotlin.math.abs(zoom - 1f) > 0.02f) {
                            pinchAccum *= zoom
                            if (pinchAccum < 0.78f && settings.mediaColumns < 6) {
                                onColumnsChange(settings.mediaColumns + 1)
                                pinchAccum = 1f
                            } else if (pinchAccum > 1.28f && settings.mediaColumns > 2) {
                                onColumnsChange(settings.mediaColumns - 1)
                                pinchAccum = 1f
                            }
                        }
                    }
                }
                .pointerInput(mediaItems) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = { offset ->
                            val idx = findItemIndexAt(offset.x, offset.y)
                            if (idx in mediaItems.indices) {
                                dragStartIndex = idx
                                dragInitialSelection = selectedIds
                                val targetId = mediaItems[idx].id
                                dragAddingMode = !selectedIds.contains(targetId)
                                val next = if (dragAddingMode) selectedIds + targetId else selectedIds - targetId
                                onSetSelectionSet(next)
                            }
                        },
                        onDragEnd = {
                            dragStartIndex = -1
                            autoScrollSpeed = 0f
                        },
                        onDragCancel = {
                            dragStartIndex = -1
                            autoScrollSpeed = 0f
                        },
                        onDrag = { change, _ ->
                            if (dragStartIndex != -1) {
                                change.consume()
                                val pos = change.position
                                val viewportHeight = size.height.toFloat()
                                autoScrollSpeed = when {
                                    pos.y < autoScrollEdgePx -> {
                                        val factor = ((autoScrollEdgePx - pos.y) / autoScrollEdgePx).coerceIn(0f, 1f)
                                        -maxAutoScrollPx * factor
                                    }
                                    pos.y > viewportHeight - autoScrollEdgePx -> {
                                        val factor = ((pos.y - (viewportHeight - autoScrollEdgePx)) / autoScrollEdgePx).coerceIn(0f, 1f)
                                        maxAutoScrollPx * factor
                                    }
                                    else -> 0f
                                }

                                val currentIdx = findItemIndexAt(pos.x, pos.y)
                                if (currentIdx in mediaItems.indices) {
                                    val from = min(dragStartIndex, currentIdx)
                                    val to = max(dragStartIndex, currentIdx)
                                    val rangeIds = (from..to).map { mediaItems[it].id }.toSet()
                                    val updated = if (dragAddingMode) {
                                        dragInitialSelection + rangeIds
                                    } else {
                                        dragInitialSelection - rangeIds
                                    }
                                    onSetSelectionSet(updated)
                                }
                            }
                        }
                    )
                }
        ) {
            when {
                isLoading && mediaItems.isEmpty() -> {
                    CircularProgressIndicator(
                        color = extra.accent,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                mediaItems.isEmpty() -> {
                    Text(
                        text = "No media items in this folder",
                        style = MaterialTheme.typography.bodyLarge,
                        color = extra.mutedText,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                else -> {
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Fixed(settings.mediaColumns),
                        contentPadding = PaddingValues(
                            start = 1.5.dp,
                            end = 1.5.dp,
                            top = if (isGlass) statusTop + 56.dp else 1.5.dp,
                            bottom = 16.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(1.5.dp),
                        verticalArrangement = Arrangement.spacedBy(1.5.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .navigationBarsPadding()
                            .testTag("media_grid")
                    ) {
                        itemsIndexed(
                            items = mediaItems,
                            key = { _, item -> item.id },
                            contentType = { _, _ -> "media_flat_tile" }
                        ) { index, item ->
                            FlatMediaTile(
                                item = item,
                                selected = selectedIds.contains(item.id),
                                isSelectionMode = isSelecting,
                                onClick = {
                                    if (isSelecting) onToggleSelect(item.id)
                                    else onMediaClick(index)
                                },
                                onLongClick = { onToggleSelect(item.id) }
                            )
                        }
                    }
                }
            }
        }

        // Draggable right-edge fast-scroll scrub bar (coexists cleanly with long-press drag-to-select)
        if (mediaItems.isNotEmpty()) {
            val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            BeePicFastScrollbar(
                gridState = gridState,
                totalItems = mediaItems.size,
                topPadding = statusTop + 60.dp,
                bottomPadding = navBottom + 14.dp,
                labelForIndex = { idx ->
                    val item = mediaItems.getOrNull(idx)
                    if (item != null) FormatUtils.formatDateTime(item.dateTaken).substringBefore(",")
                    else ""
                },
                hazeState = if (isGlass) gridHazeState else null
            )
        }

        BeePicTopBar(
            title = if (isSelecting) "${selectedIds.size}/${mediaItems.size}" else album.name,
            subtitle = if (!isSelecting && !searchExpanded) "${mediaItems.size} items" else null,
            hazeState = if (isGlass) gridHazeState else null,
            modifier = Modifier.align(Alignment.TopCenter),
            navigationIcon = {
                IconButton(
                    onClick = {
                        if (isSelecting) onClearSelection()
                        else if (searchExpanded) {
                            searchExpanded = false
                            onSearchChange("")
                        } else onBack()
                    },
                    modifier = Modifier.testTag("media_grid_back_button")
                ) {
                    Icon(
                        imageVector = if (isSelecting) BeePicIcons.Close
                        else BeePicIcons.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                        tint = iconTint
                    )
                }
            },
            titleContent = if (!isSelecting && searchExpanded) {
                {
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.titleMedium.copy(color = iconTint),
                        cursorBrush = SolidColor(iconTint),
                        decorationBox = { inner ->
                            Box(modifier = Modifier.fillMaxWidth()) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.search_media),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = iconTint.copy(alpha = 0.65f)
                                    )
                                }
                                inner()
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else null,
            actions = {
                if (isSelecting) {
                    IconButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.testTag("multiselect_delete_button")
                    ) {
                        Icon(BeePicIcons.Delete, "Delete", tint = iconTint)
                    }
                    IconButton(
                        onClick = { FileOperations.shareItems(context, selectedItems) },
                        modifier = Modifier.testTag("multiselect_share_button")
                    ) {
                        Icon(BeePicIcons.Share, "Share", tint = iconTint)
                    }
                    IconButton(
                        onClick = { onRotateItems(selectedItems) },
                        modifier = Modifier.testTag("multiselect_rotate_button")
                    ) {
                        Icon(BeePicIcons.RotateRight, "Rotate", tint = iconTint)
                    }
                    Box {
                        IconButton(onClick = { showSelectionMenu = true }) {
                            Icon(BeePicIcons.MoreVert, "More actions", tint = iconTint)
                        }
                        DropdownMenu(
                            expanded = showSelectionMenu,
                            onDismissRequest = { showSelectionMenu = false },
                            containerColor = extra.dialogSurface,
                            border = BorderStroke(1.dp, extra.dialogBorder)
                        ) {
                            BeePicMenuItem(
                                text = "Move to",
                                icon = BeePicIcons.MoveTo,
                                onClick = {
                                    showSelectionMenu = false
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
                                    showSelectionMenu = false
                                    scope.launch {
                                        folderList = onLoadFolders()
                                        pickerMode = "copy"
                                    }
                                }
                            )
                            BeePicMenuItem(
                                text = if (selectedItems.size == 1) "Rename" else "Batch Rename",
                                icon = BeePicIcons.Rename,
                                onClick = {
                                    showSelectionMenu = false
                                    if (selectedItems.size == 1) showRenameSingle = true
                                    else showBatchRename = true
                                }
                            )
                            BeePicMenuItem(
                                text = "Select all",
                                icon = BeePicIcons.SelectAll,
                                onClick = {
                                    showSelectionMenu = false
                                    onSelectAll()
                                }
                            )
                            if (selectedItems.size == 1) {
                                val single = selectedItems.first()
                                BeePicMenuItem(
                                    text = "Details / EXIF",
                                    icon = BeePicIcons.Info,
                                    onClick = {
                                        showSelectionMenu = false
                                        scope.launch { exifDetails = onReadExif(single) }
                                    }
                                )
                                if (single.type != MediaType.VIDEO) {
                                    BeePicMenuItem(
                                        text = "Set as Wallpaper",
                                        icon = BeePicIcons.Wallpaper,
                                        onClick = {
                                            showSelectionMenu = false
                                            wallpaperTargetItem = single
                                        }
                                    )
                                }
                            }
                        }
                    }
                } else if (searchExpanded) {
                    IconButton(onClick = {
                        searchExpanded = false
                        onSearchChange("")
                    }) {
                        Icon(BeePicIcons.Close, "Close search", tint = iconTint)
                    }
                } else {
                    IconButton(onClick = { showSortDialog = true }) {
                        Icon(BeePicIcons.Sort, "Sort", tint = iconTint)
                    }
                    IconButton(onClick = { searchExpanded = true }) {
                        Icon(BeePicIcons.Search, "Search", tint = iconTint)
                    }
                    Box {
                        IconButton(onClick = { showOverflowMenu = true }) {
                            Icon(BeePicIcons.MoreVert, "More options", tint = iconTint)
                        }
                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false },
                            containerColor = extra.dialogSurface,
                            border = BorderStroke(1.dp, extra.dialogBorder)
                        ) {
                            BeePicMenuItem(
                                text = "Columns: ${settings.mediaColumns} → ${if (settings.mediaColumns >= 6) 2 else settings.mediaColumns + 1}",
                                icon = BeePicIcons.GridView,
                                onClick = {
                                    val next = if (settings.mediaColumns >= 6) 2 else settings.mediaColumns + 1
                                    onColumnsChange(next)
                                    showOverflowMenu = false
                                }
                            )
                            BeePicMenuItem(
                                text = if (album.isHidden) "Unhide Folder" else "Hide Folder (.nomedia)",
                                icon = if (album.isHidden) BeePicIcons.Visibility else BeePicIcons.VisibilityOff,
                                onClick = {
                                    showOverflowMenu = false
                                    onHideToggleFolder(album)
                                }
                            )
                        }
                    }
                }
            }
        )
    }

    if (showSortDialog) {
        SortMediaDialog(
            currentField = settings.mediaSortField,
            currentDirection = settings.mediaSortDirection,
            onDismiss = { showSortDialog = false },
            onApply = onSortChange
        )
    }

    if (showDeleteConfirm) {
        ConfirmDeleteDialog(
            count = selectedItems.size,
            onDismiss = { showDeleteConfirm = false },
            onConfirm = { onDeleteItems(selectedItems) }
        )
    }

    if (showRenameSingle && selectedItems.size == 1) {
        val target = selectedItems.first()
        TextInputDialog(
            title = "Rename File",
            label = "New name (without extension)",
            initialValue = File(target.displayName).nameWithoutExtension,
            confirmLabel = "Rename",
            onDismiss = { showRenameSingle = false },
            onConfirm = { newName -> onRenameItem(target, newName) }
        )
    }

    if (showBatchRename) {
        BatchRenameDialog(
            itemCount = selectedItems.size,
            onDismiss = { showBatchRename = false },
            onConfirm = { prefix, start -> onBatchRename(selectedItems, prefix, start) }
        )
    }

    pickerMode?.let { mode ->
        FolderPickerDialog(
            title = if (mode == "move") "Move to Folder" else "Copy to Folder",
            folders = folderList,
            onCreateNewFolder = { showNewFolderDialog = true },
            onDismiss = { pickerMode = null },
            onSelect = { dir ->
                if (mode == "move") onMoveItems(selectedItems, dir)
                else onCopyItems(selectedItems, dir)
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

    wallpaperTargetItem?.let { item ->
        WallpaperFrameSelectorDialog(
            onDismiss = { wallpaperTargetItem = null },
            onSelectPreset = { preset -> onOpenWallpaperCrop(item, preset) },
            onSystemSetAs = { FileOperations.openSystemSetAs(context, item) }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FlatMediaTile(
    item: MediaItem,
    selected: Boolean,
    isSelectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val context = LocalContext.current
    val extra = LocalBeePicColors.current
    val request = remember(item.uri) {
        ImageRequest.Builder(context)
            .data(item.uri)
            .size(360)
            .allowHardware(true)
            .crossfade(false)
            .build()
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .background(extra.thumbnailPlaceholder)
            .then(if (selected) Modifier.border(3.dp, extra.accent) else Modifier)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("media_tile_${item.id}")
    ) {
        AsyncImage(
            model = request,
            contentDescription = item.displayName,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        if (selected) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(extra.accent.copy(alpha = 0.24f))
            )
        }

        when (item.type) {
            MediaType.VIDEO -> {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                        .background(Color(0xB3000000))
                        .padding(horizontal = 4.dp, vertical = 1.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = BeePicIcons.Play,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                    if (item.durationMs > 0) {
                        Text(
                            text = FormatUtils.formatDuration(item.durationMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }
            }
            MediaType.GIF -> {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                        .background(Color(0xB3000000))
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = "GIF",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
            }
            MediaType.IMAGE -> Unit
        }

        if (isSelectionMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
            ) {
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .background(extra.accent, CircleShape)
                            .border(1.5.dp, Color.White, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = BeePicIcons.Check,
                            contentDescription = "Selected",
                            tint = extra.onAccent,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .background(Color(0x55000000), CircleShape)
                            .border(1.5.dp, Color.White, CircleShape)
                    )
                }
            }
        }
    }
}
