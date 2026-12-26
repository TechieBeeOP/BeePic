package com.example.model

import android.net.Uri
import androidx.compose.runtime.Immutable

enum class MediaType {
    IMAGE,
    GIF,
    VIDEO
}

enum class MainTab {
    FOLDERS,
    STORAGE,
    SETTINGS
}

enum class DesignStyle(val id: String, val label: String, val description: String) {
    MATERIAL_3(
        id = "material_3",
        label = "Material UI 3",
        description = "Clean flat/tonal M3 surfaces and bars with zero blur overhead"
    ),
    FROSTED_BLUR(
        id = "frosted_blur",
        label = "Frosted Blur",
        description = "Matte diffused Haze blur with soft milky glass pills and bars"
    ),
    LIQUID_GLASS(
        id = "liquid_glass",
        label = "Liquid Glass",
        description = "Crystal-clear optical glass with light blur, inner sheen & specular rim"
    );

    val usesHazeBlur: Boolean get() = this != MATERIAL_3

    companion object {
        fun fromId(id: String?): DesignStyle = entries.find { it.id == id } ?: LIQUID_GLASS
    }
}

enum class WallpaperPreset(
    val id: String,
    val label: String,
    val subtitle: String,
    val widthPx: Int,
    val heightPx: Int
) {
    PORTRAIT(
        id = "portrait",
        label = "1080 × 2400",
        subtitle = "Standard phone portrait",
        widthPx = 1080,
        heightPx = 2400
    ),
    SCROLLABLE_WIDE(
        id = "wide",
        label = "4800 × 2400",
        subtitle = "Scrollable panoramic home",
        widthPx = 4800,
        heightPx = 2400
    );

    val aspectRatio: Float get() = widthPx.toFloat() / heightPx.toFloat()

    companion object {
        fun fromId(id: String?): WallpaperPreset = entries.find { it.id == id } ?: PORTRAIT
    }
}

enum class WallpaperTarget(val label: String) {
    HOME("Home"),
    LOCK("Lock"),
    BOTH("Both")
}

enum class ThemeMode(val id: String, val label: String) {
    SYSTEM("system", "System"),
    LIGHT("light", "Light"),
    DARK("dark", "Dark"),
    AMOLED("amoled", "AMOLED");

    companion object {
        fun fromId(id: String?): ThemeMode = entries.find { it.id == id } ?: SYSTEM
    }
}

enum class ThemeAccent(val id: Int, val label: String, val hex: Long) {
    DUSTY_PLUM(0, "Dusty Plum", 0xFF8A5A7C),
    TEAL_CYAN(1, "BeePic Teal", 0xFF00A8B5),
    ROYAL_BLUE(2, "Ocean Royal", 0xFF2563EB),
    EMERALD_MINT(3, "Emerald Mint", 0xFF10B981),
    AMBER_GOLD(4, "Honey Amber", 0xFFF59E0B),
    SUNSET_CORAL(5, "Sunset Coral", 0xFFF97316),
    BERRY_MAGENTA(6, "Berry Magenta", 0xFFEC4899),
    CRIMSON_ROSE(7, "Crimson Rose", 0xFFE11D48),
    INDIGO_VIOLET(8, "Deep Indigo", 0xFF6366F1),
    SLATE_GRAPHITE(9, "Slate Graphite", 0xFF475569);

    companion object {
        fun fromId(id: Int): ThemeAccent = entries.find { it.id == id } ?: DUSTY_PLUM
    }
}

enum class AlbumSortField(val id: String, val label: String) {
    NAME("name", "Name"),
    DATE("date", "Date"),
    COUNT("count", "Count"),
    PATH("path", "Path");

    companion object {
        fun fromId(id: String?): AlbumSortField = entries.find { it.id == id } ?: NAME
    }
}

enum class MediaSortField(val id: String, val label: String) {
    DATE("date", "Date"),
    NAME("name", "Name"),
    SIZE("size", "Size"),
    TYPE("type", "Type");

