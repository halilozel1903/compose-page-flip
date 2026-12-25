package io.github.halilozel1903.pageflip.sample

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Draws the picture of one kind of weather. */
@Composable
fun WeatherPicture(weather: Weather, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        drawRect(Brush.verticalGradient(listOf(weather.top, weather.bottom)))
        when (weather) {
            Weather.Clear -> {
                sun(Offset(size.width * 0.68f, size.height * 0.5f), size.minDimension * 0.13f)
                hills(weather)
            }
            Weather.Rain -> {
                cloud(0.32f, 0.2f, 0.5f, Color(0xFFB7C6CF))
                cloud(0.7f, 0.28f, 0.62f, Color(0xFFD5DEE3))
                hills(weather)
                rain()
            }
            Weather.Storm -> {
                hills(weather)
                bolt()
                cloud(0.35f, 0.22f, 0.7f, Color(0xFF4A3D66))
                cloud(0.72f, 0.18f, 0.6f, Color(0xFF5C4C7C))
            }
            Weather.Snow -> {
                hills(weather)
                flakes()
            }
            Weather.Fog -> {
                sun(Offset(size.width * 0.4f, size.height * 0.3f), size.minDimension * 0.09f)
                hills(weather)
                repeat(5) { band ->
                    drawRect(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.5f to weather.bottom.copy(alpha = 0.75f),
                            1f to Color.Transparent,
                            startY = size.height * (0.4f + band * 0.11f),
                            endY = size.height * (0.58f + band * 0.11f),
                        ),
                    )
                }
            }
        }
    }
}

private fun DrawScope.sun(center: Offset, radius: Float) {
    drawCircle(
        Brush.radialGradient(listOf(Color(0x88FFF1D0), Color.Transparent), center, radius * 3.4f),
        radius * 3.4f,
        center,
    )
    drawCircle(Color(0xFFFFF1D0), radius, center)
}

private fun DrawScope.hills(weather: Weather) {
    repeat(4) { layer ->
        val base = size.height * (0.64f + layer * 0.09f)
        val path = Path().apply {
            moveTo(0f, size.height)
            for (step in 0..80) {
                val x = step / 80f
                val wave = sin(x * (4f + layer * 2f) + layer * 2.1f + weather.ordinal) * 0.045f +
                    sin(x * (11f + layer * 3f) + weather.ordinal * 1.3f) * 0.014f
                lineTo(x * size.width, base - wave * size.height)
            }
            lineTo(size.width, size.height)
            close()
        }
        val near = if (weather == Weather.Snow) Color.White else lerp(weather.top, Color(0xFF10181C), 0.55f)
        drawPath(path, lerp(lerp(weather.bottom, weather.top, 0.45f), near, layer / 3f))
    }
}

/** A cloud centered at a fraction of the picture, [width] wide as a fraction of the picture's width. */
private fun DrawScope.cloud(x: Float, y: Float, width: Float, color: Color) {
    val w = size.width * width
    val center = Offset(size.width * x, size.height * y)
    drawRoundRect(color, center + Offset(-w / 2, -w * 0.08f), Size(w, w * 0.24f), CornerRadius(w * 0.12f))
    drawCircle(color, w * 0.17f, center + Offset(-w * 0.17f, -w * 0.08f))
    drawCircle(color, w * 0.23f, center + Offset(w * 0.08f, -w * 0.13f))
    drawCircle(color, w * 0.13f, center + Offset(w * 0.3f, -w * 0.03f))
}

private fun DrawScope.rain() {
    val random = Random(7)
    repeat(90) {
        val start = Offset(random.nextFloat() * size.width, size.height * (0.36f + random.nextFloat() * 0.6f))
        val length = size.height * (0.02f + random.nextFloat() * 0.03f)
        drawLine(
            Color.White.copy(alpha = 0.25f + random.nextFloat() * 0.4f),
            start,
            start + Offset(-length * 0.25f, length),
            strokeWidth = size.minDimension * 0.005f,
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.bolt() {
    val points = listOf(0.56f to 0.24f, 0.42f to 0.47f, 0.52f to 0.47f, 0.44f to 0.7f, 0.66f to 0.41f, 0.55f to 0.41f, 0.64f to 0.24f)
    val path = Path().apply {
        points.forEachIndexed { index, (x, y) ->
            if (index == 0) moveTo(x * size.width, y * size.height) else lineTo(x * size.width, y * size.height)
        }
        close()
    }
    drawCircle(
        Brush.radialGradient(listOf(Color(0x66FFE9A8), Color.Transparent), Offset(size.width * 0.54f, size.height * 0.45f), size.width * 0.5f),
        size.width * 0.5f,
        Offset(size.width * 0.54f, size.height * 0.45f),
    )
    drawPath(path, Color(0xFFFFE9A8))
}

private fun DrawScope.flakes() {
    val random = Random(3)
    repeat(46) {
        val center = Offset(random.nextFloat() * size.width, random.nextFloat() * size.height * 0.85f)
        val radius = size.minDimension * (0.008f + random.nextFloat() * 0.022f)
        val color = Color.White.copy(alpha = 0.6f + random.nextFloat() * 0.4f)
        repeat(3) { arm ->
            val angle = (arm * PI / 3 + it).toFloat()
            val tip = Offset(cos(angle), sin(angle)) * radius
            drawLine(color, center - tip, center + tip, strokeWidth = radius * 0.22f, cap = StrokeCap.Round)
        }
    }
}
