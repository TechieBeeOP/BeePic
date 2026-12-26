package com.example

import android.app.Activity
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import com.example.ui.components.BeePicIcons
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.model.MainTab
import com.example.ui.components.BeePicFloatingBottomNav
import com.example.ui.components.TextInputDialog
import com.example.ui.screens.AlbumsScreen
import com.example.ui.screens.ExcludedFoldersScreen
import com.example.ui.screens.HiddenFoldersScreen
import com.example.ui.screens.MediaGridScreen
import com.example.ui.screens.MediaViewerScreen
import com.example.ui.screens.PermissionOnboardingScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StorageScreen
import com.example.ui.screens.WallpaperCropScreen
import com.example.ui.theme.BeePicTheme
import com.example.ui.theme.LocalBeePicColors
import com.example.viewmodel.GalleryEvent
import com.example.viewmodel.GalleryViewModel
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.launch

private object Routes {
    const val ONBOARDING = "onboarding"
    const val MAIN = "main"
    const val MEDIA_GRID = "media_grid"
    const val VIEWER = "viewer/{index}"
    const val WALLPAPER_CROP = "wallpaper_crop"
    const val HIDDEN = "hidden"
    const val EXCLUDED = "excluded"

    fun viewer(index: Int) = "viewer/$index"
}

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        )
        setContent {
            BeePicRoot()
        }
    }
}

