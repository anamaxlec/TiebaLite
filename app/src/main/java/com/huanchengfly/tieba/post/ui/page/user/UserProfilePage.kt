package com.huanchengfly.tieba.post.ui.page.user

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.layout.layout
import kotlin.math.roundToInt
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.mediaQuery
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEachIndexed
import androidx.compose.ui.util.lerp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.window.core.layout.WindowSizeClass
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.transformations
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.CommonUiEvent
import com.huanchengfly.tieba.post.arch.collectUiEventWithLifecycle
import com.huanchengfly.tieba.post.core.database.model.UserProfile
import com.huanchengfly.tieba.post.core.designsystem.component.navigationsuite.HeightSizeClasses
import com.huanchengfly.tieba.post.core.designsystem.component.navigationsuite.WidthSizeClasses
import com.huanchengfly.tieba.post.core.designsystem.component.M3EGroupedSection
import com.huanchengfly.tieba.post.core.designsystem.component.M3ESegmentedSwitchItem
import com.huanchengfly.tieba.post.core.designsystem.theme.M3EGroupPosition
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ESpacing
import com.huanchengfly.tieba.post.core.designsystem.theme.TiebaLiteTheme
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eGroupedItemContainer
import com.huanchengfly.tieba.post.core.designsystem.theme.m3ePageCanvas
import com.huanchengfly.tieba.post.core.navigation.Navigator
import com.huanchengfly.tieba.post.core.ui.FloatProducer
import com.huanchengfly.tieba.post.core.ui.animation.LocalSharedTransitionScope
import com.huanchengfly.tieba.post.core.ui.animation.animateEnterExit
import com.huanchengfly.tieba.post.core.ui.component.Chip
import com.huanchengfly.tieba.post.core.ui.component.M3ECircularWavyProgress
import com.huanchengfly.tieba.post.core.ui.component.M3EConnectedButtonGroup
import com.huanchengfly.tieba.post.core.ui.component.M3EConnectedOption
import com.huanchengfly.tieba.post.core.ui.component.M3EPillTag
import com.huanchengfly.tieba.post.core.ui.component.M3EStatItem
import com.huanchengfly.tieba.post.core.ui.component.M3EStatPillBar
import com.huanchengfly.tieba.post.core.ui.component.PositiveButton
import com.huanchengfly.tieba.post.core.ui.layout.isWindowHeightCompact
import com.huanchengfly.tieba.post.core.ui.layout.isWindowWidthCompact
import com.huanchengfly.tieba.post.core.ui.layout.isWindowWidthExpanded
import com.huanchengfly.tieba.post.core.ui.modifier.block
import com.huanchengfly.tieba.post.core.ui.modifier.clickableNoIndication
import com.huanchengfly.tieba.post.core.ui.modifier.onCase
import com.huanchengfly.tieba.post.core.ui.modifier.onNotNull
import com.huanchengfly.tieba.post.core.ui.modifier.withNonNull
import com.huanchengfly.tieba.post.ui.models.user.PermissionList
import com.huanchengfly.tieba.post.ui.page.Destination
import com.huanchengfly.tieba.post.ui.page.photoview.PhotoViewActivity
import com.huanchengfly.tieba.post.ui.page.user.UserProfileViewModel.Companion.UserProfileVmFactory
import com.huanchengfly.tieba.post.ui.page.user.likeforum.UserLikeForumPage
import com.huanchengfly.tieba.post.ui.page.user.post.UserPostList
import com.huanchengfly.tieba.post.ui.page.user.thread.UserThreadPage
import com.huanchengfly.tieba.post.ui.widgets.compose.AlertDialog
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.BackNavigationIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.ClickMenu
import com.huanchengfly.tieba.post.ui.widgets.compose.CollapsingAvatarTopAppBar
import com.huanchengfly.tieba.post.ui.widgets.compose.Dialog
import com.huanchengfly.tieba.post.ui.widgets.compose.DialogNegativeButton
import com.huanchengfly.tieba.post.ui.widgets.compose.DialogState
import com.huanchengfly.tieba.post.ui.widgets.compose.FancyAnimatedIndicatorWithModifier
import com.huanchengfly.tieba.post.ui.widgets.compose.MoreMenuItem
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.Switch
import com.huanchengfly.tieba.post.ui.widgets.compose.TipScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.dialogs.AnyPopDialogProperties
import com.huanchengfly.tieba.post.ui.widgets.compose.dialogs.DirectionState
import com.huanchengfly.tieba.post.ui.widgets.compose.placeholder
import com.huanchengfly.tieba.post.ui.widgets.compose.preference.SegmentedPreference
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberPagerListStates
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberSnackbarHostState
import com.huanchengfly.tieba.post.ui.widgets.compose.states.DefaultLoadingScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreenScope
import com.huanchengfly.tieba.post.utils.ColorUtils
import com.huanchengfly.tieba.post.utils.LocalAccount
import com.huanchengfly.tieba.post.utils.StringUtil
import com.huanchengfly.tieba.post.utils.StringUtil.getShortNumString
import com.huanchengfly.tieba.post.utils.TiebaUtil
import kotlinx.coroutines.launch
import kotlin.math.abs

