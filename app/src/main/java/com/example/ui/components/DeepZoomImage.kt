package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * High-resolution zoomable photo & GIF surface:
 * - Double-tap smart zoom (1x ↔ 2.6x)
 * - Smooth pinch-to-zoom & pan without blocking HorizontalPager swipes at 1x
 * - Loads a crisp BitmapRegionDecoder detail patch when zoomed > 1.75x on still images
 */
@Composable
fun DeepZoomImage(
    uri: Uri,
    displayName: String,
    isGif: Boolean,
    isCurrentPage: Boolean,
    onSingleTap: () -> Unit,
    onZoomStateChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var scale by remember(uri) { mutableFloatStateOf(1f) }
    var offset by remember(uri) { mutableStateOf(Offset.Zero) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var detailBitmap by remember(uri) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(isCurrentPage) {
        if (!isCurrentPage && scale != 1f) {
            scale = 1f
            offset = Offset.Zero
            detailBitmap = null
            onZoomStateChange(false)
        }
    }

    LaunchedEffect(scale) {
        onZoomStateChange(scale > 1.02f)
    }

    // BitmapRegionDecoder initialized strictly on Dispatchers.IO for crisp high-res zoom detail
    var regionDecoder by remember(uri) { mutableStateOf<BitmapRegionDecoder?>(null) }
    LaunchedEffect(uri, isGif) {
        if (isGif) {
            regionDecoder = null
            return@LaunchedEffect
        }
        val opened = withContext(Dispatchers.IO) {
            try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        BitmapRegionDecoder.newInstance(stream)
                    } else {
                        @Suppress("DEPRECATION")
                        BitmapRegionDecoder.newInstance(stream, false)
                    }
                }
            } catch (_: Exception) {
                null
            }
        }
        regionDecoder = opened
    }
    DisposableEffect(regionDecoder) {
        val current = regionDecoder
        onDispose {
            try {
                current?.recycle()
            } catch (_: Exception) {
            }
        }
    }

    LaunchedEffect(scale, offset, regionDecoder, containerSize) {
        val decoder = regionDecoder
        if (isGif || decoder == null || scale < 1.85f || containerSize.width <= 0 || containerSize.height <= 0) {
            detailBitmap = null
            return@LaunchedEffect
        }
        delay(90L) // Light debounce while pinching
        val decoded = withContext(Dispatchers.IO) {
            try {
                val imgW = decoder.width
                val imgH = decoder.height
                if (imgW <= 0 || imgH <= 0) return@withContext null

                val cw = containerSize.width.toFloat()
                val ch = containerSize.height.toFloat()
                val fitScale = minOf(cw / imgW, ch / imgH)
                val renderedW = imgW * fitScale * scale
                val renderedH = imgH * fitScale * scale

                val leftFrac = ((-offset.x + (renderedW - cw) / 2f) / renderedW).coerceIn(0f, 1f)
                val topFrac = ((-offset.y + (renderedH - ch) / 2f) / renderedH).coerceIn(0f, 1f)
                val rightFrac = ((leftFrac + (cw / renderedW))).coerceIn(leftFrac, 1f)
                val bottomFrac = ((topFrac + (ch / renderedH))).coerceIn(topFrac, 1f)

                val rect = Rect(
                    (leftFrac * imgW).roundToInt().coerceIn(0, imgW - 1),
                    (topFrac * imgH).roundToInt().coerceIn(0, imgH - 1),
                    (rightFrac * imgW).roundToInt().coerceIn(1, imgW),
                    (bottomFrac * imgH).roundToInt().coerceIn(1, imgH)
                )
                if (rect.width() <= 0 || rect.height() <= 0) return@withContext null

                var sample = 1
                while (rect.width() / sample > 2048 || rect.height() / sample > 2048) {
                    sample *= 2
                }
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                decoder.decodeRegion(rect, opts)
            } catch (_: Exception) {
                null
            }
        }
        if (decoded != null) {
            detailBitmap = decoded
        }
    }

    val request = remember(uri, isGif) {
        ImageRequest.Builder(context)
            .data(uri)
            .size(if (isGif) 1080 else 2048)
            .allowHardware(isGif)
            .crossfade(false)
            .build()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { containerSize = it }
            .pointerInput(uri) {
                detectTapGestures(
                    onTap = { onSingleTap() },
                    onDoubleTap = { tapOffset ->
                        if (scale > 1.05f) {
                            scale = 1f
                            offset = Offset.Zero
                            detailBitmap = null
                        } else {
                            val targetScale = 2.6f
                            val cx = containerSize.width / 2f
                            val cy = containerSize.height / 2f
                            val maxX = (containerSize.width * (targetScale - 1f)) / 2f
                            val maxY = (containerSize.height * (targetScale - 1f)) / 2f
                            val dx = (cx - tapOffset.x) * (targetScale - 1f)
                            val dy = (cy - tapOffset.y) * (targetScale - 1f)
                            scale = targetScale
                            offset = Offset(dx.coerceIn(-maxX, maxX), dy.coerceIn(-maxY, maxY))
                        }
                    }
                )
            }
            .pointerInput(uri) {
                // Only consume pan when zoomed in or two fingers are down, preserving HorizontalPager swipe at 1x
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val pointerCount = event.changes.size
                        val zoomChange = event.calculateZoom()
                        val panChange = event.calculatePan()

                        if (pointerCount >= 2 || scale > 1.02f) {
                            val nextScale = (scale * zoomChange).coerceIn(1f, 5f)
                            if (nextScale > 1.01f) {
                                val maxX = (containerSize.width * (nextScale - 1f)) / 2f
                                val maxY = (containerSize.height * (nextScale - 1f)) / 2f
                                scale = nextScale
                                offset = Offset(
                                    (offset.x + panChange.x).coerceIn(-maxX, maxX),
                                    (offset.y + panChange.y).coerceIn(-maxY, maxY)
                                )
                                event.changes.forEach { it.consume() }
                            } else {
                                scale = 1f
                                offset = Offset.Zero
                                detailBitmap = null
                            }
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = request,
            contentDescription = displayName,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                }
        )

        // Crisp high-resolution BitmapRegionDecoder overlay when zoomed deeply
        detailBitmap?.let { bmp ->
            if (scale >= 1.85f) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}
