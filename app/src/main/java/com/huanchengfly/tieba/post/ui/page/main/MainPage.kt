package com.huanchengfly.tieba.post.ui.page.main

import android.os.SystemClock
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShortNavigationBarDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.TopAppBarState
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import androidx.compose.material3.WideNavigationRailState
import androidx.compose.material3.WideNavigationRailValue
import androidx.compose.material3.adaptive.layout.PaneExpansionAnchor
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirective
import androidx.compose.material3.adaptive.layout.rememberPaneExpansionState
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteColors
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldValue
import androidx.compose.material3.rememberWideNavigationRailState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.derivedMediaQuery
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.LookaheadScope
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.times
import androidx.compose.ui.util.fastForEach
import androidx.compose.ui.util.fastForEachIndexed
import androidx.compose.ui.util.fastMap
import androidx.compose.ui.util.lerp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.scene.DialogSceneStrategy
import androidx.navigation3.scene.Scene
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.NavigationEvent
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.GlobalEvent
import com.huanchengfly.tieba.post.arch.emitGlobalEvent
import com.huanchengfly.tieba.post.arch.onGlobalEvent
import com.huanchengfly.tieba.post.core.common.ktx.unsafeLazy
import com.huanchengfly.tieba.post.core.data.model.settings.NavigationLabel
import com.huanchengfly.tieba.post.core.data.repository.user.SettingsRepository
import com.huanchengfly.tieba.post.core.designsystem.component.LocalM3EFloatingDockClearance
import com.huanchengfly.tieba.post.core.designsystem.component.LocalM3EFloatingDockState
import com.huanchengfly.tieba.post.core.designsystem.component.M3EFloatingDockAction
import com.huanchengfly.tieba.post.core.designsystem.component.M3EFloatingNavDock
import com.huanchengfly.tieba.post.core.designsystem.component.M3EFloatingNavItem
import com.huanchengfly.tieba.post.core.designsystem.component.NavigationRailHeader
import com.huanchengfly.tieba.post.core.designsystem.component.floatingNavigationBarCompactScreenOffset
import com.huanchengfly.tieba.post.core.designsystem.component.navigationsuite.LocalNavSuiteScaffoldState
import com.huanchengfly.tieba.post.core.designsystem.component.navigationsuite.NavigationBarHeight
import com.huanchengfly.tieba.post.core.designsystem.component.navigationsuite.NavigationSuiteScaffoldLayout
import com.huanchengfly.tieba.post.core.designsystem.component.navigationsuite.TallNavigationBarHeight
import com.huanchengfly.tieba.post.core.designsystem.component.navigationsuite.TbNavigationSuite
import com.huanchengfly.tieba.post.core.designsystem.component.navigationsuite.TbNavigationSuiteItem
import com.huanchengfly.tieba.post.core.designsystem.component.navigationsuite.TbNavigationSuiteScaffoldState
import com.huanchengfly.tieba.post.core.designsystem.component.navigationsuite.TbNavigationSuiteScaffoldState.Companion.isVisible
import com.huanchengfly.tieba.post.core.designsystem.component.navigationsuite.TbNavigationSuiteScaffoldState.Companion.rememberNavigationSuiteScaffoldState
import com.huanchengfly.tieba.post.core.designsystem.component.navigationsuite.TbNavigationSuiteType
import com.huanchengfly.tieba.post.core.designsystem.component.navigationsuite.TbNavigationSuiteType.Companion.isFloatingNavigationBar
import com.huanchengfly.tieba.post.core.designsystem.component.navigationsuite.TbNavigationSuiteType.Companion.toNavigationSuiteType
import com.huanchengfly.tieba.post.core.designsystem.component.navigationsuite.calculateNavigationType
import com.huanchengfly.tieba.post.core.designsystem.component.navigationsuite.navigationSuiteScaffoldConsumeWindowInsets
import com.huanchengfly.tieba.post.core.designsystem.component.rememberM3EFloatingDockState
import com.huanchengfly.tieba.post.core.designsystem.component.vibrantFloatingNavigationBarColor
import com.huanchengfly.tieba.post.core.designsystem.component.vibrantFloatingNavigationBarContentColor
import com.huanchengfly.tieba.post.core.designsystem.layout.LocalWindowAdaptiveInfo
import com.huanchengfly.tieba.post.core.designsystem.theme.M3EMetrics
import com.huanchengfly.tieba.post.core.designsystem.theme.TiebaLiteTheme
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eFloatingContainer
import com.huanchengfly.tieba.post.core.designsystem.util.isTranslucent
import com.huanchengfly.tieba.post.core.navigation.NavigationState
import com.huanchengfly.tieba.post.core.navigation.Navigator
import com.huanchengfly.tieba.post.core.navigation.containsType
import com.huanchengfly.tieba.post.core.navigation.defaultContentKey
import com.huanchengfly.tieba.post.core.navigation.toEntries
import com.huanchengfly.tieba.post.core.ui.component.PaneExpansionDragHandle
import com.huanchengfly.tieba.post.core.ui.context.LocalUISettings
import com.huanchengfly.tieba.post.core.ui.layout.isWindowHeightCompact
import com.huanchengfly.tieba.post.core.ui.layout.isWindowWidthExpanded
import com.huanchengfly.tieba.post.core.ui.modifier.onCase
import com.huanchengfly.tieba.post.core.ui.modifier.withNonNull
import com.huanchengfly.tieba.post.core.ui.scenes.rememberDetailPaneBackHandlerSceneDecoratorStrategy
import com.huanchengfly.tieba.post.core.ui.util.scrollToTop
import com.huanchengfly.tieba.post.ui.common.LocalPredictiveBackVisualState
import com.huanchengfly.tieba.post.ui.common.NavTransitions
import com.huanchengfly.tieba.post.ui.common.rememberPredictiveBackVisualState
import com.huanchengfly.tieba.post.ui.page.Destination
import com.huanchengfly.tieba.post.ui.page.appEntry
import com.huanchengfly.tieba.post.ui.page.settings.SettingsDestination
import com.huanchengfly.tieba.post.ui.page.settings.rememberSettingsSceneStrategy
import com.huanchengfly.tieba.post.ui.page.settings.settingsEntry
import com.huanchengfly.tieba.post.ui.scenes.rememberTbThemeSceneDecoratorStrategy
import com.huanchengfly.tieba.post.ui.widgets.compose.AccountNavIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.DefaultBackToTopFAB
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.TbHazeState
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberTbHazeState
import com.huanchengfly.tieba.post.utils.LocalAccount
import com.huanchengfly.tieba.post.utils.StringUtil
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * List of [androidx.navigation3.runtime.NavEntry.contentKey]
 * */
