package com.huanchengfly.tieba.post.ui.page

import androidx.compose.animation.animateBounds
import androidx.compose.animation.ContentTransform
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.LookaheadScope
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.window.DialogProperties
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.DialogSceneStrategy
import androidx.navigation3.ui.NavDisplay
import com.huanchengfly.tieba.post.ui.common.NavTransitions
import com.huanchengfly.tieba.post.ui.common.PREDICTIVE_CARD_CLIP_DISABLED_METADATA_KEY
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.core.data.model.NotificationsType
import com.huanchengfly.tieba.post.core.designsystem.component.PainterDetailPlaceholder
import com.huanchengfly.tieba.post.core.media.state.LocalVideoPreviewState
import com.huanchengfly.tieba.post.core.navigation.LocalNavigator
import com.huanchengfly.tieba.post.core.navigation.Navigator
import com.huanchengfly.tieba.post.core.navigation.containsScene
import com.huanchengfly.tieba.post.core.navigation.popUpNavigate
import com.huanchengfly.tieba.post.core.ui.layout.AdaptiveThreadContainer
import com.huanchengfly.tieba.post.core.ui.modifier.onCase
import com.huanchengfly.tieba.post.core.ui.scenes.DetailPaneBackHandlerSceneDecoratorStrategy
import com.huanchengfly.tieba.post.ui.models.user.EditProfile
import com.huanchengfly.tieba.post.ui.page.dialogs.CopyTextDialogPage
import com.huanchengfly.tieba.post.ui.page.forum.ForumPage
import com.huanchengfly.tieba.post.ui.page.forum.detail.ForumDetailPage
import com.huanchengfly.tieba.post.ui.page.forum.rule.ForumRuleDetailPage
import com.huanchengfly.tieba.post.ui.page.forum.searchpost.ForumSearchPostPage
import com.huanchengfly.tieba.post.ui.page.history.HistoryPage
import com.huanchengfly.tieba.post.ui.page.hottopic.detail.TopicDetailPage
import com.huanchengfly.tieba.post.ui.page.hottopic.list.HotTopicListPage
import com.huanchengfly.tieba.post.ui.page.login.LoginPage
import com.huanchengfly.tieba.post.ui.page.main.MainDestination
import com.huanchengfly.tieba.post.ui.page.main.explore.createThreadClickListeners
import com.huanchengfly.tieba.post.ui.page.main.notifications.NotificationsPage
import com.huanchengfly.tieba.post.ui.page.reply.ReplyPageBottomSheet
import com.huanchengfly.tieba.post.ui.page.report.ReportPage
import com.huanchengfly.tieba.post.ui.page.search.SearchPage
import com.huanchengfly.tieba.post.ui.page.settings.theme.AppThemePage
import com.huanchengfly.tieba.post.ui.page.subposts.SubPostsPage
import com.huanchengfly.tieba.post.ui.page.thread.ThreadPage
import com.huanchengfly.tieba.post.ui.page.threadstore.ThreadStorePage
import com.huanchengfly.tieba.post.ui.page.user.UserProfilePage
import com.huanchengfly.tieba.post.ui.page.user.edit.EditProfilePage
import com.huanchengfly.tieba.post.ui.page.user.fans.UserFansPage
import com.huanchengfly.tieba.post.ui.page.user.followlist.FollowListPage
import com.huanchengfly.tieba.post.ui.page.user.post.UserPostPage
import com.huanchengfly.tieba.post.ui.page.webview.WebViewPage
import com.huanchengfly.tieba.post.ui.page.welcome.WelcomeScreen

