package com.huanchengfly.tieba.post.utils

import androidx.annotation.WorkerThread
import com.huanchengfly.tieba.post.utils.AppConfigBackupLogic.toValues
import com.huanchengfly.tieba.post.core.data.repository.user.SettingsRepository
import com.huanchengfly.tieba.post.core.database.dao.BlockDao
import com.huanchengfly.tieba.post.core.database.dao.LikedForumDao
import com.huanchengfly.tieba.post.core.database.dao.TransactionRunner
import com.huanchengfly.tieba.post.core.database.model.BlockForum
import com.huanchengfly.tieba.post.core.database.model.BlockKeyword
import com.huanchengfly.tieba.post.core.database.model.TopForum
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Result counts of a full-config import (after merge with existing local rules).
 */
data class AppConfigImportSummary(
    val forumRuleCount: Int,
    val keywordRuleCount: Int,
    val userRuleCount: Int,
    val pinnedForumCount: Int,
)

/**
 * Full app configuration JSON export / import.
 *
 * Export covers DataStore-backed user preferences (theme / UI / habits / privacy / block toggles /
 * aggregate feed customization / sign config / font scale / little tail), all block rules and
 * locally pinned forum ids. Account credentials and identifiers are never read or written here.
 *
 * Import validates the whole payload before touching any state, then merges block rules and
 * pinned forums (deduplicated, imported entries win on key conflicts) and applies settings.
 */
object AppConfigBackupUtil {

    const val MIME_TYPE = "application/json"
    private const val FILE_PREFIX = "TiebaLite_config_"

    fun getBackupFileName(date: Date = Date()): String {
        val format = SimpleDateFormat("yy-MM-dd_HH-mm-ss", Locale.ENGLISH).apply {
            timeZone = TimeZone.getDefault()
        }
        return "${FILE_PREFIX}${format.format(date)}.json"
    }

    @WorkerThread
    suspend fun export(
        settingsRepository: SettingsRepository,
        blockDao: BlockDao,
        likedForumDao: LikedForumDao,
        transaction: TransactionRunner,
        timestamp: Long,
        appVersionName: String,
        appVersionCode: Long,
        output: OutputStream,
    ): AppConfigBackup = withContext(Dispatchers.IO) {
        val settings = readSettings(settingsRepository)
        val (forums, keywords, users) = transaction {
            Triple(blockDao.getForums(), blockDao.getAllKeywords(), blockDao.getAllUsers())
        }
        val pinned = likedForumDao.getPinnedForums()
        val backup = AppConfigBackupLogic.createBackup(
            settings = settings,
            forums = forums,
            keywords = keywords,
            users = users,
            pinnedForumIds = pinned,
            exportedAt = if (timestamp > 0L) timestamp else System.currentTimeMillis(),
            appVersionName = appVersionName,
            appVersionCode = appVersionCode,
        )
        val json = AppConfigBackupLogic.encode(backup)
        output.write(json.toByteArray(Charsets.UTF_8))
        output.flush()
        backup
    }

    /**
     * Reads and fully validates a backup without modifying any app state.
     */
    @WorkerThread
    suspend fun parseAndValidate(input: InputStream): AppConfigBackup = withContext(Dispatchers.IO) {
        val raw = readTextLimited(input, AppConfigBackupLogic.MAX_BACKUP_CHARS)
        AppConfigBackupLogic.decode(raw)
    }