@Composable
private fun BeePicRoot(viewModel: GalleryViewModel = viewModel()) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val hasMediaPermission by viewModel.hasMediaPermission.collectAsStateWithLifecycle()
    val hasAllFilesAccess by viewModel.hasAllFilesAccess.collectAsStateWithLifecycle()
    val visibleAlbums by viewModel.visibleAlbums.collectAsStateWithLifecycle()
    val hiddenAlbums by viewModel.hiddenAlbums.collectAsStateWithLifecycle()
    val excludedAlbums by viewModel.excludedAlbums.collectAsStateWithLifecycle()
    val videoFolders by viewModel.videoFolders.collectAsStateWithLifecycle()
    val storageBreakdown by viewModel.storageBreakdown.collectAsStateWithLifecycle()
    val albumSearch by viewModel.albumSearchQuery.collectAsStateWithLifecycle()
    val isLoadingAlbums by viewModel.isLoadingAlbums.collectAsStateWithLifecycle()
    val activeAlbum by viewModel.activeAlbum.collectAsStateWithLifecycle()
    val visibleMedia by viewModel.visibleMedia.collectAsStateWithLifecycle()
    val mediaSearch by viewModel.mediaSearchQuery.collectAsStateWithLifecycle()
    val isLoadingMedia by viewModel.isLoadingMedia.collectAsStateWithLifecycle()
    val selectedIds by viewModel.selectedMediaIds.collectAsStateWithLifecycle()
    val isVaultUnlocked by viewModel.isVaultUnlocked.collectAsStateWithLifecycle()
    val wallpaperCropItem by viewModel.wallpaperCropItem.collectAsStateWithLifecycle()
    val wallpaperCropPreset by viewModel.wallpaperCropPreset.collectAsStateWithLifecycle()
    val isApplyingWallpaper by viewModel.isApplyingWallpaper.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val navBackStack by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStack?.destination?.route
    val mainHazeState = rememberHazeState()

    var activeTab by remember { mutableStateOf(MainTab.FOLDERS) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.refreshPermissions()
                Lifecycle.Event.ON_STOP -> viewModel.lockVault()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val deleteConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.clearSelection()
            viewModel.refreshActiveAlbumMedia()
            viewModel.refreshAlbums()
            viewModel.showMessage("Deleted selected item(s)")
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is GalleryEvent.Snackbar -> snackbarHostState.showSnackbar(event.message)
                is GalleryEvent.RequestDeleteConsent -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        val pi = MediaStore.createDeleteRequest(context.contentResolver, event.uris)
                        deleteConsentLauncher.launch(
                            IntentSenderRequest.Builder(pi.intentSender).build()
                        )
                    }
                }
            }
        }
    }

    BeePicTheme(
        accent = settings.accent,
        themeMode = settings.themeMode,
        designStyle = settings.designStyle
    ) {
        val extra = LocalBeePicColors.current
        val gesturesEnabled = currentRoute == Routes.MAIN

        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = gesturesEnabled,
            drawerContent = {
                ModalDrawerSheet(
                    drawerContainerColor = MaterialTheme.colorScheme.surface,
                    drawerTonalElevation = 0.dp,
                    modifier = Modifier.width(288.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(extra.accent)
                            .statusBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 22.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(R.drawable.beepic_logo),
                            contentDescription = stringResource(R.string.beepic_logo_desc),
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge,
                                color = extra.onAccent
                            )
                            Text(
                                text = "Offline Gallery",
                                style = MaterialTheme.typography.labelSmall,
                                color = extra.onAccent.copy(alpha = 0.85f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    val itemColors = NavigationDrawerItemDefaults.colors(
                        selectedContainerColor = extra.accent.copy(alpha = 0.16f),
                        selectedIconColor = extra.accent,
                        selectedTextColor = extra.accent,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurface,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurface
                    )

                    NavigationDrawerItem(
                        label = { Text(stringResource(R.string.albums_title)) },
                        icon = { Icon(BeePicIcons.PhotoLibrary, null, modifier = Modifier.size(22.dp)) },
                        selected = currentRoute == Routes.MAIN && activeTab == MainTab.FOLDERS,
                        onClick = {
                            scope.launch { drawerState.close() }
                            activeTab = MainTab.FOLDERS
                            navController.popBackStack(Routes.MAIN, inclusive = false)
                        },
                        colors = itemColors,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                    NavigationDrawerItem(
                        label = { Text("Storage") },
                        icon = { Icon(BeePicIcons.Storage, null, modifier = Modifier.size(22.dp)) },
                        selected = currentRoute == Routes.MAIN && activeTab == MainTab.STORAGE,
                        onClick = {
                            scope.launch { drawerState.close() }
                            activeTab = MainTab.STORAGE
                            navController.popBackStack(Routes.MAIN, inclusive = false)
                        },
                        colors = itemColors,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                    NavigationDrawerItem(
                        label = { Text(stringResource(R.string.hidden_folders)) },
                        icon = { Icon(BeePicIcons.VisibilityOff, null, modifier = Modifier.size(22.dp)) },
                        selected = currentRoute == Routes.HIDDEN,
                        onClick = {
                            scope.launch { drawerState.close() }
                            navController.navigate(Routes.HIDDEN) { launchSingleTop = true }
                        },
                        colors = itemColors,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                    NavigationDrawerItem(
                        label = { Text(stringResource(R.string.excluded_folders)) },
                        icon = { Icon(BeePicIcons.FolderOff, null, modifier = Modifier.size(22.dp)) },
                        selected = currentRoute == Routes.EXCLUDED,
                        onClick = {
                            scope.launch { drawerState.close() }
                            navController.navigate(Routes.EXCLUDED) { launchSingleTop = true }
                        },
                        colors = itemColors,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = extra.divider)
                    NavigationDrawerItem(
                        label = { Text(stringResource(R.string.settings_title)) },
                        icon = { Icon(BeePicIcons.Settings, null, modifier = Modifier.size(22.dp)) },
                        selected = currentRoute == Routes.MAIN && activeTab == MainTab.SETTINGS,
                        onClick = {
                            scope.launch { drawerState.close() }
                            activeTab = MainTab.SETTINGS
                            navController.popBackStack(Routes.MAIN, inclusive = false)
                        },
                        colors = itemColors,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
            }
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                val startRoute = if (hasMediaPermission) Routes.MAIN else Routes.ONBOARDING

                NavHost(
                    navController = navController,
                    startDestination = startRoute,
                    enterTransition = { fadeIn(animationSpec = tween(140)) },
                    exitTransition = { fadeOut(animationSpec = tween(120)) },
                    popEnterTransition = { fadeIn(animationSpec = tween(140)) },
                    popExitTransition = { fadeOut(animationSpec = tween(120)) },
                    modifier = Modifier.fillMaxSize()
                ) {
                    composable(Routes.ONBOARDING) {
                        PermissionOnboardingScreen(
                            hasMediaPermission = hasMediaPermission,
                            hasAllFilesAccess = hasAllFilesAccess,
                            onRefreshPermissions = viewModel::refreshPermissions,
                            onContinue = {
                                viewModel.completeOnboarding()
                                navController.navigate(Routes.MAIN) {
                                    popUpTo(Routes.ONBOARDING) { inclusive = true }
                                }
                            }
                        )
                    }

                    composable(Routes.MAIN) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            when (activeTab) {
                                MainTab.FOLDERS -> {
                                    AlbumsScreen(
                                        albums = visibleAlbums,
                                        settings = settings,
                                        searchQuery = albumSearch,
                                        isLoading = isLoadingAlbums,
                                        hazeState = mainHazeState,
                                        onOpenDrawer = { scope.launch { drawerState.open() } },
                                        onAlbumClick = { album ->
                                            viewModel.openAlbum(album)
                                            navController.navigate(Routes.MEDIA_GRID)
                                        },
                                        onSearchChange = viewModel::updateAlbumSearch,
                                        onSortChange = viewModel::setAlbumSort,
                                        onColumnsChange = viewModel::setAlbumColumns,
                                        onRefresh = viewModel::refreshAlbums,
                                        onCreateFolder = { name -> viewModel.createFolder(name) },
                                        onRenameFolder = { album, newName ->
                                            viewModel.renameFolder(album.folderPath, newName)
                                        },
                                        onDeleteFolder = { album ->
                                            viewModel.deleteFolder(album.folderPath)
                                        },
                                        onHideFolder = { album -> viewModel.hideFolder(album.folderPath) },
                                        onExcludeFolder = { album -> viewModel.excludeFolder(album.folderPath) },
                                        onNavigateToHidden = {
                                            navController.navigate(Routes.HIDDEN) { launchSingleTop = true }
                                        },
                                        onNavigateToSettings = { activeTab = MainTab.SETTINGS }
                                    )
                                }
                                MainTab.STORAGE -> {
                                    StorageScreen(
                                        breakdown = storageBreakdown,
                                        hazeState = mainHazeState,
                                        onOpenDrawer = { scope.launch { drawerState.open() } },
                                        onRefresh = viewModel::refreshStorageBreakdown,
                                        onOpenAlbum = { album ->
                                            viewModel.openAlbum(album)
                                            navController.navigate(Routes.MEDIA_GRID)
                                        },
                                        onOpenHidden = {
                                            navController.navigate(Routes.HIDDEN) { launchSingleTop = true }
                                        },
                                        onOpenExcluded = {
                                            navController.navigate(Routes.EXCLUDED) { launchSingleTop = true }
                                        }
                                    )
                                }
                                MainTab.SETTINGS -> {
                                    SettingsScreen(
                                        settings = settings,
                                        videoFolders = videoFolders,
                                        hasAllFilesAccess = hasAllFilesAccess,
                                        hazeState = mainHazeState,
                                        showBackButton = false,
                                        onBackOrOpenDrawer = { scope.launch { drawerState.open() } },
                                        onOpenExcludedFolders = {
                                            navController.navigate(Routes.EXCLUDED) { launchSingleTop = true }
                                        },
                                        onRefreshVideoFolders = viewModel::refreshVideoFolders,
                                        onDesignStyleChange = viewModel::setDesignStyle,
                                        onAccentChange = viewModel::setThemeAccent,
                                        onThemeModeChange = viewModel::setThemeMode,
                                        onDarkEmeraldNavChange = viewModel::setDarkEmeraldNav,
                                        onExternalExplorerChange = viewModel::setExternalFileExplorer,
                                        onAddIncludedPath = viewModel::addIncludedPath,
                                        onRemoveIncludedPath = viewModel::removeIncludedPath,
                                        onIncludeVideosChange = viewModel::setIncludeVideos,
                                        onToggleHiddenVideoFolder = viewModel::toggleHiddenVideoFolder,
                                        onAlbumSortChange = viewModel::setAlbumSort,
                                        onNumericalSortingChange = viewModel::setNumericalSorting,
                                        onHorizontalNavigationChange = viewModel::setHorizontalNavigation,
                                        onAlbumColsChange = viewModel::setAlbumColumns,
                                        onMediaColsChange = viewModel::setMediaColumns,
                                        onSlideshowIntervalChange = viewModel::setSlideshowInterval,
                                        onEnableVault = viewModel::enableVault,
                                        onDisableVault = viewModel::disableVault,
                                        onBiometricToggle = viewModel::setBiometricEnabled
                                    )
                                }
                            }

                            // Floating bottom navigation bar (`Folders`, `Storage`, `Settings`, `+`) with live Haze blur
                            BeePicFloatingBottomNav(
                                activeTab = activeTab,
                                hazeState = mainHazeState,
                                darkEmeraldNav = settings.darkEmeraldNav,
                                onSelectTab = { tab -> activeTab = tab },
                                onAddClick = { showCreateFolderDialog = true },
                                modifier = Modifier.align(Alignment.BottomCenter)
                            )
                        }
                    }

                    composable(Routes.MEDIA_GRID) {
                        val album = activeAlbum
                        if (album == null) {
                            LaunchedEffect(Unit) { navController.popBackStack() }
                        } else {
                            MediaGridScreen(
                                album = album,
                                mediaItems = visibleMedia,
                                selectedIds = selectedIds,
                                settings = settings,
                                searchQuery = mediaSearch,
                                isLoading = isLoadingMedia,
                                onBack = {
                                    viewModel.clearSelection()
                                    navController.popBackStack()
                                },
                                onMediaClick = { index ->
                                    navController.navigate(Routes.viewer(index))
                                },
                                onToggleSelect = viewModel::toggleMediaSelection,
                                onSetSelectionSet = viewModel::setMediaSelectionSet,
                                onSelectAll = viewModel::selectAllVisibleMedia,
                                onClearSelection = viewModel::clearSelection,
                                onSearchChange = viewModel::updateMediaSearch,
                                onSortChange = viewModel::setMediaSort,
                                onColumnsChange = viewModel::setMediaColumns,
                                onMoveItems = viewModel::moveItems,
                                onCopyItems = viewModel::copyItems,
                                onDeleteItems = { items -> viewModel.deleteItems(items) },
                                onRotateItems = { items -> viewModel.batchRotateItems(items) },
                                onRenameItem = viewModel::renameItem,
                                onBatchRename = viewModel::batchRenameItems,
                                onOpenWallpaperCrop = { item, preset ->
                                    viewModel.prepareWallpaperCrop(item, preset)
                                    navController.navigate(Routes.WALLPAPER_CROP)
                                },
                                onHideToggleFolder = { target ->
                                    if (target.isHidden) viewModel.unhideFolder(target.folderPath)
                                    else viewModel.hideFolder(target.folderPath)
                                    navController.popBackStack()
                                },
                                onCreateFolder = { name -> viewModel.createFolder(name) },
                                onLoadFolders = viewModel::getDestinationFolders,
                                onReadExif = viewModel::readExif
                            )
                        }
                    }

                    composable(
                        route = Routes.VIEWER,
                        arguments = listOf(navArgument("index") { type = NavType.IntType })
                    ) { entry ->
                        val startIndex = entry.arguments?.getInt("index") ?: 0
                        MediaViewerScreen(
                            mediaItems = visibleMedia,
                            initialIndex = startIndex,
                            slideshowIntervalSeconds = settings.slideshowIntervalSeconds,
                            onBack = { navController.popBackStack() },
                            onDeleteItem = { item, onAfter -> viewModel.deleteItems(listOf(item), onAfter) },
                            onMoveItem = { item, dir -> viewModel.moveItems(listOf(item), dir) },
                            onCopyItem = { item, dir -> viewModel.copyItems(listOf(item), dir) },
                            onRenameItem = viewModel::renameItem,
                            onOpenWallpaperCrop = { item, preset ->
                                viewModel.prepareWallpaperCrop(item, preset)
                                navController.navigate(Routes.WALLPAPER_CROP)
                            },
                            onRotateSave = viewModel::rotateAndSave,
                            onCropSave = viewModel::cropAndSave,
                            onCreateFolder = { name -> viewModel.createFolder(name) },
                            onLoadFolders = viewModel::getDestinationFolders,
                            onReadExif = viewModel::readExif
                        )
                    }

                    composable(Routes.WALLPAPER_CROP) {
                        val cropItem = wallpaperCropItem
                        if (cropItem == null) {
                            LaunchedEffect(Unit) { navController.popBackStack() }
                        } else {
                            WallpaperCropScreen(
                                item = cropItem,
                                initialPreset = wallpaperCropPreset,
                                isApplying = isApplyingWallpaper,
                                onBack = { navController.popBackStack() },
                                onApply = { preset, target, l, t, r, b ->
                                    viewModel.applyCroppedWallpaper(
                                        item = cropItem,
                                        preset = preset,
                                        target = target,
                                        leftFrac = l,
                                        topFrac = t,
                                        rightFrac = r,
                                        bottomFrac = b,
                                        onDone = { navController.popBackStack() }
                                    )
                                }
                            )
                        }
                    }

                    composable(Routes.HIDDEN) {
                        HiddenFoldersScreen(
                            hiddenAlbums = hiddenAlbums,
                            settings = settings,
                            isVaultUnlocked = isVaultUnlocked,
                            hasAllFilesAccess = hasAllFilesAccess,
                            onBack = { navController.popBackStack() },
                            onRefresh = viewModel::refreshHiddenAlbums,
                            onAlbumClick = { album ->
                                viewModel.openAlbum(album)
                                navController.navigate(Routes.MEDIA_GRID)
                            },
                            onUnhideFolder = { album -> viewModel.unhideFolder(album.folderPath) },
                            onVerifyPin = viewModel::unlockVaultWithPin,
                            onBiometricSuccess = viewModel::unlockVaultViaBiometric,
                            onLockNow = viewModel::lockVault
                        )
                    }

                    composable(Routes.EXCLUDED) {
                        ExcludedFoldersScreen(
                            excludedPaths = settings.excludedPaths,
                            excludedAlbums = excludedAlbums,
                            onBack = { navController.popBackStack() },
                            onIncludePath = viewModel::includeFolder
                        )
                    }
                }

                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = if (currentRoute == Routes.MAIN) 92.dp else 16.dp)
                )
            }
        }
    }

    if (showCreateFolderDialog) {
        TextInputDialog(
            title = "Create New Folder",
            label = "Folder name",
            confirmLabel = "Create",
            onDismiss = { showCreateFolderDialog = false },
            onConfirm = { name -> viewModel.createFolder(name) }
        )
    }
}
