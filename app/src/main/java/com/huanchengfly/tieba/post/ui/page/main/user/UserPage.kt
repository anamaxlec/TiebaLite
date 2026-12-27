package com.huanchengfly.tieba.post.ui.page.main.user

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.derivedMediaQuery
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.core.designsystem.component.M3EGroupedSection
import com.huanchengfly.tieba.post.core.designsystem.component.M3ESegmentedItem
import com.huanchengfly.tieba.post.core.designsystem.component.navigationsuite.LocalNavSuiteScaffoldState
import com.huanchengfly.tieba.post.core.designsystem.component.navigationsuite.TbNavigationSuiteType.Companion.isFloatingNavigationBar
import com.huanchengfly.tieba.post.core.designsystem.theme.BebasFamily
import com.huanchengfly.tieba.post.core.designsystem.theme.M3EGroupPosition
import com.huanchengfly.tieba.post.core.designsystem.theme.M3EMetrics
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ERadius
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ESpacing
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eCardContainer
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eGroupedItemContainer
import com.huanchengfly.tieba.post.core.designsystem.theme.m3ePageCanvas
import com.huanchengfly.tieba.post.core.designsystem.util.isDarkScheme
import com.huanchengfly.tieba.post.core.designsystem.util.isTranslucent
import com.huanchengfly.tieba.post.core.navigation.Navigator
import com.huanchengfly.tieba.post.core.ui.component.M3EStatItem
import com.huanchengfly.tieba.post.core.ui.component.M3EStatPillBar
import com.huanchengfly.tieba.post.core.ui.component.M3ESwitch
import com.huanchengfly.tieba.post.core.ui.modifier.onCase
import com.huanchengfly.tieba.post.core.ui.modifier.onNotNull
import com.huanchengfly.tieba.post.core.ui.util.ThemeUtil
import com.huanchengfly.tieba.post.ui.page.Destination
import com.huanchengfly.tieba.post.ui.page.main.bottomNavigationPlaceholder
import com.huanchengfly.tieba.post.ui.page.settings.SettingsDestination
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.LocalHazeState
import com.huanchengfly.tieba.post.ui.widgets.compose.LocalSnackbarHostState
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.PullToRefreshBox
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.SwipeToDismissSnackbarHost
import com.huanchengfly.tieba.post.ui.widgets.compose.containerWidthFraction
import com.huanchengfly.tieba.post.ui.widgets.compose.hazeSource
import com.huanchengfly.tieba.post.ui.widgets.compose.placeholder
import com.huanchengfly.tieba.post.ui.widgets.compose.preference.PreferenceIconTone
import com.huanchengfly.tieba.post.ui.widgets.compose.preference.PreferenceLeadingIcon
import com.huanchengfly.tieba.post.utils.LocalAccount
import com.huanchengfly.tieba.post.utils.StringUtil
import kotlinx.coroutines.launch

@Composable
private fun StatCardPlaceholder(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .height(76.dp)
            .fillMaxWidth()
            .placeholder(shape = RoundedCornerShape(M3ERadius.GroupOuter)),
    )
}

/**
 * User status card. Public signature kept for AppThemePage preview usage.
 */
@Composable
fun StatCard(
    posts: String?,
    fans: String?,
    concerned: String?,
    modifier: Modifier = Modifier,
    onStatClicked: (Int) -> Unit = {},
) {
    M3EStatPillBar(
        stats = listOf(
            M3EStatItem(
                value = posts ?: "0",
                label = stringResource(R.string.text_stat_posts),
                onClick = { onStatClicked(R.string.text_stat_posts) },
            ),
            M3EStatItem(
                value = fans ?: "0",
                label = stringResource(R.string.text_stat_fans),
                onClick = { onStatClicked(R.string.text_stat_fans) },
            ),
            M3EStatItem(
                value = concerned ?: "0",
                label = stringResource(R.string.text_stat_follow),
                onClick = { onStatClicked(R.string.text_stat_follow) },
            ),
        ),
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.m3eGroupedItemContainer,
    )
}

@Composable
private fun InfoCardPlaceHolder(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "",
                fontSize = 20.sp,
                modifier = Modifier
                    .fillMaxWidth(0.6f)
                    .placeholder(),
            )
            Text(
                text = "",
                fontSize = 12.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .placeholder(),
            )
        }
        Spacer(modifier = Modifier.width(16.dp))
        Box(
            modifier = Modifier
                .size(Sizes.Large)
                .placeholder(shape = CircleShape),
        )
    }
}

@Composable
private fun InfoCard(
    modifier: Modifier = Modifier,
    userName: String = "",
    userIntro: String? = null,
    avatar: String? = null,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (avatar != null) {
            Avatar(
                data = avatar,
                size = 72.dp,
                contentDescription = stringResource(id = R.string.desc_user_avatar),
            )
            Spacer(modifier = Modifier.width(M3ESpacing.Lg))
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(M3ESpacing.Xs),
        ) {
            Text(
                text = userName,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = userIntro ?: stringResource(id = R.string.tip_no_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
            )
        }
    }
}

