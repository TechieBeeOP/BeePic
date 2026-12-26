package com.example.ui.components

import android.app.Activity
import android.graphics.drawable.ColorDrawable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.R
import com.example.model.DesignStyle
import com.example.model.MainTab
import com.example.ui.theme.LocalBeePicColors
import com.example.ui.theme.LocalDesignStyle
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur

private val EmeraldDarkNavTint = Color(0x88062E22)
private val EmeraldDarkBorderTop = Color(0x8834D399)

@Composable
fun BeePicSystemBarSync(
    darkStatusBarIcons: Boolean,
    darkNavBarIcons: Boolean
) {
    val view = LocalView.current
    val bgColor = MaterialTheme.colorScheme.background
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            window.setBackgroundDrawable(ColorDrawable(bgColor.toArgb()))
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = darkStatusBarIcons
            controller.isAppearanceLightNavigationBars = darkNavBarIcons
        }
    }
}

enum class GlassSurfaceRole {
    HOME_PILL,
    NAV_PILL,
    TOP_BAR,
    SCRUB_BUBBLE
}

data class GlassVisualSpec(
    val usesBlur: Boolean,
    val isLiquidGlass: Boolean,
    val isDark: Boolean,
    val blurRadius: Dp,
    val tint: Color,
    val fallbackBg: Color,
    val borderBrush: Brush,
    val innerSheenBrush: Brush?,
    val hasMicroRimShadow: Boolean
)

@Composable
fun rememberGlassBlurStyle(
    tint: Color,
    blurRadius: Dp = 24.dp
): HazeBlurStyle = remember(tint, blurRadius) {
    HazeBlurStyle {
        blurRadius(blurRadius)
        colorEffects(listOf(HazeColorEffect.tint(tint)))
    }
}