private typealias NavEntryContentKeyList = List<Any>

/**
 * Canonical order of the 4 primary destinations shown in both the floating M3E dock and the
 * wide/landscape navigation rail. Never filtered by login state.
 */
internal val MainPageTopDestinations: List<MainDestination> = listOf(
    MainDestination.Home,
    MainDestination.Forums,
    MainDestination.Notification,
    MainDestination.User,
)

@Stable
val MainDestination.titleRes: Int
    @StringRes get() = when(this) {
        MainDestination.Home -> R.string.title_aggregate_home
        MainDestination.Forums -> R.string.title_forums_tab
        MainDestination.Explore -> R.string.title_explore
        MainDestination.Notification -> R.string.title_notifications
        MainDestination.User -> R.string.title_user
    }

val bottomNavigationPlaceholder: @Composable () -> Unit = {
    val navigationSuiteType = LocalNavSuiteScaffoldState.current.layoutType
    if (navigationSuiteType.isNavigationBar) {
        Spacer(
            modifier = Modifier
                .windowInsetsPadding(WindowInsets.navigationBars)
                .height(
                    when (navigationSuiteType) {
                        TbNavigationSuiteType.ShortNavigationBarCompact -> NavigationBarHeight
                        TbNavigationSuiteType.FloatingNavigationBar,
                        TbNavigationSuiteType.FloatingNavigationBarCompact -> {
                            LocalM3EFloatingDockClearance.current
                        }

                        else -> TallNavigationBarHeight
                    }
                )
        )
    } else {
        Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
    }
}

