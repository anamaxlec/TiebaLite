package com.huanchengfly.tieba.post.core.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Restrained M3E geometric petal burst that plays exactly once whenever [burstKey] changes
 * after initial composition.
 *
 * Draws a soft multi-petal star expanding and rotating behind [content] over 280ms while
 * [content] performs a light spring scale overshoot. Idle cost is zero (no infinite transitions,
 * and nothing is drawn when idle). Disabled automatically when reduce motion is active.
 *
 * Only use on non-sensitive affirmative actions (e.g. bookmark/collect success, forum sign-in
 * success) — never on like/reply actions to avoid encouraging risk-control actions.
 */
@Composable
fun M3EShapeBurst(
    burstKey: Int,
    modifier: Modifier = Modifier,
    color: Color = androidx.compose.material3.MaterialTheme.colorScheme.primary,
    canvasSize: Dp = 58.dp,
    petals: Int = 8,
    content: @Composable () -> Unit,
) {
    val reduceMotion = rememberM3EReduceMotion()
    val burstProgress = remember { Animatable(0f) }
    val iconScale = remember { Animatable(1f) }
    var lastPlayedKey by remember { mutableIntStateOf(burstKey) }

    LaunchedEffect(burstKey, reduceMotion) {
        if (burstKey == lastPlayedKey) return@LaunchedEffect
        lastPlayedKey = burstKey
        if (reduceMotion) {
            burstProgress.snapTo(0f)
            iconScale.snapTo(1f)
            return@LaunchedEffect
        }
        burstProgress.snapTo(0f)
        iconScale.snapTo(0.78f)
        launch {
            burstProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
            )
        }
        launch {
            iconScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
        }
    }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier = Modifier.size(canvasSize),
        ) {
            val p = burstProgress.value
            if (p <= 0f || p >= 1f || reduceMotion) return@Canvas
            val envelope = (1f - p) * (1f - p)
            val alpha = envelope * 0.34f
            if (alpha <= 0.005f) return@Canvas

            val maxR = size.minDimension * 0.5f
            val outerR = maxR * (0.48f + 0.52f * (1f - (1f - p) * (1f - p)))
            val innerR = outerR * 0.56f
            val rotation = (25.0 * PI / 180.0 * p).toFloat() - (PI / 2f).toFloat()
            // Rounded-corner petal star via smooth quadratic joins
            drawPath(
                path = smoothClosedPolygonPath(petals * 2, petals, rotation, outerR, innerR, Offset(size.width / 2f, size.height / 2f)),
                color = color.copy(alpha = alpha),
            )
        }

        Box(
            modifier = Modifier.graphicsLayer {
                if (!reduceMotion) {
                    val s = iconScale.value
                    scaleX = s
                    scaleY = s
                }
            },
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}

private fun smoothClosedPolygonPath(
    steps: Int,
    petals: Int,
    rotation: Float,
    outerR: Float,
    innerR: Float,
    center: Offset,
): Path {
    val points = Array(steps) { i ->
        val angle = rotation + i * PI.toFloat() / petals
        val r = if (i % 2 == 0) outerR else innerR
        Offset(center.x + cos(angle) * r, center.y + sin(angle) * r)
    }
    val path = Path()
    for (i in 0 until steps) {
        val prev = points[(i - 1 + steps) % steps]
        val curr = points[i]
        val next = points[(i + 1) % steps]
        val start = Offset((prev.x + curr.x) * 0.5f, (prev.y + curr.y) * 0.5f)
        val end = Offset((curr.x + next.x) * 0.5f, (curr.y + next.y) * 0.5f)
        if (i == 0) path.moveTo(start.x, start.y) else path.lineTo(start.x, start.y)
        path.quadraticTo(curr.x, curr.y, end.x, end.y)
    }
    path.close()
    return path
}