@Composable
context(lookaheadScope: LookaheadScope)
fun EntryProviderScope<NavKey>.appEntry(
    isListDetail: Boolean,
    navigator: Navigator,
    reduceMotion: Boolean = false,
) {
    val onBack: () -> Unit = navigator::navigateUp
    val detailPaneMetadata = ListDetailSceneStrategy.detailPane() +
            DetailPaneBackHandlerSceneDecoratorStrategy.backHandler()

    entry<Destination.AppTheme> {
        AppThemePage(navigator::navigateUp)
    }

    entry<Destination.CopyText> { navKey ->
        CopyTextDialogPage(text = navKey.text, onBack = onBack)
    }

    val forumListPaneMetadata = ListDetailSceneStrategy.listPane(
        detailPlaceholder = {
            PainterDetailPlaceholder(painter = painterResource(R.drawable.online_discussion))
        }
    )
    entry<Destination.Forum>(
        metadata = when {
            navigator.containsScene<Destination.Forum, Destination.Thread>() -> forumListPaneMetadata

            navigator.containsScene<Destination.Search, Destination.Forum>() -> detailPaneMetadata

            else -> forumListPaneMetadata
        },
    ) { navKey ->
        ForumPage(
            modifier = Modifier
                .onCase(isListDetail) { animateBounds(lookaheadScope) },
            forumName = navKey.forumName,
            avatarUrl = navKey.avatar,
            transitionKey = navKey.transitionKey,
            navigator = navigator
        )
    }

    entry<Destination.ForumDetail> { navKey ->
        AdaptiveThreadContainer {
            ForumDetailPage(
                forumName = navKey.forumName,
                onManagerClicked = { navigator.navigate(Destination.UserProfile(uid = it)) },
                onBack = onBack,
            )
        }
    }

    entry<Destination.ForumRuleDetail>(
        metadata = ListDetailSceneStrategy.detailPane(),
    ) { navKey ->
        ForumRuleDetailPage(
            forumId = navKey.forumId,
            onBack = onBack,
            onNavigateUser = { navigator.navigate(Destination.UserProfile(user = it)) }
        )
    }

    entry<Destination.ForumSearchPost>(
        metadata = NavDisplay.transitionSpec { NavTransitions.searchEnterContentTransform() } +
            NavDisplay.popTransitionSpec { NavTransitions.searchPopContentTransform() } +
            NavDisplay.predictivePopTransitionSpec { swipeEdge ->
                NavTransitions.predictiveSearchPopContentTransform(swipeEdge)
            } + mapOf(PREDICTIVE_CARD_CLIP_DISABLED_METADATA_KEY to true),
    ) { navKey ->
        ForumSearchPostPage(
            forumName = navKey.forumName,
            forumId = navKey.forumId,
            navigator = navigator,
        )
    }

    entry<Destination.History>(metadata = ListDetailSceneStrategy.listPane()) {
        HistoryPage(
            onBack = onBack,
            onNavigateHistory = { navigator.popUpNavigate<Destination.History>(it) },
        )
    }

    entry<Destination.HotTopicList>() {
        HotTopicListPage(onBack, onNavigateHotTopic = navigator::navigate)
    }

    entry<Destination.HotTopicDetail>(
        metadata = ListDetailSceneStrategy.listPane()
    ) { navKey ->
        TopicDetailPage(
            topicId = navKey.topicId,
            topicName = navKey.topicName,
            onBack = onBack,
            threadClickListeners = run {
                val context = androidx.compose.ui.platform.LocalContext.current
                val heroCoordinator = com.huanchengfly.tieba.post.core.ui.animation.LocalHeroTransitionCoordinator.current
                remember(navigator, context, heroCoordinator, navKey.topicId) {
                    createThreadClickListeners(
                        onNavigate = navigator::navigate,
                        heroScope = "hottopic_${navKey.topicId}",
                        heroCoordinator = heroCoordinator,
                        context = context,
                    )
                }
            },
        )
    }

    entry<Destination.Login> {
        LoginPage(onBack = onBack)
    }

    entry<Destination.Notification>(
        metadata = ListDetailSceneStrategy.listPane(
            detailPlaceholder = {
                PainterDetailPlaceholder(painter = painterResource(R.drawable.empty_mailbox))
            }
        )
    ) { navKey ->
        val notificationsType = NotificationsType.entries[navKey.type]
        NotificationsPage(
            initialPage = notificationsType,
            fromHome = false,
            onBack = onBack,
            onNavigate = navigator::navigate
        )
    }

    entry<Destination.Reply>(
        metadata = DialogSceneStrategy.dialog(
            DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ),
    ) { navKey ->
        ReplyPageBottomSheet(navKey, onBack = navigator::navigateUp)
    }

    entry<Destination.Report> { navKey ->
        ReportPage(postId = navKey.postId, onBack, onNavigate = navigator::navigate)
    }

    entry<Destination.Search>(
        metadata = ListDetailSceneStrategy.listPane() +
            NavDisplay.transitionSpec { NavTransitions.searchEnterContentTransform() } +
            NavDisplay.popTransitionSpec { NavTransitions.searchPopContentTransform() } +
            NavDisplay.predictivePopTransitionSpec { swipeEdge ->
                NavTransitions.predictiveSearchPopContentTransform(swipeEdge)
            } + mapOf(PREDICTIVE_CARD_CLIP_DISABLED_METADATA_KEY to true),
    ) {
        SearchPage(navigator)
    }

    entry<Destination.SubPosts>(
        metadata = detailPaneMetadata,
    ) { navKey ->
        SubPostsPage(navKey, navigator)
    }

    val threadHeroCoordinator = com.huanchengfly.tieba.post.core.ui.animation.LocalHeroTransitionCoordinator.current
    entry<Destination.Thread>(
        metadata = (if (isListDetail && navigator.containsScene<Destination.Thread, Destination.SubPosts>()) {
            ListDetailSceneStrategy.listPane()
        } else {
            detailPaneMetadata
        }) + NavDisplay.transitionSpec {
            val hasSharedCard = threadHeroCoordinator?.activeThreadCardKey != null
            if (reduceMotion || !hasSharedCard) {
                NavTransitions.DefaultTransitions.transitionSpec
            } else {
                ContentTransform(
                    targetContentEnter = androidx.compose.animation.EnterTransition.None,
                    initialContentExit = scaleOut(
                        androidx.compose.animation.core.tween(
                            durationMillis = com.huanchengfly.tieba.post.ui.common.ThreadSharedContainerGeometry.CONTAINER_DURATION_MS,
                            easing = FastOutSlowInEasing,
                        ),
                        targetScale = 0.96f,
                    ),
                    targetContentZIndex = 1f,
                    sizeTransform = null,
                )
            }
        } + NavDisplay.popTransitionSpec {
            val hasSharedCard = threadHeroCoordinator?.activeThreadCardKey != null
            if (reduceMotion) {
                NavTransitions.SlideTransitions.popTransitionSpec
            } else if (hasSharedCard) {
                // Bidirectional M3E Container Transform return: keep underlying feed stationary
                // (symmetric 0.96 -> 1.0 depth lift + subtle dim scrim unveiling, zero horizontal shift)
                // while sharedBounds collapses ThreadPage straight back into the originating FeedCard.
                // If the card is off-screen/unmatched, initialContentExit smoothly falls back to solid
                // full-width right slide-out.
                val dur = com.huanchengfly.tieba.post.ui.common.ThreadSharedContainerGeometry.CONTAINER_DURATION_MS
                ContentTransform(
                    targetContentEnter = androidx.compose.animation.scaleIn(
                        animationSpec = androidx.compose.animation.core.tween(dur, easing = FastOutSlowInEasing),
                        initialScale = 0.96f,
                    ) + androidx.compose.animation.unveilIn(
                        animationSpec = androidx.compose.animation.core.tween(dur, easing = FastOutSlowInEasing),
                        initialColor = androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.14f),
                    ),
                    initialContentExit = androidx.compose.animation.slideOutHorizontally(
                        animationSpec = androidx.compose.animation.core.tween(dur, easing = FastOutSlowInEasing),
                        targetOffsetX = { it },
                    ),
                    targetContentZIndex = -1f,
                    sizeTransform = null,
                )
            } else {
                NavTransitions.DefaultTransitions.popTransitionSpec
            }
        } + NavDisplay.predictivePopTransitionSpec { swipeEdge ->
            val hasSharedCard = threadHeroCoordinator?.activeThreadCardKey != null
            if (reduceMotion || !hasSharedCard) {
                NavTransitions.predictivePopContentTransform(swipeEdge)
            } else {
                // Drive the bidirectional sharedBounds container transform directly from edge-swipe
                // predictive back (both quick edge swipes and slow drags), keeping the underlying
                // feed anchored (0.96 -> 1.0 + linear scrim) with solid off-screen fallback if unmatched.
                val dur = com.huanchengfly.tieba.post.ui.common.ThreadSharedContainerGeometry.CONTAINER_DURATION_MS
                ContentTransform(
                    targetContentEnter = androidx.compose.animation.scaleIn(
                        animationSpec = androidx.compose.animation.core.tween(
                            durationMillis = dur,
                            easing = androidx.compose.animation.core.LinearEasing,
                        ),
                        initialScale = 0.96f,
                    ) + androidx.compose.animation.unveilIn(
                        animationSpec = androidx.compose.animation.core.tween(
                            durationMillis = dur,
                            easing = androidx.compose.animation.core.LinearEasing,
                        ),
                        initialColor = androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.16f),
                    ),
                    initialContentExit = androidx.compose.animation.slideOutHorizontally(
                        animationSpec = androidx.compose.animation.core.tween(
                            durationMillis = dur,
                            easing = com.huanchengfly.tieba.post.ui.common.PredictiveBackGeometry.ExitOffsetEasing,
                        ),
                        targetOffsetX = {
                            (com.huanchengfly.tieba.post.ui.common.PredictiveBackGeometry
                                .outgoingCommitExitOffsetFraction(swipeEdge) * it).toInt()
                        },
                    ),
                    targetContentZIndex = -1f,
                    sizeTransform = null,
                )
            }
        },
    ) { navKey ->
        ThreadPage(
            modifier = Modifier
                .onCase(isListDetail) { animateBounds(lookaheadScope) },
            navKey = navKey,
            navigator = navigator,
        )
    }

    entry<Destination.ThreadStore> {
        ThreadStorePage(navigator)
    }

    entry<Destination.EditProfile> {
        EditProfilePage(onBackPressed = onBack)
    }

    entry<Destination.UserFans> { navKey ->
        UserFansPage(
            uid = navKey.uid,
            onBack = onBack,
            onUserClicked = { navigator.navigate(Destination.UserProfile(uid = it)) }
        )
    }

    entry<Destination.UserFollowList> { navKey ->
        FollowListPage(
            uid = navKey.uid,
            onBack = onBack,
            onUserClicked = { navigator.navigate(Destination.UserProfile(uid = it)) }
        )
    }

    entry<Destination.UserPosts> { navKey ->
        UserPostPage(
            uid = navKey.uid,
            onNavigate = navigator::navigate,
            onBack = onBack,
        )
    }

    entry<Destination.UserProfile>() { navKey ->
        CompositionLocalProvider(
            LocalVideoPreviewState provides null,
            LocalNavigator provides navigator,
        ) {
            UserProfilePage(params = navKey, navigator)
        }
    }

    entry<Destination.WebView> { navKey ->
        WebViewPage(
            initialUrl = navKey.initialUrl,
            customClient = navKey.customClient,
            onBack = onBack,
            onNavigate = navigator::navigate,
        )
    }

    entry<Destination.Welcome> {
        WelcomeScreen(
            onNavigateAppTheme = { navigator.navigate(Destination.AppTheme) },
            onNavigateLogin = {
                navigator.state.currentSubStack.clear()
                navigator.navigate(MainDestination.Home)
                navigator.navigate(Destination.Login)
            },
            onNavigateMain = { navigator.navigate(MainDestination.Home) }
        )
    }
}
