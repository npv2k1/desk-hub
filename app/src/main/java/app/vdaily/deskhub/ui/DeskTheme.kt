package app.vdaily.deskhub.ui

import android.os.Build
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.vdaily.deskhub.WallpaperMode

object DeskMotion {
    fun <T> spatialSpring() = spring<T>(
        dampingRatio = 0.78f,
        stiffness = 380f,
    )

    fun <T> fastSpring() = spring<T>(
        dampingRatio = 0.72f,
        stiffness = 620f,
    )

    fun <T> effectsSpring() = spring<T>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 500f,
    )
}

private val TideScheme = darkColorScheme(
    primary = Color(0xFF91F2EA),
    onPrimary = Color(0xFF003734),
    primaryContainer = Color(0xFF174F58),
    onPrimaryContainer = Color(0xFFBDFCF6),
    secondary = Color(0xFFC2C6FF),
    onSecondary = Color(0xFF202568),
    secondaryContainer = Color(0xFF2D3575),
    onSecondaryContainer = Color(0xFFE1E3FF),
    tertiary = Color(0xFFF5B6E1),
    onTertiary = Color(0xFF4D1E42),
    tertiaryContainer = Color(0xFF5D2D54),
    onTertiaryContainer = Color(0xFFFFD8F1),
    background = Color(0xFF0B1028),
    onBackground = Color(0xFFF2F4FF),
    surface = Color(0xFF111734),
    onSurface = Color(0xFFF2F4FF),
    surfaceVariant = Color(0xFF252D52),
    onSurfaceVariant = Color(0xFFCBD2F0),
    surfaceContainerLowest = Color(0xFF080C20),
    surfaceContainerLow = Color(0xFF121836),
    surfaceContainer = Color(0xFF182043),
    surfaceContainerHigh = Color(0xFF202952),
    surfaceContainerHighest = Color(0xFF2A3563),
    outline = Color(0xFF7B85B3),
    outlineVariant = Color(0x52FFFFFF),
    error = Color(0xFFFF897D),
    onError = Color(0xFF560A08),
)

private val AfterglowScheme = darkColorScheme(
    primary = Color(0xFFFFBFA0),
    onPrimary = Color(0xFF4E1E08),
    primaryContainer = Color(0xFF6B3228),
    onPrimaryContainer = Color(0xFFFFDFD1),
    secondary = Color(0xFFE8B8FF),
    onSecondary = Color(0xFF3E1954),
    secondaryContainer = Color(0xFF532761),
    onSecondaryContainer = Color(0xFFF6D9FF),
    tertiary = Color(0xFFFFD29E),
    onTertiary = Color(0xFF472A00),
    background = Color(0xFF1C0E28),
    onBackground = Color(0xFFFFF2EE),
    surface = Color(0xFF251332),
    onSurface = Color(0xFFFFF2EE),
    surfaceVariant = Color(0xFF3E2249),
    onSurfaceVariant = Color(0xFFEED3DD),
    surfaceContainerLowest = Color(0xFF160B1F),
    surfaceContainerLow = Color(0xFF241230),
    surfaceContainer = Color(0xFF2E183B),
    surfaceContainerHigh = Color(0xFF3B204A),
    surfaceContainerHighest = Color(0xFF482859),
    outline = Color(0xFFAA849A),
    outlineVariant = Color(0x52FFE5DC),
    error = Color(0xFFFF897D),
    onError = Color(0xFF560A08),
)

private val AuroraScheme = darkColorScheme(
    primary = Color(0xFF8FF5C8),
    onPrimary = Color(0xFF003824),
    primaryContainer = Color(0xFF0F4F3E),
    onPrimaryContainer = Color(0xFFBDFCE0),
    secondary = Color(0xFF91D8FF),
    onSecondary = Color(0xFF00344D),
    secondaryContainer = Color(0xFF174563),
    onSecondaryContainer = Color(0xFFCDEEFF),
    tertiary = Color(0xFFC8BCFF),
    onTertiary = Color(0xFF2A1E64),
    background = Color(0xFF07161F),
    onBackground = Color(0xFFECFAF7),
    surface = Color(0xFF0D202C),
    onSurface = Color(0xFFECFAF7),
    surfaceVariant = Color(0xFF1C3545),
    onSurfaceVariant = Color(0xFFC5DCE6),
    surfaceContainerLowest = Color(0xFF051118),
    surfaceContainerLow = Color(0xFF0C1F2B),
    surfaceContainer = Color(0xFF132836),
    surfaceContainerHigh = Color(0xFF1A3344),
    surfaceContainerHighest = Color(0xFF234054),
    outline = Color(0xFF6B8E9F),
    outlineVariant = Color(0x52D6F5FF),
    error = Color(0xFFFF897D),
    onError = Color(0xFF560A08),
)

private val DeskShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

private val DeskTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 72.sp,
        lineHeight = 76.sp,
        letterSpacing = (-2.4).sp,
        fontFeatureSettings = "tnum",
    ),
    displayMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 52.sp,
        lineHeight = 56.sp,
        letterSpacing = (-1.6).sp,
        fontFeatureSettings = "tnum",
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.4).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
)

private fun fallbackScheme(mode: WallpaperMode): ColorScheme = when (mode) {
    WallpaperMode.TIDE -> TideScheme
    WallpaperMode.AFTERGLOW -> AfterglowScheme
    WallpaperMode.AURORA -> AuroraScheme
    WallpaperMode.SYSTEM -> TideScheme
}

@Composable
fun DeskHubTheme(
    wallpaperMode: WallpaperMode,
    dynamicColor: Boolean,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val baseScheme = if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        dynamicDarkColorScheme(context)
    } else {
        fallbackScheme(wallpaperMode)
    }
    MaterialTheme(
        colorScheme = baseScheme,
        shapes = DeskShapes,
        typography = DeskTypography,
        content = content,
    )
}
