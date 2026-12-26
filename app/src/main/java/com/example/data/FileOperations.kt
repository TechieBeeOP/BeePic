package com.example.data

import android.app.WallpaperManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import androidx.core.content.FileProvider
import com.example.model.MediaItem
import com.example.model.MediaOperationResult
import com.example.model.MediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object FileOperations {

    private fun scanPaths(context: Context, paths: List<String>) {
        if (paths.isNotEmpty()) {
            MediaScannerConnection.scanFile(
                context.applicationContext,
                paths.toTypedArray(),
                null,
                null
            )
        }
    }

    private fun toShareableContentUri(context: Context, item: MediaItem): Uri {
        return if (item.uri.scheme == "content") {
            item.uri
        } else if (item.absolutePath.isNotEmpty()) {
            try {
                FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    File(item.absolutePath)
                )
            } catch (_: Exception) {
                item.uri
            }
        } else {
            item.uri
        }
    }

    suspend fun createFolder(
        context: Context,
        name: String,
        parent: File = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
    ): MediaOperationResult = withContext(Dispatchers.IO) {
        val cleanName = name.trim().replace(Regex("[\\\\/:*?\"<>|]"), "_")
        if (cleanName.isBlank()) return@withContext MediaOperationResult.Error("Folder name cannot be empty")
        val target = File(parent, cleanName)
        if (target.exists()) return@withContext MediaOperationResult.Error("Folder already exists")
        if (target.mkdirs()) {
            scanPaths(context, listOf(target.absolutePath))
            MediaOperationResult.Success("Created folder '$cleanName'", 1)
        } else {
            MediaOperationResult.Error("Permission denied. Enable All Files Access to create folders.")
        }
    }

    suspend fun renameFolder(
        context: Context,
        folderPath: String,
        newName: String
    ): MediaOperationResult = withContext(Dispatchers.IO) {
        val clean = newName.trim().replace(Regex("[\\\\/:*?\"<>|]"), "_")
        if (clean.isBlank()) return@withContext MediaOperationResult.Error("Invalid folder name")
        val src = File(folderPath)
        if (!src.exists() || !src.isDirectory) return@withContext MediaOperationResult.Error("Folder not found")
        val dest = File(src.parentFile ?: return@withContext MediaOperationResult.Error("Invalid parent"), clean)
        if (dest.exists()) return@withContext MediaOperationResult.Error("A folder named '$clean' already exists")
        if (src.renameTo(dest)) {
            scanPaths(context, listOf(src.absolutePath, dest.absolutePath))
            MediaOperationResult.Success("Renamed folder to '$clean'", 1)
        } else {
            MediaOperationResult.Error("Could not rename folder. Enable All Files Access in Settings.")
        }
    }

    suspend fun deleteFolder(
        context: Context,
        folderPath: String
    ): MediaOperationResult = withContext(Dispatchers.IO) {
        val dir = File(folderPath)
        if (!dir.exists() || !dir.isDirectory) {
            return@withContext MediaOperationResult.Error("Folder not found")
        }
        val paths = ArrayList<String>()
        try {
            dir.walkBottomUp().forEach { f -> paths.add(f.absolutePath) }
            val deleted = dir.deleteRecursively()
            scanPaths(context, paths)
            if (deleted) {
                MediaOperationResult.Success("Deleted folder '${dir.name}'", paths.size)
            } else {
                MediaOperationResult.Error("Could not delete folder. Enable All Files Access in Settings.")
            }
        } catch (_: Exception) {
            MediaOperationResult.Error("Permission denied. Enable All Files Access to delete folders.")
        }
    }

    suspend fun hideFolder(context: Context, folderPath: String): MediaOperationResult =
        withContext(Dispatchers.IO) {
            val dir = File(folderPath)
            if (!dir.exists() || !dir.isDirectory) {
                return@withContext MediaOperationResult.Error("Folder not found")
            }
            val nomedia = File(dir, ".nomedia")
            try {
                if (!nomedia.exists()) nomedia.createNewFile()
                scanPaths(context, listOf(dir.absolutePath, nomedia.absolutePath))
                MediaOperationResult.Success("Hidden '${dir.name}' (.nomedia added)", 1)
            } catch (_: Exception) {
                MediaOperationResult.Error("Failed to hide folder. Enable All Files Access in Settings.")
            }
        }

    suspend fun unhideFolder(context: Context, folderPath: String): MediaOperationResult =
        withContext(Dispatchers.IO) {
            val dir = File(folderPath)
            val nomedia = File(dir, ".nomedia")
            try {
                if (nomedia.exists()) nomedia.delete()
                val filesToScan = ArrayList<String>()
                filesToScan.add(dir.absolutePath)
                dir.listFiles()?.forEach { f -> if (f.isFile) filesToScan.add(f.absolutePath) }
                scanPaths(context, filesToScan)
                MediaOperationResult.Success("Unhidden '${dir.name}'", 1)
            } catch (_: Exception) {
                MediaOperationResult.Error("Failed to unhide folder. Enable All Files Access.")
            }
        }

    suspend fun moveItems(
        context: Context,
        items: List<MediaItem>,
        destDir: File
    ): MediaOperationResult = withContext(Dispatchers.IO) {
        if (!destDir.exists()) destDir.mkdirs()
        var moved = 0
        val toScan = ArrayList<String>()
        for (item in items) {
            val src = File(item.absolutePath)
            if (!src.exists()) continue
            val target = uniqueFile(destDir, src.name)
            try {
                if (src.renameTo(target)) {
                    moved++
                    toScan.add(src.absolutePath)
                    toScan.add(target.absolutePath)
                } else {
                    src.copyTo(target, overwrite = false)
                    if (target.exists() && target.length() == src.length()) {
                        src.delete()
                        moved++
                        toScan.add(src.absolutePath)
                        toScan.add(target.absolutePath)
                    }
                }
            } catch (_: Exception) {
            }
        }
        scanPaths(context, toScan)
        if (moved > 0) {
            MediaOperationResult.Success("Moved $moved item${if (moved == 1) "" else "s"} to ${destDir.name}", moved)
        } else {
            MediaOperationResult.Error("Unable to move files. Enable All Files Access in Settings.")
        }
    }

    suspend fun copyItems(
        context: Context,
        items: List<MediaItem>,
        destDir: File
    ): MediaOperationResult = withContext(Dispatchers.IO) {
        if (!destDir.exists()) destDir.mkdirs()
        var copied = 0
        val toScan = ArrayList<String>()
        for (item in items) {
            val src = File(item.absolutePath)
            if (!src.exists()) continue
            val target = uniqueFile(destDir, src.name)
            try {
                src.copyTo(target, overwrite = false)
                if (target.exists()) {
                    copied++
                    toScan.add(target.absolutePath)
                }
            } catch (_: Exception) {
                try {
                    context.contentResolver.openInputStream(item.uri)?.use { input ->
                        FileOutputStream(target).use { output -> input.copyTo(output) }
                    }
                    if (target.exists()) {
                        copied++
                        toScan.add(target.absolutePath)
                    }
                } catch (_: Exception) {
                }
            }
        }
        scanPaths(context, toScan)
        if (copied > 0) {
            MediaOperationResult.Success("Copied $copied item${if (copied == 1) "" else "s"} to ${destDir.name}", copied)
        } else {
            MediaOperationResult.Error("Unable to copy files. Check storage permissions.")
        }
    }

    suspend fun deleteItems(
        context: Context,
        items: List<MediaItem>
    ): MediaOperationResult = withContext(Dispatchers.IO) {
        var deleted = 0
        val needsConsent = ArrayList<Uri>()
        val toScan = ArrayList<String>()

        for (item in items) {
            var itemDeleted = false
            if (item.absolutePath.isNotEmpty()) {
                val f = File(item.absolutePath)
                if (f.exists() && f.delete()) {
                    itemDeleted = true
                    toScan.add(f.absolutePath)
                }
            }
            if (!itemDeleted && !item.isHidden) {
                try {
                    val rows = context.contentResolver.delete(item.uri, null, null)
                    if (rows > 0) itemDeleted = true
                } catch (_: SecurityException) {
                    needsConsent.add(item.uri)
                }
            }
            if (itemDeleted) deleted++
        }

        scanPaths(context, toScan)

        if (needsConsent.isNotEmpty() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return@withContext MediaOperationResult.RequiresConsent(
                message = "System confirmation required to delete ${needsConsent.size} item(s)",
                uris = needsConsent
            )
        }

        if (deleted > 0) {
            MediaOperationResult.Success("Deleted $deleted item${if (deleted == 1) "" else "s"}", deleted)
        } else {
            MediaOperationResult.Error("Could not delete item(s). Check storage permissions.")
        }
    }

    suspend fun renameItem(
        context: Context,
        item: MediaItem,
        newNameWithoutExt: String
    ): MediaOperationResult = withContext(Dispatchers.IO) {
        val clean = newNameWithoutExt.trim().replace(Regex("[\\\\/:*?\"<>|]"), "_")
        if (clean.isBlank()) return@withContext MediaOperationResult.Error("Name cannot be empty")
        val src = File(item.absolutePath)
        if (!src.exists()) return@withContext MediaOperationResult.Error("File not found")
        val ext = src.extension
        val destName = if (ext.isNotEmpty()) "$clean.$ext" else clean
        val dest = File(src.parentFile ?: return@withContext MediaOperationResult.Error("Invalid folder"), destName)
        if (dest.exists()) return@withContext MediaOperationResult.Error("A file named '$destName' already exists")
        if (src.renameTo(dest)) {
            scanPaths(context, listOf(src.absolutePath, dest.absolutePath))
            MediaOperationResult.Success("Renamed to '$destName'", 1)
        } else {
            MediaOperationResult.Error("Rename failed. Enable All Files Access in Settings.")
        }
    }

    suspend fun batchRename(
        context: Context,
        items: List<MediaItem>,
        prefix: String,
        startNumber: Int
    ): MediaOperationResult = withContext(Dispatchers.IO) {
        val cleanPrefix = prefix.trim().replace(Regex("[\\\\/:*?\"<>|]"), "_")
        if (cleanPrefix.isBlank()) return@withContext MediaOperationResult.Error("Prefix cannot be empty")
        var renamed = 0
        val toScan = ArrayList<String>()
        items.forEachIndexed { index, item ->
            val src = File(item.absolutePath)
            if (!src.exists()) return@forEachIndexed
            val num = String.format("%03d", startNumber + index)
            val ext = src.extension
            val targetName = if (ext.isNotEmpty()) "${cleanPrefix}_$num.$ext" else "${cleanPrefix}_$num"
            val dest = uniqueFile(src.parentFile ?: return@forEachIndexed, targetName)
            if (src.renameTo(dest)) {
                renamed++
                toScan.add(src.absolutePath)
                toScan.add(dest.absolutePath)
            }
        }
        scanPaths(context, toScan)
        if (renamed > 0) {
            MediaOperationResult.Success("Renamed $renamed items", renamed)
        } else {
            MediaOperationResult.Error("Batch rename failed. Enable All Files Access.")
        }
    }

    /**
     * Strictly uses the native Android system Share Sheet (`Intent.ACTION_SEND` / `ACTION_SEND_MULTIPLE`)
     * wrapped in `Intent.createChooser` with `content://` URIs and `FLAG_GRANT_READ_URI_PERMISSION`.
     */
    fun shareItems(context: Context, items: List<MediaItem>) {
        if (items.isEmpty()) return
        val uris = ArrayList<Uri>(items.size)
        items.forEach { uris.add(toShareableContentUri(context, it)) }

        val mime = when {
            items.size == 1 -> items.first().mimeType.ifBlank {
                if (items.first().type == MediaType.VIDEO) "video/*" else "image/*"
            }
            items.all { it.type == MediaType.VIDEO } -> "video/*"
            items.all { it.type != MediaType.VIDEO } -> "image/*"
            else -> "*/*"
        }

        val shareIntent = if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, uris.first())
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = mime
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        context.startActivity(Intent.createChooser(shareIntent, null))
    }

    /**
     * Launches external system image/video editor chooser via `Intent.ACTION_EDIT`.
     */
    fun openExternalEditor(context: Context, item: MediaItem) {
        val uri = toShareableContentUri(context, item)
        val mime = item.mimeType.ifBlank {
            if (item.type == MediaType.VIDEO) "video/*" else "image/*"
        }
        val editIntent = Intent(Intent.ACTION_EDIT).apply {
            setDataAndType(uri, mime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        }
        try {
            context.startActivity(Intent.createChooser(editIntent, "Edit with"))
        } catch (_: Exception) {
        }
    }

    fun openExternalFileExplorer(context: Context) {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(
                Uri.parse("content://com.android.externalstorage.documents/root/primary"),
                "vnd.android.document/directory"
            )
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            try {
                context.startActivity(Intent(Intent.ACTION_OPEN_DOCUMENT_TREE))
            } catch (_: Exception) {
            }
        }
    }

    /**
     * Launches the native Android system "Set as..." chooser (`Intent.ACTION_ATTACH_DATA`).
     */
    fun openSystemSetAs(context: Context, item: MediaItem) {
        val uri = toShareableContentUri(context, item)
        val mime = item.mimeType.ifBlank { "image/*" }
        val attachIntent = Intent(Intent.ACTION_ATTACH_DATA).apply {
            setDataAndType(uri, mime)
            putExtra("mimeType", mime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            context.startActivity(Intent.createChooser(attachIntent, "Set as"))
        } catch (_: Exception) {
        }
    }

    suspend fun setCroppedWallpaper(
        context: Context,
        item: MediaItem,
        targetWidthPx: Int,
        targetHeightPx: Int,
        leftFrac: Float,
        topFrac: Float,
        rightFrac: Float,
        bottomFrac: Float,
        target: com.example.model.WallpaperTarget
    ): MediaOperationResult = withContext(Dispatchers.IO) {
        if (item.type == MediaType.VIDEO) {
            return@withContext MediaOperationResult.Error("Videos cannot be set as wallpaper")
        }
        try {
            val source = decodeSoftwareBitmap(context, item.uri, maxDim = 4096)
                ?: return@withContext MediaOperationResult.Error("Could not decode image")

            val cropX = (leftFrac.coerceIn(0f, 0.99f) * source.width).toInt()
            val cropY = (topFrac.coerceIn(0f, 0.99f) * source.height).toInt()
            val cropW = ((rightFrac - leftFrac).coerceAtLeast(0.01f) * source.width).toInt()
                .coerceAtMost(source.width - cropX).coerceAtLeast(1)
            val cropH = ((bottomFrac - topFrac).coerceAtLeast(0.01f) * source.height).toInt()
                .coerceAtMost(source.height - cropY).coerceAtLeast(1)

            val cropped = Bitmap.createBitmap(source, cropX, cropY, cropW, cropH)
            if (cropped != source) source.recycle()

            // Cap output dimensions sensibly to prevent OOM on ultra-wide 4800x2400 devices while preserving aspect ratio
            val scaleCap = minOf(1f, 3840f / maxOf(targetWidthPx, targetHeightPx))
            val outW = (targetWidthPx * scaleCap).toInt().coerceAtLeast(1)
            val outH = (targetHeightPx * scaleCap).toInt().coerceAtLeast(1)
            val finalBitmap = if (cropped.width != outW || cropped.height != outH) {
                Bitmap.createScaledBitmap(cropped, outW, outH, true).also {
                    if (it != cropped) cropped.recycle()
                }
            } else cropped

            val wm = WallpaperManager.getInstance(context.applicationContext)
            when (target) {
                com.example.model.WallpaperTarget.HOME -> {
                    wm.setBitmap(finalBitmap, null, true, WallpaperManager.FLAG_SYSTEM)
                }
                com.example.model.WallpaperTarget.LOCK -> {
                    wm.setBitmap(finalBitmap, null, true, WallpaperManager.FLAG_LOCK)
                }
                com.example.model.WallpaperTarget.BOTH -> {
                    wm.setBitmap(finalBitmap, null, true, WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK)
                }
            }
            finalBitmap.recycle()
            val targetLabel = when (target) {
                com.example.model.WallpaperTarget.HOME -> "Home screen"
                com.example.model.WallpaperTarget.LOCK -> "Lock screen"
                com.example.model.WallpaperTarget.BOTH -> "Home & Lock screen"
            }
            MediaOperationResult.Success("Wallpaper applied to $targetLabel", 1)
        } catch (_: Exception) {
            MediaOperationResult.Error("Failed to apply wallpaper")
        }
    }

    suspend fun setAsWallpaper(context: Context, item: MediaItem): MediaOperationResult =
        withContext(Dispatchers.IO) {
            if (item.type == MediaType.VIDEO) {
                return@withContext MediaOperationResult.Error("Videos cannot be set as wallpaper")
            }
            try {
                val bitmap = decodeSoftwareBitmap(context, item.uri, maxDim = 2560)
                    ?: return@withContext MediaOperationResult.Error("Could not decode image")
                val wm = WallpaperManager.getInstance(context.applicationContext)
                wm.setBitmap(bitmap)
                bitmap.recycle()
                MediaOperationResult.Success("Wallpaper updated", 1)
            } catch (_: Exception) {
                MediaOperationResult.Error("Failed to set wallpaper")
            }
        }

    suspend fun batchRotate(
        context: Context,
        items: List<MediaItem>,
        degrees: Float = 90f
    ): MediaOperationResult = withContext(Dispatchers.IO) {
        var count = 0
        for (item in items) {
            if (item.type == MediaType.VIDEO || item.type == MediaType.GIF) continue
            val res = rotateAndSave(context, item, degrees)
            if (res is MediaOperationResult.Success) count++
        }
        if (count > 0) {
            MediaOperationResult.Success("Rotated $count image${if (count == 1) "" else "s"}", count)
        } else {
            MediaOperationResult.Error("Select static images to rotate")
        }
    }

    suspend fun rotateAndSave(
        context: Context,
        item: MediaItem,
        degrees: Float
    ): MediaOperationResult = withContext(Dispatchers.IO) {
        try {
            val source = decodeSoftwareBitmap(context, item.uri, maxDim = 4096)
                ?: return@withContext MediaOperationResult.Error("Could not open image")
            val matrix = Matrix().apply { postRotate(degrees) }
            val rotated = Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
            if (rotated != source) source.recycle()
            val savedPath = saveEditedBitmap(context, item, rotated, "rot")
            rotated.recycle()
            if (savedPath != null) {
                MediaOperationResult.Success("Saved rotated copy to ${File(savedPath).name}", 1)
            } else {
                MediaOperationResult.Error("Could not save rotated image")
            }
        } catch (_: Exception) {
            MediaOperationResult.Error("Rotate failed")
        }
    }

    suspend fun cropAndSave(
        context: Context,
        item: MediaItem,
        leftFrac: Float,
        topFrac: Float,
        rightFrac: Float,
        bottomFrac: Float
    ): MediaOperationResult = withContext(Dispatchers.IO) {
        try {
            val source = decodeSoftwareBitmap(context, item.uri, maxDim = 4096)
                ?: return@withContext MediaOperationResult.Error("Could not open image")
            val x = (leftFrac.coerceIn(0f, 0.9f) * source.width).toInt()
            val y = (topFrac.coerceIn(0f, 0.9f) * source.height).toInt()
            val w = ((rightFrac - leftFrac).coerceAtLeast(0.1f) * source.width).toInt()
                .coerceAtMost(source.width - x)
            val h = ((bottomFrac - topFrac).coerceAtLeast(0.1f) * source.height).toInt()
                .coerceAtMost(source.height - y)
            val cropped = Bitmap.createBitmap(source, x, y, w.coerceAtLeast(1), h.coerceAtLeast(1))
            if (cropped != source) source.recycle()
            val savedPath = saveEditedBitmap(context, item, cropped, "crop")
            cropped.recycle()
            if (savedPath != null) {
                MediaOperationResult.Success("Saved cropped copy to ${File(savedPath).name}", 1)
            } else {
                MediaOperationResult.Error("Could not save cropped image")
            }
        } catch (_: Exception) {
            MediaOperationResult.Error("Crop failed")
        }
    }

    private fun decodeSoftwareBitmap(context: Context, uri: Uri, maxDim: Int): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, boundsOpts)
        }
        var sample = 1
        while (boundsOpts.outWidth / sample > maxDim || boundsOpts.outHeight / sample > maxDim) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, opts)
        }
    }

    private fun saveEditedBitmap(
        context: Context,
        item: MediaItem,
        bitmap: Bitmap,
        suffix: String
    ): String? {
        val parentDir = if (item.folderPath.isNotEmpty() && File(item.folderPath).canWrite()) {
            File(item.folderPath)
        } else {
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
        }
        if (!parentDir.exists()) parentDir.mkdirs()
        val baseName = File(item.displayName).nameWithoutExtension.ifEmpty { "beepic_edit" }
        val format = if (item.mimeType.contains("png", true)) Bitmap.CompressFormat.PNG
        else Bitmap.CompressFormat.JPEG
        val ext = if (format == Bitmap.CompressFormat.PNG) "png" else "jpg"
        val outFile = uniqueFile(parentDir, "${baseName}_$suffix.$ext")
        return try {
            FileOutputStream(outFile).use { out -> bitmap.compress(format, 95, out) }
            scanPaths(context, listOf(outFile.absolutePath))
            outFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    private fun uniqueFile(dir: File, name: String): File {
        var candidate = File(dir, name)
        if (!candidate.exists()) return candidate
        val base = candidate.nameWithoutExtension
        val ext = candidate.extension
        var counter = 1
        while (candidate.exists()) {
            val next = if (ext.isNotEmpty()) "${base}_$counter.$ext" else "${base}_$counter"
            candidate = File(dir, next)
            counter++
        }
        return candidate
    }
}
