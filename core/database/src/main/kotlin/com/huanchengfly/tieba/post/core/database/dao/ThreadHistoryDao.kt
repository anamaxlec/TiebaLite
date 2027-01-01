package com.huanchengfly.tieba.post.core.database.dao

import androidx.paging.PagingSource
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import androidx.room.Upsert
import com.huanchengfly.tieba.post.core.database.model.ThreadHistory

/**
 * Data Access Object for the thread history table.
 */
@Dao
interface ThreadHistoryDao {

    /**
     * Insert or update a history record in the database. If a history already exists, replace it.
     *
     * @param history the history to be inserted or updated.
     */
    @Upsert
    suspend fun upsert(history: ThreadHistory)

    @Query("DELETE FROM thread_history")
    suspend fun deleteAll()

    /**
     * Delete a history record by id.
     *
     * @return the number of history record deleted. This should always be 1.
     */
    @Query("DELETE FROM thread_history WHERE id = :threadId")
    suspend fun deleteById(threadId: Long): Int

    @Query("DELETE FROM thread_history WHERE id in (:idList)")
    suspend fun deleteByIdList(idList: List<Long>): Int

    /**
     * Get thread history paging source.
     * */
    @Query("SELECT * FROM thread_history ORDER BY timestamp DESC")
    fun pagingSourceSorted(): PagingSource<Int, ThreadHistory>

    /**
     * Select all history from the thread history table.
     */
    @Query("SELECT * FROM thread_history ORDER BY timestamp DESC")
    suspend fun getAllSorted(): List<ThreadHistory>

    @Query("SELECT floor, pid, is_see_lz AS isSeeLz FROM thread_history WHERE id = :threadId LIMIT 1")
    suspend fun getFloorHistoryByThreadId(threadId: Long): ThreadFloorHistoryPojo?

    /**
     * Observes every thread read baseline (thread id -> reply count saved when the thread was left).
     * A null [ThreadReadBaseline.lastReplyNum] represents a legacy record written before the column existed.
     */
    @Query("SELECT id, last_reply_num FROM thread_history")
    fun observeReadBaselines(): Flow<List<ThreadReadBaseline>>

    @Query("""
        SELECT * FROM thread_history
        WHERE name  LIKE '%' || :keyword || '%' ESCAPE '\'
           OR forum LIKE '%' || :keyword || '%' ESCAPE '\'
           OR title LIKE '%' || :keyword || '%' ESCAPE '\'
        ORDER BY timestamp DESC
    """)
    fun pagingSourceSearch(keyword: String): PagingSource<Int, ThreadHistory>
}

data class ThreadFloorHistoryPojo(
    val floor: Int,
    val pid: Long,
    val isSeeLz: Boolean = false,
)

data class ThreadReadBaseline(
    val id: Long,
    @ColumnInfo(name = "last_reply_num")
    val lastReplyNum: Int?,
)
