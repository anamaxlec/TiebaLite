package com.huanchengfly.tieba.post.ui.widgets.compose

import com.huanchengfly.tieba.post.core.designsystem.component.dropdownTriangleRotationTarget
import com.huanchengfly.tieba.post.ui.page.main.home.AggregateCapsuleLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class M3EDropdownTriangleTest {

    @Test
    fun collapsedPointsDownAndExpandedFlipsHalfTurn() {
        assertEquals(0f, dropdownTriangleRotationTarget(expanded = false), 0f)
        assertEquals(180f, dropdownTriangleRotationTarget(expanded = true), 0f)
    }

    @Test
    fun aggregateFilterMenuGroupHasAllThenForumsWithAllSelected() {
        val entries = AggregateCapsuleLogic.filterMenuEntries(
            forumNames = listOf("都市传说", "f1", "台风"),
            selectedForumFilter = null,
        )
        assertEquals(4, entries.size)
        assertNull(entries[0].forumName)
        assertTrue(entries[0].selected)
        assertEquals(listOf("都市传说", "f1", "台风"), entries.drop(1).map { it.forumName })
        assertTrue(entries.drop(1).none { it.selected })
    }

    @Test
    fun aggregateFilterMenuGroupSelectsExactlyOneForum() {
        val entries = AggregateCapsuleLogic.filterMenuEntries(
            forumNames = listOf("都市传说", "f1", "台风"),
            selectedForumFilter = "f1",
        )
        assertFalse(entries[0].selected)
        assertEquals(listOf("f1"), entries.filter { it.selected }.map { it.forumName })
    }

    @Test
    fun aggregateFilterMenuGroupFallsBackToAllForStaleFilter() {
        val entries = AggregateCapsuleLogic.filterMenuEntries(
            forumNames = listOf("台风"),
            selectedForumFilter = "已排除的吧",
        )
        assertTrue(entries[0].selected)
        assertFalse(entries[1].selected)
    }

    @Test
    fun aggregateFilterMenuGroupWithoutForumsStillHasSelectableAllEntry() {
        val entries = AggregateCapsuleLogic.filterMenuEntries(
            forumNames = emptyList(),
            selectedForumFilter = null,
        )
        assertEquals(1, entries.size)
        assertNull(entries.single().forumName)
        assertTrue(entries.single().selected)
    }
}
