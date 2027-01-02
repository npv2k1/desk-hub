package app.vdaily.deskhub.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import app.vdaily.deskhub.WallpaperMode

@Composable
fun WallpaperCanvas(
    mode: WallpaperMode,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        when (mode) {
            WallpaperMode.TIDE -> drawTide()
            WallpaperMode.AFTERGLOW -> drawAfterglow()
            WallpaperMode.AURORA -> drawAurora()
            WallpaperMode.SYSTEM -> drawSystemScrim()
        }
    }
}

private fun DrawScope.drawTide() {
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(
                Color(0xFF0B1130),
                Color(0xFF212F73),
                Color(0xFF3E2D84),
                Color(0xFF0D153B),
            ),
            start = Offset.Zero,
            end = Offset(size.width * 0.92f, size.height),
        ),
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x995B6CF9), Color.Transparent),
            center = Offset(size.width * 0.85f, size.height * 0.12f),
            radius = size.maxDimension * 0.56f,
        ),
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x8835B6F2), Color.Transparent),
            center = Offset(size.width * 0.25f, size.height * 0.42f),
            radius = size.maxDimension * 0.48f,
        ),
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x7AE583D0), Color.Transparent),
            center = Offset(size.width * 0.72f, size.height * 0.62f),
            radius = size.maxDimension * 0.42f,
        ),
    )
    val ribbon = Path().apply {
        moveTo(0f, size.height * 0.64f)
        cubicTo(
            size.width * 0.28f, size.height * 0.44f,
            size.width * 0.62f, size.height * 0.78f,
            size.width, size.height * 0.48f,
        )
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
        close()
    }
    drawPath(
        path = ribbon,
        brush = Brush.linearGradient(
            colors = listOf(Color(0x8815489E), Color(0x883B6CF0), Color(0x996B40C9)),
            start = Offset(0f, size.height * 0.5f),
            end = Offset(size.width, size.height),
        ),
    )
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0x40070B1E), Color(0x28070B1E), Color(0x52070B1E)),
        ),
    )
}

private fun DrawScope.drawAfterglow() {
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(
                Color(0xFF281236),
                Color(0xFF6B284C),
                Color(0xFFC25E5C),
                Color(0xFF2D163D),
            ),
            start = Offset(size.width * 0.2f, 0f),
            end = Offset(size.width * 0.8f, size.height),
        ),
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xB8FFB87D), Color.Transparent),
            center = Offset(size.width * 0.68f, size.height * 0.34f),
            radius = size.maxDimension * 0.46f,
        ),
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x888F3E9E), Color.Transparent),
            center = Offset(size.width * 0.16f, size.height * 0.28f),
            radius = size.maxDimension * 0.52f,
        ),
    )
    val ridge = Path().apply {
        moveTo(0f, size.height * 0.58f)
        cubicTo(
            size.width * 0.32f, size.height * 0.72f,
            size.width * 0.66f, size.height * 0.46f,
            size.width, size.height * 0.66f,
        )
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
        close()
    }
    drawPath(
        path = ridge,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xAA7B2D5F), Color(0xD92D1538)),
            startY = size.height * 0.48f,
            endY = size.height,
        ),
    )
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0x45170B22), Color(0x30170B22), Color(0x60170B22)),
        ),
    )
}

private fun DrawScope.drawAurora() {
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(
                Color(0xFF061520),
                Color(0xFF0B2F3A),
                Color(0xFF103C47),
                Color(0xFF081422),
            ),
            start = Offset.Zero,
            end = Offset(size.width, size.height),
        ),
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x9935E3A8), Color.Transparent),
            center = Offset(size.width * 0.74f, size.height * 0.26f),
            radius = size.maxDimension * 0.5f,
        ),
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x8838B2F6), Color.Transparent),
            center = Offset(size.width * 0.24f, size.height * 0.66f),
            radius = size.maxDimension * 0.5f,
        ),
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x6E8770F2), Color.Transparent),
            center = Offset(size.width * 0.85f, size.height * 0.82f),
            radius = size.maxDimension * 0.42f,
        ),
    )
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0x40040E16), Color(0x28040E16), Color(0x56040E16)),
        ),
    )
}

private fun DrawScope.drawSystemScrim() {
    // Keep live system wallpaper visible while ensuring white icon labels and clock remain legible.
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0x59090D18), Color(0x2E090D18), Color(0x66090D18)),
        ),
    )
}