@Composable
fun MainPage(
    navigator: Navigator,
    settingsRepo: SettingsRepository,
    vm: MainPageViewModel = hiltViewModel()
) {
    val coroutineScope = rememberCoroutineScope()
    val uiSettings = LocalUISettings.current
    val navigationState = navigator.state
    val account = LocalAccount.current
    val loggedIn = account != null
    val homeDoubleTapDetector = remember { HomeDoubleTapRefreshDetector() }

    val onSelectMainDestination: (MainDestination) -> Unit = { dest ->
        // Selecting any tab (including returning to Home) clears any pending Home first-tap.
        homeDoubleTapDetector.reset()
        navigator.navigate(key = dest)
        if (dest === MainDestination.Notification && loggedIn) vm.onNavigateNotification()
    }
    val onReselectMainDestination: (MainDestination) -> Unit = { dest ->
        if (dest === MainDestination.Home) {
            val triggerRefresh = homeDoubleTapDetector.onHomeTap(
                nowMs = SystemClock.uptimeMillis(),
                isOnHome = navigationState.currentTopLevelKey == MainDestination.Home,
            )
            coroutineScope.emitGlobalEvent(
                if (triggerRefresh) {
                    GlobalEvent.DoubleTapRefresh(MainDestination.Home)
                } else {
                    GlobalEvent.ScrollToTop(MainDestination.Home)
                }
            )
        } else {
            homeDoubleTapDetector.reset()
            coroutineScope.emitGlobalEvent(GlobalEvent.ScrollToTop(dest))
        }
    }
    // Boss-decided: bottom navigation always shows 4 tabs (Home / Forums / Notification / User)
    // regardless of login state; NotificationsPage renders an M3E login prompt when logged out.
    val mainDestinations: List<MainDestination> = remember { MainPageTopDestinations }
    val mainDestContentKeys: NavEntryContentKeyList = remember(mainDestinations) {
        mainDestinations.fastMap { it.defaultContentKey }
    }

    val windowAdaptiveInfo = LocalWindowAdaptiveInfo.current
    val directive = remember(windowAdaptiveInfo) {
        calculatePaneScaffoldDirective(windowAdaptiveInfo).copy(horizontalPartitionSpacerSize = 0.dp)
    }
    val isListDetail = directive.maxHorizontalPartitions > 1
    val scaffoldState = rememberNavigationSuiteScaffoldState(
        initialValue = NavigationSuiteScaffoldValue.Hidden,
        floating = uiSettings.bottomNavFloating,
        noLabel = uiSettings.bottomNavLabel == NavigationLabel.NONE,
        windowAdaptiveInfo = windowAdaptiveInfo
    )
    val navigationRailState = rememberWideNavigationRailState(
        initialValue = if (isWindowWidthExpanded()) WideNavigationRailValue.Expanded else WideNavigationRailValue.Collapsed
    )

    val isTranslucent = MaterialTheme.colorScheme.isTranslucent
    // Live Haze backdrop blur is disabled on high-refresh surfaces for 120Hz frame pacing;
    // opaque tonal M3E surfaces handle separation instead.
    val blurEffect = false
    val hazeState: TbHazeState? = null
    val floatingDockState = rememberM3EFloatingDockState(initialExpanded = true)
    val useM3EFloatingDock = scaffoldState.layoutType.isFloatingNavigationBar
    val extraAboveNavBar = com.huanchengfly.tieba.post.core.designsystem.component.rememberFloatingDockExtraAboveNavBar()
    val dockClearance = remember(uiSettings.bottomNavLabel, extraAboveNavBar) {
        val baseHeight = if (uiSettings.bottomNavLabel == NavigationLabel.NONE) {
            M3EMetrics.FloatingDockCompactHeight
        } else {
            M3EMetrics.FloatingDockHeight
        }
        baseHeight + extraAboveNavBar + 16.dp
    }

    // Ensure floating dock springs back into view whenever active destination changes
    LaunchedEffect(navigationState.currentKey) {
        floatingDockState.show()
        if (navigationState.currentKey !== MainDestination.Home) {
            homeDoubleTapDetector.reset()
        }
    }

    // Immediately restore dock + search FAB when user disables scroll-to-hide (or reduces motion).
    LaunchedEffect(uiSettings.hideBottomNavOnScroll) {
        if (!uiSettings.hideBottomNavOnScroll) {
            floatingDockState.show()
        }
    }

    val messageCount by vm.messageCountFlow.collectAsStateWithLifecycle()
    val userAvatar = account?.run {
        remember(portrait) { portrait?.takeIf { it.isNotBlank() }?.let { StringUtil.getAvatarUrl(it) } }
    }

    // Hoisted so the outer M3EFloatingNavDock stays hidden while ThreadPage is still covering the
    // screen or actively finger-dragged, and syncs its reveal into the final landing tail ONLY when
    // returning from a shared-container ThreadPage (non-thread pops reveal immediately with zero lag).
    val predictiveBackVisualState = rememberPredictiveBackVisualState()
    val rootHeroCoordinator = com.huanchengfly.tieba.post.core.ui.animation.LocalHeroTransitionCoordinator.current
    var previousNavKey by remember { mutableStateOf<NavKey?>(navigationState.currentKey) }
    var isReturningToMainSettling by remember { mutableStateOf(false) }
    LaunchedEffect(navigationState.currentKey) {
        val currentNavKey = navigationState.currentKey
        val nowOnMain = currentNavKey is MainDestination
        val cameFromSharedThread = previousNavKey is Destination.Thread &&
            rootHeroCoordinator?.activeThreadCardKey != null
        if (nowOnMain && cameFromSharedThread) {
            isReturningToMainSettling = true
            kotlinx.coroutines.delay(
                com.huanchengfly.tieba.post.ui.common.ThreadSharedContainerGeometry.RETURN_DOCK_REVEAL_DELAY_MS
            )
            isReturningToMainSettling = false
        } else {
            isReturningToMainSettling = false
        }
        previousNavKey = currentNavKey
    }

    val mainContent: @Composable () -> Unit = {
        SharedTransitionLayout(
            // Scroll-hide floating dock only when the user setting hideBottomNavOnScroll is enabled.
            modifier = Modifier
                .fillMaxSize()
                .onCase(useM3EFloatingDock && uiSettings.hideBottomNavOnScroll) {
                    nestedScroll(floatingDockState.nestedScrollConnection)
                }
        ) {
            val listDetailStrategy = rememberListDetailSceneStrategy<NavKey>(
                directive = directive,
                paneExpansionDragHandle = { PaneExpansionDragHandle(state = it) },
                paneExpansionState = rememberPaneExpansionState(
                    anchors = listOf(
                        PaneExpansionAnchor.Proportion(0.4f),
                        PaneExpansionAnchor.Proportion(0.5f),
                    )
                )
            )

            val onBack: () -> Unit = navigator::navigateUp
            val navTransitions = if (!uiSettings.reduceMotion || isListDetail) {
                NavTransitions.DefaultTransitions
            } else {
                NavTransitions.SlideTransitions
            }
            LookaheadScope {
                val heroCoordinator = com.huanchengfly.tieba.post.core.ui.animation.LocalHeroTransitionCoordinator.current
                val currentKey = navigationState.currentKey
                val transitionActive = this@SharedTransitionLayout.isTransitionActive
                LaunchedEffect(currentKey, heroCoordinator) {
                    if (heroCoordinator == null) return@LaunchedEffect
                    if (currentKey is Destination.Thread) {
                        // Bidirectional Container Transform: keep activeThreadCardKey alive for the
                        // ENTIRE lifetime of ThreadPage (unloaded, loaded 10s+, or scrolled down) so
                        // returning collapses smoothly back into the originating FeedCard. Clear only
                        // if activeThreadCardKey belongs to a different thread (e.g. origin-thread jump).
                        val expectedKey = com.huanchengfly.tieba.post.core.ui.animation.HeroTransitionKeys
                            .threadCardContainer(currentKey.threadId)
                        if (heroCoordinator.activeThreadCardKey != null &&
                            heroCoordinator.activeThreadCardKey != expectedKey
                        ) {
                            heroCoordinator.clearThreadIfIdle(null, null)
                        }
                        return@LaunchedEffect
                    }
                    // Leaving ThreadPage: keep activeThreadCardKey alive while the return sharedBounds
                    // collapse (or predictive-back gesture) is running, then clear once settled.
                    if (heroCoordinator.activeThreadCardKey != null) {
                        val observedActive = kotlinx.coroutines.withTimeoutOrNull(220L) {
                            androidx.compose.runtime.snapshotFlow {
                                this@SharedTransitionLayout.isTransitionActive ||
                                    predictiveBackVisualState.activeEdge != null
                            }.first { it }
                        } == true
                        if (observedActive) {
                            androidx.compose.runtime.snapshotFlow {
                                !this@SharedTransitionLayout.isTransitionActive &&
                                    predictiveBackVisualState.activeEdge == null
                            }.first { it }
                        } else {
                            kotlinx.coroutines.delay(
                                com.huanchengfly.tieba.post.ui.common.ThreadSharedContainerGeometry
                                    .CONTAINER_DURATION_MS.toLong()
                            )
                        }
                        if (navigationState.currentKey === currentKey &&
                            navigationState.currentKey !is Destination.Thread
                        ) {
                            heroCoordinator.clearThreadIfIdle(null, null)
                        }
                    }
                }
                LaunchedEffect(currentKey, transitionActive, heroCoordinator) {
                    if (heroCoordinator != null && !transitionActive) {
                        val forumKey = (currentKey as? Destination.Forum)?.transitionKey
                        val userKey = (currentKey as? Destination.UserProfile)?.transitionKey
                        heroCoordinator.clearForumIfIdle(forumKey)
                        heroCoordinator.clearUserIfIdle(userKey)
                    }
                }
                CompositionLocalProvider(LocalPredictiveBackVisualState provides predictiveBackVisualState) {
                NavDisplay(
                    entries = navigationState.toEntries(
                        entryProvider = entryProvider {
                            mainEntry(navigator, hazeState, scaffoldState, floatingDockState, dockClearance)

                            appEntry(isListDetail, navigator, reduceMotion = uiSettings.reduceMotion)

                            settingsEntry(navigator, settingsRepo)
                        }
                    ),
                    sceneStrategies = listOf(listDetailStrategy, DialogSceneStrategy()),
                    sceneDecoratorStrategies = listOf(
                        rememberDetailPaneBackHandlerSceneDecoratorStrategy(onBack),
                        rememberTbThemeSceneDecoratorStrategy(directive, sharedTransitionScope = this@SharedTransitionLayout),
                        rememberSettingsSceneStrategy(sharedTransitionScope = this@SharedTransitionLayout),
                    ),
                    // Disable NavDisplay shared-element overlay transitions: shared elements inside
                    // destinations are already disabled via LocalSharedTransitionScope = null, and
                    // detaching here prevents any overlay layer from surviving pop/predictive cancel.
                    sharedTransitionScope = null,
                    transitionSpec = topTransitionSpec(
                        navSuiteScaffoldState = scaffoldState,
                        contentKeys = mainDestContentKeys,
                        defaultSpect = navTransitions.transitionSpec
                    ),
                    popTransitionSpec = {
                        val leavingSearch = initialState.entries.lastOrNull()?.contentKey?.let { key ->
                            isSearchContentKey(key)
                        } ?: false
                        when {
                            leavingSearch -> NavTransitions.searchPopContentTransform()
                            targetState.key in mainDestContentKeys -> {
                                ContentTransform(
                                    targetContentEnter = MAIN_TAB_FADE_IN,
                                    initialContentExit = slideOutHorizontally(
                                        animationSpec = androidx.compose.animation.core.tween(260),
                                        targetOffsetX = { it / 5 },
                                    ) + fadeOut(
                                        animationSpec = androidx.compose.animation.core.tween(
                                            durationMillis = 90,
                                            delayMillis = 170,
                                            easing = androidx.compose.animation.core.LinearEasing,
                                        ),
                                        targetAlpha = 0f,
                                    ),
                                    targetContentZIndex = -1f,
                                    sizeTransform = null,
                                )
                            }

                            else -> navTransitions.popTransitionSpec
                        }
                    },
                    predictivePopTransitionSpec = predictiveTransition(scaffoldState, navTransitions, mainDestContentKeys),
                    onBack = onBack,
                )
                }
            }
        }

        LaunchedBottomNavigationEffect(isListDetail, scaffoldState, navigationState)
    }

    CompositionLocalProvider(
        LocalM3EFloatingDockState provides floatingDockState,
        LocalM3EFloatingDockClearance provides dockClearance,
    ) {
        if (useM3EFloatingDock) {
            Box(modifier = Modifier.fillMaxSize()) {
                mainContent()

                val dockItems = mainDestinations.map { dest ->
                    val label = stringResource(id = dest.titleRes)
                    M3EFloatingNavItem(
                        key = dest,
                        label = label,
                        contentDescription = label,
                        badgeText = if (dest === MainDestination.Notification) messageCount else null,
                        icon = { selected ->
                            if (dest === MainDestination.User && userAvatar != null) {
                                UserNavigationItemIcon(selected, userAvatar)
                            } else {
                                MainDestinationIcon(dest = dest, selected = selected, contentDescription = label)
                            }
                        },
                    )
                }

                // Persistent global search FAB on the right of the dock, never changing per tab.
                val currentTopLevel = navigationState.currentTopLevelKey
                val contextualAction = M3EFloatingDockAction(
                    key = "global_search",
                    icon = Icons.Rounded.Search,
                    contentDescription = stringResource(R.string.title_search),
                    onClick = { navigator.navigate(Destination.Search) },
                )

                val isDockVisible = scaffoldState.targetValue.isVisible
                val extendedColorScheme = TiebaLiteTheme.extendedColorScheme
                // Pure tonal opaque surfaceContainerHigh so cards/images scrolling behind never muddy the dock.
                val dockContainerColor = extendedColorScheme.colorScheme.m3eFloatingContainer

                // Hide floating dock while a non-top-level destination is active, actively finger-dragged
                // via predictive back, or in the first ~210ms of a shared thread container contraction.
                // Let M3EFloatingNavDock's own spring choreography drive enter/exit (no harsh alpha=0 snap).
                val isOnMainDestination = navigationState.currentKey is MainDestination
                val showFloatingDockNow = com.huanchengfly.tieba.post.ui.common.ThreadSharedContainerGeometry.shouldShowMainFloatingDock(
                    isOnMainDestination = isOnMainDestination,
                    isPredictiveBackActive = predictiveBackVisualState.fingerDown,
                    isReturnSettling = isReturningToMainSettling,
                )
                M3EFloatingNavDock(
                    items = dockItems,
                    selectedKey = if (currentTopLevel == MainDestination.Explore) {
                        MainDestination.Home
                    } else {
                        currentTopLevel
                    },
                    onSelect = { item -> onSelectMainDestination(item.key as MainDestination) },
                    onReselect = { item -> onReselectMainDestination(item.key as MainDestination) },
                    modifier = Modifier.align(Alignment.BottomCenter),
                    showLabels = !isWindowHeightCompact() && uiSettings.bottomNavLabel != NavigationLabel.NONE,
                    showLabelOnlyWhenSelected = uiSettings.bottomNavLabel == NavigationLabel.SELECTED,
                    visible = isDockVisible && showFloatingDockNow,
                    dockState = floatingDockState,
                    contextualAction = contextualAction,
                    containerColor = dockContainerColor,
                )
            }
        } else {
            MainNavigationSuiteScaffold(
                state = scaffoldState,
                hazeState = hazeState,
                navigationItems = {
                    MainNavigationItems(
                        items = mainDestinations,
                        userAvatar = userAvatar,
                        isSelected = { it === navigationState.currentTopLevelKey },
                        onSelect = onSelectMainDestination,
                        onReSelect = onReselectMainDestination,
                        mainNavigationSuiteType = scaffoldState.layoutType,
                        navigationRailState = navigationRailState,
                        bottomNavLabel = uiSettings.bottomNavLabel,
                        messageCount = { messageCount },
                    )
                },
                navigationSuiteColors = mainNavigationSuiteColors(uiSettings.bottomNavFloating, blurEffect),
                navigationVerticalArrangement = Arrangement.Center,
                navigationRailState = navigationRailState,
                primaryActionContent = {
                    val onLoginClicked: () -> Unit = { navigator.navigate(Destination.Login) }
                    when (scaffoldState.layoutType) {
                        TbNavigationSuiteType.WideNavigationRailCollapsed -> {
                            AccountNavIcon(onLoginClicked, modifier = Modifier.padding(start = 32.dp))
                        }
                        TbNavigationSuiteType.WideNavigationRailExpanded -> {
                            NavigationRailHeader(state = navigationRailState, scope = coroutineScope)
                        }
                        TbNavigationSuiteType.NavigationRail -> {
                            AccountNavIcon(onLoginClicked, modifier = Modifier.padding(top = 10.dp))
                        }
                        TbNavigationSuiteType.NavigationDrawer -> TbDrawerNavigationAction(onLoginClicked)

                        else -> Unit // NavigationBar or None
                    }
                },
                content = mainContent,
            )
        }
    }
}

