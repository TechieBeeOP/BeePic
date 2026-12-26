package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalBeePicColors
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Draggable right-edge fast-scroll scrub bar for large LazyVerticalGrids.
 * - Auto-hides smoothly after ~1.2s of inactivity
 * - Renders a floating frosted glass date/label + index bubble while dragging
 * - Uses a dedicated right-edge drag target so long-press drag-to-select on tiles never conflicts
 */
@Composable
fun BeePicFastScrollbar(
    gridState: LazyGridState,
    totalItems: Int,
    topPadding: Dp,
    bottomPadding: Dp,
    labelForIndex: (Int) -> String,
    hazeState: HazeState? = null,
    modifier: Modifier = Modifier
) {
    if (totalItems <= 0) return

    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val extra = LocalBeePicColors.current
    val bubbleSpec = rememberGlassVisualSpec(role = GlassSurfaceRole.SCRUB_BUBBLE)
    val bubbleBlurStyle = rememberGlassBlurStyle(tint = bubbleSpec.tint, blurRadius = bubbleSpec.blurRadius)

    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    var lastDragIndex by remember { mutableIntStateOf(0) }
    var isVisible by remember { mutableStateOf(false) }

    val canScroll by remember {
        derivedStateOf {
            gridState.canScrollForward || gridState.canScrollBackward
        }
    }

    val scrollFraction by remember(totalItems) {
        derivedStateOf {
            val layout = gridState.layoutInfo
            val visible = layout.visibleItemsInfo
            if (visible.isEmpty() || totalItems <= 1) 0f
            else {
                val first = visible.first().index
                val lastVisibleCount = visible.size
                val maxFirst = (totalItems - lastVisibleCount).coerceAtLeast(1)
                (first.toFloat() / maxFirst.toFloat()).coerceIn(0f, 1f)
            }
        }
    }

    val activeIndex by remember(totalItems, isDragging, dragFraction) {
        derivedStateOf {
            if (isDragging) lastDragIndex.coerceIn(0, (totalItems - 1).coerceAtLeast(0))
            else gridState.firstVisibleItemIndex.coerceIn(0, (totalItems - 1).coerceAtLeast(0))
        }
    }

    // Show while scrolling or dragging, then auto-hide when idle
    LaunchedEffect(gridState.isScrollInProgress, isDragging, canScroll) {
        if (!canScroll) {
            isVisible = false
            return@LaunchedEffect
        }
        if (gridState.isScrollInProgress || isDragging) {
            isVisible = true
        } else {
            delay(1200L)
            isVisible = false
        }
    }

    if (!canScroll) return

    val thumbHeight = 52.dp
    val effectiveFraction = if (isDragging) dragFraction else scrollFraction

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(top = topPadding, bottom = bottomPadding)
    ) {
        val trackHeightPx = with(density) { maxHeight.toPx() }
        val thumbHeightPx = with(density) { thumbHeight.toPx() }
        val maxThumbOffsetPx = (trackHeightPx - thumbHeightPx).coerceAtLeast(1f)
        val thumbOffsetY = (effectiveFraction * maxThumbOffsetPx).roundToInt()

        val thumbColor = when {
            isDragging -> extra.accent
            extra.isDark -> Color(0xCCFFFFFF)
            else -> Color(0x99374151)
        }

        // Dedicated right-edge touch strip (48.dp wide target) that jumps smoothly on vertical drag
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .fillMaxHeight()
                .width(44.dp)
                .testTag("fast_scroll_track")
                .pointerInput(totalItems, maxThumbOffsetPx) {
                    detectVerticalDragGestures(
                        onDragStart = { offset ->
                            isDragging = true
                            isVisible = true
                            val frac = ((offset.y - thumbHeightPx / 2f) / maxThumbOffsetPx).coerceIn(0f, 1f)
                            dragFraction = frac
                            val targetIdx = (frac * (totalItems - 1)).roundToInt().coerceIn(0, totalItems - 1)
                            lastDragIndex = targetIdx
                            scope.launch { gridState.scrollToItem(targetIdx) }
                        },
                        onDragEnd = { isDragging = false },
                        onDragCancel = { isDragging = false },
                        onVerticalDrag = { change, _ ->
                            change.consume()
                            val frac = ((change.position.y - thumbHeightPx / 2f) / maxThumbOffsetPx).coerceIn(0f, 1f)
                            dragFraction = frac
                            val targetIdx = (frac * (totalItems - 1)).roundToInt().coerceIn(0, totalItems - 1)
                            if (targetIdx != lastDragIndex) {
                                lastDragIndex = targetIdx
                                scope.launch { gridState.scrollToItem(targetIdx) }
                            }
                        }
                    )
                }
        )

        // Floating glass thumb + date/index indicator bubble
        AnimatedVisibility(
            visible = isVisible || isDragging,
            enter = fadeIn(tween(120)),
            exit = fadeOut(tween(180)),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset { IntOffset(x = 0, y = thumbOffsetY) }
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(end = 4.dp)
            ) {
                AnimatedVisibility(
                    visible = isDragging,
                    enter = fadeIn(tween(100)),
                    exit = fadeOut(tween(140))
                ) {
                    val bubbleShape = RoundedCornerShape(16.dp)
                    val bubbleBg = if (bubbleSpec.usesBlur) {
                        Modifier.opticalGlassSurface(
                            hazeState = hazeState,
                            spec = bubbleSpec,
                            shape = bubbleShape,
                            blurStyle = bubbleBlurStyle,
                            cornerRadius = 16.dp
                        )
                    } else {
                        Modifier
                            .clip(bubbleShape)
                            .background(if (extra.isDark) Color(0xEB1A1E24) else Color(0xF0FFFFFF))
                            .border(1.dp, extra.dialogBorder, bubbleShape)
                    }

                    Column(
                        horizontalAlignment = Alignment.End,
                        modifier = bubbleBg
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                            .testTag("fast_scroll_bubble")
                    ) {
                        Text(
                            text = labelForIndex(activeIndex),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                        Text(
                            text = "${activeIndex + 1} / $totalItems",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (extra.isDark) Color(0xFFCBD5E1) else extra.mutedText,
                            maxLines = 1
                        )
                    }
                }
                Spacer(modifier = Modifier.width(if (isDragging) 10.dp else 0.dp))

                // Slim rounded pill thumb
                Box(
                    modifier = Modifier
                        .width(if (isDragging) 8.dp else 6.dp)
                        .height(thumbHeight)
                        .clip(RoundedCornerShape(4.dp))
                        .background(thumbColor)
                        .border(
                            width = 0.75.dp,
                            color = if (extra.isDark) Color(0x55FFFFFF) else Color(0x40FFFFFF),
                            shape = RoundedCornerShape(4.dp)
                        )
                )
            }
        }
    }
}
