package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.model.DesignStyle
import com.example.model.ThemeAccent
import com.example.model.ThemeMode

@Immutable
data class BeePicExtraColors(
    val isDark: Boolean,
    val isAmoled: Boolean,
    val accent: Color,
    val onAccent: Color,
    val glassSurface: Color,
    val glassBorder: Color,
    val glassHighlight: Color,
    val mutedText: Color,
    val divider: Color,
    val thumbnailPlaceholder: Color,
    val dialogSurface: Color,
    val dialogBorder: Color,
    val dialogOutline: Color,
    val radioUnselected: Color
)

val LocalDesignStyle = staticCompositionLocalOf { DesignStyle.LIQUID_GLASS }
val LocalBeePicColors = staticCompositionLocalOf {
    BeePicExtraColors(
        isDark = false,
        isAmoled = false,
        accent = Color(ThemeAccent.DUSTY_PLUM.hex),
        onAccent = Color.White,
        glassSurface = Color(0xCCFFFFFF),
        glassBorder = Color(0x55FFFFFF),
        glassHighlight = Color(0x28000000),
        mutedText = LightOnSurfaceMuted,
        divider = LightOutline,
        thumbnailPlaceholder = LightSurfaceVariant,
        dialogSurface = LightSurface,
        dialogBorder = Color(0x1F000000),
        dialogOutline = Color(0xFFCBD5E1),
        radioUnselected = Color(0xFF64748B)
    )
}

private val BeePicShapes = Shapes(
    extraSmall = RoundedCornerShape(0.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun BeePicTheme(
    accent: ThemeAccent = ThemeAccent.DUSTY_PLUM,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    designStyle: DesignStyle = DesignStyle.LIQUID_GLASS,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.AMOLED -> true
    }
    val isAmoled = themeMode == ThemeMode.AMOLED

    val primaryColor = Color(accent.hex)
    val onPrimaryColor = contrastOnColor(primaryColor)
    val secondaryContainer = primaryColor.copy(alpha = if (isDark) 0.24f else 0.14f)

    val colorScheme = if (isDark) {
        val bg = if (isAmoled) AmoledSurface else DarkSurface
        val container = if (isAmoled) AmoledSurfaceContainer else DarkSurfaceContainer
        val variant = if (isAmoled) AmoledSurfaceVariant else DarkSurfaceVariant
        val onBg = if (isAmoled) AmoledOnSurface else DarkOnSurface
        val onMuted = if (isAmoled) AmoledOnSurfaceMuted else DarkOnSurfaceMuted
        val outline = if (isAmoled) AmoledOutline else DarkOutline

        darkColorScheme(
            primary = primaryColor,
            onPrimary = onPrimaryColor,
            primaryContainer = primaryColor.copy(alpha = 0.26f),
            onPrimaryContainer = primaryColor.copy(alpha = 0.95f),
            secondary = primaryColor,
            onSecondary = onPrimaryColor,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onBg,
            background = bg,
            onBackground = onBg,
            surface = bg,
            onSurface = onBg,
            surfaceVariant = variant,
            onSurfaceVariant = onMuted,
            surfaceContainerLowest = bg,
            surfaceContainerLow = container,
            surfaceContainer = container,
            surfaceContainerHigh = variant,
            surfaceContainerHighest = variant,
            outline = outline,
            outlineVariant = outline.copy(alpha = 0.7f),
            error = DangerRed
        )
    } else {
        lightColorScheme(
            primary = primaryColor,
            onPrimary = onPrimaryColor,
            primaryContainer = primaryColor.copy(alpha = 0.14f),
            onPrimaryContainer = primaryColor,
            secondary = primaryColor,
            onSecondary = onPrimaryColor,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = LightOnSurface,
            background = LightSurface,
            onBackground = LightOnSurface,
            surface = LightSurface,
            onSurface = LightOnSurface,
            surfaceVariant = LightSurfaceVariant,
            onSurfaceVariant = LightOnSurfaceMuted,
            surfaceContainerLowest = LightSurface,
            surfaceContainerLow = LightSurfaceContainer,
            surfaceContainer = LightSurfaceContainer,
            surfaceContainerHigh = LightSurfaceVariant,
            surfaceContainerHighest = LightSurfaceVariant,
            outline = LightOutline,
            outlineVariant = LightOutline,
            error = DangerRed
        )
    }

    val extraColors = BeePicExtraColors(
        isDark = isDark,
        isAmoled = isAmoled,
        accent = primaryColor,
        onAccent = onPrimaryColor,
        glassSurface = if (isDark) {
            if (isAmoled) Color(0xBB101214) else Color(0xCC181B1D)
        } else {
            Color(0xD8FFFFFF)
        },
        glassBorder = if (isDark) Color(0x3DFFFFFF) else Color(0x8CFFFFFF),
        glassHighlight = if (isDark) Color(0x18FFFFFF) else Color(0x1A000000),
        mutedText = if (isDark) (if (isAmoled) Color(0xFFCBD5E1) else Color(0xFFBDC6D1)) else LightOnSurfaceMuted,
        divider = if (isDark) (if (isAmoled) Color(0xFF282E34) else Color(0xFF32383E)) else LightOutline,
        thumbnailPlaceholder = if (isDark) (if (isAmoled) Color(0xFF141618) else Color(0xFF1B1E1D)) else Color(0xFFECEDF0),
        dialogSurface = if (isDark) (if (isAmoled) Color(0xFF121519) else Color(0xFF181C21)) else Color(0xFFFDFDFE),
        dialogBorder = if (isDark) Color(0x40FFFFFF) else Color(0x26000000),
        dialogOutline = if (isDark) Color(0xFF4B5563) else Color(0xFFCBD5E1),
        radioUnselected = if (isDark) Color(0xFF9CA3AF) else Color(0xFF64748B)
    )

    CompositionLocalProvider(
        LocalDesignStyle provides designStyle,
        LocalBeePicColors provides extraColors
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = BeePicTypography,
            shapes = BeePicShapes,
            content = content
        )
    }
}
