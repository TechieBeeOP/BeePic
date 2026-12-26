package com.example.data

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.StatFs
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import com.example.model.Album
import com.example.model.MediaItem
import com.example.model.MediaType
import com.example.model.StorageBreakdown
import com.example.model.VideoFolderSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.withContext
import java.io.File

class MediaRepository(private val context: Context) {

    private val contentResolver: ContentResolver = context.contentResolver

    private val mediaExtensions = setOf(
        "jpg", "jpeg", "png", "webp", "bmp", "heic", "heif", "avif",
        "gif", "mp4", "mkv", "mov", "webm", "avi", "3gp", "m4v"
    )
    private val videoExtensions = setOf("mp4", "mkv", "mov", "webm", "avi", "3gp", "m4v")

    fun hasMediaPermission(): Boolean {
        return when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                val images = ContextCompat.checkSelfPermission(
                    context, android.Manifest.permission.READ_MEDIA_IMAGES
                ) == PackageManager.PERMISSION_GRANTED
                val videos = ContextCompat.checkSelfPermission(
                    context, android.Manifest.permission.READ_MEDIA_VIDEO
                ) == PackageManager.PERMISSION_GRANTED
                val partial = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    ContextCompat.checkSelfPermission(
                        context, android.Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
                    ) == PackageManager.PERMISSION_GRANTED
                } else false
                images || videos || partial
            }
            else -> ContextCompat.checkSelfPermission(
                context, android.Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun hasAllFilesAccess(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            ContextCompat.checkSelfPermission(
                context, android.Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    @OptIn(kotlinx.coroutines.FlowPreview::class)
    fun observeMediaChanges(): Flow<Unit> = callbackFlow {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                trySend(Unit)
            }
        }
        try {
            contentResolver.registerContentObserver(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI, true, observer
            )
            contentResolver.registerContentObserver(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI, true, observer
            )
        } catch (_: SecurityException) {
        }
        awaitClose {
            try {
                contentResolver.unregisterContentObserver(observer)
            } catch (_: Exception) {
            }
        }
    }.debounce(350L)

    /**
     * Loads albums honoring BeePic's app-level video settings without touching `.nomedia` files.
     * Immediately recalculates item counts and cover URIs when `includeVideos` or `hiddenVideoFolders` change.
     */
    suspend fun loadAlbums(
        includeVideos: Boolean = true,
        hiddenVideoFolders: Set<String> = emptySet(),
        includedPaths: Set<String> = emptySet()
    ): List<Album> = withContext(Dispatchers.IO) {
        if (!hasMediaPermission()) return@withContext emptyList()

        val projection = arrayOf(
            MediaStore.Files.FileColumns._ID,
            MediaStore.Files.FileColumns.BUCKET_ID,
            MediaStore.Files.FileColumns.BUCKET_DISPLAY_NAME,
            MediaStore.Files.FileColumns.DATA,
            MediaStore.Files.FileColumns.MEDIA_TYPE,
            MediaStore.Files.FileColumns.DATE_MODIFIED,
            MediaStore.Files.FileColumns.SIZE
        )

        val selection = "${MediaStore.Files.FileColumns.MEDIA_TYPE}=? OR ${MediaStore.Files.FileColumns.MEDIA_TYPE}=?"
        val selectionArgs = arrayOf(
            MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE.toString(),
            MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO.toString()
        )
        val sortOrder = "${MediaStore.Files.FileColumns.DATE_MODIFIED} DESC"

        data class MutableAlbum(
            val bucketId: String,
            val name: String,
            val folderPath: String,
            var coverUri: Uri,
            var coverPath: String,
            var count: Int,
            var videoCount: Int,
            var latestModified: Long,
            var totalSize: Long,
            var isVideoCover: Boolean
        )

        val albumMap = LinkedHashMap<String, MutableAlbum>()

        try {
            val collection = MediaStore.Files.getContentUri("external")
            contentResolver.query(collection, projection, selection, selectionArgs, sortOrder)
                ?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns._ID)
                    val bucketIdCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.BUCKET_ID)
                    val bucketNameCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.BUCKET_DISPLAY_NAME)
                    val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DATA)
                    val mediaTypeCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.MEDIA_TYPE)
                    val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DATE_MODIFIED)
                    val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.SIZE)

                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(idCol)
                        val bucketId = cursor.getString(bucketIdCol) ?: continue
                        val dataPath = cursor.getString(dataCol) ?: ""
                        val folderPath = if (dataPath.isNotEmpty()) File(dataPath).parent ?: "" else ""

                        if (folderPath.isNotEmpty() && File(folderPath, ".nomedia").exists()) {
                            continue
                        }

                        val mediaType = cursor.getInt(mediaTypeCol)
                        val isVideo = mediaType == MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO

                        // App-level video filtering (never creates .nomedia or hides from external apps)
                        if (isVideo && (!includeVideos || hiddenVideoFolders.contains(folderPath))) {
                            continue
                        }

                        val rawName = cursor.getString(bucketNameCol)
                        val bucketName = rawName?.takeIf { it.isNotBlank() }
                            ?: File(folderPath).name.ifEmpty { "Unknown" }
                        val dateModified = cursor.getLong(dateCol) * 1000L
                        val size = cursor.getLong(sizeCol).coerceAtLeast(0L)
                        val uri = ContentUris.withAppendedId(
                            if (isVideo) MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                            else MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                            id
                        )

                        val existing = albumMap[bucketId]
                        if (existing == null) {
                            albumMap[bucketId] = MutableAlbum(
                                bucketId = bucketId,
                                name = bucketName,
                                folderPath = folderPath,
                                coverUri = uri,
                                coverPath = dataPath,
                                count = 1,
                                videoCount = if (isVideo) 1 else 0,
                                latestModified = dateModified,
                                totalSize = size,
                                isVideoCover = isVideo
                            )
                        } else {
                            existing.count++
                            if (isVideo) existing.videoCount++
                            existing.totalSize += size
                            if (dateModified > existing.latestModified) {
                                existing.latestModified = dateModified
                            }
                        }
                    }
                }
        } catch (_: Exception) {
            return@withContext emptyList()
        }

        // Also include user-picked custom included folders if they exist directly on disk
        val seenPaths = albumMap.values.map { it.folderPath }.toSet()
        for (path in includedPaths) {
            if (seenPaths.contains(path)) continue
            val dir = File(path)
            if (!dir.exists() || !dir.isDirectory) continue
            val files = dir.listFiles()?.filter { f ->
                val ext = f.extension.lowercase()
                f.isFile && mediaExtensions.contains(ext) &&
                    (includeVideos && !hiddenVideoFolders.contains(path) || !videoExtensions.contains(ext))
            }?.sortedByDescending { it.lastModified() } ?: emptyList()
            if (files.isEmpty()) continue
            val cover = files.first()
            val vCount = files.count { videoExtensions.contains(it.extension.lowercase()) }
            albumMap["included:$path"] = MutableAlbum(
                bucketId = "included:$path",
                name = dir.name,
                folderPath = path,
                coverUri = Uri.fromFile(cover),
                coverPath = cover.absolutePath,
                count = files.size,
                videoCount = vCount,
                latestModified = cover.lastModified(),
                totalSize = files.sumOf { it.length() },
                isVideoCover = videoExtensions.contains(cover.extension.lowercase())
            )
        }

        albumMap.values.map {
            Album(
                bucketId = it.bucketId,
                name = it.name,
                folderPath = it.folderPath,
                coverUri = it.coverUri,
                coverPath = it.coverPath,
                itemCount = it.count,
                videoCount = it.videoCount,
                latestDateModified = it.latestModified,
                totalSizeBytes = it.totalSize,
                isHidden = false,
                isVideoCover = it.isVideoCover
            )
        }
    }

    /**
     * Lists every folder containing at least one video so users can one-tap hide/unhide inside BeePic.
     */
    suspend fun loadVideoFolders(hiddenVideoFolders: Set<String>): List<VideoFolderSummary> =
        withContext(Dispatchers.IO) {
            if (!hasMediaPermission()) return@withContext emptyList()
            val projection = arrayOf(
                MediaStore.Video.Media._ID,
                MediaStore.Video.Media.DATA,
                MediaStore.Video.Media.BUCKET_DISPLAY_NAME,
                MediaStore.Video.Media.SIZE,
                MediaStore.Video.Media.DATE_MODIFIED
            )

            data class Acc(val name: String, val path: String, var count: Int, var size: Long, val coverUri: Uri)
            val map = LinkedHashMap<String, Acc>()

            try {
                contentResolver.query(
                    MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                    projection,
                    null,
                    null,
                    "${MediaStore.Video.Media.DATE_MODIFIED} DESC"
                )?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                    val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATA)
                    val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
                    val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                    while (cursor.moveToNext()) {
                        val path = cursor.getString(dataCol) ?: continue
                        val folder = File(path).parent ?: continue
                        if (File(folder, ".nomedia").exists()) continue
                        val size = cursor.getLong(sizeCol).coerceAtLeast(0L)
                        val existing = map[folder]
                        if (existing == null) {
                            val id = cursor.getLong(idCol)
                            val uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id)
                            val name = cursor.getString(nameCol)?.takeIf { it.isNotBlank() } ?: File(folder).name
                            map[folder] = Acc(name, folder, 1, size, uri)
                        } else {
                            existing.count++
                            existing.size += size
                        }
                    }
                }
            } catch (_: Exception) {
            }

            map.values.map {
                VideoFolderSummary(
                    folderPath = it.path,
                    folderName = it.name,
                    videoCount = it.count,
                    totalSizeBytes = it.size,
                    coverUri = it.coverUri,
                    isHiddenInApp = hiddenVideoFolders.contains(it.path)
                )
            }.sortedBy { it.folderName.lowercase() }
        }

    /**
     * Computes 100% offline local device storage breakdown via StatFs + MediaStore aggregation.
     */
    suspend fun loadStorageBreakdown(hiddenAlbums: List<Album>, allAlbums: List<Album>): StorageBreakdown =
        withContext(Dispatchers.IO) {
            var totalBytes = 0L
            var freeBytes = 0L
            try {
                val stat = StatFs(Environment.getDataDirectory().path)
                totalBytes = stat.totalBytes
                freeBytes = stat.availableBytes
            } catch (_: Exception) {
            }

            var photosCount = 0
            var photosBytes = 0L
            var videosCount = 0
            var videosBytes = 0L
            var gifsCount = 0
            var gifsBytes = 0L

            if (hasMediaPermission()) {
                val projection = arrayOf(
                    MediaStore.Files.FileColumns.MEDIA_TYPE,
                    MediaStore.Files.FileColumns.MIME_TYPE,
                    MediaStore.Files.FileColumns.SIZE,
                    MediaStore.Files.FileColumns.DISPLAY_NAME
                )
                val selection = "${MediaStore.Files.FileColumns.MEDIA_TYPE}=? OR ${MediaStore.Files.FileColumns.MEDIA_TYPE}=?"
                val args = arrayOf(
                    MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE.toString(),
                    MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO.toString()
                )
                try {
                    contentResolver.query(
                        MediaStore.Files.getContentUri("external"),
                        projection,
                        selection,
                        args,
                        null
                    )?.use { cursor ->
                        val typeCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.MEDIA_TYPE)
                        val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.MIME_TYPE)
                        val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.SIZE)
                        val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DISPLAY_NAME)
                        while (cursor.moveToNext()) {
                            val type = cursor.getInt(typeCol)
                            val mime = cursor.getString(mimeCol) ?: ""
                            val name = cursor.getString(nameCol) ?: ""
                            val size = cursor.getLong(sizeCol).coerceAtLeast(0L)
                            when {
                                type == MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO -> {
                                    videosCount++
                                    videosBytes += size
                                }
                                mime.equals("image/gif", true) || name.endsWith(".gif", true) -> {
                                    gifsCount++
                                    gifsBytes += size
                                }
                                else -> {
                                    photosCount++
                                    photosBytes += size
                                }
                            }
                        }
                    }
                } catch (_: Exception) {
                }
            }

            StorageBreakdown(
                totalDeviceBytes = totalBytes,
                freeDeviceBytes = freeBytes,
                photosCount = photosCount,
                photosBytes = photosBytes,
                videosCount = videosCount,
                videosBytes = videosBytes,
                gifsCount = gifsCount,
                gifsBytes = gifsBytes,
                hiddenCount = hiddenAlbums.sumOf { it.itemCount },
                hiddenBytes = hiddenAlbums.sumOf { it.totalSizeBytes },
                topAlbums = allAlbums.sortedByDescending { it.totalSizeBytes }.take(5)
            )
        }

    suspend fun loadAlbumMedia(
        bucketId: String,
        folderPath: String,
        isHidden: Boolean,
        includeVideos: Boolean = true,
        hiddenVideoFolders: Set<String> = emptySet()
    ): List<MediaItem> = withContext(Dispatchers.IO) {
        if (isHidden || bucketId.startsWith("included:")) {
            return@withContext loadFolderFilesDirectly(folderPath, isHidden, includeVideos, hiddenVideoFolders)
        }
        if (!hasMediaPermission()) return@withContext emptyList()

        val items = ArrayList<MediaItem>()
        val projection = arrayOf(
            MediaStore.Files.FileColumns._ID,
            MediaStore.Files.FileColumns.DISPLAY_NAME,
            MediaStore.Files.FileColumns.DATA,
            MediaStore.Files.FileColumns.BUCKET_ID,
            MediaStore.Files.FileColumns.BUCKET_DISPLAY_NAME,
            MediaStore.Files.FileColumns.MIME_TYPE,
            MediaStore.Files.FileColumns.MEDIA_TYPE,
            MediaStore.Files.FileColumns.SIZE,
            MediaStore.Files.FileColumns.WIDTH,
            MediaStore.Files.FileColumns.HEIGHT,
            MediaStore.Files.FileColumns.DATE_ADDED,
            MediaStore.Files.FileColumns.DATE_MODIFIED,
            MediaStore.Images.Media.DATE_TAKEN,
            MediaStore.Video.Media.DURATION
        )

        val selection = "${MediaStore.Files.FileColumns.BUCKET_ID}=? AND " +
            "(${MediaStore.Files.FileColumns.MEDIA_TYPE}=? OR ${MediaStore.Files.FileColumns.MEDIA_TYPE}=?)"
        val selectionArgs = arrayOf(
            bucketId,
            MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE.toString(),
            MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO.toString()
        )
        val sortOrder = "${MediaStore.Files.FileColumns.DATE_MODIFIED} DESC"

        try {
            contentResolver.query(
                MediaStore.Files.getContentUri("external"),
                projection,
                selection,
                selectionArgs,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DISPLAY_NAME)
                val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DATA)
                val bNameCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.BUCKET_DISPLAY_NAME)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.MIME_TYPE)
                val typeCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.MEDIA_TYPE)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.SIZE)
                val widthCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.WIDTH)
                val heightCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.HEIGHT)
                val addedCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DATE_ADDED)
                val modCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DATE_MODIFIED)
                val takenCol = cursor.getColumnIndex(MediaStore.Images.Media.DATE_TAKEN)
                val durCol = cursor.getColumnIndex(MediaStore.Video.Media.DURATION)

                while (cursor.moveToNext()) {
                    val mediaTypeInt = cursor.getInt(typeCol)
                    val isVideo = mediaTypeInt == MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO
                    val dataPath = cursor.getString(dataCol) ?: ""
                    val itemFolder = File(dataPath).parent ?: folderPath

                    if (isVideo && (!includeVideos || hiddenVideoFolders.contains(itemFolder))) {
                        continue
                    }

                    val id = cursor.getLong(idCol)
                    val mimeType = cursor.getString(mimeCol) ?: ""
                    val displayName = cursor.getString(nameCol)
                        ?: File(dataPath).name.ifEmpty { "Media_$id" }
                    val isGif = !isVideo && (mimeType.equals("image/gif", true) ||
                        displayName.endsWith(".gif", true))
                    val type = when {
                        isVideo -> MediaType.VIDEO
                        isGif -> MediaType.GIF
                        else -> MediaType.IMAGE
                    }
                    val uri = ContentUris.withAppendedId(
                        if (isVideo) MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                        else MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                        id
                    )
                    val dateModified = cursor.getLong(modCol) * 1000L
                    val dateAdded = cursor.getLong(addedCol) * 1000L
                    val dateTaken = if (takenCol >= 0) cursor.getLong(takenCol) else dateModified
                    val duration = if (isVideo && durCol >= 0) cursor.getLong(durCol) else 0L

                    items.add(
                        MediaItem(
                            id = id,
                            uri = uri,
                            displayName = displayName,
                            absolutePath = dataPath,
                            bucketId = bucketId,
                            bucketName = cursor.getString(bNameCol) ?: File(folderPath).name,
                            folderPath = itemFolder,
                            mimeType = mimeType.ifEmpty { if (isVideo) "video/*" else "image/*" },
                            type = type,
                            sizeBytes = cursor.getLong(sizeCol).coerceAtLeast(0L),
                            width = cursor.getInt(widthCol),
                            height = cursor.getInt(heightCol),
                            dateAdded = dateAdded,
                            dateModified = dateModified,
                            dateTaken = if (dateTaken > 0L) dateTaken else dateModified,
                            durationMs = duration,
                            isHidden = false
                        )
                    )
                }
            }
        } catch (_: Exception) {
        }
        items
    }

    suspend fun loadHiddenAlbums(knownHiddenPaths: Set<String>): List<Album> =
        withContext(Dispatchers.IO) {
            val candidateDirs = LinkedHashSet<File>()
            knownHiddenPaths.forEach { path ->
                val f = File(path)
                if (f.exists() && f.isDirectory) candidateDirs.add(f)
            }
            if (hasAllFilesAccess()) {
                val roots = listOfNotNull(
                    Environment.getExternalStorageDirectory(),
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM),
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                )
                for (root in roots) {
                    if (!root.exists() || !root.isDirectory) continue
                    scanForNoMediaDirs(root, maxDepth = 3, result = candidateDirs)
                }
            }

            val albums = ArrayList<Album>()
            for (dir in candidateDirs) {
                if (!File(dir, ".nomedia").exists()) continue
                val mediaFiles = dir.listFiles()?.filter { f ->
                    f.isFile && mediaExtensions.contains(f.extension.lowercase())
                }?.sortedByDescending { it.lastModified() } ?: emptyList()
                if (mediaFiles.isEmpty()) continue
                val cover = mediaFiles.first()
                albums.add(
                    Album(
                        bucketId = "hidden:${dir.absolutePath}",
                        name = dir.name,
                        folderPath = dir.absolutePath,
                        coverUri = Uri.fromFile(cover),
                        coverPath = cover.absolutePath,
                        itemCount = mediaFiles.size,
                        videoCount = mediaFiles.count { videoExtensions.contains(it.extension.lowercase()) },
                        latestDateModified = cover.lastModified(),
                        totalSizeBytes = mediaFiles.sumOf { it.length() },
                        isHidden = true,
                        isVideoCover = videoExtensions.contains(cover.extension.lowercase())
                    )
                )
            }
            albums.sortedBy { it.name.lowercase() }
        }

    private fun scanForNoMediaDirs(dir: File, maxDepth: Int, result: MutableSet<File>) {
        if (maxDepth <= 0 || !dir.isDirectory) return
        val name = dir.name
        if (name == "Android" || name == ".thumbnails" || name == ".Trash") return
        val children = try { dir.listFiles() } catch (_: SecurityException) { null } ?: return
        if (children.any { it.name == ".nomedia" }) result.add(dir)
        for (child in children) {
            if (child.isDirectory && !child.name.equals("Android", true) && !child.name.equals(".thumbnails", true)) {
                scanForNoMediaDirs(child, maxDepth - 1, result)
            }
        }
    }

    private fun loadFolderFilesDirectly(
        folderPath: String,
        isHidden: Boolean,
        includeVideos: Boolean,
        hiddenVideoFolders: Set<String>
    ): List<MediaItem> {
        val dir = File(folderPath)
        if (!dir.exists() || !dir.isDirectory) return emptyList()
        val files = dir.listFiles()?.filter { f ->
            val ext = f.extension.lowercase()
            f.isFile && mediaExtensions.contains(ext) &&
                (isHidden || (includeVideos && !hiddenVideoFolders.contains(folderPath)) || !videoExtensions.contains(ext))
        }?.sortedByDescending { it.lastModified() } ?: return emptyList()

        return files.mapIndexed { index, file ->
            val ext = file.extension.lowercase()
            val isVideo = videoExtensions.contains(ext)
            val isGif = ext == "gif"
            val type = when {
                isVideo -> MediaType.VIDEO
                isGif -> MediaType.GIF
                else -> MediaType.IMAGE
            }
            MediaItem(
                id = file.absolutePath.hashCode().toLong() * 31L + index,
                uri = Uri.fromFile(file),
                displayName = file.name,
                absolutePath = file.absolutePath,
                bucketId = if (isHidden) "hidden:${dir.absolutePath}" else "included:${dir.absolutePath}",
                bucketName = dir.name,
                folderPath = dir.absolutePath,
                mimeType = when {
                    isVideo -> "video/$ext"
                    isGif -> "image/gif"
                    else -> "image/$ext"
                },
                type = type,
                sizeBytes = file.length(),
                width = 0,
                height = 0,
                dateAdded = file.lastModified(),
                dateModified = file.lastModified(),
                dateTaken = file.lastModified(),
                durationMs = 0L,
                isHidden = isHidden
            )
        }
    }

    suspend fun getDestinationFolders(albums: List<Album>): List<File> =
        withContext(Dispatchers.IO) {
            val dirs = LinkedHashSet<File>()
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)?.let { dirs.add(it) }
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM)?.let { dirs.add(it) }
            albums.forEach { album ->
                if (album.folderPath.isNotBlank()) {
                    val f = File(album.folderPath)
                    if (f.exists() && f.isDirectory) dirs.add(f)
                }
            }
            dirs.sortedBy { it.name.lowercase() }
        }
}
