package com.huanchengfly.tieba.post.ui.widgets.compose

import com.huanchengfly.tieba.post.core.designsystem.component.dropdownTriangleRotationTarget
import com.huanchengfly.tieba.post.ui.page.main.home.AggregateCapsuleLogic
import com.huanchengfly.tieba.post.ui.splash.splashBubbleVectorScale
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
    fun checkedItemSelectsAndTappingSelectedItemDismissesMenu() {
        assertEquals(
            AggregateCapsuleLogic.FilterItemCheckAction.SELECT,
            AggregateCapsuleLogic.filterItemCheckAction(checked = true),
        )
        assertEquals(
            AggregateCapsuleLogic.FilterItemCheckAction.DISMISS,
            AggregateCapsuleLogic.filterItemCheckAction(checked = false),
        )
    }

    @Test
    fun bubbleFallbackVectorScaleMatchesLauncherIconProportions() {
        // Canvas base radius 64.4px: full pop-in must map 108-unit icon space by baseR/44 ≈ 1.464,
        // not ~1x (which shrank the bubble 4x+ on high-density screens).
        val full = splashBubbleVectorScale(baseRadiusPx = 64.4f, bubbleProgress = 1f)
        assertEquals(64.4f / 44f, full, 0.001f)
        assertTrue(full > 1.4f)
        // Start of the entrance is 52% of that scale.
        val start = splashBubbleVectorScale(baseRadiusPx = 64.4f, bubbleProgress = 0f)
        assertEquals((64.4f / 44f) * 0.52f, start, 0.001f)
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
