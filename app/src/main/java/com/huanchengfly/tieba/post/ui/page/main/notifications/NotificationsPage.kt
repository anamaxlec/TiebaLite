package com.huanchengfly.tieba.post.ui.page.main.notifications

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.text.font.FontWeight
import com.huanchengfly.tieba.post.core.ui.component.M3EConnectedButtonGroup
import com.huanchengfly.tieba.post.core.ui.component.M3EConnectedOption
import com.huanchengfly.tieba.post.core.ui.component.M3EBackButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.core.designsystem.component.navigationsuite.LocalNavSuiteScaffoldState
import com.huanchengfly.tieba.post.core.designsystem.theme.m3ePageCanvas
import com.huanchengfly.tieba.post.utils.LocalAccount
import com.huanchengfly.tieba.post.core.designsystem.component.navigationsuite.TbNavigationSuiteType.Companion.isFloatingNavigationBar
import com.huanchengfly.tieba.post.core.designsystem.component.navigationsuite.TbNavigationSuiteType.Companion.isNavigationBar
import com.huanchengfly.tieba.post.core.ui.component.ActionItem
import com.huanchengfly.tieba.post.core.ui.layout.isWindowHeightCompact
import com.huanchengfly.tieba.post.ui.page.Destination
import com.huanchengfly.tieba.post.ui.page.main.MainDestination
import com.huanchengfly.tieba.post.ui.page.main.OnMainNavigationScrollTopEvent
import com.huanchengfly.tieba.post.ui.page.main.bottomNavigationPlaceholder
import com.huanchengfly.tieba.post.ui.page.main.notifications.likes.ReceivedLikesListPage
import com.huanchengfly.tieba.post.ui.page.main.notifications.list.NotificationsListPage
import com.huanchengfly.tieba.post.core.data.model.NotificationsType
import com.huanchengfly.tieba.post.ui.widgets.compose.BlurNavigationBarPlaceHolder
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.TopAppBarPaged
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberPagerListStates
import kotlinx.coroutines.launch

private enum class Type(@StringRes val titleRes: Int) {
    ReplyMe(R.string.messages_tab_replies),
    AtMe(R.string.messages_tab_mentions),
    LikeMe(R.string.messages_tab_likes)
}

@Composable
fun NotificationsPage(
    initialPage: NotificationsType = NotificationsType.ReplyMe,
    fromHome: Boolean = false,
    onBack: () -> Unit = {},
    onNavigate: (NavKey) -> Unit = {},
) {
    val loggedIn = LocalAccount.current != null
    val pages = Type.entries
    val pagerState = rememberPagerState(initialPage = initialPage.ordinal, pageCount = { pages.size })
    val listStates = rememberPagerListStates(pages.size)
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    val coroutineScope = rememberCoroutineScope()

    OnMainNavigationScrollTopEvent<MainDestination.Notification>(
        coroutineScope = coroutineScope,
        topAppBarState = scrollBehavior.state,
        scrollableState = { listStates.getOrNull(pagerState.currentPage) }
    )

    MyScaffold(
        useMD2Layout = true,
        backgroundColor = MaterialTheme.colorScheme.m3ePageCanvas,
        topBar = {
            NotificationsToolBar(
                onBack = onBack,
                loggedIn = loggedIn,
                onSearchClicked = {
                    onNavigate(Destination.Search)
                },
                pagerState = pagerState,
                fromHome = fromHome,
                scrollBehavior = scrollBehavior,
                canScrollBackward = {
                    listStates[pagerState.currentPage].canScrollBackward
                }
            )
        },
        bottomBar = if (fromHome) bottomNavigationPlaceholder else BlurNavigationBarPlaceHolder,
        bottomBarAtop = fromHome && LocalNavSuiteScaffoldState.current.layoutType.isFloatingNavigationBar,
    ) { contentPadding ->
        if (!loggedIn) {
            // Never instantiate NotificationsListViewModel / ReceivedLikesViewModel (which load
            // authenticated APIs on init) when logged out: render a clean M3E login prompt instead.
            GuestLoginPrompt(
                contentPadding = contentPadding,
                onLoginClicked = { onNavigate(Destination.Login) },
            )
            return@MyScaffold
        }

        HorizontalPager(
            state = pagerState,
            key = { pages[it] },
            beyondViewportPageCount = 0,
        ) {
            when (pages[it]) {
                Type.ReplyMe,

                Type.AtMe -> NotificationsListPage(
                    modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
                    type = NotificationsType.entries[it],
                    onNavigate = onNavigate,
                    listState = listStates[pagerState.currentPage],
                    contentPadding = contentPadding
                )

                Type.LikeMe -> ReceivedLikesListPage(
                    modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
                    onNavigate = onNavigate,
                    listState = listStates[pagerState.currentPage],
                    contentPadding = contentPadding
                )
            }
        }
    }
}

