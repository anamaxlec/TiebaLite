package com.huanchengfly.tieba.post.ui.common.theme.compose

import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.core.designsystem.theme.Blue200
import com.huanchengfly.tieba.post.core.designsystem.theme.Purple100
import com.huanchengfly.tieba.post.core.ui.modifier.onCase
import com.huanchengfly.tieba.post.ui.widgets.compose.StrongBox
import kotlinx.collections.immutable.persistentListOf

// Blue Gray Purple
val TiebaBackgorundColors by lazy {
    persistentListOf(Blue200, Color.LightGray, Purple100, Color(0xFFBBC7DB))
}

@Composable
fun genPaletteColors(): List<Color> {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val context = LocalContext.current
        remember {
            with(dynamicTonalPalette(context)) {
                listOf(primary80, secondary80, Color.LightGray, tertiary80, primary80)
            }
        }
    } else {
        TiebaBackgorundColors
    }
}

@Composable
fun rememberAnimatedGradientBrush(colors: List<Color> = genPaletteColors()): State<Brush> {
    val brush = remember(colors) {
        Brush.linearGradient(
            colors = colors,
            start = Offset.Zero,
            end = Offset(1000f, 1000f),
        )
    }
    return rememberUpdatedState(brush)
}

/**
 * Draw the given palette colors as a calm static tonal gradient background without
 * GPU-heavy infinite animations or RenderEffect blur passes.
 */
@Composable
fun PaletteBackground(
    modifier: Modifier = Modifier,
    colors: List<Color> = genPaletteColors(),
    shape: Shape = RectangleShape,
    @Suppress("UNUSED_PARAMETER") blurRadius: Dp = 0.dp,
    content: (@Composable BoxScope.() -> Unit)? = null
) {
    StrongBox(
        modifier = modifier.onCase(shape != RectangleShape) { clip(shape) }
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .drawWithCache {
                    val brush = Brush.linearGradient(
                        colors = colors,
                        start = Offset.Zero,
                        end = Offset(size.width.coerceAtLeast(1f), size.height.coerceAtLeast(1f)),
                    )
                    onDrawWithContent { drawRect(brush) }
                }
        )

        if (content != null) {
            Box(modifier = Modifier.matchParentSize(), content = content)
        }
    }
}