private enum class Tab(val titleRes: Int) {
    THREADS(R.string.title_profile_threads),

    POSTS(R.string.title_profile_posts),

    FORUMS(R.string.title_profile_forums);

    fun formatTitle(number: Int, context: Context): String {
        return context.getString(titleRes, if (number > 0) number.getShortNumString() else " ")
    }
}

private typealias TabWithTitle = Pair<Tab, String>

/** The default size of an avatar in [UserProfileDetail] */
private val AvatarLandscapeSize: Dp
    @Composable @ReadOnlyComposable get() = if (isWindowHeightCompact()) 96.dp else 144.dp

/** The default expanded size of an avatar in [UserProfileTopAppBar] */
private val AvatarExpandedSize: Dp
    @Composable @ReadOnlyComposable get() = 72.dp

/** The default expanded height of a [UserProfileTopAppBar] */
private val UserAppbarExpandHeight: Dp
    @Composable @ReadOnlyComposable get() = 160.dp + AvatarExpandedSize

/** Whether to use landscape layout or not */
private val ContentLandscapeLayout: Boolean
    @Composable @ReadOnlyComposable get() = mediaQuery {
        windowHeight <= WindowSizeClass.HeightSizeClasses.Medium ||
                windowWidth >= WindowSizeClass.WidthSizeClasses.Expanded
    }

/** Pure Material 3 Expressive surface colors for UserProfilePage (zero upstream avatar blur). */
@Composable
private fun rememberProfileTopBarColors(): TopAppBarColors {
    val defaultColors = TopAppBarDefaults.topAppBarColors()
    val canvas = MaterialTheme.colorScheme.m3ePageCanvas
    return remember(defaultColors, canvas) {
        defaultColors.copy(
            containerColor = canvas,
            scrolledContainerColor = canvas,
        )
    }
}

