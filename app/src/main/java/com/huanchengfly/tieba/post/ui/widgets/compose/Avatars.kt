package com.huanchengfly.tieba.post.ui.widgets.compose

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.BitmapImage
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import coil3.memory.MemoryCache
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.request.error
import com.huanchengfly.tieba.post.core.ui.animation.LocalHeroTransitionCoordinator

object Sizes {
    val Tiny = 24.dp
    val Small = 36.dp
    val Medium = 48.dp
    val Large = 56.dp
}

@NonRestartableComposable
@Composable
fun AvatarPlaceholder(size: Dp, modifier: Modifier = Modifier)  {
    Box(
        modifier = modifier
            .size(size)
            .placeholder(shape = CircleShape)
    )
}

@Composable
fun Avatar(
    data: String?,
    size: Dp,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    shape: Shape = CircleShape,
    placeholderMemoryCacheKey: MemoryCache.Key? = null,
) {
    if (!data.isNullOrEmpty()) {
        Avatar(
            data = data,
            modifier = modifier.size(size),
            contentDescription = contentDescription,
            shape = shape,
            placeholderMemoryCacheKey = placeholderMemoryCacheKey,
        )
    } else {
        Avatar(data = DefaultErrorResource, size, modifier, contentDescription, shape)
    }
}

@Composable
fun Avatar(
    data: Any?,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    shape: Shape = CircleShape,
    placeholderMemoryCacheKey: MemoryCache.Key? = null,
) {
    val context = LocalContext.current
    val coordinator = LocalHeroTransitionCoordinator.current
    val urlKey = data as? String
    val resolvedPlaceholderKey = remember(placeholderMemoryCacheKey, urlKey, coordinator) {
        placeholderMemoryCacheKey ?: coordinator?.lookupAvatarCacheKey(urlKey)
    }
    val model = remember(context, data, resolvedPlaceholderKey) {
        ImageRequest.Builder(context)
            .data(data)
            .apply {
                if (resolvedPlaceholderKey != null) {
                    placeholderMemoryCacheKey(resolvedPlaceholderKey)
                    // Override ImageLoader global crossfade(true) so cached avatars swap in 0ms
                    // without flashing grey during ThreadPreview -> PostCard handoff or Hero flights.
                    crossfade(false)
                }
            }
            .error(DefaultErrorResource)
            .build()
    }
    val placeholderPainter = remember(context, resolvedPlaceholderKey) {
        resolvedPlaceholderKey?.let { key ->
            val cached = SingletonImageLoader.get(context).memoryCache?.get(key)?.image
            (cached as? BitmapImage)?.bitmap
                ?.takeIf { !it.isRecycled }
                ?.asImageBitmap()
                ?.let(::BitmapPainter)
        }
    } ?: if (resolvedPlaceholderKey == null) {
        ColorPainter(MaterialTheme.colorScheme.surfaceContainerHigh)
    } else {
        null
    }
    Box(modifier = modifier.clip(shape)) {
        AsyncImage(
            model = model,
            contentDescription = contentDescription,
            placeholder = placeholderPainter,
            onSuccess = { state ->
                if (!urlKey.isNullOrEmpty()) {
                    coordinator?.recordAvatarCacheKey(urlKey, state.result.memoryCacheKey)
                }
            },
            modifier = Modifier.matchParentSize(),
            contentScale = ContentScale.Crop,
        )
    }
}

@Composable
@NonRestartableComposable
fun Avatar(
    @DrawableRes data: Int,
    size: Dp,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    shape: Shape = CircleShape
) = Image(
    painter = painterResource(id = data),
    contentDescription = contentDescription,
    modifier = modifier
        .size(size)
        .clip(shape = shape),
    contentScale = ContentScale.Crop
)
