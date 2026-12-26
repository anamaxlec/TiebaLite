package com.huanchengfly.tieba.post.ui.page.main

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

sealed interface MainDestination: NavKey {

    /** Tab 1: Re:Source-style aggregate feed (pinned forum pills + 置顶/关注/推荐/热榜). */
    @Serializable
    data object Home: MainDestination

    /** Tab 2: All followed forums (pinned management, one-key sign, list/grid switch). */
    @Serializable
    data object Forums: MainDestination

    /** Legacy explore route, kept addressable for deep links and direct navigation. */
    @Serializable
    data object Explore: MainDestination

    @Serializable
    data object Notification: MainDestination

    @Serializable
    data object User: MainDestination
}