@Composable
fun UserProfilePage(
    params: Destination.UserProfile,
    navigator: Navigator,
    viewModel: UserProfileViewModel = hiltViewModel<UserProfileViewModel, UserProfileVmFactory> { factory ->
        factory.create(params)
    },
) {
    val uid: Long = params.uid
    val avatar: String? = params.avatar
    val nickname: String? = params.nickname
    val username: String? = params.username
    val transitionKey: String? = params.transitionKey
    val context = LocalContext.current
    val onBack: () -> Unit = navigator::navigateUp
    val snackbarHostState = rememberSnackbarHostState()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val collapseFraction = FloatProducer { scrollBehavior.state.collapsedFraction }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    viewModel.uiEvent.collectUiEventWithLifecycle {
        val uiMessage = when (it) {
            is UserProfileUiEvent.FollowSuccess -> it.message

            is UserProfileUiEvent.FollowFailed -> getString(R.string.toast_like_failed, it.message)

            is UserProfileUiEvent.UnfollowFailed -> getString(R.string.toast_unlike_failed, it.message)

            is UserProfileUiEvent.PermissionListException -> getString(R.string.toast_ban_interact_failed, it.message)

            is CommonUiEvent.Toast -> it.message.toString()

            else -> Unit
        }
        if (uiMessage is String) {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(uiMessage)
        }
    }

    // Pure M3E page canvas (no upstream Gaussian-blurred avatar backdrop)
    val pageCanvas = MaterialTheme.colorScheme.m3ePageCanvas

    StateScreen(
        modifier = Modifier
            .background(pageCanvas)
            .onCase(isWindowWidthExpanded()) { padding(horizontal = 48.dp, vertical = 24.dp) },
        isLoading = uiState.isRefreshing || uiState.userProfile == null,
        error = uiState.error,
        onReload = viewModel::onRefresh,
        loadingScreen = {
            LoadingScreen(Modifier.background(pageCanvas), uid, avatar, nickname, username, transitionKey, onBack)
        }
    ) {
        val userProfile = uiState.userProfile ?: return@StateScreen
        val account = LocalAccount.current
        val isSelf = account?.uid == uid
        val blockState by viewModel.blockState.collectAsStateWithLifecycle()
        val onAppealClicked: (() -> Unit)? = {
            navigator.navigate(Destination.WebView("https://c.tieba.baidu.com/mo/q/userappeal"))
        }.takeIf { isSelf }

        val permList = uiState.permList
        val permissionDialogState = rememberDialogState()
        if (permissionDialogState.show && permList != null) {
            PermissionSettingDialog(
                dialogState = permissionDialogState,
                initialPermissionList = permList,
                isLoading = uiState.isLoadingPermList,
                onConfirm = { updatedBean ->
                    viewModel.setUserBlack(updatedBean)
                        .invokeOnCompletion { permissionDialogState.show = false }
                }
            )
        }

        val tabs: List<TabWithTitle> = remember {
            Tab.entries.mapNotNull {
                when(it) {
                    Tab.THREADS -> it to it.formatTitle(userProfile.thread, context)

                    Tab.POSTS -> (it to it.formatTitle(userProfile.post, context)).takeIf { isSelf }

                    Tab.FORUMS -> it to it.formatTitle(userProfile.forum, context)
                }
            }
        }

        val pagerState = rememberPagerState { tabs.size }
        val lazyListStates = rememberPagerListStates(tabs.size)
        val pagerContents = remember(tabs.size) {
            tabs.mapIndexed { i, (tab, _) ->
                movableContentOf<Boolean> { fluid ->
                    val lazyListState = lazyListStates[i]
                    when (tab) {
                        Tab.THREADS -> {
                            UserThreadPage(uid, fluid, lazyListState, navigator::navigate)
                        }

                        Tab.POSTS -> UserPostList(uid, fluid, lazyListState, navigator::navigate)

                        Tab.FORUMS -> when {
                            !isSelf && userProfile.privateForum -> UserPageHide(hiddenTab = tab)

                            userProfile.forum == 0 -> UserPageEmpty()

                            else -> UserLikeForumPage(uid, fluid, lazyListState, navigator::navigate)
                        }
                    }
                }
            }
        }

        val movablePager = remember {
            movableContentOf<Modifier, Boolean> { modifier, fluid ->
                Column {
                    UserProfileTabRow(tabs, pagerState, collapseFraction)

                    HorizontalPager(pagerState, Modifier.fillMaxSize() then modifier, key = { it }, beyondViewportPageCount = 0) {
                        pagerContents[it](fluid)
                    }
                }
            }
        }

        val movableUserProfileDetail = remember {
            movableContentOf<Modifier, Boolean> { modifier, isLandscape->
                UserProfileDetail(
                    modifier = modifier,
                    profile = userProfile,
                    block = blockState,
                    transitionKey = transitionKey,
                    landscape = isLandscape,
                    onNavigateFans = {
                        navigator.navigate(Destination.UserFans(uid))
                    },
                    onNavigateFollowList = {
                        navigator.navigate(Destination.UserFollowList(uid))
                    }
                )
            }
        }

        val contentLandscapeLayout = ContentLandscapeLayout
        MyScaffold(
            topBar = {
                UserProfileTopAppBar(
                    transitionKey = transitionKey,
                    profile = userProfile,
                    isSelf = account?.uid == userProfile.uid,
                    isFollowing = userProfile.following,
                    isRequestingFollow = uiState.isRequestingFollow,
                    onActionClicked = {
                        when {
                            isSelf -> navigator.navigate(Destination.EditProfile)

                            userProfile.following -> viewModel.onUnFollowClicked()

                            else -> viewModel.onFollowClicked()
                        }
                    }.takeUnless { uiState.isRefreshing || account == null },
                    onRefreshClicked = viewModel::onRefresh,
                    block = blockState,
                    onBlackListClicked = viewModel::onUserBlacklisted,
                    onWhiteListClicked = viewModel::onUserWhitelisted,
                    onSetUserBlack = if (permList != null) permissionDialogState::show else null,
                    onBack = onBack,
                    scrollBehavior = scrollBehavior,
                    detailContent = movableUserProfileDetail,
                ) {
                    UserIntro(
                        modifier = Modifier.fillMaxWidth(),
                        profile = userProfile,
                        landscape = contentLandscapeLayout,
                        onAppealClicked = onAppealClicked,
                        showMetaBadges = false,
                    )
                }
            },
            snackbarHostState = snackbarHostState,
            backgroundColor = pageCanvas,
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                if (contentLandscapeLayout) {
                    Row {
                        Column(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(0.35f)
                                .verticalScroll(rememberScrollState())
                                .padding(start = 16.dp, bottom = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            movableUserProfileDetail(Modifier.fillMaxWidth(), true/* isLandscape */)

                            Spacer(Modifier.height(if (isWindowHeightCompact()) 8.dp else 24.dp))

                            UserIntro(profile = userProfile, landscape = true, onAppealClicked = onAppealClicked)
                        }

                        movablePager(Modifier.weight(1.0f), true/* fluid */)
                    }
                } else {
                    movablePager(
                        Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
                        false // fluid
                    )
                }
            }
        }
    }
}

