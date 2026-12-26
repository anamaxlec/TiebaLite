package com.huanchengfly.tieba.post.ui.page.photoview

import android.view.View
import android.view.ViewGroup
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FlexibleBottomAppBar
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.derivedMediaQuery
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEach
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.core.layout.WindowSizeClass
import com.github.iielse.imageviewer.core.OverlayCustomizer
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.core.designsystem.component.navigationsuite.HeightSizeClasses
import com.huanchengfly.tieba.post.core.designsystem.component.M3EFloatingPillContainer
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eFloatingContainer
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eCardContainer
import com.huanchengfly.tieba.post.core.ui.component.M3EBackButton
import com.huanchengfly.tieba.post.core.ui.component.M3EPillTag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.navigationBars
import com.huanchengfly.tieba.post.core.designsystem.theme.TiebaLiteTheme
import com.huanchengfly.tieba.post.core.ui.component.ActionItem
import com.huanchengfly.tieba.post.core.ui.layout.isWindowWidthExpanded
import com.huanchengfly.tieba.post.core.ui.modifier.onCase
import com.huanchengfly.tieba.post.core.ui.util.ThemeUtil
import com.huanchengfly.tieba.post.core.ui.util.findActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import com.huanchengfly.tieba.post.core.ui.R as CoreUiR

// Icon, Content Description and OnClick Listener
private typealias ButtonAction = Triple<ImageVector, Int, () -> Unit>

private val PhotoViewItem.isEmptyPostText: Boolean
    get() = author.isNullOrEmpty() && text.isNullOrEmpty()

@Stable
class PhotoViewOverlayCustomizer(
    private val uiStateFlow: StateFlow<PhotoViewUiState>,
    private val onEdit: ((PhotoViewItem) -> Unit)?,
    private val onDownload: (PhotoViewItem) -> Unit,
    private val onShare: (PhotoViewItem) -> Unit,
    private val onOpenThread: ((PhotoViewItem) -> Unit)?,
    private val onBackPressed: () -> Unit,
): OverlayCustomizer {

    private lateinit var coroutineScope: CoroutineScope

    private lateinit var windowInsetsController: WindowInsetsControllerCompat

    private var overlayAlphaAni = Animatable(initialValue = 1f)

    private val hideOverLay by computedStateOf { overlayAlphaAni.value == 0f }

    var currentPage: Int by mutableIntStateOf(0)
        private set

    override fun provideView(parent: ViewGroup): View {
        windowInsetsController = parent.context.findActivity()!!.run {
            WindowCompat.getInsetsController(window, window.decorView)
        }
        return ComposeView(parent.context).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                coroutineScope = rememberCoroutineScope()
                if (hideOverLay) return@setContent

                TiebaLiteTheme(colorSchemeExt = ThemeUtil.colorState.value) {
                    val state by uiStateFlow.collectAsStateWithLifecycle()
                    val photoItem = state.data.getOrNull(currentPage)
                    val actions = remember(photoItem) { buildButtonActions(photoItem) }
                    val useTopAppBarActions by derivedMediaQuery {
                        windowHeight <= WindowSizeClass.HeightSizeClasses.Medium || actions.size < 3
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { alpha = overlayAlphaAni.value },
                    ) {
                        val topBarActions = if (useTopAppBarActions) actions.dropLast(1).take(2) else emptyList()
                        PhotoViewTopAppBar(
                            titleProvider = { "${(photoItem?.overallIndex ?: 0)} / ${state.totalAmount}" },
                            onBackPressed = onBackPressed,
                            actions = topBarActions,
                        )

                        if (photoItem != null) {
                            PhotoFlexibleBottomAppBar(
                                modifier = Modifier.align(Alignment.BottomStart),
                                photoItem = photoItem,
                                actions = actions.drop(topBarActions.size),
                            )
                        }
                    }
                }
            }
        }
    }

    fun onPageSelected(position: Int) {
        currentPage = position
    }

    fun toggleOverlayVisibility() {
        if (overlayAlphaAni.targetValue == 1f) {
            coroutineScope.launch {
                overlayAlphaAni.animateTo(0f)
            }
            windowInsetsController.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            windowInsetsController.show(WindowInsetsCompat.Type.systemBars())
            coroutineScope.launch {
                overlayAlphaAni.animateTo(1f, tween())
            }
        }
    }

    private fun buildButtonActions(item: PhotoViewItem?): List<ButtonAction> {
        return if (item != null) {
            listOfNotNull(
                onEdit?.let {
                    ButtonAction(Icons.Rounded.Edit, R.string.btn_edit, { onEdit(item) })
                },
                ButtonAction(Icons.Rounded.FileDownload, CoreUiR.string.core_ui_btn_download, { onDownload(item) }),
                onOpenThread?.let {
                    ButtonAction(Icons.AutoMirrored.Rounded.OpenInNew, R.string.btn_go_to_floor, { onOpenThread(item) })
                },
                ButtonAction(Icons.Rounded.Share, R.string.title_share_pic, { onShare(item) }),
            )
        } else {
            emptyList()
        }
    }
}