    /**
     * Applies a previously validated backup: block rules & pinned forums are merged/deduped in a
     * single DB transaction, then preferences are written to DataStore (reactive flows update UI).
     */
    @WorkerThread
    suspend fun applyImport(
        backup: AppConfigBackup,
        settingsRepository: SettingsRepository,
        blockDao: BlockDao,
        likedForumDao: LikedForumDao,
        transaction: TransactionRunner,
    ): AppConfigImportSummary = withContext(Dispatchers.IO) {
        val validated = AppConfigBackupLogic.validate(backup)
        val importedRules = validated.blockRules
        var mergedForumCount = 0
        var mergedKeywordCount = 0
        var mergedUserCount = 0
        var mergedPinnedCount = 0

        transaction {
            val existingForums = blockDao.getForums()
            val mergedForums = AppConfigBackupLogic.mergeForums(existingForums, importedRules.forums)
            if (mergedForums != existingForums) {
                if (existingForums.isNotEmpty()) blockDao.deleteAllForum()
                if (mergedForums.isNotEmpty()) {
                    blockDao.insertForums(*mergedForums.map { BlockForum(it) }.toTypedArray())
                }
            }
            mergedForumCount = mergedForums.size

            val existingKeywords = blockDao.getAllKeywords()
            val mergedKeywords = AppConfigBackupLogic.mergeKeywords(existingKeywords, importedRules.keywords)
            if (mergedKeywords != existingKeywords) {
                blockDao.deleteAllKeyword()
                if (mergedKeywords.isNotEmpty()) {
                    blockDao.insertKeywords(*mergedKeywords.mapIndexed { index, rule ->
                        BlockKeyword(index.toLong(), rule.keyword, rule.isRegex, rule.whitelisted)
                    }.toTypedArray())
                }
            }
            mergedKeywordCount = mergedKeywords.size

            val existingUsers = blockDao.getAllUsers()
            val mergedUsers = AppConfigBackupLogic.mergeUsers(existingUsers, importedRules.users)
            if (mergedUsers != existingUsers) {
                blockDao.deleteAllUser()
                if (mergedUsers.isNotEmpty()) {
                    blockDao.insertUsers(*mergedUsers.toTypedArray())
                }
            }
            mergedUserCount = mergedUsers.size

            val existingPinned = likedForumDao.getPinnedForums()
            val newPinned = AppConfigBackupLogic.mergePinnedForumIds(existingPinned, validated.pinnedForumIds)
                .filterNot { it in existingPinned }
            if (newPinned.isNotEmpty()) {
                likedForumDao.insertPinnedForums(newPinned.map { TopForum(it) })
            }
            mergedPinnedCount = existingPinned.size + newPinned.size
        }

        writeSettings(settingsRepository, validated.settings.toValues())
        AppConfigImportSummary(
            forumRuleCount = mergedForumCount,
            keywordRuleCount = mergedKeywordCount,
            userRuleCount = mergedUserCount,
            pinnedForumCount = mergedPinnedCount,
        )
    }

    private suspend fun readSettings(repo: SettingsRepository): AppConfigSettingsValues =
        AppConfigSettingsValues(
            themeSettings = repo.themeSettings.snapshot(),
            uiSettings = repo.uiSettings.snapshot(),
            habitSettings = repo.habitSettings.snapshot(),
            blockSettings = repo.blockSettings.snapshot(),
            privacySettings = repo.privacySettings.snapshot(),
            aggregateFeedSettings = repo.aggregateFeedSettings.snapshot(),
            signConfig = repo.signConfig.snapshot(),
            fontScale = repo.fontScale.snapshot(),
            myLittleTail = repo.myLittleTail.snapshot(),
        )

    private fun writeSettings(repo: SettingsRepository, values: AppConfigSettingsValues) {
        repo.themeSettings.set(values.themeSettings)
        repo.uiSettings.set(values.uiSettings)
        repo.habitSettings.set(values.habitSettings)
        repo.blockSettings.set(values.blockSettings)
        repo.privacySettings.set(values.privacySettings)
        repo.aggregateFeedSettings.set(values.aggregateFeedSettings)
        repo.signConfig.set(values.signConfig)
        repo.fontScale.set(values.fontScale)
        repo.myLittleTail.set(values.myLittleTail)
    }

    private fun readTextLimited(input: InputStream, maxChars: Int): String {
        val reader = InputStreamReader(input, Charsets.UTF_8)
        val sb = StringBuilder()
        val buffer = CharArray(8192)
        while (true) {
            val read = reader.read(buffer)
            if (read < 0) break
            if (sb.length + read > maxChars) {
                throw AppConfigBackupException("备份文件过大，无法导入")
            }
            sb.append(buffer, 0, read)
        }
        return sb.toString()
    }
}