@Composable
fun rememberGlassVisualSpec(
    role: GlassSurfaceRole,
    useEmerald: Boolean = false
): GlassVisualSpec {
    val designStyle = LocalDesignStyle.current
    val extra = LocalBeePicColors.current
    val isDark = extra.isDark
    val surfaceContainer = MaterialTheme.colorScheme.surfaceContainer
    val bgColor = MaterialTheme.colorScheme.background
    val divider = extra.divider

    return remember(designStyle, isDark, useEmerald, role, surfaceContainer, bgColor, divider) {
        when (designStyle) {
            DesignStyle.MATERIAL_3 -> GlassVisualSpec(
                usesBlur = false,
                isLiquidGlass = false,
                isDark = isDark,
                blurRadius = 0.dp,
                tint = Color.Transparent,
                fallbackBg = surfaceContainer,
                borderBrush = SolidColor(divider),
                innerSheenBrush = null,
                hasMicroRimShadow = false
            )

            DesignStyle.FROSTED_BLUR -> {
                val blur = when (role) {
                    GlassSurfaceRole.HOME_PILL -> 26.dp
                    GlassSurfaceRole.NAV_PILL -> 28.dp
                    GlassSurfaceRole.TOP_BAR -> 24.dp
                    GlassSurfaceRole.SCRUB_BUBBLE -> 22.dp
                }
                val tint = when {
                    useEmerald && role == GlassSurfaceRole.NAV_PILL -> EmeraldDarkNavTint
                    role == GlassSurfaceRole.HOME_PILL -> if (isDark) Color(0x7A14171A) else Color(0x9EF7F9FC)
                    role == GlassSurfaceRole.NAV_PILL -> if (isDark) Color(0x8A121518) else Color(0xA6F7F9FC)
                    role == GlassSurfaceRole.TOP_BAR -> if (isDark) Color(0x88121518) else Color(0xA6F7F9FC)
                    else -> if (isDark) Color(0x9915181C) else Color(0xBAF7F9FC)
                }
                val fallback = when {
                    useEmerald && role == GlassSurfaceRole.NAV_PILL -> Color(0xDD062E22)
                    role == GlassSurfaceRole.TOP_BAR -> bgColor.copy(alpha = 0.88f)
                    isDark -> Color(0xD9181C1F)
                    else -> Color(0xECF3F5F8)
                }
                val border = Brush.verticalGradient(
                    listOf(
                        if (useEmerald && role == GlassSurfaceRole.NAV_PILL) EmeraldDarkBorderTop
                        else if (isDark) Color(0x66FFFFFF) else Color(0xD9FFFFFF),
                        if (isDark) Color(0x22FFFFFF) else Color(0x45FFFFFF)
                    )
                )
                GlassVisualSpec(
                    usesBlur = true,
                    isLiquidGlass = false,
                    isDark = isDark,
                    blurRadius = blur,
                    tint = tint,
                    fallbackBg = fallback,
                    borderBrush = border,
                    innerSheenBrush = null,
                    hasMicroRimShadow = false
                )
            }

            DesignStyle.LIQUID_GLASS -> {
                val blur = when (role) {
                    GlassSurfaceRole.TOP_BAR -> 10.dp
                    else -> 8.dp
                }
                val tint = when {
                    useEmerald && role == GlassSurfaceRole.NAV_PILL -> Color(0x42062E22)
                    role == GlassSurfaceRole.TOP_BAR -> if (isDark) Color(0x3314181E) else Color(0x2BFFFFFF)
                    isDark -> Color(0x2E14181E)
                    else -> Color(0x26FFFFFF)
                }
                val fallback = when {
                    useEmerald && role == GlassSurfaceRole.NAV_PILL -> Color(0xCC062E22)
                    role == GlassSurfaceRole.TOP_BAR -> bgColor.copy(alpha = 0.84f)
                    isDark -> Color(0xC9161A20)
                    else -> Color(0xD6FFFFFF)
                }
                val diagonalRim = when {
                    useEmerald && role == GlassSurfaceRole.NAV_PILL -> Brush.linearGradient(
                        0.0f to Color(0xD9E6FFF5),
                        0.32f to Color(0x8834D399),
                        0.68f to Color(0x2E34D399),
                        1.0f to Color(0x9E6EE7B7)
                    )
                    isDark -> Brush.linearGradient(
                        0.0f to Color(0xBDFFFFFF),
                        0.28f to Color(0x66D8F3FF),
                        0.62f to Color(0x26FFFFFF),
                        1.0f to Color(0x78FFFFFF)
                    )
                    else -> Brush.linearGradient(
                        0.0f to Color(0xF5FFFFFF),
                        0.28f to Color(0xC2DCF6FF),
                        0.62f to Color(0x4DFFFFFF),
                        1.0f to Color(0xC4FFFFFF)
                    )
                }
                val innerSheen = if (isDark) {
                    Brush.verticalGradient(
                        0.0f to Color(0x29FFFFFF),
                        0.28f to Color(0x0AFFFFFF),
                        0.72f to Color.Transparent,
                        1.0f to Color(0x14FFFFFF)
                    )
                } else {
                    Brush.verticalGradient(
                        0.0f to Color(0x54FFFFFF),
                        0.28f to Color(0x1AFFFFFF),
                        0.66f to Color.Transparent,
                        1.0f to Color(0x26FFFFFF)
                    )
                }
                GlassVisualSpec(
                    usesBlur = true,
                    isLiquidGlass = true,
                    isDark = isDark,
                    blurRadius = blur,
                    tint = tint,
                    fallbackBg = fallback,
                    borderBrush = diagonalRim,
                    innerSheenBrush = innerSheen,
                    hasMicroRimShadow = role != GlassSurfaceRole.TOP_BAR
                )
            }
        }
    }
}

