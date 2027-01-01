package com.huanchengfly.tieba.post.core.database

import androidx.room.migration.AutoMigrationSpec
import androidx.sqlite.SQLiteConnection
import com.huanchengfly.tieba.post.core.database.model.BlockForum
import com.huanchengfly.tieba.post.core.database.model.ThreadHistory
import com.huanchengfly.tieba.post.core.database.model.UserProfile

@Suppress("ClassName")
internal object DatabaseMigrations {

    /**
     * [ThreadHistory] add forum column
     *
     * @since 4.0.0-beta.4
     */
    class Migration_1_2 : AutoMigrationSpec {
        override fun onPostMigrate(connection: SQLiteConnection) {
        }
    }

    /**
     * [UserProfile] add days_tofree column
     * [com.huanchengfly.tieba.post.core.database.model.Account] add days_tofree column
     *
     * @since 4.0.0-beta.4.3
     */
    class Migration_2_3 : AutoMigrationSpec {
        override fun onPostMigrate(connection: SQLiteConnection) {
        }
    }

    /**
     * [BlockForum] new Entity
     *
     * @since 4.0.0-beta.4.4
     */
    class Migration_3_4 : AutoMigrationSpec {
        override fun onPostMigrate(connection: SQLiteConnection) {
        }
    }
    /**
     * [ThreadHistory] add floor, thumbnail columns
     *
     * @since 4.0.0-beta.7
     */
    class Migration_4_5 : AutoMigrationSpec {
        override fun onPostMigrate(connection: SQLiteConnection) {
        }
    }

    /**
     * [ThreadHistory] add nullable last_reply_num column.
     * Existing rows keep NULL; UI treats NULL as "baseline unknown, do not report new replies".
     *
     * @since 1.0.4
     */
    class Migration_5_6 : AutoMigrationSpec {
        override fun onPostMigrate(connection: SQLiteConnection) {
            // ALTER TABLE ADD COLUMN with DEFAULT NULL is additive: existing rows keep NULL.
        }
    }
}