@Composable
private fun UserProfileTopAppBar(
    modifier: Modifier = Modifier,
    transitionKey: String? = null,
    profile: UserProfile,
    block: UserBlockState,
    isSelf: Boolean = false,
    isFollowing: Boolean = false,
    isRequestingFollow: Boolean = false,
    onActionClicked: (() -> Unit)? = null,
    onRefreshClicked: () -> Unit = {},
    onBlackListClicked: () -> Unit = {},
    onWhiteListClicked: () -> Unit = {},
    onSetUserBlack: (() -> Unit)? = null,
    onBack: () -> Unit = {},
    scrollBehavior: TopAppBarScrollBehavior,
    detailContent: @Composable (Modifier, isLandscape: Boolean) -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val actionsMenu: @Composable RowScope.() -> Unit = {
        if (isRequestingFollow) {
            CircularProgressIndicator(
                modifier = Modifier.minimumInteractiveComponentSize(),
                strokeWidth = 2.5.dp
            )
        } else if (onActionClicked != null) {
            M3EPillActionButton(
                text = when {
                    isSelf -> stringResource(id = R.string.menu_edit_info)
                    isFollowing -> stringResource(id = R.string.button_unfollow)
                    else -> stringResource(id = R.string.button_follow)
                },
                onClick = onActionClicked,
                tonal = isSelf || isFollowing,
            )
        }

        ClickMenu(
            menuContent = {
                TextMenuItem(
                    text = R.string.btn_refresh,
                    onClick = onRefreshClicked
                )
                if (!isSelf) {
                    val isInBlackList = block == UserBlockState.Blacklisted
                    val isInWhiteList = block == UserBlockState.Whitelisted
                    TextMenuItem (
                        text = if (isInBlackList) R.string.title_remove_black else R.string.title_add_black,
                        onClick = onBlackListClicked
                    )
                    TextMenuItem(
                        text = if (isInWhiteList) R.string.title_remove_white else R.string.title_add_white,
                        onClick = onWhiteListClicked
                    )
                    if (onSetUserBlack != null) {
                        TextMenuItem(text = R.string.menu_ban_user, onClick = onSetUserBlack)
                    }
                }
            },
            triggerShape = CircleShape,
            content = MoreMenuItem,
        )
    }

    val navIcon = remember {
        movableContentOf { AnimatedBackButton(onBackPressed = onBack) }
    }

    if (!ContentLandscapeLayout) {
        val nickname = profile.nickname ?: profile.name
        val canvasColor = MaterialTheme.colorScheme.m3ePageCanvas
        val collapsedFraction = { scrollBehavior.state.collapsedFraction.coerceIn(0f, 1f) }

        // Monotonic, jitter-free M3E collapsing header:
        // - Fixed 64dp TopAppBar with compact 32dp avatar + single-line nickname fading/gliding in
        //   only after the expanded header scrolls out.
        // - Expanded header scrolls naturally upward inside clipToBounds() with gentle fade-out.
        Column(
            modifier = modifier
                .fillMaxWidth()
                .background(canvasColor)
                .statusBarsPadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .padding(start = 4.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                navIcon()
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp)
                        .graphicsLayer {
                            val t = ((collapsedFraction() - 0.45f) / 0.35f).coerceIn(0f, 1f)
                            alpha = t
                            translationY = (1f - t) * 6.dp.toPx()
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Avatar(
                        data = remember { StringUtil.getBigAvatarUrl(profile.portrait) },
                        size = 32.dp,
                    )
                    Text(
                        text = nickname,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    content = actionsMenu,
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clipToBounds()
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints.copy(minHeight = 0))
                        val fullHeight = placeable.height
                        val limit = -fullHeight.toFloat()
                        if (scrollBehavior.state.heightOffsetLimit != limit) {
                            scrollBehavior.state.heightOffsetLimit = limit
                        }
                        val offset = scrollBehavior.state.heightOffset.coerceIn(limit, 0f)
                        val visibleHeight = (fullHeight + offset).roundToInt().coerceIn(0, fullHeight)
                        layout(constraints.maxWidth, visibleHeight) {
                            placeable.placeRelative(0, offset.roundToInt())
                        }
                    },
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 14.dp)
                        .graphicsLayer {
                            alpha = (1f - collapsedFraction() * 1.35f).coerceIn(0f, 1f)
                        },
                ) {
                    // Row 1: 72dp Hero avatar + vertically centered nickname & @username
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        UserAvatar(
                            modifier = Modifier.size(AvatarExpandedSize),
                            avatar = remember { StringUtil.getBigAvatarUrl(profile.portrait) },
                            uid = profile.uid,
                            transitionKey = transitionKey,
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Nickname(
                                modifier = Modifier.fillMaxWidth(),
                                nickname = nickname,
                                transitionKey = transitionKey,
                                block = block,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            )
                            if (profile.nickname != null && profile.name.isNotEmpty()) {
                                Text(
                                    text = "@${profile.name}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Row 2: Tidy 26dp meta badges row
                    UserMetaBadgeFlowRow(profile = profile)

                    Spacer(modifier = Modifier.height(10.dp))

                    // Row 3: Subtle bio text
                    ProvideTextStyle(
                        MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) { content() }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Row 4: Full-width 4-column tonal stats bar
                    detailContent(Modifier.fillMaxWidth(), false /* isLandscape */)
                }
            }
        }
    } else {
        TopAppBar(
            modifier = modifier,
            title = {},
            navigationIcon = navIcon,
            actions = actionsMenu,
            colors = rememberProfileTopBarColors(),
        )
    }
}

@Composable
private fun M3EPillActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tonal: Boolean = false,
) {
    val containerColor = if (tonal) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.primary
    }
    val contentColor = if (tonal) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onPrimary
    }
    androidx.compose.material3.Surface(
        onClick = onClick,
        modifier = modifier.padding(end = M3ESpacing.Xs),
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = M3ESpacing.Lg, vertical = M3ESpacing.Sm),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
private fun UserProfileTabRow(
    tabs: List<TabWithTitle>,
    pagerState: PagerState,
    collapseFraction: FloatProducer,
    modifier: Modifier = Modifier,
) {
    val coroutineScope = rememberCoroutineScope()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = com.huanchengfly.tieba.post.core.ui.theme.m3eFeedOuterHorizontalPadding + M3ESpacing.Sm, vertical = M3ESpacing.Xs),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        M3EConnectedButtonGroup(
            options = tabs.mapIndexed { index, (_, title) ->
                M3EConnectedOption(value = index, label = title)
            },
            selectedValue = pagerState.currentPage,
            onSelect = { index ->
                coroutineScope.launch {
                    if (abs(pagerState.currentPage - index) > 1) {
                        pagerState.scrollToPage(index)
                    } else {
                        pagerState.animateScrollToPage(index)
                    }
                }
            },
        )
    }
}