fun Modifier.opticalGlassSurface(
    hazeState: HazeState?,
    spec: GlassVisualSpec,
    shape: Shape,
    blurStyle: HazeBlurStyle,
    cornerRadius: Dp = 999.dp
): Modifier {
    // Hollow concentric micro-rim shadow halo keeps clear glass lifted off pure white gaps with zero center darkening
    val withHalo = if (spec.hasMicroRimShadow) {
        this.drawBehind {
            val r = minOf(cornerRadius.toPx(), minOf(size.width, size.height) / 2f)
            val rings = if (spec.isDark) {
                listOf(
                    Triple(2.6.dp.toPx(), 2.2.dp.toPx(), Color(0x16000000) to 0.5.dp.toPx()),
                    Triple(1.4.dp.toPx(), 1.6.dp.toPx(), Color(0x22000000) to 0.4.dp.toPx()),
                    Triple(0.45.dp.toPx(), 0.9.dp.toPx(), Color(0x36000000) to 0f)
                )
            } else {
                listOf(
                    Triple(2.6.dp.toPx(), 2.2.dp.toPx(), Color(0x08000000) to 0.5.dp.toPx()),
                    Triple(1.4.dp.toPx(), 1.6.dp.toPx(), Color(0x10000000) to 0.4.dp.toPx()),
                    Triple(0.45.dp.toPx(), 0.9.dp.toPx(), Color(0x1D000000) to 0f)
                )
            }
            rings.forEach { (expand, strokeW, colorAndY) ->
                val (ringColor, yOffset) = colorAndY
                drawRoundRect(
                    color = ringColor,
                    topLeft = Offset(-expand, -expand + yOffset),
                    size = Size(size.width + expand * 2f, size.height + expand * 2f),
                    cornerRadius = CornerRadius(r + expand),
                    style = Stroke(width = strokeW)
                )
            }
        }
    } else {
        this
    }

    val clipped = withHalo.clip(shape)
    return if (spec.usesBlur && hazeState != null) {
        clipped
            .hazeBlur(
                input = HazeInput.Sources(hazeState),
                style = blurStyle
            )
            .then(
                if (spec.innerSheenBrush != null) Modifier.background(spec.innerSheenBrush)
                else Modifier
            )
            .border(1.dp, spec.borderBrush, shape)
    } else {
        clipped
            .background(spec.fallbackBg)
            .then(
                if (spec.innerSheenBrush != null) Modifier.background(spec.innerSheenBrush)
                else Modifier
            )
            .border(if (spec.usesBlur) 1.dp else 0.75.dp, spec.borderBrush, shape)
    }
}

@Composable
fun beePicMenuColors() = MenuDefaults.itemColors(
    textColor = MaterialTheme.colorScheme.onSurface,
    leadingIconColor = MaterialTheme.colorScheme.onSurface,
    trailingIconColor = LocalBeePicColors.current.mutedText
)

@Composable
fun BeePicMenuItem(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    tint: Color? = null
) {
    val fg = tint ?: MaterialTheme.colorScheme.onSurface
    DropdownMenuItem(
        text = { Text(text, color = fg, style = MaterialTheme.typography.bodyMedium) },
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(20.dp)
            )
        },
        colors = beePicMenuColors(),
        onClick = onClick
    )
}

/**
 * Single-line floating iOS 26 Liquid Glass header:
 * - Subtle feather-soft fade behind status bar (zero opaque/white backing strip)
 * - Left: rounded pill `Search files...` bar with unified stroke icon
 * - Middle: compact Sort + Overflow (`⋮`) frosted pill cluster
 * - Right: circular 3D Bee mascot button (opens navigation drawer)
 */
