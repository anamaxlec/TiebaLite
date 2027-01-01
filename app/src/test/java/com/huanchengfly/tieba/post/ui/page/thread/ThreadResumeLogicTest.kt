package com.huanchengfly.tieba.post.ui.page.thread

import com.huanchengfly.tieba.post.core.database.dao.ThreadFloorHistoryPojo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ThreadResumeLogicTest {

    @Test
    fun loadedTargetWithoutSeeLzChangeNeedsNoReload() {
        val decision = ThreadResumeLogic.decide(
            currentSeeLz = false,
            loadedPostIds = setOf(100L, 200L),
            history = ThreadFloorHistoryPojo(floor = 12, pid = 200L, isSeeLz = false),
        )
        assertNotNull(decision)
        assertFalse(decision!!.needsReload)
        assertFalse(decision.seeLz)
        assertEquals(200L, decision.targetPid)
        assertEquals(12, decision.targetFloor)
    }

    @Test
    fun unloadedTargetNeedsReloadAndRestoresSeeLz() {
        val decision = ThreadResumeLogic.decide(
            currentSeeLz = false,
            loadedPostIds = setOf(100L),
            history = ThreadFloorHistoryPojo(floor = 12, pid = 200L, isSeeLz = true),
        )
        assertNotNull(decision)
        assertTrue(decision!!.needsReload)
        assertTrue(decision.seeLz)
        assertEquals(200L, decision.targetPid)
    }

    @Test
    fun seeLzChangeAloneTriggersReload() {
        val decision = ThreadResumeLogic.decide(
            currentSeeLz = true,
            loadedPostIds = setOf(200L),
            history = ThreadFloorHistoryPojo(floor = 12, pid = 200L, isSeeLz = false),
        )
        assertNotNull(decision)
        assertTrue(decision!!.needsReload)
        assertFalse(decision.seeLz)
    }

    @Test
    fun firstFloorOrMissingPidIsNotResumable() {
        assertNull(
            ThreadResumeLogic.decide(
                currentSeeLz = false,
                loadedPostIds = emptySet(),
                history = ThreadFloorHistoryPojo(floor = 0, pid = 200L, isSeeLz = false),
            )
        )
        assertNull(
            ThreadResumeLogic.decide(
                currentSeeLz = false,
                loadedPostIds = emptySet(),
                history = ThreadFloorHistoryPojo(floor = 1, pid = 0L, isSeeLz = false),
            )
        )
    }
}