@Composable
private fun UserAvatar(modifier: Modifier = Modifier, avatar: String?, uid: Long, transitionKey: String?) {
    if (avatar.isNullOrEmpty()) {
        Box(modifier = modifier.placeholder(shape = CircleShape))
    } else {
        val context = LocalContext.current
        val photoViewer = com.huanchengfly.tieba.post.core.ui.photoview.LocalPhotoViewerController.current
        var boundsInWindow by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
        val sourceKey = remember(uid, avatar) { "user_avatar_${uid}_${avatar.hashCode()}" }
        val isHiddenByViewer = photoViewer?.activeSourceKey == sourceKey
        Avatar(
            modifier = modifier
                .onGloballyPositioned { coords ->
                    if (coords.isAttached) boundsInWindow = coords.boundsInWindow()
                }
                .graphicsLayer { alpha = if (isHiddenByViewer) 0f else 1f }
                .clickableNoIndication {
                    if (photoViewer != null) {
                        photoViewer.openSinglePhoto(
                            url = avatar,
                            picId = com.huanchengfly.tieba.post.utils.ImageUtil.getPicId(avatar),
                            source = boundsInWindow?.let {
                                com.huanchengfly.tieba.post.core.ui.photoview.PhotoLaunchSource(
                                    boundsInWindow = it,
                                    isCircle = true,
                                    thumbnailUrl = avatar,
                                    aspectRatio = 1f,
                                    sourceKey = sourceKey,
                                )
                            },
                        )
                    } else {
                        PhotoViewActivity.launchSinglePhoto(context, url = avatar)
                    }
                }
                .sharedUserAvatar(transitionKey),
            data = avatar
        )
    }
}

@Composable
private fun AnimatedBackButton(modifier: Modifier = Modifier, onBackPressed: () -> Unit) {
    BackNavigationIcon(
        modifier = modifier,
        onBackPressed = onBackPressed
    )
}

@NonRestartableComposable
@Composable
private fun NameText(
    modifier: Modifier = Modifier,
    name: String,
    block: UserBlockState = UserBlockState.None,
    style: TextStyle = LocalTextStyle.current
) {
    Text(
        text = name,
        modifier = modifier,
        color = MaterialTheme.colorScheme.onSurface,
        autoSize = TextAutoSize.StepBased(minFontSize = 14.sp, maxFontSize = style.fontSize),
        maxLines = 1,
        overflow = TextOverflow.MiddleEllipsis,
        textDecoration = TextDecoration.LineThrough.takeIf { block == UserBlockState.Blacklisted },
        style = style
    )
}

@Composable
private fun Nickname(
    modifier: Modifier = Modifier,
    nickname: String?,
    transitionKey: String? = null,
    block: UserBlockState = UserBlockState.None,
    style: TextStyle = LocalTextStyle.current,
) {
    NameText(
        modifier = modifier.block {
            if (nickname.isNullOrEmpty()) {
                placeholder()
            } else {
                sharedUserNickname(nickname = nickname, extraKey = transitionKey)
            }
        },
        name = nickname ?: stringResource(R.string.app_name),
        block = block,
        style = style,
    )
}

@Composable
private fun Username(
    modifier: Modifier = Modifier,
    username: String,
    transitionKey: String? = null,
    block: UserBlockState = UserBlockState.None,
) {
    NameText(
        modifier = modifier.sharedUsername(username, extraKey = transitionKey),
        name = remember { "(${username})" },
        block = block,
        style = MaterialTheme.typography.titleMedium
    )
}

/**
 * 显示吧主认证, 大神认证
 * */
@Composable
private fun VerifiedText(modifier: Modifier = Modifier, verify: String) {
    M3EPillTag(
        modifier = modifier,
        text = verify,
        leadingIcon = Icons.Rounded.Verified,
        containerColor = MaterialTheme.colorScheme.primaryContainer,
    )
}

