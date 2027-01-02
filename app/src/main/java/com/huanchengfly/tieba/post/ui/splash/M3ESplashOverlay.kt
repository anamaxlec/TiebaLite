package com.huanchengfly.tieba.post.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.huanchengfly.tieba.post.core.data.model.settings.LauncherIcons
import com.huanchengfly.tieba.post.core.designsystem.component.rememberM3EReduceMotion
import com.huanchengfly.tieba.post.core.designsystem.theme.m3ePageCanvas
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private const val SplashCanvasSizeDp = 140f
private const val SplashPetals = 9
private const val SplashBurstSteps = SplashPetals * 2

/**
 * Pure-Compose Material 3 Expressive cold-start splash stage (zero XML).
 *
 * Visual: a soft 9-petal cookie mat in `primaryContainer` springs in with a gentle rotation,
 * while the TiebaLite bubble badge (primary rounded bubble, two capsule bars extending left→right
 * in a staggered wave, tertiary highlight dot popping out) animates inside; a minimal wordmark
 * floats up underneath.
 *
 * Icon: always follows the user's currently active launcher icon — the real icon is resolved via
 * PackageManager for every icon mode (default NEW_ICON included), so in-app switches to any of the
 * four icons as well as ROM/theme-store/launcher-pack overrides all show up. The loaded icon is
 * cropped to a round disc inside the petal mat with the same spring pop-in; the animated bubble
 * badge is only a fallback when no icon can be loaded.
 *
 * Timing: ~460ms spring entrance + ~220ms fade/scale-up exit (~680ms total), then the caller
 * removes this composable from the tree — zero idle animations, zero retained resources. The
 * underlying feed stays composed underneath and springs 0.97f → 1f as the overlay leaves.
 */
