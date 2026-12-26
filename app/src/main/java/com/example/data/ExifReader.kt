package com.example.data

import android.content.Context
import android.os.Build
import android.provider.MediaStore
import androidx.exifinterface.media.ExifInterface
import com.example.model.ExifDetails
import com.example.model.MediaItem
import com.example.model.MediaType
import com.example.util.FormatUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object ExifReader {

    suspend fun read(context: Context, item: MediaItem): ExifDetails = withContext(Dispatchers.IO) {
        var camera: String? = null
        var exposure: String? = null
        var focal: String? = null
        var orientation: String? = null
        var lat: Double? = null
        var lon: Double? = null
        var exifWidth = item.width
        var exifHeight = item.height
        var dateTakenStr = FormatUtils.formatDateTime(item.dateTaken)

        if (item.type != MediaType.VIDEO) {
            try {
                val uriForExif = if (!item.isHidden && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    try {
                        MediaStore.setRequireOriginal(item.uri)
                    } catch (_: Exception) {
                        item.uri
                    }
                } else {
                    item.uri
                }

                val stream = try {
                    context.contentResolver.openInputStream(uriForExif)
                } catch (_: Exception) {
                    context.contentResolver.openInputStream(item.uri)
                }

                stream?.use { input ->
                    val exif = ExifInterface(input)
                    val make = exif.getAttribute(ExifInterface.TAG_MAKE)?.trim().orEmpty()
                    val model = exif.getAttribute(ExifInterface.TAG_MODEL)?.trim().orEmpty()
                    if (make.isNotEmpty() || model.isNotEmpty()) {
                        camera = if (model.startsWith(make, ignoreCase = true)) model
                        else listOf(make, model).filter { it.isNotEmpty() }.joinToString(" ")
                    }

                    val fNumber = exif.getAttribute(ExifInterface.TAG_F_NUMBER)
                    val expTime = exif.getAttribute(ExifInterface.TAG_EXPOSURE_TIME)
                    val iso = exif.getAttribute(ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY)
                    val parts = ArrayList<String>()
                    if (!fNumber.isNullOrBlank()) parts.add("f/$fNumber")
                    if (!expTime.isNullOrBlank()) {
                        val t = expTime.toDoubleOrNull()
                        if (t != null && t > 0 && t < 1.0) {
                            parts.add("1/${Math.round(1.0 / t)}s")
                        } else {
                            parts.add("${expTime}s")
                        }
                    }
                    if (!iso.isNullOrBlank()) parts.add("ISO $iso")
                    if (parts.isNotEmpty()) exposure = parts.joinToString(" · ")

                    val fl = exif.getAttributeDouble(ExifInterface.TAG_FOCAL_LENGTH, -1.0)
                    if (fl > 0) focal = String.format("%.1f mm", fl)

                    val w = exif.getAttributeInt(ExifInterface.TAG_IMAGE_WIDTH, 0)
                    val h = exif.getAttributeInt(ExifInterface.TAG_IMAGE_LENGTH, 0)
                    if (w > 0 && exifWidth <= 0) exifWidth = w
                    if (h > 0 && exifHeight <= 0) exifHeight = h

                    val orient = exif.getAttributeInt(
                        ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_UNDEFINED
                    )
                    orientation = when (orient) {
                        ExifInterface.ORIENTATION_NORMAL -> "Normal (0°)"
                        ExifInterface.ORIENTATION_ROTATE_90 -> "Rotated 90°"
                        ExifInterface.ORIENTATION_ROTATE_180 -> "Rotated 180°"
                        ExifInterface.ORIENTATION_ROTATE_270 -> "Rotated 270°"
                        else -> null
                    }

                    val dateOrig = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
                    if (!dateOrig.isNullOrBlank()) dateTakenStr = dateOrig

                    val latLong = exif.latLong
                    if (latLong != null && latLong.size == 2) {
                        lat = latLong[0]
                        lon = latLong[1]
                    }
                }
            } catch (_: Exception) {
                // Gracefully skip missing EXIF
            }
        }

        val sizeBytes = if (item.sizeBytes > 0) item.sizeBytes
        else if (item.absolutePath.isNotEmpty()) File(item.absolutePath).length()
        else 0L

        val resolution = if (exifWidth > 0 && exifHeight > 0) "$exifWidth × $exifHeight" else "Unknown"
        val mp = FormatUtils.formatMegapixels(exifWidth, exifHeight)

        ExifDetails(
            fileName = item.displayName,
            fullPath = item.absolutePath.ifEmpty { item.uri.toString() },
            sizeFormatted = FormatUtils.formatBytes(sizeBytes),
            resolution = resolution,
            megapixels = mp,
            mimeType = item.mimeType,
            dateTaken = dateTakenStr,
            dateModified = FormatUtils.formatDateTime(item.dateModified),
            cameraMakeModel = camera,
            exposureInfo = exposure,
            focalLength = focal,
            orientation = orientation,
            latitude = lat,
            longitude = lon,
            durationFormatted = if (item.type == MediaType.VIDEO && item.durationMs > 0) {
                FormatUtils.formatDuration(item.durationMs)
            } else null
        )
    }
}