@Composable
private fun UserProfileDetail(
    modifier: Modifier = Modifier,
    profile: UserProfile,
    block: UserBlockState = UserBlockState.None,
    transitionKey: String? = null,
    landscape: Boolean,
    onNavigateFans: () -> Unit = {},
    onNavigateFollowList: () -> Unit = {},
) {
    val isWindowHeightCompact = isWindowHeightCompact()
    val context = LocalContext.current

    val statItems = remember(profile) {
        listOf(
            M3EStatItem(
                value = profile.follow.getShortNumString(),
                label = context.getString(R.string.text_stat_follow),
                onClick = onNavigateFollowList,
            ),
            M3EStatItem(
                value = profile.fans.getShortNumString(),
                label = context.getString(R.string.text_stat_fans),
                onClick = onNavigateFans,
            ),
            M3EStatItem(
                value = profile.agree.getShortNumString(),
                label = context.getString(R.string.text_stat_agrees),
            ),
            M3EStatItem(
                value = profile.tbAge,
                label = context.getString(R.string.text_stat_tbage),
            ),
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(
            space = 8.dp,
            alignment = if (isWindowHeightCompact) Alignment.Top else Alignment.CenterVertically
        ),
    ) {
        if (landscape) {
            UserAvatar(
                modifier = Modifier
                    .size(AvatarLandscapeSize)
                    .align(Alignment.CenterHorizontally),
                avatar = remember { StringUtil.getBigAvatarUrl(profile.portrait) },
                uid = profile.uid,
                transitionKey = transitionKey,
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = if (landscape) Alignment.CenterHorizontally else Alignment.Start,
        ) {
            if (landscape) {
                val nickname = profile.nickname ?: profile.name
                Nickname(
                    nickname = nickname,
                    transitionKey = transitionKey,
                    block = block,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                )
                if (profile.nickname != null && profile.name.isNotEmpty()) {
                    Username(username = profile.name, transitionKey = transitionKey, block = block)
                }
                UserMetaBadgeFlowRow(profile = profile)
            }

            M3EStatPillBar(
                stats = statItems,
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.m3eGroupedItemContainer,
            )
        }
    }
}

@Composable
private fun UserAccountBlockedTip(
    modifier: Modifier = Modifier,
    days: Int,
    onAppealClicked: (() -> Unit)? = null
) {
    ProvideTextStyle(MaterialTheme.typography.bodyMedium) {
        Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Warning,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = Color.Red,
            )
            Text(
                text = if (days < 36500) {
                    stringResource(R.string.profile_account_blocked, days)
                } else {
                    stringResource(R.string.profile_account_blocked_forever)
                },
                modifier = Modifier.padding(horizontal = 8.dp),
                maxLines = 1,
                color = MaterialTheme.colorScheme.error,
            )
            if (onAppealClicked != null) {
                Text(
                    text = "申诉",
                    modifier = Modifier.clickableNoIndication(onClick = onAppealClicked),
                    textDecoration = TextDecoration.Underline,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun UserIntro(
    modifier: Modifier = Modifier,
    profile: UserProfile,
    landscape: Boolean,
    onAppealClicked: (() -> Unit)? = null,
    showMetaBadges: Boolean = true,
) {
    val context = LocalContext.current
    val flowArrangement = Arrangement.spacedBy(6.dp)

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = if (!landscape) Alignment.Start else Alignment.CenterHorizontally,
    ) {
        if (profile.blockDays > 0) {
            UserAccountBlockedTip(days = profile.blockDays, onAppealClicked = onAppealClicked)
        }

        Text(
            text = profile.intro ?: stringResource(id = R.string.tip_no_intro),
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = androidx.compose.ui.text.style.TextAlign.Start,
            maxLines = if (landscape) Int.MAX_VALUE else 3,
            overflow = TextOverflow.Ellipsis
        )

        FlowRow (
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = flowArrangement,
            verticalArrangement = flowArrangement,
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            profile.bazuDesc?.let {
                VerifiedText(verify = it)
            }

            profile.newGod?.let {
                VerifiedText(verify = stringResource(id = R.string.text_god_verify, it))
            }

            if (profile.isOfficial) {
                VerifiedText(verify = stringResource(id = R.string.text_official_account))
            }
        }

        if (showMetaBadges) {
            UserMetaBadgeFlowRow(profile = profile)
        }
    }
}

/** Unified 26.dp tonal meta badge row (sex / ID copy / IP location) with strict vertical centering. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun UserMetaBadgeFlowRow(
    profile: UserProfile,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        itemVerticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        MetaBadge26(
            text = profile.sex,
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            singleGlyph = true,
        )
        MetaBadge26(
            text = stringResource(id = R.string.text_profile_user_id, profile.tiebaUid),
            leadingIcon = Icons.Outlined.ContentCopy,
            onClick = { TiebaUtil.copyText(context, profile.tiebaUid) },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        profile.address?.takeIf { it.isNotBlank() }?.let { address ->
            MetaBadge26(
                text = stringResource(id = R.string.text_profile_ip_location, address),
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            )
        }
    }
}

@Composable
private fun MetaBadge26(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
    singleGlyph: Boolean = false,
) {
    val inner: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .then(if (singleGlyph) Modifier.width(26.dp) else Modifier)
                .padding(horizontal = if (singleGlyph) 0.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (leadingIcon != null) 4.dp else 0.dp, Alignment.CenterHorizontally),
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(13.dp),
                    tint = contentColor,
                )
            }
            Text(
                text = text,
                color = contentColor,
                style = MaterialTheme.typography.labelSmall.copy(lineHeight = 14.sp),
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier.height(26.dp),
            shape = CircleShape,
            color = containerColor,
            contentColor = contentColor,
            shadowElevation = 0.dp,
            tonalElevation = 0.dp,
            content = inner,
        )
    } else {
        Surface(
            modifier = modifier.height(26.dp),
            shape = CircleShape,
            color = containerColor,
            contentColor = contentColor,
            shadowElevation = 0.dp,
            tonalElevation = 0.dp,
            content = inner,
        )
    }
}

@Composable
private fun UserProfileDetailPlaceholder(
    modifier: Modifier = Modifier,
    uid: Long,
    avatar: String? = null,
    nickname: String? = null,
    username: String? = null,
    transitionKey: String? = null,
    landscape: Boolean = false
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(
            space = 8.dp,
            alignment = if (isWindowHeightCompact()) Alignment.Top else Alignment.CenterVertically
        ),
        horizontalAlignment = if (landscape) Alignment.CenterHorizontally else Alignment.Start
    ) {
        if (landscape) {
            UserAvatar(modifier = Modifier.size(AvatarLandscapeSize), avatar, uid, transitionKey)
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = if (landscape) Alignment.CenterHorizontally else Alignment.Start
        ) {
            if (landscape) {
                Nickname(nickname = nickname, transitionKey = transitionKey)
            }

            if (!username.isNullOrEmpty()) {
                Username(username = username, transitionKey = transitionKey)
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.m3eGroupedItemContainer,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    repeat(4) {
                        Box(modifier = Modifier.size(width = 36.dp, height = 36.dp).placeholder())
                    }
                }
            }
        }
    }
}

@Composable
private fun StateScreenScope.LoadingScreen(
    modifier: Modifier = Modifier,
    uid: Long = -1,
    avatar: String? = null,
    nickname: String? = null,
    username: String? = null,
    transitionKey: String? = null,
    onBack: () -> Unit = {},
) {
    val landscapeLayout = ContentLandscapeLayout
    val navIcon = remember {
        movableContentOf { BackNavigationIcon(onBackPressed = onBack) }
    }
    val loadingIndicatorContent = remember {
        movableContentOf<Modifier> {
            Box(modifier = it, contentAlignment = Alignment.Center) {
                DefaultLoadingScreen()
            }
        }
    }
    val introPlaceholderContent = remember {
        movableContentOf<Modifier> {
            Column(modifier = it) {
                Text(
                    text = stringResource(id = R.string.tip_no_intro),
                    modifier = Modifier.placeholder(),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(modifier = Modifier.height(12.dp))
                // Sex, ID, IP
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(modifier = Modifier.size(26.dp, 26.dp).placeholder(shape = CircleShape))
                    Box(modifier = Modifier.size(130.dp, 26.dp).placeholder(shape = CircleShape))
                    Box(modifier = Modifier.size(86.dp, 26.dp).placeholder(shape = CircleShape))
                }
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        if (!landscapeLayout) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.m3ePageCanvas)
                    .statusBarsPadding(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    navIcon()
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        UserAvatar(Modifier.size(AvatarExpandedSize), avatar, uid, transitionKey)
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Nickname(
                                Modifier.fillMaxWidth(),
                                nickname,
                                transitionKey,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            )
                            if (!username.isNullOrEmpty()) {
                                Text(
                                    text = "@$username",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        itemVerticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(modifier = Modifier.size(26.dp, 26.dp).placeholder(shape = CircleShape))
                        Box(modifier = Modifier.size(130.dp, 26.dp).placeholder(shape = CircleShape))
                        Box(modifier = Modifier.size(86.dp, 26.dp).placeholder(shape = CircleShape))
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    introPlaceholderContent(Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(14.dp))
                    Box(modifier = Modifier.fillMaxWidth().height(68.dp).placeholder(shape = RoundedCornerShape(22.dp)))
                }
            }
        } else {
            TopAppBar(title = {}, navigationIcon = navIcon, colors = rememberProfileTopBarColors())
        }

        if (landscapeLayout) {
            Row {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(0.35f)
                        .verticalScroll(rememberScrollState())
                        .padding(start = 16.dp, bottom = 16.dp)
                ) {
                    UserProfileDetailPlaceholder(
                        uid = uid,
                        avatar = avatar,
                        nickname = nickname,
                        username = username,
                        transitionKey = transitionKey,
                        landscape = true
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    introPlaceholderContent(Modifier)
                }

                loadingIndicatorContent(Modifier.fillMaxSize())
            }
        } else {
            loadingIndicatorContent(Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun UserPageHide(hiddenTab: Tab) {
    val context = LocalContext.current
    TipScreen(
        title = {
            val hiddenText = remember {
                context.getString(R.string.profile_title_hidden, hiddenTab.formatTitle(0, context))
            }
            Text(text = hiddenText)
        },
        modifier = Modifier.fillMaxSize(),
        image = {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 16.dp).size(64.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    androidx.compose.material3.Icon(
                        imageVector = Icons.Outlined.VisibilityOff,
                        contentDescription = null,
                        modifier = Modifier.size(30.dp),
                    )
                }
            }
        },
    )
}

@Composable
private fun UserPageEmpty() {
    TipScreen(
        title = { Text(text = stringResource(id = R.string.title_empty)) },
        modifier = Modifier.fillMaxSize(),
        image = {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(vertical = 16.dp).size(64.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    androidx.compose.material3.Icon(
                        imageVector = Icons.Rounded.Inbox,
                        contentDescription = null,
                        modifier = Modifier.size(30.dp),
                    )
                }
            }
        },
    )
}

@Composable
fun SwitchPreference(
    modifier: Modifier = Modifier,
    checked: Boolean,
    @StringRes title: Int,
    @StringRes summary: Int? = null,
    leadingIcon: ImageVector? = null,
    onCheckedChange: (Boolean) -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    SegmentedPreference(
        modifier = modifier,
        title = { Text(text = stringResource(title)) },
        onClick = {
            onCheckedChange(!checked)
        },
        leadingIcon = leadingIcon?.let { icon ->
            { com.huanchengfly.tieba.post.ui.widgets.compose.preference.PreferenceLeadingIcon(imageVector = icon) }
        },
        trailingContent = {
            Switch(
                checked = checked,
                enabled = true,
                onCheckedChange = null,
                interactionSource = interactionSource,
            )
        },
        colors = ListItemDefaults.colors(
            containerColor = Color.Transparent,
            disabledContainerColor = Color.Transparent,
        ),
        summary = summary?.let { { Text(text = stringResource(it)) } },
        interactionSource = interactionSource,
    )
}

@Composable
private fun PermissionSettingDialog(
    modifier: Modifier = Modifier,
    dialogState: DialogState,
    initialPermissionList: PermissionList,
    isLoading: Boolean,
    onConfirm: (PermissionList) -> Unit
) {
    // 维护对话框内部的临时状态
    var current by remember { mutableStateOf(initialPermissionList.copy()) }

    Dialog(
        modifier = modifier,
        dialogState = dialogState,
        dialogProperties = AnyPopDialogProperties(
            direction = DirectionState.CENTER,
            dismissOnBackPress = !isLoading, // 强控用户直到请求完成
            dismissOnClickOutside = !isLoading,
        ),
        title = {
            val titleRes = if (isLoading) R.string.dialog_ban_requesting else R.string.dialog_ban
            Text(text = stringResource(titleRes))
        },
        buttons = {
            if (isLoading) return@Dialog

            DialogNegativeButton(text = stringResource(R.string.button_cancel))

            PositiveButton(
                text = stringResource(R.string.button_sure),
                enabled = current != initialPermissionList,
                onClick = { onConfirm(current) }
            )
        },
    ) {
        if (isLoading) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                M3ECircularWavyProgress(modifier = Modifier.size(48.dp))
                Text(
                    stringResource(id = R.string.dialog_content_wait),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }

        AnimatedVisibility(
            visible = !isLoading,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            M3EGroupedSection(
                modifier = Modifier.padding(horizontal = M3ESpacing.Lg),
            ) {
                val items = listOf(
                    Triple(R.string.ban_follow, null as Int?, { value: Boolean -> current = current.copy(follow = value) }),
                    Triple(R.string.ban_interact, R.string.ban_interact_summary as Int?, { value: Boolean -> current = current.copy(interact = value) }),
                    Triple(R.string.ban_chat, null as Int?, { value: Boolean -> current = current.copy(chat = value) }),
                )
                val selectedFlags = listOf(current.follow, current.interact, current.chat)
                items.fastForEachIndexed { index, (titleRes, summaryRes, setter) ->
                    val checked = selectedFlags[index]
                    M3ESegmentedSwitchItem(
                        position = com.huanchengfly.tieba.post.core.designsystem.theme.M3EGroupPosition.of(index, items.size),
                        checked = checked,
                        onCheckedChange = setter,
                        headlineContent = { Text(text = stringResource(titleRes)) },
                        supportingContent = summaryRes?.let { { Text(text = stringResource(it)) } },
                        leadingContent = {
                            Icon(
                                imageVector = Icons.Outlined.Block,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp),
                            )
                        },
                    )
                }
            }
        }
    }
}


@Preview("UserProfileDetail", showBackground = true, backgroundColor = 0xFFFFFFFF)
@Composable
private fun UserProfileDetailPreview() = TiebaLiteTheme {
    UserProfileDetail(
        modifier = Modifier.padding(16.dp),
        profile = UserProfile(
            uid = -1,
            name = "我是0812",
            nickname = "我是谁",
            tbAge = "12.4",
            address = "第二经济开发区",
            bazuDesc = "吃瓜吧吧主",
            newGod = "吃瓜"
        ),
        landscape = false
    )
}

@Preview("LoadingScreen")
@Composable
private fun LoadingScreenPreview() = TiebaLiteTheme {
    Surface {
        with(StateScreenScope()) {
            LoadingScreen(nickname = "我是谁", username = "user(123)")
        }
    }
}

@Preview("LoadingScreenLandscape", device = Devices.PIXEL_TABLET)
@Composable
private fun LoadingScreenLandscapePreview() = TiebaLiteTheme {
    Surface {
        with(StateScreenScope()) {
            LoadingScreen(nickname = "我是谁", username = "user(123)")
        }
    }
}