/** Tab row for main screen */
@Composable
private fun MainTabRow(
    modifier: Modifier = Modifier,
    pagerState: PagerState,
    fillWidth: Boolean = true,
) {
    val coroutineScope = rememberCoroutineScope()
    M3EConnectedButtonGroup(
        options = Type.entries.map { type ->
            M3EConnectedOption(value = type, label = stringResource(type.titleRes))
        },
        selectedValue = Type.entries.getOrElse(pagerState.currentPage) { Type.ReplyMe },
        onSelect = { target ->
            val index = Type.entries.indexOf(target)
            if (index >= 0 && index != pagerState.currentPage) {
                coroutineScope.launch { pagerState.animateScrollToPage(index) }
            }
        },
        modifier = modifier.fillMaxWidth(),
        fillWidth = fillWidth,
    )
}

@Composable
private fun NotificationsToolBar(
    onBack: () -> Unit,
    loggedIn: Boolean,
    onSearchClicked: () -> Unit,
    pagerState: PagerState,
    fromHome: Boolean,
    scrollBehavior: TopAppBarScrollBehavior?,
    canScrollBackward: () -> Boolean,
) {
    if (fromHome) {
        val navigationSuiteType = LocalNavSuiteScaffoldState.current.layoutType
        val compactTopAppBar = navigationSuiteType.isNavigationBar || isWindowHeightCompact()
        TopAppBarPaged(
            title = {
                if (!loggedIn) {
                    Text(
                        text = stringResource(R.string.title_notifications),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                } else if (compactTopAppBar) {
                    MainTabRow(
                        modifier = Modifier.padding(end = 8.dp),
                        pagerState = pagerState,
                    )
                } else {
                    Text(
                        text = stringResource(R.string.title_notifications),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            },
            actions = {},
            scrollBehavior = scrollBehavior,
            canScrollBackward = canScrollBackward,
        ) {
            if (loggedIn && !compactTopAppBar) {
                MainTabRow(
                    modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 8.dp),
                    pagerState = pagerState,
                )
            }
        }
    } else {
        TopAppBarPaged(
            title = { Text(text = stringResource(R.string.title_notifications)) },
            titleHorizontalAlignment = Alignment.CenterHorizontally,
            navigationIcon = {
                M3EBackButton(onClick = onBack, modifier = Modifier.padding(start = 8.dp))
            },
            actions = {},
            scrollBehavior = scrollBehavior,
            canScrollBackward = canScrollBackward,
        ) {
            MainTabRow(
                modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 8.dp),
                pagerState = pagerState,
            )
        }
    }
}


/**
 * Clean Material 3 Expressive guest state for the always-visible "消息" tab when logged out:
 * opaque tonal container icon, two-line hint, single filled login action. Zero network side-effects.
 */
@Composable
private fun GuestLoginPrompt(
    contentPadding: PaddingValues,
    onLoginClicked: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.m3ePageCanvas,
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp, alignment = Alignment.CenterVertically),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(72.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Notifications,
                        contentDescription = null,
                        modifier = Modifier.size(34.dp),
                    )
                }
            }
            Text(
                text = stringResource(R.string.title_not_logged_in),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.message_not_logged_in),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = onLoginClicked,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 28.dp, vertical = 10.dp),
            ) {
                Text(text = stringResource(R.string.button_login))
            }
        }
    }
}