@Composable
private fun PhotoViewTopAppBar(
    titleProvider: () -> String,
    onBackPressed: () -> Unit,
    modifier: Modifier = Modifier,
    actions: List<ButtonAction> = emptyList(),
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        M3EBackButton(
            onClick = onBackPressed,
            modifier = Modifier.align(Alignment.CenterStart),
            containerColor = MaterialTheme.colorScheme.m3eFloatingContainer,
        )

        M3EFloatingPillContainer(
            modifier = Modifier.align(Alignment.Center),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        ) {
            Text(
                text = titleProvider(),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
            )
        }

        if (actions.isNotEmpty()) {
            M3EFloatingPillContainer(
                modifier = Modifier.align(Alignment.CenterEnd),
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
            ) {
                actions.take(2).fastForEach { (icon, titleRes, onClickListener) ->
                    ActionItem(
                        icon = icon,
                        contentDescription = stringResource(titleRes),
                        onClick = onClickListener,
                    )
                }
            }
        }
    }
}

@Composable
private fun PhotoPostText(item: PhotoViewItem?, modifier: Modifier = Modifier) {
    Column(
        modifier = Modifier.fillMaxWidth() then modifier,
    ) {
        if (!item?.author.isNullOrEmpty()) {
            Text(
                text = item.author,
                overflow = TextOverflow.MiddleEllipsis,
                maxLines = 1,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        if (!item?.text.isNullOrEmpty()) {
            Text(
                text = item.text,
                modifier = Modifier.padding(top = 6.dp),
                overflow = TextOverflow.Ellipsis,
                maxLines = 3,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun PhotoFlexibleBottomAppBar(
    photoItem: PhotoViewItem,
    modifier: Modifier = Modifier,
    actions: List<ButtonAction> = emptyList(),
) {
    val onOpenThreadItem = actions.firstOrNull { it.second == R.string.btn_go_to_floor }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (!photoItem.isEmptyPostText) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(com.huanchengfly.tieba.post.core.designsystem.theme.M3ERadius.Card),
                color = MaterialTheme.colorScheme.m3eCardContainer,
            ) {
                PhotoPostText(modifier = Modifier.padding(14.dp).animateContentSize(), item = photoItem)
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (actions.isNotEmpty()) {
                M3EFloatingPillContainer {
                    actions.forEach { (icon, titleRes, onClickListener) ->
                        ActionItem(
                            icon = icon,
                            contentDescription = stringResource(titleRes),
                            onClick = onClickListener,
                        )
                    }
                }
            }

            if (onOpenThreadItem != null) {
                M3EPillTag(
                    text = stringResource(id = R.string.btn_go_to_floor),
                    leadingIcon = Icons.AutoMirrored.Rounded.OpenInNew,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    onClick = onOpenThreadItem.third,
                    modifier = Modifier.padding(vertical = 4.dp),
                )
            }
        }
    }
}