@Composable
private fun LoginTipCard(modifier: Modifier = Modifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(
            modifier = Modifier.weight(1f),
            text = stringResource(id = R.string.tip_login),
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(modifier = Modifier.width(16.dp))
        Icon(
            imageVector = Icons.Rounded.AccountCircle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .size(56.dp)
                .background(color = MaterialTheme.colorScheme.primaryContainer, CircleShape)
                .padding(12.dp),
        )
    }
}

@Composable
fun UserPage(viewModel: UserViewModel = hiltViewModel(), navigator: Navigator) {
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val hazeState = LocalHazeState.current
    val isWindowWidthExpanded by derivedMediaQuery { windowWidth.value >= 800 }
    val navigationSuiteType = LocalNavSuiteScaffoldState.current.layoutType
    val isFloatingNav = navigationSuiteType.isFloatingNavigationBar

    MyScaffold(
        modifier = Modifier
            .onNotNull(hazeState) { hazeSource(state = it.state) },
        useMD2Layout = true,
        backgroundColor = MaterialTheme.colorScheme.m3ePageCanvas,
        snackbarHost = {
            SwipeToDismissSnackbarHost(
                hostState = LocalSnackbarHostState.current,
                modifier = Modifier.padding(
                    bottom = com.huanchengfly.tieba.post.core.designsystem.component.rememberFloatingSnackbarBottomOffset(),
                ),
            )
        },
        bottomBar = bottomNavigationPlaceholder,
        bottomBarAtop = isFloatingNav,
    ) { contentPaddings ->
        val account = LocalAccount.current

        PullToRefreshBox(
            modifier = Modifier.fillMaxSize(),
            isRefreshing = isLoading,
            onRefresh = viewModel::onRefresh,
            contentPadding = contentPaddings,
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth(containerWidthFraction().value)
                        .fillMaxHeight()
                        .onCase(!isWindowWidthExpanded) { verticalScroll(state = rememberScrollState()) }
                        .padding(contentPaddings)
                        .padding(horizontal = M3ESpacing.ScreenHorizontal, vertical = M3ESpacing.Md),
                    verticalArrangement = Arrangement.spacedBy(M3ESpacing.SectionGap),
                ) {
                    if (account != null) {
                        // Personal header hero card with banner, overlapping avatar & stats card
                        Surface(
                            onClick = { navigator.navigate(Destination.UserProfile(uid = account.uid)) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(M3ERadius.GroupOuter),
                            color = MaterialTheme.colorScheme.m3eCardContainer,
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(96.dp)
                                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(88.dp)
                                            .offset(x = 20.dp, y = (-20).dp)
                                            .background(
                                                MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f),
                                                CircleShape,
                                            ),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(start = 36.dp)
                                            .offset(y = 36.dp),
                                    ) {
                                        Avatar(
                                            data = remember(account.portrait) { StringUtil.getAvatarUrl(account.portrait) },
                                            size = 72.dp,
                                            contentDescription = stringResource(id = R.string.desc_user_avatar),
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier.padding(
                                        start = M3ESpacing.Lg,
                                        end = M3ESpacing.Lg,
                                        top = 44.dp,
                                        bottom = M3ESpacing.Lg,
                                    ),
                                ) {
                                    Text(
                                        text = account.nickname ?: account.name,
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = account.intro?.takeUnless { it.isEmpty() }
                                            ?: stringResource(id = R.string.tip_no_intro),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        account.run {
                            M3EStatPillBar(
                                stats = listOf(
                                    M3EStatItem(posts, stringResource(R.string.text_stat_posts)) {
                                        navigator.navigate(Destination.UserPosts(uid))
                                    },
                                    M3EStatItem(fans, stringResource(R.string.text_stat_fans)) {
                                        navigator.navigate(Destination.UserFans(uid))
                                    },
                                    M3EStatItem(concerned, stringResource(R.string.text_stat_follow)) {
                                        navigator.navigate(Destination.UserFollowList(uid))
                                    },
                                ),
                            )
                        }
                    } else if (isLoading) {
                        Surface(
                            shape = RoundedCornerShape(M3ERadius.GroupOuter),
                            color = MaterialTheme.colorScheme.m3eCardContainer,
                        ) {
                            InfoCardPlaceHolder(modifier = Modifier.padding(M3ESpacing.Lg))
                        }
                        StatCardPlaceholder()
                    } else {
                        M3EGroupedSection {
                            Surface(
                                shape = RoundedCornerShape(M3ERadius.GroupOuter),
                                color = MaterialTheme.colorScheme.m3eCardContainer,
                            ) {
                                LoginTipCard(modifier = Modifier.padding(M3ESpacing.Lg))
                            }
                        }
                    }

                    UserMenu(
                        onThreadStoreClicked = { navigator.navigate(Destination.ThreadStore) }.takeIf { account != null },
                        onHistoryClicked = {
                            navigator.navigate(Destination.History)
                        },
                        onThemeClicked = { navigator.navigate(Destination.AppTheme) },
                        onServiceCenterClicked = {
                            navigator.navigate(Destination.WebView(viewModel.getUegServiceCenterUrl()))
                        }.takeIf { account != null },
                        onSettingsClicked = { navigator.navigate(SettingsDestination.Settings) },
                        onAboutClicked = { navigator.navigate(SettingsDestination.About) },
                        onNavigateUiSettings = {
                            navigator.navigate(SettingsDestination.UI)
                        },
                    )
                    Spacer(modifier = Modifier.height(M3ESpacing.Lg))
                }
            }
        }
    }
}

@Composable
private fun UserMenu(
    modifier: Modifier = Modifier,
    onThreadStoreClicked: (() -> Unit)? = null,
    onHistoryClicked: () -> Unit,
    onThemeClicked: () -> Unit,
    onServiceCenterClicked: (() -> Unit)? = null,
    onSettingsClicked: () -> Unit,
    onAboutClicked: () -> Unit,
    onNavigateUiSettings: () -> Unit,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val colorScheme = MaterialTheme.colorScheme

    M3EGroupedSection(modifier = modifier) {
        val generalItems = buildList {
            if (onThreadStoreClicked != null) add("store")
            add("history")
            add("theme")
            if (onServiceCenterClicked != null) add("service")
        }
        generalItems.forEachIndexed { index, key ->
            val pos = M3EGroupPosition.of(index = index, count = generalItems.size)
            when (key) {
                "store" -> M3ESegmentedItem(
                    position = pos,
                    headlineContent = { Text(stringResource(id = R.string.title_my_collect)) },
                    leadingContent = {
                        PreferenceLeadingIcon(
                            imageVector = ImageVector.vectorResource(id = R.drawable.ic_favorite),
                            tone = PreferenceIconTone.Primary,
                        )
                    },
                    onClick = onThreadStoreClicked,
                )

                "history" -> M3ESegmentedItem(
                    position = pos,
                    headlineContent = { Text(stringResource(id = R.string.title_history)) },
                    leadingContent = {
                        PreferenceLeadingIcon(
                            imageVector = ImageVector.vectorResource(id = R.drawable.ic_outline_watch_later_24),
                            tone = PreferenceIconTone.Secondary,
                        )
                    },
                    onClick = onHistoryClicked,
                )

                "theme" -> {
                    val snackbarHostState = LocalSnackbarHostState.current
                    val isDarkMode = colorScheme.isDarkScheme
                    val switchEnabled by remember {
                        computedStateOf { snackbarHostState.currentSnackbarData == null }
                    }
                    M3ESegmentedItem(
                        position = pos,
                        headlineContent = { Text(stringResource(id = R.string.title_theme)) },
                        supportingContent = { Text(stringResource(id = R.string.my_info_night), fontSize = 12.sp) },
                        leadingContent = {
                            PreferenceLeadingIcon(
                                imageVector = ImageVector.vectorResource(id = R.drawable.ic_brush_24),
                                tone = PreferenceIconTone.Tertiary,
                            )
                        },
                        trailingContent = {
                            M3ESwitch(
                                checked = isDarkMode,
                                enabled = switchEnabled && !colorScheme.isTranslucent,
                                onCheckedChange = { checked ->
                                    ThemeUtil.overrideDarkMode(darkMode = checked)
                                    coroutineScope.launch {
                                        val result = snackbarHostState.showSnackbar(
                                            message = context.getString(R.string.message_find_tip),
                                            actionLabel = context.getString(R.string.title_settings_night_mode),
                                            duration = SnackbarDuration.Short,
                                        )
                                        if (result == SnackbarResult.ActionPerformed) {
                                            onNavigateUiSettings()
                                        }
                                    }
                                },
                            )
                        },
                        onClick = onThemeClicked,
                    )
                }

                "service" -> M3ESegmentedItem(
                    position = pos,
                    headlineContent = { Text(stringResource(id = R.string.my_info_service_center)) },
                    leadingContent = {
                        PreferenceLeadingIcon(
                            imageVector = ImageVector.vectorResource(id = R.drawable.ic_help_outline_black_24),
                            tone = PreferenceIconTone.Secondary,
                        )
                    },
                    onClick = onServiceCenterClicked,
                )
            }
        }
    }

    M3EGroupedSection(modifier = modifier.padding(top = M3ESpacing.Sm)) {
        M3ESegmentedItem(
            position = M3EGroupPosition.Top,
            headlineContent = { Text(stringResource(id = R.string.title_settings)) },
            leadingContent = {
                PreferenceLeadingIcon(
                    imageVector = ImageVector.vectorResource(id = R.drawable.ic_settings_24),
                    tone = PreferenceIconTone.Primary,
                )
            },
            onClick = onSettingsClicked,
        )
        M3ESegmentedItem(
            position = M3EGroupPosition.Bottom,
            headlineContent = { Text(stringResource(id = R.string.my_info_about)) },
            leadingContent = {
                PreferenceLeadingIcon(
                    imageVector = ImageVector.vectorResource(id = R.drawable.ic_info_black_24),
                    tone = PreferenceIconTone.Tertiary,
                )
            },
            onClick = onAboutClicked,
        )
    }
}
