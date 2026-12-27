package com.huanchengfly.tieba.post.ui.page.main.home

import com.huanchengfly.tieba.post.R
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeAggregateTabOrderTest {
    @Test
    fun homeTabsAreAggregateConcernHotInExactOrder() {
        assertEquals(3, AggregateTab.entries.size)
        assertEquals(
            listOf(R.string.title_aggregate, R.string.title_concern, R.string.title_hot),
            AggregateTab.entries.map { it.labelRes },
        )
        assertEquals("Aggregate", AggregateTab.entries[0].name)
        assertEquals("Concern", AggregateTab.entries[1].name)
        assertEquals("Hot", AggregateTab.entries[2].name)
    }

    @Test
    fun aggregateTabIsIndexZeroDefaultForEveryone() {
        assertEquals(0, AggregateTab.Aggregate.ordinal)
        assertEquals(1, AggregateTab.Concern.ordinal)
        assertEquals(2, AggregateTab.Hot.ordinal)
    }
}
