package com.renqingshigu.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

/**
 * v1 只提供浅色主题；深色模式按需求排期到 v2。
 */
private val LightColors = lightColorScheme(
    primary = Ink,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEFEEE8),
    onPrimaryContainer = Ink,

    secondary = Blue,
    onSecondary = Color.White,
    secondaryContainer = BlueTint,
    onSecondaryContainer = BlueInk,

    tertiary = Orange,
    onTertiary = Color.White,
    tertiaryContainer = OrangeTint,
    onTertiaryContainer = OrangeInk,

    background = Paper,
    onBackground = Ink,
    surface = SurfacePaper,
    onSurface = Ink,
    surfaceVariant = Color(0xFFF0EFE9),
    onSurfaceVariant = InkSecondary,

    // Material 3 默认的 surfaceContainer 偏紫，这里统一成暖白纸感，
    // 让下拉菜单、底部弹层等系统组件与页面一致。
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = SurfacePaper,
    surfaceContainer = Color(0xFFF3F1EC),
    surfaceContainerHigh = Color(0xFFEFEDE7),
    surfaceContainerHighest = Color(0xFFEAE8E2),
    surfaceTint = SurfacePaper,

    outline = Axis,
    outlineVariant = Hairline,

    error = Danger,
    onError = Color.White
)

@Composable
fun RenqingTheme(
    fontScale: Float = 1f,
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val scaledDensity = Density(
        density = density.density,
        fontScale = (density.fontScale * fontScale.coerceIn(1f, 1.3f))
            .coerceAtMost(1.6f)
    )

    CompositionLocalProvider(LocalDensity provides scaledDensity) {
        MaterialTheme(
            colorScheme = LightColors,
            typography = RenqingTypography,
            content = content
        )
    }
}
