package com.huanchengfly.tieba.post.ui.page.main.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AggregateCapsuleLogicTest {

    @Test
    fun tappingAggregateOnOtherTabOnlySwitchesTab() {
        assertEquals(
            AggregateCapsuleLogic.ClickAction.SWITCH_TO_AGGREGATE,
            AggregateCapsuleLogic.clickAction(isAggregateSelected = false, hasForums = true),
        )
        assertEquals(
            AggregateCapsuleLogic.ClickAction.SWITCH_TO_AGGREGATE,
            AggregateCapsuleLogic.clickAction(isAggregateSelected = false, hasForums = false),
        )
    }

    @Test
    fun tappingAggregateWhenAlreadySelectedOpensFilterMenu() {
        assertEquals(
            AggregateCapsuleLogic.ClickAction.TOGGLE_MENU,
            AggregateCapsuleLogic.clickAction(isAggregateSelected = true, hasForums = true),
        )
        assertTrue(AggregateCapsuleLogic.menuExpandedAfterClick(false))
        assertFalse(AggregateCapsuleLogic.menuExpandedAfterClick(true))
    }

    @Test
    fun guestWithoutForumsNeverOpensMenu() {
        assertEquals(
            AggregateCapsuleLogic.ClickAction.SWITCH_TO_AGGREGATE,
            AggregateCapsuleLogic.clickAction(isAggregateSelected = true, hasForums = false),
        )
    }

    @Test
    fun capsuleLabelShowsSelectedForumOnlyWhileAggregateSelected() {
        assertEquals(
            "都市传说",
            AggregateCapsuleLogic.capsuleLabel("聚合", true, true, "都市传说"),
        )
        // 全部 / no filter -> default tab title
        assertEquals("聚合", AggregateCapsuleLogic.capsuleLabel("聚合", true, true, null))
        assertEquals("聚合", AggregateCapsuleLogic.capsuleLabel("聚合", true, true, "  "))
        // Not on aggregate tab -> always default label, even if a filter is remembered
        assertEquals("聚合", AggregateCapsuleLogic.capsuleLabel("聚合", false, true, "都市传说"))
        // No aggregate sources -> default label
        assertEquals("聚合", AggregateCapsuleLogic.capsuleLabel("聚合", true, false, "都市传说"))
    }

    @Test
    fun dropdownIndicatorOnlyShownOnSelectedAggregateWithForums() {
        assertTrue(AggregateCapsuleLogic.showDropdownIndicator(true, true))
        assertFalse(AggregateCapsuleLogic.showDropdownIndicator(false, true))
        assertFalse(AggregateCapsuleLogic.showDropdownIndicator(true, false))
    }

    @Test
    fun staleOrBlankFilterIsNormalizedToAll() {
        val forums = listOf("都市传说", "f1")
        assertEquals("都市传说", AggregateCapsuleLogic.normalizedFilter("都市传说", forums))
        assertNull(AggregateCapsuleLogic.normalizedFilter("已排除的吧", forums))
        assertNull(AggregateCapsuleLogic.normalizedFilter("", forums))
        assertNull(AggregateCapsuleLogic.normalizedFilter(null, forums))
    }

    @Test
    fun capsuleStateEffectiveFilterClampsToActiveForums() {
        val state = AggregateCapsuleLogic.CapsuleState(
            hasForums = true,
            forumNames = listOf("台风", "电纸书"),
            selectedForumFilter = "都市传说",
        )
        assertNull(state.effectiveFilter)

        val kept = state.copy(selectedForumFilter = "电纸书")
        assertEquals("电纸书", kept.effectiveFilter)
    }
}
