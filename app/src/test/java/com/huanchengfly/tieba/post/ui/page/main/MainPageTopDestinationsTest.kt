package com.huanchengfly.tieba.post.ui.page.main

import com.huanchengfly.tieba.post.ui.page.main.MainDestination
import org.junit.Assert.assertEquals
import org.junit.Test

class MainPageTopDestinationsTest {
    @Test
    fun bottomBarAlwaysHasFourTabsInCanonicalOrder() {
        assertEquals(
            listOf(
                MainDestination.Home,
                MainDestination.Forums,
                MainDestination.Notification,
                MainDestination.User,
            ),
            MainPageTopDestinations,
        )
        assertEquals(4, MainPageTopDestinations.distinct().size)
    }
}
