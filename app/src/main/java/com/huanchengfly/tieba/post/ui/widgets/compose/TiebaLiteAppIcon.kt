package com.huanchengfly.tieba.post.ui.widgets.compose

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Scheme A ("海盐靛蓝 × 暖琥珀 · 双层悬浮气泡") icon variants rendered natively in Compose.
 */
enum class TiebaLiteIconVariant {
    /** Follows active MaterialTheme.colorScheme dynamically (`primary` / `tertiary`). */
    Dynamic,

    /** Static sea-salt indigo gradient + warm amber accent dot. */
    SeaSaltIndigo,

    /** Inverted soft tint background + deep indigo bubble + amber accent dot. */
    Invert,
}

/**
 * Vector-crisp Scheme A app icon matching the 108×108 adaptive launcher icon geometry.
 */
@Composable
fun TiebaLiteAppIcon(
    modifier: Modifier = Modifier,
    size: Dp? = null,
    shape: Shape = androidx.compose.foundation.shape.CircleShape,
    variant: TiebaLiteIconVariant = TiebaLiteIconVariant.Dynamic,
    foregroundScale: Float = 1.0f,
) {
    val scheme = MaterialTheme.colorScheme
    val bgStart: Color
    val bgEnd: Color
    val backCardColor: Color
    val bubbleColor: Color
    val line1Color: Color
    val line2Color: Color
    val dotStart: Color
    val dotEnd: Color

    when (variant) {
        TiebaLiteIconVariant.Dynamic -> {
            bgStart = scheme.primary
            bgEnd = lerpColor(scheme.primary, Color(0xFF0A1228), 0.36f)
            backCardColor = scheme.primaryContainer.copy(alpha = 0.42f)
            bubbleColor = lerpColor(Color.White, scheme.primaryContainer, 0.14f)
            line1Color = lerpColor(scheme.primary, Color(0xFF0A1228), 0.22f)
            line2Color = scheme.primary.copy(alpha = 0.48f)
            dotStart = lerpColor(scheme.tertiary, Color.White, 0.20f)
            dotEnd = scheme.tertiary
        }

        TiebaLiteIconVariant.SeaSaltIndigo -> {
            bgStart = Color(0xFF3456C8)
            bgEnd = Color(0xFF1A2C6B)
            backCardColor = Color(0xFF89A7FF).copy(alpha = 0.34f)
            bubbleColor = Color(0xFFF7F9FF)
            line1Color = Color(0xFF243E99)
            line2Color = Color(0xFF7D98E8)
            dotStart = Color(0xFFFFD166)
            dotEnd = Color(0xFFF59E0B)
        }

        TiebaLiteIconVariant.Invert -> {
            bgStart = Color(0xFFF5F7FF)
            bgEnd = Color(0xFFE1E8FF)
            backCardColor = Color(0xFF89A7FF).copy(alpha = 0.32f)
            bubbleColor = Color(0xFF243E99)
            line1Color = Color(0xFFF7F9FF)
            line2Color = Color(0xFFC7D6FF).copy(alpha = 0.78f)
            dotStart = Color(0xFFFFD166)
            dotEnd = Color(0xFFF59E0B)
        }
    }

    val sizedModifier = if (size != null) modifier.size(size) else modifier
    Canvas(modifier = sizedModifier.clip(shape)) {
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(bgStart, bgEnd),
                start = Offset.Zero,
                end = Offset(this.size.width, this.size.height),
            ),
        )

        val unit = minOf(this.size.width, this.size.height) / 108f
        val ox = (this.size.width - 108f * unit) * 0.5f
        val oy = (this.size.height - 108f * unit) * 0.5f

        withTransform({
            translate(left = ox, top = oy)
            scale(scaleX = unit * foregroundScale, scaleY = unit * foregroundScale, pivot = Offset(54f * unit, 54f * unit))
        }) {
            // Back stacked card
            drawRoundRect(
                color = backCardColor,
                topLeft = Offset(33f * unit, 25f * unit),
                size = Size(48f * unit, 36f * unit),
                cornerRadius = CornerRadius(14f * unit, 14f * unit),
            )

            // Primary floating speech bubble
            val bubblePath = Path().apply {
                moveTo(25f * unit, 46f * unit)
                cubicTo(25f * unit, 36.6f * unit, 32.6f * unit, 29f * unit, 42f * unit, 29f * unit)
                lineTo(64f * unit, 29f * unit)
                cubicTo(73.4f * unit, 29f * unit, 81f * unit, 36.6f * unit, 81f * unit, 46f * unit)
                lineTo(81f * unit, 58f * unit)
                cubicTo(81f * unit, 67.4f * unit, 73.4f * unit, 75f * unit, 64f * unit, 75f * unit)
                lineTo(45f * unit, 75f * unit)
                lineTo(33.5f * unit, 83.2f * unit)
                cubicTo(31.4f * unit, 84.7f * unit, 28.5f * unit, 83.2f * unit, 28.5f * unit, 80.6f * unit)
                lineTo(28.5f * unit, 73.8f * unit)
                cubicTo(26.3f * unit, 71.1f * unit, 25f * unit, 67.7f * unit, 25f * unit, 64f * unit)
                lineTo(25f * unit, 46f * unit)
                close()
            }
            drawPath(path = bubblePath, color = bubbleColor)

            // Typography lines
            drawRoundRect(
                color = line1Color,
                topLeft = Offset(37f * unit, 45f * unit),
                size = Size(24f * unit, 5.5f * unit),
                cornerRadius = CornerRadius(2.75f * unit, 2.75f * unit),
            )
            drawRoundRect(
                color = line2Color,
                topLeft = Offset(37f * unit, 55.5f * unit),
                size = Size(32f * unit, 5f * unit),
                cornerRadius = CornerRadius(2.5f * unit, 2.5f * unit),
            )

            // Signature accent dot
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(dotStart, dotEnd),
                    start = Offset(64f * unit, 34f * unit),
                    end = Offset(79f * unit, 49f * unit),
                ),
                radius = 7.5f * unit,
                center = Offset(71.5f * unit, 41.5f * unit),
            )
        }
    }
}

private fun lerpColor(start: Color, stop: Color, fraction: Float): Color {
    val f = fraction.coerceIn(0f, 1f)
    return Color(
        red = start.red + (stop.red - start.red) * f,
        green = start.green + (stop.green - start.green) * f,
        blue = start.blue + (stop.blue - start.blue) * f,
        alpha = start.alpha + (stop.alpha - start.alpha) * f,
    )
}