    companion object {
        fun fromId(id: String?): MediaSortField = entries.find { it.id == id } ?: DATE
    }
}

enum class SortDirection(val id: String, val label: String) {
    ASC("asc", "Ascending"),
    DESC("desc", "Descending");

    companion object {
        fun fromId(id: String?): SortDirection = entries.find { it.id == id } ?: ASC
    }
}

@Immutable
data class Album(
    val bucketId: String,
    val name: String,
    val folderPath: String,
    val coverUri: Uri,
    val coverPath: String,
    val itemCount: Int,
    val videoCount: Int = 0,
    val latestDateModified: Long,
    val totalSizeBytes: Long,
    val isHidden: Boolean = false,
    val isExcluded: Boolean = false,
    val isVideoCover: Boolean = false
)

@Immutable
data class VideoFolderSummary(
    val folderPath: String,
    val folderName: String,
    val videoCount: Int,
    val totalSizeBytes: Long,
    val coverUri: Uri,
    val isHiddenInApp: Boolean
)

@Immutable
data class StorageBreakdown(
    val totalDeviceBytes: Long = 0L,
    val freeDeviceBytes: Long = 0L,
    val photosCount: Int = 0,
    val photosBytes: Long = 0L,
    val videosCount: Int = 0,
    val videosBytes: Long = 0L,
    val gifsCount: Int = 0,
    val gifsBytes: Long = 0L,
    val hiddenCount: Int = 0,
    val hiddenBytes: Long = 0L,
    val topAlbums: List<Album> = emptyList()
)

@Immutable
data class MediaItem(
    val id: Long,
    val uri: Uri,
    val displayName: String,
    val absolutePath: String,
    val bucketId: String,
    val bucketName: String,
    val folderPath: String,
    val mimeType: String,
    val type: MediaType,
    val sizeBytes: Long,
    val width: Int,
    val height: Int,
    val dateAdded: Long,
    val dateModified: Long,
    val dateTaken: Long,
    val durationMs: Long = 0L,
    val isHidden: Boolean = false
)

@Immutable
data class ExifDetails(
    val fileName: String,
    val fullPath: String,
    val sizeFormatted: String,
    val resolution: String,
    val megapixels: String,
    val mimeType: String,
    val dateTaken: String,
    val dateModified: String,
    val cameraMakeModel: String?,
    val exposureInfo: String?,
    val focalLength: String?,
    val orientation: String?,
    val latitude: Double?,
    val longitude: Double?,
    val durationFormatted: String? = null
)

@Immutable
data class UserSettings(
    val designStyle: DesignStyle = DesignStyle.LIQUID_GLASS,
    val accent: ThemeAccent = ThemeAccent.DUSTY_PLUM,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val albumSortField: AlbumSortField = AlbumSortField.NAME,
    val albumSortDirection: SortDirection = SortDirection.ASC,
    val mediaSortField: MediaSortField = MediaSortField.DATE,
    val mediaSortDirection: SortDirection = SortDirection.DESC,
    val albumColumns: Int = 2,
    val mediaColumns: Int = 3,
    val slideshowIntervalSeconds: Int = 4,
    val vaultEnabled: Boolean = false,
    val vaultPinHash: String? = null,
    val vaultPinSalt: String? = null,
    val biometricEnabled: Boolean = false,
    val externalFileExplorer: Boolean = false,
    val includedPaths: Set<String> = emptySet(),
    val excludedPaths: Set<String> = emptySet(),
    val includeVideos: Boolean = true,
    val hiddenVideoFolders: Set<String> = emptySet(),
    val numericalSorting: Boolean = true,
    val horizontalNavigation: Boolean = false,
    val knownHiddenPaths: Set<String> = emptySet(),
    val onboardingCompleted: Boolean = false,
    val darkEmeraldNav: Boolean = false
)

sealed interface MediaOperationResult {
    data class Success(val message: String, val affectedCount: Int = 0) : MediaOperationResult
    data class Error(val message: String) : MediaOperationResult
    data class RequiresConsent(val message: String, val uris: List<Uri>) : MediaOperationResult
}
