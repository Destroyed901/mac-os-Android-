package com.sequoia.desktop.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sequoia.desktop.core.model.WallpaperPreset

object SequoiaColors {
    val Background = Color(0xFF101522)
    val Surface = Color(0xFF1A2232)
    val Accent = Color(0xFF5B9BFF)
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFFAAB4C5)

    val GlassDark = Color(0xCC161E2E)
    val GlassDarkElevated = Color(0xE61A2232)
    val GlassBorderDark = Color(0x38FFFFFF)

    val GlassLight = Color(0xCCF4F7FC)
    val GlassLightElevated = Color(0xEBFFFFFF)
    val GlassBorderLight = Color(0x45101522)

    val TrafficRed = Color(0xFFFF5F57)
    val TrafficYellow = Color(0xFFFEBC2E)
    val TrafficGreen = Color(0xFF28C840)
}

data class SequoiaExtendedColors(
    val isDark: Boolean,
    val glassSurface: Color,
    val glassElevated: Color,
    val glassBorder: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color
)

val LocalSequoiaColors = staticCompositionLocalOf {
    SequoiaExtendedColors(
        isDark = true,
        glassSurface = SequoiaColors.GlassDark,
        glassElevated = SequoiaColors.GlassDarkElevated,
        glassBorder = SequoiaColors.GlassBorderDark,
        textPrimary = SequoiaColors.TextPrimary,
        textSecondary = SequoiaColors.TextSecondary,
        accent = SequoiaColors.Accent
    )
}

private val DarkScheme = darkColorScheme(
    primary = SequoiaColors.Accent,
    background = SequoiaColors.Background,
    surface = SequoiaColors.Surface,
    onPrimary = Color.White,
    onBackground = SequoiaColors.TextPrimary,
    onSurface = SequoiaColors.TextPrimary
)

private val LightScheme = lightColorScheme(
    primary = Color(0xFF2B74F5),
    background = Color(0xFFEAF0F8),
    surface = Color(0xFFFFFFFF),
    onPrimary = Color.White,
    onBackground = Color(0xFF101522),
    onSurface = Color(0xFF101522)
)

@Composable
fun SequoiaTheme(
    darkTheme: Boolean = true,
    uiScale: Float = 1.0f,
    content: @Composable () -> Unit
) {
    val extended = if (darkTheme) {
        SequoiaExtendedColors(
            isDark = true,
            glassSurface = SequoiaColors.GlassDark,
            glassElevated = SequoiaColors.GlassDarkElevated,
            glassBorder = SequoiaColors.GlassBorderDark,
            textPrimary = SequoiaColors.TextPrimary,
            textSecondary = SequoiaColors.TextSecondary,
            accent = SequoiaColors.Accent
        )
    } else {
        SequoiaExtendedColors(
            isDark = false,
            glassSurface = SequoiaColors.GlassLight,
            glassElevated = SequoiaColors.GlassLightElevated,
            glassBorder = SequoiaColors.GlassBorderLight,
            textPrimary = Color(0xFF101522),
            textSecondary = Color(0xFF4B566B),
            accent = Color(0xFF2B74F5)
        )
    }

    val currentDensity = LocalDensity.current
    val scaledDensity = Density(
        density = currentDensity.density * uiScale.coerceIn(0.8f, 1.35f),
        fontScale = currentDensity.fontScale * uiScale.coerceIn(0.85f, 1.3f)
    )

    CompositionLocalProvider(
        LocalSequoiaColors provides extended,
        LocalDensity provides scaledDensity
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkScheme else LightScheme,
            content = content
        )
    }
}

@Composable
fun SequoiaGlassPanel(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    alphaOverride: Float? = null,
    elevated: Boolean = false,
    shadowElevation: Dp = 14.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalSequoiaColors.current
    val baseColor = if (elevated) colors.glassElevated else colors.glassSurface
    val finalBg = if (alphaOverride != null) {
        baseColor.copy(alpha = alphaOverride.coerceIn(0.25f, 0.98f))
    } else baseColor

    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .shadow(shadowElevation, shape, clip = false)
            .clip(shape)
            .background(finalBg)
            .border(0.8.dp, colors.glassBorder, shape),
        content = content
    )
}

@Composable
fun SequoiaWallpaperCanvas(
    preset: WallpaperPreset,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        when (preset) {
            WallpaperPreset.SEQUOIA_TWILIGHT -> {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF0A0F1D),
                            Color(0xFF162544),
                            Color(0xFF2B3E6B),
                            Color(0xFF534B7B)
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(w, h)
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x665B9BFF), Color.Transparent),
                        center = Offset(w * 0.72f, h * 0.28f),
                        radius = w * 0.55f
                    ),
                    center = Offset(w * 0.72f, h * 0.28f),
                    radius = w * 0.55f
                )
                // Stylized Sequoia ridge silhouettes
                val backRidge = Path().apply {
                    moveTo(0f, h * 0.76f)
                    lineTo(w * 0.25f, h * 0.58f)
                    lineTo(w * 0.55f, h * 0.70f)
                    lineTo(w * 0.82f, h * 0.52f)
                    lineTo(w, h * 0.66f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(backRidge, color = Color(0x66101522))

                val frontRidge = Path().apply {
                    moveTo(0f, h * 0.85f)
                    lineTo(w * 0.35f, h * 0.72f)
                    lineTo(w * 0.68f, h * 0.82f)
                    lineTo(w, h * 0.68f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(frontRidge, color = Color(0xB30B101B))
            }

            WallpaperPreset.SEQUOIA_FOREST -> {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFF09161E), Color(0xFF13333A), Color(0xFF285956), Color(0xFF6B8F71)),
                        start = Offset(0f, h),
                        end = Offset(w, 0f)
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x55F3C677), Color.Transparent),
                        center = Offset(w * 0.8f, h * 0.22f),
                        radius = w * 0.45f
                    ),
                    center = Offset(w * 0.8f, h * 0.22f),
                    radius = w * 0.45f
                )
            }

            WallpaperPreset.SONOMA_HORIZON -> {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFF101522), Color(0xFF1E3B70), Color(0xFF29539B), Color(0xFFE08E6D)),
                        start = Offset(0f, 0f),
                        end = Offset(w, h)
                    )
                )
            }

            WallpaperPreset.GRAPHITE_PRO -> {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF283246), Color(0xFF151C2B), Color(0xFF0B0F19)),
                        center = Offset(w * 0.5f, h * 0.42f),
                        radius = w * 0.75f
                    )
                )
            }

            WallpaperPreset.VENTURA_GLOW -> {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFF151931), Color(0xFF3E2A68), Color(0xFF9D446E), Color(0xFFE58C52)),
                        start = Offset(0f, h),
                        end = Offset(w, 0f)
                    )
                )
            }
        }
    }
}