@Composable
fun BeePicHomeGlassHeader(
    query: String,
    placeholder: String,
    hazeState: HazeState?,
    onQueryChange: (String) -> Unit,
    onSortClick: () -> Unit,
    onOverflowClick: () -> Unit,
    onBeeAvatarClick: () -> Unit,
    overflowMenuContent: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalBeePicColors.current
    val pillShape = RoundedCornerShape(26.dp)
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val glassSpec = rememberGlassVisualSpec(role = GlassSurfaceRole.HOME_PILL)
    val blurStyle = rememberGlassBlurStyle(tint = glassSpec.tint, blurRadius = glassSpec.blurRadius)
    val iconColor = if (extra.isDark) Color(0xFFF3F4F6) else Color(0xFF1F2937)

    // Minimal top fade gradient so status bar icons remain legible over bright photos without dulling optical glass
    val topScrimBrush = Brush.verticalGradient(
        colors = when {
            extra.isDark -> listOf(Color(0x9E000000), Color(0x3D000000), Color.Transparent)
            glassSpec.isLiquidGlass -> listOf(Color(0x48FFFFFF), Color(0x16FFFFFF), Color.Transparent)
            else -> listOf(Color(0x70FFFFFF), Color(0x28FFFFFF), Color.Transparent)
        }
    )

    Box(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(statusTop + 28.dp)
                .background(topScrimBrush)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Left: Rounded Search pill
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .opticalGlassSurface(
                        hazeState = hazeState,
                        spec = glassSpec,
                        shape = pillShape,
                        blurStyle = blurStyle,
                        cornerRadius = 26.dp
                    )
                    .padding(start = 16.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(extra.accent),
                    decorationBox = { inner ->
                        Box(modifier = Modifier.fillMaxWidth()) {
                            if (query.isEmpty()) {
                                Text(
                                    text = placeholder,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = if (extra.isDark) Color(0xB8FFFFFF) else Color(0xFF4B5563),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            inner()
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_search_input")
                )
                if (query.isNotEmpty()) {
                    IconButton(
                        onClick = { onQueryChange("") },
                        modifier = Modifier.testTag("home_search_clear_button")
                    ) {
                        Icon(
                            imageVector = BeePicIcons.Close,
                            contentDescription = "Clear search",
                            tint = iconColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                } else {
                    IconButton(
                        onClick = {},
                        enabled = false
                    ) {
                        Icon(
                            imageVector = BeePicIcons.Search,
                            contentDescription = "Search",
                            tint = iconColor,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }

            // Middle: Compact Sort + Overflow pill cluster
            Row(
                modifier = Modifier
                    .height(48.dp)
                    .opticalGlassSurface(
                        hazeState = hazeState,
                        spec = glassSpec,
                        shape = pillShape,
                        blurStyle = blurStyle,
                        cornerRadius = 26.dp
                    )
                    .padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onSortClick,
                    modifier = Modifier.testTag("sort_albums_button")
                ) {
                    Icon(
                        imageVector = BeePicIcons.Sort,
                        contentDescription = "Sort albums",
                        tint = iconColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Box {
                    IconButton(
                        onClick = onOverflowClick,
                        modifier = Modifier.testTag("albums_overflow_button")
                    ) {
                        Icon(
                            imageVector = BeePicIcons.MoreVert,
                            contentDescription = "More options",
                            tint = iconColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    overflowMenuContent()
                }
            }

            // Right: Circular 3D Bee mascot avatar button (opens navigation drawer)
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .clip(CircleShape)
                    .border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            listOf(
                                Color(0xCCFFFFFF),
                                extra.accent.copy(alpha = 0.55f)
                            )
                        ),
                        shape = CircleShape
                    )
                    .clickable(onClick = onBeeAvatarClick)
                    .testTag("bee_avatar_drawer_button"),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.beepic_avatar),
                    contentDescription = "Open BeePic menu",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                )
            }
        }
    }
}

@Composable
fun BeePicTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    hazeState: HazeState? = null,
    navigationIcon: @Composable (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    titleContent: @Composable (() -> Unit)? = null
) {
    val designStyle = LocalDesignStyle.current
    val extra = LocalBeePicColors.current
    val isGlass = designStyle.usesHazeBlur
    val accentBg by animateColorAsState(
        targetValue = extra.accent,
        animationSpec = tween(durationMillis = 150),
        label = "topbar_accent"
    )

    if (!isGlass) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .background(accentBg)
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                navigationIcon?.invoke()
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = if (navigationIcon != null) 4.dp else 12.dp)
                ) {
                    if (titleContent != null) {
                        titleContent()
                    } else {
                        Column {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleLarge,
                                color = extra.onAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!subtitle.isNullOrBlank()) {
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extra.onAccent.copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, content = actions)
            }
        }
    } else {
        val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val glassSpec = rememberGlassVisualSpec(role = GlassSurfaceRole.TOP_BAR)
        val blurStyle = rememberGlassBlurStyle(tint = glassSpec.tint, blurRadius = glassSpec.blurRadius)
        val headerBgModifier = if (hazeState != null) {
            Modifier
                .hazeBlur(input = HazeInput.Sources(hazeState), style = blurStyle)
                .then(
                    if (glassSpec.innerSheenBrush != null) Modifier.background(glassSpec.innerSheenBrush)
                    else Modifier
                )
        } else {
            Modifier
                .background(glassSpec.fallbackBg)
                .then(
                    if (glassSpec.innerSheenBrush != null) Modifier.background(glassSpec.innerSheenBrush)
                    else Modifier
                )
        }
        val topScrimBrush = Brush.verticalGradient(
            colors = when {
                extra.isDark -> listOf(Color(0x80000000), Color.Transparent)
                glassSpec.isLiquidGlass -> listOf(Color(0x28FFFFFF), Color.Transparent)
                else -> listOf(Color(0x52FFFFFF), Color.Transparent)
            }
        )

        Box(modifier = modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(headerBgModifier)
                    .windowInsetsPadding(WindowInsets.statusBars)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    navigationIcon?.invoke()
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = if (navigationIcon != null) 4.dp else 14.dp)
                    ) {
                        if (titleContent != null) {
                            titleContent()
                        } else {
                            Column {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!subtitle.isNullOrBlank()) {
                                    Text(
                                        text = subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = extra.accent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, content = actions)
                }
                HorizontalDivider(
                    color = when {
                        glassSpec.isLiquidGlass && extra.isDark -> Color(0x3DFFFFFF)
                        glassSpec.isLiquidGlass -> Color(0x33000000)
                        extra.isDark -> Color(0x2BFFFFFF)
                        else -> Color(0x1F000000)
                    },
                    thickness = if (glassSpec.isLiquidGlass) 0.5.dp else 0.75.dp
                )
            }
            // Subtle feather gradient for status bar icon contrast
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(statusTop + 12.dp)
                    .background(topScrimBrush)
            )
        }
    }
}