@Composable
private fun LaunchedBottomNavigationEffect(
    isListDetail: Boolean,
    state: TbNavigationSuiteScaffoldState,
    navigationState: NavigationState,
) {
    val coroutineScope = rememberCoroutineScope()
    val fullScreenNavKey = remember {
        listOf(Destination.Login::class, Destination.AppTheme::class, Destination.UserProfile::class, Destination.Welcome::class)
    }
    LaunchedEffect(navigationState.currentKey, isListDetail) {
        val navState = when {
            navigationState.currentKey is MainDestination -> NavigationSuiteScaffoldValue.Visible

            isListDetail && !fullScreenNavKey.containsType(navigationState.currentKey) -> {
                NavigationSuiteScaffoldValue.Visible
            }

            else -> NavigationSuiteScaffoldValue.Hidden
        }
        if (navState !== state.targetValue) {
            coroutineScope.launch {
                // Snap to Hidden immediately when opening a detail page (e.g. ThreadPage sharedBounds flight)
                // so the bottom dock never lingers on top of the expanding card; animate back in on return.
                if (navState == NavigationSuiteScaffoldValue.Hidden && navigationState.currentKey !is MainDestination) {
                    state.snapTo(navState)
                } else if (state.layoutType.isNavigationBar) {
                    state.setState(navState)
                } else {
                    state.snapTo(navState)
                }
            }
        }
    }
}