@Composable
fun M3ESplashOverlay(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
    appIcon: LauncherIcons = LauncherIcons.NEW_ICON,
) {
    val palette = MaterialTheme.colorScheme
    val reduceMotion = rememberM3EReduceMotion()
    val context = LocalContext.current
    // Resolve the genuinely active launcher component (PackageManager state can reveal an
    // externally switched alias) and always try to load its real icon first — for every icon
    // mode, so ROM/theme-store overrides are honored too.
    val activeIcon = remember(context, appIcon) {
        SplashIconLoader.resolveActiveIcon(context, appIcon)
    }
    val resolvedIcon = remember(context, activeIcon) {
        SplashIconLoader.loadIconBitmap(context, activeIcon)
    }
    val iconMode = remember(resolvedIcon) {
        SplashIconPolicy.modeFor(resolvedIconLoaded = resolvedIcon != null)
    }
    val currentOnFinished by rememberUpdatedState(onFinished)

    val enter = remember { Animatable(0f) }
    val exit = remember { Animatable(0f) }

    // Preallocated drawing buffers — zero allocations per frame.
    val burstPath = remember { Path() }
    val bubblePath = remember { buildBubblePath() }
    val iconClipPath = remember { Path() }
    val burstX = remember { FloatArray(SplashBurstSteps) }
    val burstY = remember { FloatArray(SplashBurstSteps) }

    LaunchedEffect(Unit) {
        if (reduceMotion) {
            currentOnFinished()
            return@LaunchedEffect
        }
        enter.snapTo(0f)
        exit.snapTo(0f)
        val enterJob = launch {
            enter.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.62f,
                    stiffness = 520f,
                    visibilityThreshold = 0.001f,
                ),
            )
        }
        delay(M3ESplashTiming.EnterHoldMs)
        exit.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = M3ESplashTiming.ExitMs.toInt(),
                easing = FastOutLinearInEasing,
            ),
        )
        enterJob.cancel()
        currentOnFinished()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.m3ePageCanvas)
            .graphicsLayer {
                val e = exit.value
                alpha = (1f - e).coerceIn(0f, 1f)
                val s = 1f + 0.06f * e
                scaleX = s
                scaleY = s
                translationY = -10.dp.toPx() * e
            }
            .pointerInput(Unit) {
                // Swallow touches while the splash is on screen so taps don't leak to the feed below.
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Canvas(modifier = Modifier.size(SplashCanvasSizeDp.dp)) {
                val p = enter.value
                if (p <= 0f) return@Canvas

                val cx = size.width / 2f
                val cy = size.height / 2f
                val baseR = size.minDimension * 0.46f

                // 1. Soft multi-petal cookie mat (primaryContainer), elastic scale + gentle spin.
                val burstScale = (0.42f + 0.58f * p).coerceAtLeast(0.001f)
                val burstAlpha = (p * 2.2f).coerceIn(0f, 1f)
                val rotation = -22f * (1f - p) * (PI.toFloat() / 180f)
                val outerR = baseR * burstScale
                val innerR = outerR * 0.84f
                for (i in 0 until SplashBurstSteps) {
                    val angle = rotation + i * PI.toFloat() / SplashPetals
                    val r = if (i % 2 == 0) outerR else innerR
                    burstX[i] = cx + cos(angle) * r
                    burstY[i] = cy + sin(angle) * r
                }
                burstPath.rewind()
                for (i in 0 until SplashBurstSteps) {
                    val prev = (i - 1 + SplashBurstSteps) % SplashBurstSteps
                    val next = (i + 1) % SplashBurstSteps
                    val sx = (burstX[prev] + burstX[i]) * 0.5f
                    val sy = (burstY[prev] + burstY[i]) * 0.5f
                    val ex = (burstX[i] + burstX[next]) * 0.5f
                    val ey = (burstY[i] + burstY[next]) * 0.5f
                    if (i == 0) burstPath.moveTo(sx, sy) else burstPath.lineTo(sx, sy)
                    burstPath.quadraticTo(burstX[i], burstY[i], ex, ey)
                }
                burstPath.close()
                drawPath(
                    path = burstPath,
                    color = palette.primaryContainer.copy(alpha = 0.94f * burstAlpha),
                )

                // 2. Center glyph: either the real active launcher icon (cropped to a round
                //    disc inside the petal mat) or the bespoke animated bubble badge.
                val bubbleP = stagedProgress(p, 0.06f, 1f)
                val bubbleScale = (0.52f + 0.48f * bubbleP).coerceAtLeast(0.001f)
                val glyphAlpha = stagedProgress(p, 0.04f, 0.45f).coerceIn(0f, 1f)
                val resolved = resolvedIcon.takeIf {
                    iconMode == SplashIconPolicy.Mode.RESOLVED_ICON
                }
                if (resolved != null) {
                    val radius = baseR * 0.68f * bubbleScale
                    if (radius > 0.5f && glyphAlpha > 0f) {
                        // Soft backing disc keeps legacy transparent-corner icons clean.
                        drawCircle(
                            color = palette.surfaceContainerLowest.copy(alpha = glyphAlpha),
                            radius = radius,
                            center = Offset(cx, cy),
                        )
                        iconClipPath.rewind()
                        iconClipPath.addOval(
                            Rect(cx - radius, cy - radius, cx + radius, cy + radius),
                        )
                        clipPath(iconClipPath, clipOp = ClipOp.Intersect) {
                            val diameter = (radius * 2f).roundToInt().coerceAtLeast(1)
                            drawImage(
                                image = resolved,
                                dstOffset = IntOffset(
                                    (cx - radius).roundToInt(),
                                    (cy - radius).roundToInt(),
                                ),
                                dstSize = IntSize(diameter, diameter),
                                alpha = glyphAlpha,
                            )
                        }
                        drawCircle(
                            color = palette.outlineVariant.copy(alpha = 0.32f * glyphAlpha),
                            radius = radius,
                            center = Offset(cx, cy),
                            style = Stroke(width = 1.dp.toPx()),
                        )
                    }
                } else {
                    // Bubble vector lives in the launcher icon's 108-unit space (circle radius 44),
                    // so it needs the baseR/44 vector factor on top of the pop-in scale.
                    val vectorScale = splashBubbleVectorScale(baseR, bubbleP)
                    withTransform({
                        translate(cx - 54f * vectorScale, cy - 54f * vectorScale)
                        scale(vectorScale, vectorScale, pivot = Offset.Zero)
                    }) {
                        drawPath(
                            path = bubblePath,
                            color = palette.primary.copy(alpha = glyphAlpha),
                        )
                        // Two capsule bars extend left → right in a staggered wave.
                        val bar1 = stagedProgress(p, 0.20f, 0.64f).coerceIn(0f, 1f)
                        if (bar1 > 0f) {
                            drawRoundRect(
                                color = palette.onPrimary.copy(alpha = glyphAlpha),
                                topLeft = Offset(37f, 45.1f),
                                size = Size(23.8f * bar1, 5.5f),
                                cornerRadius = CornerRadius(2.75f, 2.75f),
                            )
                        }
                        val bar2 = stagedProgress(p, 0.36f, 0.86f).coerceIn(0f, 1f)
                        if (bar2 > 0f) {
                            drawRoundRect(
                                color = palette.onPrimary.copy(alpha = 0.62f * glyphAlpha),
                                topLeft = Offset(37f, 55.5f),
                                size = Size(32f * bar2, 5f),
                                cornerRadius = CornerRadius(2.5f, 2.5f),
                            )
                        }
                        // Tertiary highlight dot pops in with spring overshoot.
                        val dotP = stagedProgress(p, 0.52f, 1f).coerceAtLeast(0f)
                        if (dotP > 0f) {
                            drawCircle(
                                color = palette.tertiary.copy(alpha = glyphAlpha),
                                radius = 7.5f * dotP,
                                center = Offset(71.5f, 41.5f),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "TiebaLite",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                letterSpacing = 0.6.sp,
                color = palette.onSurface,
                modifier = Modifier.graphicsLayer {
                    val p = enter.value
                    val wordP = stagedProgress(p, 0.30f, 1f)
                    alpha = stagedProgress(p, 0.24f, 0.72f).coerceIn(0f, 1f)
                    translationY = (1f - wordP).coerceAtLeast(-0.25f) * 16.dp.toPx()
                },
            )
        }
    }
}

/** Rounded speech-bubble badge with bottom-left tail, in the launcher icon's 108-unit space. */
private fun buildBubblePath(): Path = Path().apply {
    moveTo(25f, 46f)
    cubicTo(25f, 36.6f, 32.6f, 29f, 42f, 29f)
    lineTo(64f, 29f)
    cubicTo(73.4f, 29f, 81f, 36.6f, 81f, 46f)
    lineTo(81f, 58f)
    cubicTo(81f, 67.4f, 73.4f, 75f, 64f, 75f)
    lineTo(45f, 75f)
    lineTo(33.5f, 83.2f)
    cubicTo(31.4f, 84.7f, 28.5f, 83.2f, 28.5f, 80.6f)
    lineTo(28.5f, 73.8f)
    cubicTo(26.3f, 71.1f, 25f, 67.7f, 25f, 64f)
    lineTo(25f, 46f)
    close()
}