/**
 * Floating bottom navigation bar (`Folders`, `Storage`, `Settings`) + matching frosted glass `+` button.
 * Uses identical Haze backdrop blur, tint, emerald dark-mode option, and 1.dp specular border on both surfaces.
 */
@Composable
fun BeePicFloatingBottomNav(
    activeTab: MainTab,
    hazeState: HazeState?,
    darkEmeraldNav: Boolean,
    onSelectTab: (MainTab) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalBeePicColors.current
    val useEmerald = extra.isDark && darkEmeraldNav
    val pillShape = RoundedCornerShape(34.dp)
    val glassSpec = rememberGlassVisualSpec(
        role = GlassSurfaceRole.NAV_PILL,
        useEmerald = useEmerald
    )
    val blurStyle = rememberGlassBlurStyle(tint = glassSpec.tint, blurRadius = glassSpec.blurRadius)
    val accentHighlight = if (useEmerald) Color(0xFF10B981) else extra.accent

    val addIconColor = if (extra.isDark) Color(0xFFF9FAFB) else Color(0xFF111827)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Main 3-tab floating pill with real Haze blur
        Row(
            modifier = Modifier
                .weight(1f)
                .height(64.dp)
                .opticalGlassSurface(
                    hazeState = hazeState,
                    spec = glassSpec,
                    shape = pillShape,
                    blurStyle = blurStyle,
                    cornerRadius = 34.dp
                )
                .padding(horizontal = 6.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            FloatingTabItem(
                label = "Folders",
                selected = activeTab == MainTab.FOLDERS,
                accentColor = accentHighlight,
                icon = if (activeTab == MainTab.FOLDERS) BeePicIcons.FolderActive else BeePicIcons.Folder,
                onClick = { onSelectTab(MainTab.FOLDERS) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("nav_tab_folders")
            )
            FloatingTabItem(
                label = "Storage",
                selected = activeTab == MainTab.STORAGE,
                accentColor = accentHighlight,
                icon = if (activeTab == MainTab.STORAGE) BeePicIcons.StorageActive else BeePicIcons.Storage,
                onClick = { onSelectTab(MainTab.STORAGE) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("nav_tab_storage")
            )
            FloatingTabItem(
                label = "Settings",
                selected = activeTab == MainTab.SETTINGS,
                accentColor = accentHighlight,
                icon = if (activeTab == MainTab.SETTINGS) BeePicIcons.SettingsActive else BeePicIcons.Settings,
                onClick = { onSelectTab(MainTab.SETTINGS) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("nav_tab_settings")
            )
        }

        // Circular `+` button matched EXACTLY to the frosted Liquid Glass pill (no solid blue fill)
        Box(
            modifier = Modifier
                .size(64.dp)
                .opticalGlassSurface(
                    hazeState = hazeState,
                    spec = glassSpec,
                    shape = CircleShape,
                    blurStyle = blurStyle,
                    cornerRadius = 32.dp
                )
                .clickable(onClick = onAddClick)
                .testTag("floating_add_button"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = BeePicIcons.Add,
                contentDescription = "New Folder",
                tint = addIconColor,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

@Composable
private fun FloatingTabItem(
    label: String,
    selected: Boolean,
    accentColor: Color,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalBeePicColors.current
    val designStyle = LocalDesignStyle.current
    val pillColor by animateColorAsState(
        targetValue = if (selected) {
            when (designStyle) {
                DesignStyle.LIQUID_GLASS -> accentColor.copy(alpha = if (extra.isDark) 0.30f else 0.20f)
                else -> accentColor.copy(alpha = if (extra.isDark) 0.34f else 0.16f)
            }
        } else {
            Color.Transparent
        },
        animationSpec = tween(durationMillis = 150),
        label = "tab_pill"
    )
    val contentColor = if (selected) {
        if (extra.isDark) Color.White else accentColor
    } else {
        if (extra.isDark) Color(0xD9FFFFFF) else Color(0xFF374151)
    }

    Column(
        modifier = modifier
            .height(54.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(pillColor)
            .then(
                // Keep soft borderless active capsule in crystal-clear Liquid Glass; keep crisp stroke in matte Frosted Blur
                if (selected && designStyle == DesignStyle.FROSTED_BLUR) {
                    Modifier.border(
                        0.75.dp,
                        accentColor.copy(alpha = 0.58f),
                        RoundedCornerShape(28.dp)
                    )
                } else Modifier
            )
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = onClick
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = contentColor,
            maxLines = 1
        )
    }
}

@Composable
fun BeePicDialogSurface(
    modifier: Modifier = Modifier,
    shape: Shape = if (LocalDesignStyle.current.usesHazeBlur) {
        RoundedCornerShape(26.dp)
    } else {
        RoundedCornerShape(16.dp)
    },
    content: @Composable () -> Unit
) {
    val designStyle = LocalDesignStyle.current
    val extra = LocalBeePicColors.current
    val border = if (designStyle.usesHazeBlur) {
        BorderStroke(1.dp, extra.dialogBorder)
    } else {
        BorderStroke(1.dp, extra.dialogOutline.copy(alpha = if (extra.isDark) 0.55f else 0.7f))
    }

    Surface(
        modifier = modifier,
        shape = shape,
        color = extra.dialogSurface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = border,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        content = content
    )
}