/**
 * [NavigationSuiteScaffold] with Haze blur support
 *
 * @see NavigationSuiteScaffoldLayout
 * @see Modifier.navigationSuiteScaffoldConsumeWindowInsets
 * */
@Composable
private fun MainNavigationSuiteScaffold(
    navigationItems: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    hazeState: TbHazeState? = null,
    navigationBarAtop: Boolean = true,
    navigationSuiteColors: NavigationSuiteColors = NavigationSuiteDefaults.colors(),
    navigationVerticalArrangement: Arrangement.Vertical = NavigationSuiteDefaults.verticalArrangement,
    navigationRailState: WideNavigationRailState = rememberWideNavigationRailState(),
    state: TbNavigationSuiteScaffoldState = rememberNavigationSuiteScaffoldState(),
    primaryActionContent: @Composable (() -> Unit) = {},
    primaryActionContentHorizontalAlignment: Alignment.Horizontal =
        NavigationSuiteScaffoldDefaults.primaryActionContentAlignment,
    content: @Composable () -> Unit = {},
) {
    val mainNavSuiteType = state.layoutType
    val navigationSuiteType = mainNavSuiteType.toNavigationSuiteType()

    NavigationSuiteScaffoldLayout(
        modifier = modifier,
        navigationSuite = {
            TbNavigationSuite(
                tbNavigationSuiteType = mainNavSuiteType,
                modifier = Modifier
                    .withNonNull(hazeState?.takeIf { mainNavSuiteType.isNavigationBar }) {
                        Modifier.defaultHazeEffect { blurEnabled = state.currentValue.isVisible }
                    },
                railState = navigationRailState,
                colors = navigationSuiteColors,
                verticalArrangement = navigationVerticalArrangement,
                primaryActionContent = primaryActionContent,
                content = navigationItems,
            )
        },
        state = state,
        navigationSuiteType = navigationSuiteType,
        navigationBarAtop = navigationBarAtop,
        primaryActionContent = primaryActionContent,
        primaryActionContentHorizontalAlignment = primaryActionContentHorizontalAlignment,
        content = {
            Box(
                Modifier.navigationSuiteScaffoldConsumeWindowInsets(
                    navigationSuiteType,
                    navigationBarAtop,
                    state,
                ),
            ) {
                content()
            }
        },
    )
}

