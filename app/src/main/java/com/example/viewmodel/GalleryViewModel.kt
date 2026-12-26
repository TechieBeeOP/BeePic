package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ExifReader
import com.example.data.FileOperations
import com.example.data.MediaRepository
import com.example.data.SettingsRepository
import com.example.model.Album
import com.example.model.AlbumSortField
import com.example.model.DesignStyle
import com.example.model.ExifDetails
import com.example.model.MediaItem
import com.example.model.MediaOperationResult
import com.example.model.MediaSortField
import com.example.model.SortDirection
import com.example.model.StorageBreakdown
import com.example.model.ThemeAccent
import com.example.model.ThemeMode
import com.example.model.UserSettings
import com.example.model.VideoFolderSummary
import com.example.model.WallpaperPreset
import com.example.model.WallpaperTarget
import com.example.util.FormatUtils
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

sealed interface GalleryEvent {
    data class Snackbar(val message: String, val isError: Boolean = false) : GalleryEvent
    data class RequestDeleteConsent(val uris: List<Uri>) : GalleryEvent
}

class GalleryViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    val settingsRepo = SettingsRepository(appContext)
    val mediaRepo = MediaRepository(appContext)

    val settings: StateFlow<UserSettings> = settingsRepo.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserSettings()
        )

    private val _hasMediaPermission = MutableStateFlow(mediaRepo.hasMediaPermission())
    val hasMediaPermission: StateFlow<Boolean> = _hasMediaPermission.asStateFlow()

    private val _hasAllFilesAccess = MutableStateFlow(mediaRepo.hasAllFilesAccess())
    val hasAllFilesAccess: StateFlow<Boolean> = _hasAllFilesAccess.asStateFlow()

    private val _rawAlbums = MutableStateFlow<List<Album>>(emptyList())
    private val _hiddenAlbums = MutableStateFlow<List<Album>>(emptyList())
    val hiddenAlbums: StateFlow<List<Album>> = _hiddenAlbums.asStateFlow()

    private val _videoFolders = MutableStateFlow<List<VideoFolderSummary>>(emptyList())
    val videoFolders: StateFlow<List<VideoFolderSummary>> = _videoFolders.asStateFlow()

    private val _storageBreakdown = MutableStateFlow(StorageBreakdown())
    val storageBreakdown: StateFlow<StorageBreakdown> = _storageBreakdown.asStateFlow()

    private val _isLoadingAlbums = MutableStateFlow(false)
    val isLoadingAlbums: StateFlow<Boolean> = _isLoadingAlbums.asStateFlow()

    private val _albumSearchQuery = MutableStateFlow("")
    val albumSearchQuery: StateFlow<String> = _albumSearchQuery.asStateFlow()

    private val _activeAlbum = MutableStateFlow<Album?>(null)
    val activeAlbum: StateFlow<Album?> = _activeAlbum.asStateFlow()

    private val _rawAlbumMedia = MutableStateFlow<List<MediaItem>>(emptyList())
    private val _isLoadingMedia = MutableStateFlow(false)
    val isLoadingMedia: StateFlow<Boolean> = _isLoadingMedia.asStateFlow()

    private val _mediaSearchQuery = MutableStateFlow("")
    val mediaSearchQuery: StateFlow<String> = _mediaSearchQuery.asStateFlow()

    private val _selectedMediaIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedMediaIds: StateFlow<Set<Long>> = _selectedMediaIds.asStateFlow()

    private val _isVaultUnlocked = MutableStateFlow(false)
    val isVaultUnlocked: StateFlow<Boolean> = _isVaultUnlocked.asStateFlow()

    private val _wallpaperCropItem = MutableStateFlow<MediaItem?>(null)
    val wallpaperCropItem: StateFlow<MediaItem?> = _wallpaperCropItem.asStateFlow()

    private val _wallpaperCropPreset = MutableStateFlow(WallpaperPreset.PORTRAIT)
    val wallpaperCropPreset: StateFlow<WallpaperPreset> = _wallpaperCropPreset.asStateFlow()

    private val _isApplyingWallpaper = MutableStateFlow(false)
    val isApplyingWallpaper: StateFlow<Boolean> = _isApplyingWallpaper.asStateFlow()

    private val _events = MutableSharedFlow<GalleryEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<GalleryEvent> = _events.asSharedFlow()

    private var observingMedia = false

    val visibleAlbums: StateFlow<List<Album>> = combine(
        _rawAlbums,
        settings,
        _albumSearchQuery
    ) { albums, prefs, query ->
        val trimmed = query.trim().lowercase()
        val filtered = albums.filter { album ->
            val excluded = prefs.excludedPaths.contains(album.folderPath)
            val matches = trimmed.isEmpty() || album.name.lowercase().contains(trimmed) ||
                album.folderPath.lowercase().contains(trimmed)
            !excluded && matches
        }
        sortAlbums(filtered, prefs.albumSortField, prefs.albumSortDirection, prefs.numericalSorting)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val excludedAlbums: StateFlow<List<Album>> = combine(
        _rawAlbums,
        settings
    ) { albums, prefs ->
        albums.filter { prefs.excludedPaths.contains(it.folderPath) }
            .sortedBy { it.name.lowercase() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val visibleMedia: StateFlow<List<MediaItem>> = combine(
        _rawAlbumMedia,
        settings,
        _mediaSearchQuery
    ) { items, prefs, query ->
        val trimmed = query.trim().lowercase()
        val filtered = if (trimmed.isEmpty()) items
        else items.filter { it.displayName.lowercase().contains(trimmed) }
        sortMedia(filtered, prefs.mediaSortField, prefs.mediaSortDirection, prefs.numericalSorting)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        refreshPermissions()
        // Automatically recalculate album counts & covers when video/included settings change
        viewModelScope.launch {
            settings
                .map { Triple(it.includeVideos, it.hiddenVideoFolders, it.includedPaths) }
                .distinctUntilChanged()
                .collect {
                    if (_hasMediaPermission.value) {
                        refreshAlbums()
                        _activeAlbum.value?.let { refreshActiveAlbumMedia() }
                    }
                }
        }
        if (_hasMediaPermission.value) {
            startObservingMedia()
            refreshAlbums()
        }
    }

    fun refreshPermissions() {
        val hadMedia = _hasMediaPermission.value
        val nowMedia = mediaRepo.hasMediaPermission()
        _hasMediaPermission.value = nowMedia
        _hasAllFilesAccess.value = mediaRepo.hasAllFilesAccess()
        if (nowMedia && !hadMedia) {
            startObservingMedia()
            refreshAlbums()
        }
    }

    fun startObservingMedia() {
        if (observingMedia) return
        observingMedia = true
        viewModelScope.launch {
            mediaRepo.observeMediaChanges().collect {
                refreshAlbums()
                _activeAlbum.value?.let { current ->
                    if (!current.isHidden) refreshActiveAlbumMedia()
                }
            }
        }
    }

    fun refreshAlbums() {
        viewModelScope.launch {
            _isLoadingAlbums.value = true
            val prefs = settings.value
            val albums = mediaRepo.loadAlbums(
                includeVideos = prefs.includeVideos,
                hiddenVideoFolders = prefs.hiddenVideoFolders,
                includedPaths = prefs.includedPaths
            )
            _rawAlbums.value = albums
            _isLoadingAlbums.value = false
            refreshHiddenAlbums()
            refreshVideoFolders()
        }
    }

    fun refreshHiddenAlbums() {
        viewModelScope.launch {
            val known = settings.value.knownHiddenPaths
            _hiddenAlbums.value = mediaRepo.loadHiddenAlbums(known)
        }
    }

    fun refreshVideoFolders() {
        viewModelScope.launch {
            _videoFolders.value = mediaRepo.loadVideoFolders(settings.value.hiddenVideoFolders)
        }
    }

    fun refreshStorageBreakdown() {
        viewModelScope.launch {
            _storageBreakdown.value = mediaRepo.loadStorageBreakdown(_hiddenAlbums.value, _rawAlbums.value)
        }
    }

    fun openAlbum(album: Album) {
        _activeAlbum.value = album
        _mediaSearchQuery.value = ""
        _selectedMediaIds.value = emptySet()
        refreshActiveAlbumMedia()
    }

    fun refreshActiveAlbumMedia() {
        val album = _activeAlbum.value ?: return
        val prefs = settings.value
        viewModelScope.launch {
            _isLoadingMedia.value = true
            _rawAlbumMedia.value = mediaRepo.loadAlbumMedia(
                bucketId = album.bucketId,
                folderPath = album.folderPath,
                isHidden = album.isHidden,
                includeVideos = prefs.includeVideos,
                hiddenVideoFolders = prefs.hiddenVideoFolders
            )
            _isLoadingMedia.value = false
        }
    }

    fun updateAlbumSearch(query: String) {
        _albumSearchQuery.value = query
    }

    fun updateMediaSearch(query: String) {
        _mediaSearchQuery.value = query
    }

    fun toggleMediaSelection(id: Long) {
        val current = _selectedMediaIds.value
        _selectedMediaIds.value = if (current.contains(id)) current - id else current + id
    }

    fun setMediaSelectionSet(ids: Set<Long>) {
        _selectedMediaIds.value = ids
    }

    fun selectAllVisibleMedia() {
        _selectedMediaIds.value = visibleMedia.value.map { it.id }.toSet()
    }

    fun clearSelection() {
        _selectedMediaIds.value = emptySet()
    }

    // Settings updates
    fun setDesignStyle(style: DesignStyle) = viewModelScope.launch {
        settingsRepo.setDesignStyle(style)
    }

    fun setThemeAccent(accent: ThemeAccent) = viewModelScope.launch {
        settingsRepo.setThemeAccent(accent)
    }

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch {
        settingsRepo.setThemeMode(mode)
    }

    fun setAlbumSort(field: AlbumSortField, direction: SortDirection) = viewModelScope.launch {
        settingsRepo.setAlbumSort(field, direction)
    }

    fun setMediaSort(field: MediaSortField, direction: SortDirection) = viewModelScope.launch {
        settingsRepo.setMediaSort(field, direction)
    }

    fun setAlbumColumns(cols: Int) = viewModelScope.launch {
        settingsRepo.setAlbumColumns(cols)
    }

    fun setMediaColumns(cols: Int) = viewModelScope.launch {
        settingsRepo.setMediaColumns(cols)
    }

    fun setSlideshowInterval(seconds: Int) = viewModelScope.launch {
        settingsRepo.setSlideshowInterval(seconds)
    }

    fun setExternalFileExplorer(enabled: Boolean) = viewModelScope.launch {
        settingsRepo.setExternalFileExplorer(enabled)
    }

    fun setIncludeVideos(include: Boolean) = viewModelScope.launch {
        settingsRepo.setIncludeVideos(include)
    }

    fun toggleHiddenVideoFolder(path: String) = viewModelScope.launch {
        settingsRepo.toggleHiddenVideoFolder(path)
    }

    fun setNumericalSorting(enabled: Boolean) = viewModelScope.launch {
        settingsRepo.setNumericalSorting(enabled)
    }

    fun setHorizontalNavigation(enabled: Boolean) = viewModelScope.launch {
        settingsRepo.setHorizontalNavigation(enabled)
    }

    fun setDarkEmeraldNav(enabled: Boolean) = viewModelScope.launch {
        settingsRepo.setDarkEmeraldNav(enabled)
    }

    fun addIncludedPath(path: String) = viewModelScope.launch {
        settingsRepo.addIncludedPath(path)
        _events.tryEmit(GalleryEvent.Snackbar("Folder added to Included list"))
    }

    fun removeIncludedPath(path: String) = viewModelScope.launch {
        settingsRepo.removeIncludedPath(path)
        _events.tryEmit(GalleryEvent.Snackbar("Folder removed from Included list"))
    }

    fun completeOnboarding() = viewModelScope.launch {
        settingsRepo.setOnboardingCompleted(true)
        refreshPermissions()
    }

    // Vault Lock
    fun unlockVaultWithPin(pin: String): Boolean {
        val ok = settingsRepo.verifyPin(pin, settings.value)
        if (ok) _isVaultUnlocked.value = true
        return ok
    }

    fun unlockVaultViaBiometric() {
        _isVaultUnlocked.value = true
    }

    fun lockVault() {
        _isVaultUnlocked.value = false
    }

    fun enableVault(pin: String, enableBiometric: Boolean) = viewModelScope.launch {
        settingsRepo.enableVaultWithPin(pin, enableBiometric)
        _isVaultUnlocked.value = false
        emitResult(MediaOperationResult.Success("Vault lock enabled"))
    }

    fun setBiometricEnabled(enabled: Boolean) = viewModelScope.launch {
        settingsRepo.setBiometricEnabled(enabled)
    }

    fun disableVault() = viewModelScope.launch {
        settingsRepo.disableVault()
        _isVaultUnlocked.value = false
        emitResult(MediaOperationResult.Success("Vault lock disabled"))
    }

    // Folder Operations
    fun createFolder(name: String, parent: File? = null) = viewModelScope.launch {
        val res = if (parent != null) FileOperations.createFolder(appContext, name, parent)
        else FileOperations.createFolder(appContext, name)
        emitResult(res)
        if (res is MediaOperationResult.Success) refreshAlbums()
    }

    fun renameFolder(folderPath: String, newName: String) = viewModelScope.launch {
        val res = FileOperations.renameFolder(appContext, folderPath, newName)
        emitResult(res)
        if (res is MediaOperationResult.Success) refreshAlbums()
    }

    fun deleteFolder(folderPath: String) = viewModelScope.launch {
        val res = FileOperations.deleteFolder(appContext, folderPath)
        emitResult(res)
        if (res is MediaOperationResult.Success) {
            settingsRepo.removeKnownHiddenPath(folderPath)
            settingsRepo.removeExcludedPath(folderPath)
            settingsRepo.removeIncludedPath(folderPath)
            refreshAlbums()
        }
    }

    fun hideFolder(folderPath: String) = viewModelScope.launch {
        val res = FileOperations.hideFolder(appContext, folderPath)
        if (res is MediaOperationResult.Success) {
            settingsRepo.addKnownHiddenPath(folderPath)
            refreshAlbums()
        }
        emitResult(res)
    }

    fun unhideFolder(folderPath: String) = viewModelScope.launch {
        val res = FileOperations.unhideFolder(appContext, folderPath)
        if (res is MediaOperationResult.Success) {
            settingsRepo.removeKnownHiddenPath(folderPath)
            refreshAlbums()
        }
        emitResult(res)
    }

    fun excludeFolder(folderPath: String) = viewModelScope.launch {
        settingsRepo.addExcludedPath(folderPath)
        _events.tryEmit(GalleryEvent.Snackbar("Folder excluded from Albums"))
    }

    fun includeFolder(folderPath: String) = viewModelScope.launch {
        settingsRepo.removeExcludedPath(folderPath)
        _events.tryEmit(GalleryEvent.Snackbar("Folder restored to Albums"))
    }

    // Media File Operations
    fun moveItems(items: List<MediaItem>, destDir: File) = viewModelScope.launch {
        val res = FileOperations.moveItems(appContext, items, destDir)
        emitResult(res)
        clearSelection()
        refreshActiveAlbumMedia()
        refreshAlbums()
    }

    fun copyItems(items: List<MediaItem>, destDir: File) = viewModelScope.launch {
        val res = FileOperations.copyItems(appContext, items, destDir)
        emitResult(res)
        clearSelection()
        refreshActiveAlbumMedia()
        refreshAlbums()
    }

    fun deleteItems(items: List<MediaItem>, onAfterSuccess: (() -> Unit)? = null) =
        viewModelScope.launch {
            val res = FileOperations.deleteItems(appContext, items)
            when (res) {
                is MediaOperationResult.RequiresConsent -> {
                    _events.tryEmit(GalleryEvent.RequestDeleteConsent(res.uris))
                }
                is MediaOperationResult.Success -> {
                    emitResult(res)
                    clearSelection()
                    refreshActiveAlbumMedia()
                    refreshAlbums()
                    onAfterSuccess?.invoke()
                }
                is MediaOperationResult.Error -> emitResult(res)
            }
        }

    fun renameItem(item: MediaItem, newNameWithoutExt: String) = viewModelScope.launch {
        val res = FileOperations.renameItem(appContext, item, newNameWithoutExt)
        emitResult(res)
        clearSelection()
        refreshActiveAlbumMedia()
    }

    fun batchRenameItems(items: List<MediaItem>, prefix: String, startIndex: Int) =
        viewModelScope.launch {
            val res = FileOperations.batchRename(appContext, items, prefix, startIndex)
            emitResult(res)
            clearSelection()
            refreshActiveAlbumMedia()
        }

    fun batchRotateItems(items: List<MediaItem>, degrees: Float = 90f) = viewModelScope.launch {
        val res = FileOperations.batchRotate(appContext, items, degrees)
        emitResult(res)
        clearSelection()
        refreshActiveAlbumMedia()
    }

    fun prepareWallpaperCrop(item: MediaItem, preset: WallpaperPreset) {
        _wallpaperCropItem.value = item
        _wallpaperCropPreset.value = preset
    }

    fun applyCroppedWallpaper(
        item: MediaItem,
        preset: WallpaperPreset,
        target: WallpaperTarget,
        leftFrac: Float,
        topFrac: Float,
        rightFrac: Float,
        bottomFrac: Float,
        onDone: () -> Unit
    ) = viewModelScope.launch {
        _isApplyingWallpaper.value = true
        val res = FileOperations.setCroppedWallpaper(
            context = appContext,
            item = item,
            targetWidthPx = preset.widthPx,
            targetHeightPx = preset.heightPx,
            leftFrac = leftFrac,
            topFrac = topFrac,
            rightFrac = rightFrac,
            bottomFrac = bottomFrac,
            target = target
        )
        _isApplyingWallpaper.value = false
        emitResult(res)
        if (res is MediaOperationResult.Success) {
            onDone()
        }
    }

    fun setWallpaper(item: MediaItem) = viewModelScope.launch {
        val res = FileOperations.setAsWallpaper(appContext, item)
        emitResult(res)
    }

    fun rotateAndSave(item: MediaItem, degrees: Float, onDone: () -> Unit = {}) =
        viewModelScope.launch {
            val res = FileOperations.rotateAndSave(appContext, item, degrees)
            emitResult(res)
            if (res is MediaOperationResult.Success) {
                refreshActiveAlbumMedia()
                refreshAlbums()
                onDone()
            }
        }

    fun cropAndSave(
        item: MediaItem,
        leftFrac: Float,
        topFrac: Float,
        rightFrac: Float,
        bottomFrac: Float,
        onDone: () -> Unit = {}
    ) = viewModelScope.launch {
        val res = FileOperations.cropAndSave(appContext, item, leftFrac, topFrac, rightFrac, bottomFrac)
        emitResult(res)
        if (res is MediaOperationResult.Success) {
            refreshActiveAlbumMedia()
            refreshAlbums()
            onDone()
        }
    }

    suspend fun getDestinationFolders(): List<File> =
        mediaRepo.getDestinationFolders(_rawAlbums.value)

    suspend fun readExif(item: MediaItem): ExifDetails =
        ExifReader.read(appContext, item)

    fun showMessage(msg: String, isError: Boolean = false) {
        _events.tryEmit(GalleryEvent.Snackbar(msg, isError))
    }

    private fun emitResult(result: MediaOperationResult) {
        when (result) {
            is MediaOperationResult.Success -> _events.tryEmit(GalleryEvent.Snackbar(result.message))
            is MediaOperationResult.Error -> _events.tryEmit(GalleryEvent.Snackbar(result.message, isError = true))
            is MediaOperationResult.RequiresConsent -> _events.tryEmit(GalleryEvent.RequestDeleteConsent(result.uris))
        }
    }

    private fun sortAlbums(
        albums: List<Album>,
        field: AlbumSortField,
        direction: SortDirection,
        numerical: Boolean
    ): List<Album> {
        val comparator = when (field) {
            AlbumSortField.NAME -> Comparator<Album> { a, b ->
                if (numerical) FormatUtils.naturalCompare(a.name, b.name)
                else a.name.compareTo(b.name, ignoreCase = true)
            }
            AlbumSortField.DATE -> compareBy<Album> { it.latestDateModified }
            AlbumSortField.COUNT -> compareBy<Album> { it.itemCount }
            AlbumSortField.PATH -> Comparator<Album> { a, b ->
                if (numerical) FormatUtils.naturalCompare(a.folderPath, b.folderPath)
                else a.folderPath.compareTo(b.folderPath, ignoreCase = true)
            }
        }
        return if (direction == SortDirection.ASC) albums.sortedWith(comparator)
        else albums.sortedWith(comparator.reversed())
    }

    private fun sortMedia(
        items: List<MediaItem>,
        field: MediaSortField,
        direction: SortDirection,
        numerical: Boolean
    ): List<MediaItem> {
        val comparator = when (field) {
            MediaSortField.DATE -> compareBy<MediaItem> { it.dateModified }
            MediaSortField.NAME -> Comparator<MediaItem> { a, b ->
                if (numerical) FormatUtils.naturalCompare(a.displayName, b.displayName)
                else a.displayName.compareTo(b.displayName, ignoreCase = true)
            }
            MediaSortField.SIZE -> compareBy<MediaItem> { it.sizeBytes }
            MediaSortField.TYPE -> compareBy<MediaItem> { it.type.ordinal }
        }
        return if (direction == SortDirection.ASC) items.sortedWith(comparator)
        else items.sortedWith(comparator.reversed())
    }
}
