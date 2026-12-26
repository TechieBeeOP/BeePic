package com.example.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.BorderStroke
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.FileOperations
import com.example.model.Album
import com.example.model.AlbumSortField
import com.example.model.SortDirection
import com.example.model.UserSettings
import com.example.ui.components.AlbumInfoDialog
import com.example.ui.components.BeePicDialogSurface
import com.example.ui.components.BeePicFastScrollbar
import com.example.ui.components.BeePicHomeGlassHeader
import com.example.ui.components.BeePicIcons
import com.example.ui.components.BeePicMenuItem
import com.example.ui.components.BeePicSystemBarSync
import com.example.ui.components.SortAlbumsDialog
import com.example.ui.components.TextInputDialog
import com.example.ui.theme.DangerRed
import com.example.ui.theme.LocalBeePicColors
import com.example.ui.theme.LocalDesignStyle
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

@Composable
fun AlbumsScreen(
    albums: List<Album>,
    settings: UserSettings,
    searchQuery: String,
    isLoading: Boolean,
    hazeState: HazeState,
    onOpenDrawer: () -> Unit,
    onAlbumClick: (Album) -> Unit,
    onSearchChange: (String) -> Unit,
    onSortChange: (AlbumSortField, SortDirection) -> Unit,
    onColumnsChange: (Int) -> Unit,
    onRefresh: () -> Unit,
    onCreateFolder: (String) -> Unit,
    onRenameFolder: (Album, String) -> Unit,
    onDeleteFolder: (Album) -> Unit,
    onHideFolder: (Album) -> Unit,
    onExcludeFolder: (Album) -> Unit,
    onNavigateToHidden: () -> Unit,
    onNavigateToSettings: () -> Unit
) {
    val context = LocalContext.current
    val extra = LocalBeePicColors.current
    val designStyle = LocalDesignStyle.current

    BeePicSystemBarSync(
        darkStatusBarIcons = !extra.isDark,
        darkNavBarIcons = !extra.isDark
    )

    var showSortDialog by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var contextAlbum by remember { mutableStateOf<Album?>(null) }
    var renameTarget by remember { mutableStateOf<Album?>(null) }
    var deleteTarget by remember { mutableStateOf<Album?>(null) }
    var infoTarget by remember { mutableStateOf<Album?>(null) }
    var pinchScaleAccum by remember { mutableFloatStateOf(1f) }

    val albumsGridState = rememberLazyGridState()
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val headerContentInset = statusTop + 68.dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Scroll-through full-bleed content layer captured by Haze
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (designStyle.usesHazeBlur) Modifier.hazeSource(hazeState)
                    else Modifier
                )
                .background(MaterialTheme.colorScheme.background)
                .pointerInput(settings.albumColumns) {
                    detectTransformGestures { _, _, zoom, _ ->
                        if (kotlin.math.abs(zoom - 1f) > 0.02f) {
                            pinchScaleAccum *= zoom
                            if (pinchScaleAccum < 0.78f && settings.albumColumns < 4) {
                                onColumnsChange(settings.albumColumns + 1)
                                pinchScaleAccum = 1f
                            } else if (pinchScaleAccum > 1.28f && settings.albumColumns > 2) {
                                onColumnsChange(settings.albumColumns - 1)
                                pinchScaleAccum = 1f
                            }
                        }
                    }
                }
        ) {
            when {
                isLoading && albums.isEmpty() -> {
                    CircularProgressIndicator(
                        color = extra.accent,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                albums.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(start = 32.dp, end = 32.dp, top = 48.dp, bottom = 92.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = BeePicIcons.PhotoLibrary,
                            contentDescription = null,
                            tint = extra.mutedText.copy(alpha = 0.65f),
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = if (searchQuery.isNotBlank()) "No albums match \"$searchQuery\""
                            else stringResource(R.string.no_media_found),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        TextButton(onClick = onRefresh) {
                            Text("Refresh MediaStore", color = extra.accent)
                        }
                    }
                }
                settings.horizontalNavigation -> {
                    LazyRow(
                        contentPadding = PaddingValues(
                            start = 10.dp,
                            end = 10.dp,
                            top = headerContentInset + 8.dp,
                            bottom = 108.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("albums_horizontal_list")
                    ) {
                        items(
                            items = albums,
                            key = { it.bucketId },
                            contentType = { "album_flat_card" }
                        ) { album ->
                            FlatAlbumCard(
                                album = album,
                                onClick = { onAlbumClick(album) },
                                onLongClick = { contextAlbum = album },
                                modifier = Modifier.width(190.dp)
                            )
                        }
                    }
                }
                else -> {
                    LazyVerticalGrid(
                        state = albumsGridState,
                        columns = GridCells.Fixed(settings.albumColumns),
                        contentPadding = PaddingValues(
                            start = 10.dp,
                            end = 10.dp,
                            top = headerContentInset,
                            bottom = 108.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("albums_grid")
                    ) {
                        items(
                            items = albums,
                            key = { it.bucketId },
                            contentType = { "album_flat_card" }
                        ) { album ->
                            FlatAlbumCard(
                                album = album,
                                onClick = { onAlbumClick(album) },
                                onLongClick = { contextAlbum = album }
                            )
                        }
                    }
                }
            }
        }

        // Draggable right-edge fast-scroll scrub bar on vertical Albums grid
        if (!settings.horizontalNavigation && albums.isNotEmpty()) {
            BeePicFastScrollbar(
                gridState = albumsGridState,
                totalItems = albums.size,
                topPadding = headerContentInset,
                bottomPadding = 100.dp,
                labelForIndex = { idx ->
                    albums.getOrNull(idx)?.name?.take(14) ?: ""
                },
                hazeState = if (designStyle.usesHazeBlur) hazeState else null
            )
        }

        // Single-line floating frosted Liquid Glass header matching reference image
        BeePicHomeGlassHeader(
            query = searchQuery,
            placeholder = "Search files...",
            hazeState = hazeState,
            onQueryChange = onSearchChange,
            onSortClick = { showSortDialog = true },
            onOverflowClick = { showOverflowMenu = true },
            onBeeAvatarClick = onOpenDrawer,
            overflowMenuContent = {
                DropdownMenu(
                    expanded = showOverflowMenu,
                    onDismissRequest = { showOverflowMenu = false },
                    containerColor = extra.dialogSurface,
                    border = BorderStroke(1.dp, extra.dialogBorder)
                ) {
                    BeePicMenuItem(
                        text = "New Folder",
                        icon = BeePicIcons.FolderNew,
                        onClick = {
                            showOverflowMenu = false
                            showNewFolderDialog = true
                        }
                    )
                    BeePicMenuItem(
                        text = "Columns: ${settings.albumColumns} → ${if (settings.albumColumns >= 4) 2 else settings.albumColumns + 1}",
                        icon = BeePicIcons.GridView,
                        onClick = {
                            val next = if (settings.albumColumns >= 4) 2 else settings.albumColumns + 1
                            onColumnsChange(next)
                            showOverflowMenu = false
                        }
                    )
                    BeePicMenuItem(
                        text = "Hidden Folders",
                        icon = BeePicIcons.VisibilityOff,
                        onClick = {
                            showOverflowMenu = false
                            onNavigateToHidden()
                        }
                    )
                    if (settings.externalFileExplorer) {
                        BeePicMenuItem(
                            text = "Open File Explorer",
                            icon = BeePicIcons.FolderOpen,
                            onClick = {
                                showOverflowMenu = false
                                FileOperations.openExternalFileExplorer(context)
                            }
                        )
                    }
                    BeePicMenuItem(
                        text = "Refresh",
                        icon = BeePicIcons.Refresh,
                        onClick = {
                            showOverflowMenu = false
                            onRefresh()
                        }
                    )
                    HorizontalDivider(color = extra.divider)
                    BeePicMenuItem(
                        text = "Settings",
                        icon = BeePicIcons.Settings,
                        onClick = {
                            showOverflowMenu = false
                            onNavigateToSettings()
                        }
                    )
                }
            },
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }

    if (showSortDialog) {
        SortAlbumsDialog(
            currentField = settings.albumSortField,
            currentDirection = settings.albumSortDirection,
            onDismiss = { showSortDialog = false },
            onApply = onSortChange
        )
    }

    if (showNewFolderDialog) {
        TextInputDialog(
            title = "Create New Folder",
            label = "Folder name",
            confirmLabel = "Create",
            onDismiss = { showNewFolderDialog = false },
            onConfirm = onCreateFolder
        )
    }

    contextAlbum?.let { album ->
        AlbumActionsDialog(
            album = album,
            onDismiss = { contextAlbum = null },
            onRename = {
                contextAlbum = null
                renameTarget = album
            },
            onHide = {
                contextAlbum = null
                onHideFolder(album)
            },
            onExclude = {
                contextAlbum = null
                onExcludeFolder(album)
            },
            onDelete = {
                contextAlbum = null
                deleteTarget = album
            },
            onInfo = {
                contextAlbum = null
                infoTarget = album
            }
        )
    }

    renameTarget?.let { album ->
        TextInputDialog(
            title = "Rename Folder",
            label = "New folder name",
            initialValue = album.name,
            confirmLabel = "Rename",
            onDismiss = { renameTarget = null },
            onConfirm = { newName -> onRenameFolder(album, newName) }
        )
    }

    deleteTarget?.let { album ->
        DeleteFolderDialog(
            album = album,
            onDismiss = { deleteTarget = null },
            onConfirm = {
                onDeleteFolder(album)
                deleteTarget = null
            }
        )
    }

    infoTarget?.let { album ->
        AlbumInfoDialog(album = album, onDismiss = { infoTarget = null })
    }
}

/**
 * STRICT FLAT ALBUM CARD:
 * - Zero elevation, zero shadow, zero stacked-card layers
 * - Hardware-accelerated thumbnail decoding (`allowHardware(true)`, `size(480)`, zero crossfade)
 * - Compact single-line bold label: AlbumName  Count
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FlatAlbumCard(
    album: Album,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val extra = LocalBeePicColors.current
    val request = remember(album.coverUri) {
        ImageRequest.Builder(context)
            .data(album.coverUri)
            .size(480)
            .allowHardware(true)
            .crossfade(false)
            .build()
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("album_card_${album.name}"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .background(extra.thumbnailPlaceholder)
        ) {
            AsyncImage(
                model = request,
                contentDescription = "${album.name}, ${album.itemCount} items",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (album.isVideoCover) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .background(Color(0xA6000000))
                        .padding(2.dp)
                ) {
                    Icon(
                        imageVector = BeePicIcons.Play,
                        contentDescription = "Video",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(5.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = album.name,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = album.itemCount.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = extra.mutedText,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun AlbumActionsDialog(
    album: Album,
    onDismiss: () -> Unit,
    onRename: () -> Unit,
    onHide: () -> Unit,
    onExclude: () -> Unit,
    onDelete: () -> Unit,
    onInfo: () -> Unit
) {
    val extra = LocalBeePicColors.current
    Dialog(onDismissRequest = onDismiss) {
        BeePicDialogSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(vertical = 12.dp)) {
                Text(
                    text = "${album.name} (${album.itemCount})",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
                HorizontalDivider(color = extra.divider)
                FolderActionRow(BeePicIcons.Rename, "Rename Folder", extra.accent, onRename)
                FolderActionRow(BeePicIcons.VisibilityOff, "Hide Folder (.nomedia)", extra.accent, onHide)
                FolderActionRow(BeePicIcons.Close, "Exclude from Albums", extra.accent, onExclude)
                FolderActionRow(BeePicIcons.Info, "Folder Details", extra.accent, onInfo)
                HorizontalDivider(color = extra.divider)
                FolderActionRow(BeePicIcons.Delete, "Delete Folder", DangerRed, onDelete)
            }
        }
    }
}

@Composable
private fun DeleteFolderDialog(
    album: Album,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val extra = LocalBeePicColors.current
    Dialog(onDismissRequest = onDismiss) {
        BeePicDialogSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "Delete Folder?",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Permanently delete \"${album.name}\" and all ${album.itemCount} item(s) inside it from device storage?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = extra.mutedText
                )
                Spacer(modifier = Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, extra.dialogOutline),
                        modifier = Modifier.height(44.dp)
                    ) {
                        Text("Cancel", color = MaterialTheme.colorScheme.onSurface)
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Button(
                        onClick = onConfirm,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DangerRed,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .height(44.dp)
                            .testTag("confirm_delete_folder_button")
                    ) {
                        Text("Delete Folder")
                    }
                }
            }
        }
    }
}

@Composable
private fun FolderActionRow(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (tint == DangerRed) DangerRed else MaterialTheme.colorScheme.onSurface
        )
    }
}