@Stable
private fun NavigationLabel.visible(selected: Boolean): Boolean {
    return when(this) {
        NavigationLabel.ALWAYS -> true
        NavigationLabel.SELECTED -> selected
        NavigationLabel.NONE -> false
    }
}

private val AvatarBorderWidth: Dp = 1.5.dp

/**
 * YouTube-style user avatar icon for [NavigationSuiteItem
 * ][androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteItem]
 *
 * A [UserNavigationItemIcon] renders a circular user avatar inside a NavigationSuiteItem.
 * When [selected] is `true`, an animated selection border is drawn around the avatar.
 *
 * @param selected whether the navigation item is currently selected
 * @param userAvatar URL of the user avatar
 * @param modifier the [Modifier] to be applied to this icon
 */
@Composable
private fun UserNavigationItemIcon(selected: Boolean, userAvatar: String, modifier: Modifier = Modifier) {
    var loadFailed by remember(userAvatar) { mutableStateOf(false) }
    if (userAvatar.isBlank() || loadFailed) {
        MainDestinationIcon(
            dest = MainDestination.User,
            selected = selected,
            contentDescription = stringResource(MainDestination.User.titleRes),
        )
        return
    }
    val context = LocalContext.current
    val progressAni = remember { Animatable(0f) }
    val animationSpec = MaterialTheme.motionScheme.slowEffectsSpec<Float>()
    LaunchedEffect(selected) {
        progressAni.animateTo(if (selected) 1.0f else 0f, animationSpec)
    }

    val contentColor = LocalContentColor.current
    Box(
        modifier = modifier
            .drawWithContent {
                if (progressAni.value > 0) {
                    val bWidth = (progressAni.value * AvatarBorderWidth).toPx()
                    drawCircle(contentColor, style = Stroke(bWidth, 0f, StrokeCap.Square))
                }
                drawContent()
            },
    ) {
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(userAvatar)
                .size(96)
                .build(),
            onError = { loadFailed = true },
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(Sizes.Tiny)
                .clip(CircleShape)
                .graphicsLayer {
                    if (progressAni.value > 0) {
                        val minScale = (Sizes.Tiny - AvatarBorderWidth * 2 - 0.4.dp) / Sizes.Tiny
                        scaleX = lerp(1f, minScale, fraction = progressAni.value)
                        scaleY = scaleX
                    }
                },
        )
    }
}

@Composable
private fun MainDestinationIcon(
    dest: MainDestination,
    selected: Boolean,
    contentDescription: String?,
) {
    val imageVector = when (dest) {
        MainDestination.Home, MainDestination.Explore ->
            if (selected) Icons.Rounded.Home else Icons.Outlined.Home

        MainDestination.Forums ->
            if (selected) Icons.Rounded.GridView else Icons.Outlined.GridView

        MainDestination.Notification ->
            if (selected) Icons.Rounded.Notifications else Icons.Outlined.Notifications

        MainDestination.User ->
            if (selected) Icons.Rounded.Person else Icons.Outlined.Person
    }
    Icon(
        imageVector = imageVector,
        contentDescription = contentDescription,
        modifier = Modifier.size(24.dp),
    )
}

@Composable
private fun MainNavigationItems(
    items: List<MainDestination>,
    isSelected: (MainDestination) -> Boolean,
    modifier: Modifier = Modifier,
    userAvatar: String? = null,
    onSelect: (MainDestination) -> Unit = {},
    onReSelect: (MainDestination) -> Unit = {},
    mainNavigationSuiteType: TbNavigationSuiteType = calculateMainNavigationSuiteType(),
    navigationRailState: WideNavigationRailState = rememberWideNavigationRailState(),
    bottomNavLabel: NavigationLabel = NavigationLabel.ALWAYS,
    messageCount: () -> String? = { null },
) {
    val isWindowHeightCompact = isWindowHeightCompact()
    items.fastForEach { destination ->
        val selected = isSelected(destination)
        TbNavigationSuiteItem(
            selected = selected,
            onClick = {
                if (selected) onReSelect(destination) else onSelect(destination)
            },
            icon = {
                if (destination === MainDestination.User && userAvatar != null) {
                    UserNavigationItemIcon(selected, userAvatar)
                } else {
                    MainDestinationIcon(
                        dest = destination,
                        selected = selected,
                        contentDescription = stringResource(destination.titleRes),
                    )
                }
            },
            label = if (!isWindowHeightCompact && bottomNavLabel.visible(selected)) {
                { Text(stringResource(id = destination.titleRes)) }
            } else {
                null
            },
            modifier = modifier
                .onCase(mainNavigationSuiteType == TbNavigationSuiteType.NavigationDrawer) {
                    padding(horizontal = 16.dp)
                },
            mainNavigationSuiteType = mainNavigationSuiteType,
            navigationRailState = navigationRailState,
            badge = if (destination === MainDestination.Notification) {
                {
                    messageCount()?.let { messageCountText ->
                        Badge {
                            Text(
                                text = messageCountText, // 6.sp ~ BadgeTokens.LargeLabelTextFont.fontSize
                                autoSize = TextAutoSize.StepBased(6.sp, LocalTextStyle.current.fontSize),
                                maxLines = 1
                            )
                        }
                    }
                }
            } else null,
        )
    }
}

/**
 * @return [NavigationSuiteColors] for background blurring
 *  */
