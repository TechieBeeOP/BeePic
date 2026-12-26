package com.example.util

import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.log10
import kotlin.math.pow

object FormatUtils {

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        val digitGroups = (log10(bytes.toDouble()) / log10(1024.0)).toInt()
            .coerceIn(0, units.lastIndex)
        val value = bytes / 1024.0.pow(digitGroups.toDouble())
        val fmt = if (digitGroups >= 2) DecimalFormat("#,##0.00") else DecimalFormat("#,##0")
        return "${fmt.format(value)} ${units[digitGroups]}"
    }

    fun formatDuration(durationMs: Long): String {
        if (durationMs <= 0L) return "0:00"
        val totalSeconds = durationMs / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%d:%02d", minutes, seconds)
        }
    }

    fun formatDateTime(timestampMs: Long): String {
        if (timestampMs <= 0L) return "Unknown"
        val sdf = SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault())
        return sdf.format(Date(timestampMs))
    }

    fun formatMegapixels(width: Int, height: Int): String {
        if (width <= 0 || height <= 0) return ""
        val mp = (width.toLong() * height.toLong()) / 1_000_000.0
        return if (mp >= 0.1) String.format(Locale.US, "%.1f MP", mp) else ""
    }

    fun formatCoordinates(lat: Double, lon: Double): String {
        val latDir = if (lat >= 0) "N" else "S"
        val lonDir = if (lon >= 0) "E" else "W"
        return String.format(
            Locale.US,
            "%.5f° %s, %.5f° %s",
            kotlin.math.abs(lat),
            latDir,
            kotlin.math.abs(lon),
            lonDir
        )
    }

    /**
     * Natural alphanumeric compare so "IMG_2" sorts before "IMG_10".
     */
    fun naturalCompare(a: String, b: String): Int {
        var ia = 0
        var ib = 0
        val la = a.length
        val lb = b.length
        while (ia < la && ib < lb) {
            val ca = a[ia]
            val cb = b[ib]
            if (ca.isDigit() && cb.isDigit()) {
                var na = ia
                while (na < la && a[na].isDigit()) na++
                var nb = ib
                while (nb < lb && b[nb].isDigit()) nb++
                val sa = a.substring(ia, na).trimStart('0').ifEmpty { "0" }
                val sb = b.substring(ib, nb).trimStart('0').ifEmpty { "0" }
                if (sa.length != sb.length) return sa.length - sb.length
                val cmp = sa.compareTo(sb)
                if (cmp != 0) return cmp
                ia = na
                ib = nb
            } else {
                val cmp = ca.lowercaseChar().compareTo(cb.lowercaseChar())
                if (cmp != 0) return cmp
                ia++
                ib++
            }
        }
        return la - lb
    }
}
