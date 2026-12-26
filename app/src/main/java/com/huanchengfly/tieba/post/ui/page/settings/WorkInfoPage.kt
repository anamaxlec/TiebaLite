package com.huanchengfly.tieba.post.ui.page.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.core.designsystem.component.M3EGroupedCard
import com.huanchengfly.tieba.post.core.designsystem.component.M3EGroupedColumn
import com.huanchengfly.tieba.post.core.designsystem.component.M3EGroupedSection
import com.huanchengfly.tieba.post.core.designsystem.theme.M3EGroupPosition
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ESpacing
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eGroupedItemContainer
import com.huanchengfly.tieba.post.core.ui.component.M3EConnectedButtonGroup
import com.huanchengfly.tieba.post.core.ui.component.M3EConnectedOption
import com.huanchengfly.tieba.post.core.ui.component.M3ETopAppBar
import com.huanchengfly.tieba.post.core.ui.component.m3eScreenContentPadding
import com.huanchengfly.tieba.post.core.ui.modifier.onNotNull
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.StrongBox
import com.huanchengfly.tieba.post.workers.NewMessageWorker
import com.huanchengfly.tieba.post.workers.OKSignWorker
import kotlinx.coroutines.launch

@Composable
fun WorkInfoPage(
    viewModel: WorkInfoViewModel = hiltViewModel(),
    onBack: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()

    val workers = remember {
        listOf(OKSignWorker.TAG, NewMessageWorker.TAG)
    }
    val pagerState = rememberPagerState { workers.size }

    MyScaffold(
        topBar = {
            M3ETopAppBar(
                title = stringResource(R.string.title_settings_worker),
                onBack = onBack,
            )
        },
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
        ) {
            M3EConnectedButtonGroup(
                options = workers.map { tag -> M3EConnectedOption(value = tag, label = tag) },
                selectedValue = workers[pagerState.currentPage],
                onSelect = { tag ->
                    val index = workers.indexOf(tag)
                    if (index >= 0) {
                        coroutineScope.launch { pagerState.animateScrollToPage(index) }
                    }
                },
                modifier = Modifier.padding(horizontal = M3ESpacing.ScreenHorizontal, vertical = M3ESpacing.Sm),
                fillWidth = true,
            )

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                beyondViewportPageCount = 1,
                verticalAlignment = Alignment.Top,
                userScrollEnabled = false
            ) { i ->
                val contentModifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = M3ESpacing.ScreenHorizontal)
                    .padding(top = M3ESpacing.Sm, bottom = M3ESpacing.Xxl)

                when (workers[i]) {
                    OKSignWorker.TAG -> OkSignWorkerContent(modifier = contentModifier, viewModel)

                    NewMessageWorker.TAG -> NewMessageWorkerContent(modifier = contentModifier, viewModel)
                }
            }
        }
    }
}

@Composable
private fun OkSignWorkerContent(modifier: Modifier = Modifier, vm: WorkInfoViewModel) {
    val periodic by vm.oKSignPeriodic.collectAsState()
    val expedited by vm.oKSignExpedited.collectAsState()

    WorkInfoSection(
        modifier = modifier,
        items = listOf(
            WorkInfoEntry(title = "Periodic", data = periodic, icon = Icons.Rounded.Schedule),
            WorkInfoEntry(title = "Expedited", data = expedited, icon = Icons.Rounded.Timer),
        ),
    )
}

@Composable
private fun NewMessageWorkerContent(modifier: Modifier = Modifier, vm: WorkInfoViewModel) {
    val periodic by vm.newMessagePeriodic.collectAsState()
    val oneShot by vm.newMessageOneShot.collectAsState()

    WorkInfoSection(
        modifier = modifier,
        items = listOf(
            WorkInfoEntry(title = "Periodic", data = periodic, icon = Icons.Rounded.Schedule),
            WorkInfoEntry(title = "OneShot", data = oneShot, icon = Icons.Rounded.Timer),
        ),
    )
}

private data class WorkInfoEntry(
    val title: String,
    val data: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
)

@Composable
private fun WorkInfoSection(
    modifier: Modifier = Modifier,
    items: List<WorkInfoEntry>,
) {
    M3EGroupedSection(modifier = modifier, title = "WorkManager") {
        items.forEachIndexed { index, entry ->
            WorkInfoItem(
                position = M3EGroupPosition.of(index = index, count = items.size),
                entry = entry,
            )
        }
    }
}

@Composable
private fun WorkInfoItem(
    position: M3EGroupPosition,
    entry: WorkInfoEntry,
) {
    var collapse by remember { mutableStateOf(false) }

    M3EGroupedCard(
        position = position,
        containerColor = MaterialTheme.colorScheme.m3eGroupedItemContainer,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            horizontal = M3ESpacing.CardPadding,
            vertical = M3ESpacing.Sm,
        ),
    ) {
        StrongBox(
            modifier = Modifier.fillMaxWidth(),
        ) {
            val rotate by animateFloatAsState(targetValue = if (collapse) 180f else 0f)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = entry.icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(end = M3ESpacing.Md),
                )
                Text(
                    text = entry.title,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )

                if (entry.data.length > 20) {
                    IconButton(onClick = { collapse = !collapse }) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowUp,
                            contentDescription = null,
                            modifier = Modifier.graphicsLayer { rotationZ = rotate }
                        )
                    }
                }
            }
        }

        AnimatedVisibility(visible = !collapse) {
            SelectionContainer {
                Text(
                    text = entry.data,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = M3ESpacing.Xs)
                        .onNotNull(entry.data) { horizontalScroll(rememberScrollState()) },
                    softWrap = false,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