@Composable
private fun mainNavigationSuiteColors(floatingNavBar: Boolean, blur: Boolean): NavigationSuiteColors {
    return TiebaLiteTheme.extendedColorScheme.run {
        NavigationSuiteDefaults.colors(
            shortNavigationBarContainerColor = if (floatingNavBar && colorScheme.isTranslucent) {
                colorScheme.vibrantFloatingNavigationBarColor.copy(alpha = 0.65f)
            } else if (floatingNavBar) {
                colorScheme.surfaceContainerHigh
            } else {
                navigationContainer.copy(alpha = 1f)
            },
            shortNavigationBarContentColor = if (floatingNavBar) {
                colorScheme.vibrantFloatingNavigationBarContentColor
            } else {
                ShortNavigationBarDefaults.contentColor
            },
            navigationBarContainerColor = navigationContainer
        )
    }
}

@Composable
private fun ExplorePrimaryAction(modifier: Modifier = Modifier, visible: Boolean, onClick: () -> Unit) {
    val screenOffset = floatingNavigationBarCompactScreenOffset
    val visibilityAnimation by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()
    )
    DefaultBackToTopFAB(
        modifier = modifier
            .graphicsLayer { // SlideIn vertically
                translationY = lerp(size.height * 2, -screenOffset.toPx(), visibilityAnimation)
            },
        visible = visible,
        size = NavigationBarHeight,
        onClick = onClick,
    )
}

// Common ScrollToTop event listener for main destinations
@Composable
inline fun <reified T: MainDestination> OnMainNavigationScrollTopEvent(
    coroutineScope: CoroutineScope = rememberCoroutineScope(),
    topAppBarState: TopAppBarState? = null,
    crossinline scrollableState: () -> ScrollableState?,
) {
    val haptic = LocalHapticFeedback.current
    onGlobalEvent<GlobalEvent.ScrollToTop>(coroutineScope, filter = { it.tag is T }) {
        val state = scrollableState()
        if (state?.canScrollBackward == true) {
            haptic.performHapticFeedback(HapticFeedbackType.KeyboardTap)
            coroutineScope.launch {
                state.scrollToTop()
            }
        }
        // Reset TopAppBarState
        topAppBarState?.contentOffset = 0f
        topAppBarState?.heightOffset = 0f
    }
}

/**
 * Creates a list of [TopAppBarState] that is remembered across compositions.
 * */
@Composable
fun rememberTopAppBarScrollBehaviors(
    size: Int,
    init: @Composable (TopAppBarState) -> TopAppBarScrollBehavior
): List<TopAppBarScrollBehavior> {
    var result: List<TopAppBarScrollBehavior> by remember(size) { mutableStateOf(emptyList()) }

    val stateList = rememberSaveable(size, saver = Saver) {
        val states = mutableListOf<TopAppBarState>()
        repeat(size) {
            states.add(TopAppBarState(-Float.MAX_VALUE, 0f, 0f))
        }
        states.toImmutableList()
    }

    if (result.isEmpty()) {
        result = stateList.fastMap { init(it) }
    }
    return result
}

/** The default [Saver] implementation for list of [TopAppBarState]. */
@Suppress("UNCHECKED_CAST")
private val Saver: Saver<List<TopAppBarState>, *> = listSaver(
    save = {
        it.mapIndexed { i, it ->
            mutableListOf(it.heightOffsetLimit, it.heightOffset, it.contentOffset)
        }.reduce { rec, list ->
            rec.apply { addAll(list) }
        }
    },
    restore = {
        assert(it.isNotEmpty())
        val states = mutableListOf<TopAppBarState>()
        var trimList = it
        val saver = (TopAppBarState.Saver as Saver<TopAppBarState, List<Float>>)
        repeat(it.size / 3) { i ->
            trimList = it.subList(i * 3, it.size)
            val state = saver.restore(trimList)!!
            states.add(state)
        }
        states.toImmutableList()
    }
)

// Pager style transition
private fun <T : Any> topTransitionSpec(
    navSuiteScaffoldState: TbNavigationSuiteScaffoldState,
    contentKeys: NavEntryContentKeyList,
    defaultSpect: ContentTransform,
): AnimatedContentTransitionScope<Scene<T>>.() -> ContentTransform = {
    val navigationSuiteType = navSuiteScaffoldState.layoutType
    var from = -1
    var to = -1
    val initialKey = initialState.entries.lastOrNull()?.contentKey
    val targetKey = targetState.entries.lastOrNull()?.contentKey
    contentKeys.fastForEachIndexed { i, dest ->
        if (from == -1 && initialKey == dest) {
            from = i
        } else if (to == -1 && targetKey == dest) {
            to = i
        }
    }
    val isPushingSearch = targetKey != null && isSearchContentKey(targetKey)
    when {
        isPushingSearch -> NavTransitions.searchEnterContentTransform()
        from == -1 || to == -1 -> defaultSpect

        navigationSuiteType.isNavigationBar -> if (from > to) SlideRtl else SlideLtr

        navigationSuiteType === TbNavigationSuiteType.None -> defaultSpect

        else -> if (from > to) SlideBtt else SlideTtb
    }
}

internal fun isSearchContentKey(key: Any): Boolean {
    if (key == Destination.Search) return true
    if (key is Pair<*, *>) {
        return key.second.toString().endsWith("Destination\$Search")
    }
    return key.toString().endsWith("Destination\$Search")
}

private fun predictiveTransition(
    navSuiteScaffoldState: TbNavigationSuiteScaffoldState,
    navTransitions: NavTransitions,
    mainDestContentKeys: List<Any>,
): AnimatedContentTransitionScope<Scene<NavKey>>.(@NavigationEvent.SwipeEdge Int) -> ContentTransform = { swipeEdge ->
    val initialKey = initialState.entries.lastOrNull()?.contentKey
    val targetKey = targetState.entries.lastOrNull()?.contentKey
    val leavingTopLevel = initialKey != null && mainDestContentKeys.contains(initialKey)
    val returningToTopLevel = targetKey != null && mainDestContentKeys.contains(targetKey)
    when {
        initialKey != null && isSearchContentKey(initialKey) ->
            NavTransitions.predictiveSearchPopContentTransform(swipeEdge)

        // Cross-tab predictive back: linear finger-tracking horizontal axis with tail-only fade.
        returningToTopLevel && !leavingTopLevel ->
            NavTransitions.predictiveCrossTabPopContentTransform(swipeEdge)

        else -> NavTransitions.predictivePopContentTransform(swipeEdge)
    }
}

private val MAIN_TAB_SPATIAL_SPEC: FiniteAnimationSpec<IntOffset>
    get() = androidx.compose.material3.MotionScheme.expressive().fastSpatialSpec()

private val MAIN_TAB_FADE_IN: EnterTransition
    get() = fadeIn(androidx.compose.material3.MotionScheme.expressive().fastEffectsSpec())

private val MAIN_TAB_FADE_OUT: ExitTransition
    get() = fadeOut(androidx.compose.material3.MotionScheme.expressive().fastEffectsSpec())

private val SlideRtl: ContentTransform by unsafeLazy {
    ContentTransform(
        slideInHorizontally(MAIN_TAB_SPATIAL_SPEC, initialOffsetX = { -it / 24 }) + MAIN_TAB_FADE_IN,
        slideOutHorizontally(MAIN_TAB_SPATIAL_SPEC, targetOffsetX = { it / 32 }) + fadeOut(
            androidx.compose.material3.MotionScheme.expressive().fastEffectsSpec(),
            targetAlpha = 0f,
        ),
        targetContentZIndex = 1f,
        sizeTransform = null,
    )
}

private val SlideLtr: ContentTransform by unsafeLazy {
    ContentTransform(
        slideInHorizontally(MAIN_TAB_SPATIAL_SPEC, initialOffsetX = { it / 24 }) + MAIN_TAB_FADE_IN,
        slideOutHorizontally(MAIN_TAB_SPATIAL_SPEC, targetOffsetX = { -it / 32 }) + fadeOut(
            androidx.compose.material3.MotionScheme.expressive().fastEffectsSpec(),
            targetAlpha = 0f,
        ),
        targetContentZIndex = 1f,
        sizeTransform = null,
    )
}

private val SlideTtb: ContentTransform by unsafeLazy {
    ContentTransform(
        slideInHorizontally(MAIN_TAB_SPATIAL_SPEC, initialOffsetX = { it / 32 }) + MAIN_TAB_FADE_IN,
        slideOutHorizontally(MAIN_TAB_SPATIAL_SPEC, targetOffsetX = { -it / 48 }) + fadeOut(
            androidx.compose.material3.MotionScheme.expressive().fastEffectsSpec(),
            targetAlpha = 0f,
        ),
        targetContentZIndex = 1f,
        sizeTransform = null,
    )
}

private val SlideBtt: ContentTransform by unsafeLazy {
    ContentTransform(
        slideInHorizontally(MAIN_TAB_SPATIAL_SPEC, initialOffsetX = { -it / 32 }) + MAIN_TAB_FADE_IN,
        slideOutHorizontally(MAIN_TAB_SPATIAL_SPEC, targetOffsetX = { it / 48 }) + fadeOut(
            androidx.compose.material3.MotionScheme.expressive().fastEffectsSpec(),
            targetAlpha = 0f,
        ),
        targetContentZIndex = 1f,
        sizeTransform = null,
    )
}

private val PopReturnTransitions: ContentTransform by unsafeLazy { NavTransitions.DefaultTransitions.popTransitionSpec }

@ReadOnlyComposable
@Composable
private fun calculateMainNavigationSuiteType(): TbNavigationSuiteType {
    val uiSettings = LocalUISettings.current
    return TbNavigationSuiteType.fromNavigationSuiteType(
        type = calculateNavigationType(LocalWindowAdaptiveInfo.current),
        floating = uiSettings.bottomNavFloating,
        noLabel = uiSettings.bottomNavLabel == NavigationLabel.NONE
    )
}

private val TbNavigationSuiteType.isNavigationBar
    get() = when (this) {
        TbNavigationSuiteType.FloatingNavigationBar,
        TbNavigationSuiteType.FloatingNavigationBarCompact,
        TbNavigationSuiteType.ShortNavigationBarCompact,
        TbNavigationSuiteType.ShortNavigationBarMedium,
        TbNavigationSuiteType.NavigationBar -> true
        else -> false
    }

@Preview("MainNavigationItems", device = Devices.PIXEL_TABLET)
@Composable
private fun MainNavigationItemsPreview() = TiebaLiteTheme {
    val destinations = MainPageTopDestinations
    val isSelected: (MainDestination) -> Boolean = { it == MainDestination.Home }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
            TbNavigationSuiteType.WideNavigationRailCollapsed,
            TbNavigationSuiteType.WideNavigationRailExpanded,
            TbNavigationSuiteType.NavigationRail,
            TbNavigationSuiteType.NavigationDrawer,
        )
        .forEach { type ->
            TbNavigationSuite(type, verticalArrangement = Arrangement.Center) {
                MainNavigationItems(destinations, isSelected, mainNavigationSuiteType = type)
            }
        }
    }
}

@Preview("MainBottomNavigationItems", device = Devices.PIXEL_9)
@Composable
private fun MainBottomNavigationItemsPreview() = TiebaLiteTheme {
    val destinations = MainPageTopDestinations
    val isSelected: (MainDestination) -> Boolean = { it == MainDestination.Home }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
            TbNavigationSuiteType.FloatingNavigationBar,
            TbNavigationSuiteType.FloatingNavigationBarCompact,
            TbNavigationSuiteType.ShortNavigationBarCompact,
            TbNavigationSuiteType.ShortNavigationBarMedium,
            TbNavigationSuiteType.NavigationBar,
        )
        .forEach { type ->
            TbNavigationSuite(type, verticalArrangement = Arrangement.Center) {
                MainNavigationItems(destinations, isSelected, mainNavigationSuiteType = type)
            }
        }
    }
}
