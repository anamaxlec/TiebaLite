package com.huanchengfly.tieba.post.utils

import com.huanchengfly.tieba.post.core.data.model.HmTime
import com.huanchengfly.tieba.post.core.data.model.settings.AggregateFeedSettings
import com.huanchengfly.tieba.post.core.data.model.settings.BlockSettings
import com.huanchengfly.tieba.post.core.data.model.settings.ClientConfig
import com.huanchengfly.tieba.post.core.data.model.settings.DarkPreference
import com.huanchengfly.tieba.post.core.data.model.settings.HabitSettings
import com.huanchengfly.tieba.post.core.data.model.settings.PrivacySettings
import com.huanchengfly.tieba.post.core.data.model.settings.Settings
import com.huanchengfly.tieba.post.core.data.model.settings.SignConfig
import com.huanchengfly.tieba.post.core.data.model.settings.Theme
import com.huanchengfly.tieba.post.core.data.model.settings.ThemeSettings
import com.huanchengfly.tieba.post.core.data.model.settings.UISettings
import com.huanchengfly.tieba.post.core.data.repository.user.SettingsRepository
import com.huanchengfly.tieba.post.core.database.dao.BlockDao
import com.huanchengfly.tieba.post.core.database.dao.KeywordCSV
import com.huanchengfly.tieba.post.core.database.dao.LikedForumDao
import com.huanchengfly.tieba.post.core.database.dao.TransactionRunner
import com.huanchengfly.tieba.post.core.database.model.BlockForum
import com.huanchengfly.tieba.post.core.database.model.BlockKeyword
import com.huanchengfly.tieba.post.core.database.model.BlockUser
import com.huanchengfly.tieba.post.core.database.model.TopForum
import com.huanchengfly.tieba.post.mockk.varargArray
import com.huanchengfly.tieba.post.models.database.dao.TransactionRunnerDao
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.impl.annotations.RelaxedMockK
import io.mockk.junit4.MockKRule
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.Date

private class FakeSetting<T>(private val state: MutableStateFlow<T>) : Settings<T>(state) {
    constructor(initial: T) : this(MutableStateFlow(initial))

    override fun set(new: T) {
        state.value = new
    }

    override fun save(transform: (T) -> T) {
        state.value = transform(state.value)
    }
}

private class FakeSettingsRepository : SettingsRepository {
    override val accountUid = FakeSetting(987654321L)
    override val aggregateFeedSettings = FakeSetting(AggregateFeedSettings())
    override val blockSettings = FakeSetting(BlockSettings())
    override val fontScale = FakeSetting(1.0f)
    override val habitSettings = FakeSetting(HabitSettings())
    override val privacySettings = FakeSetting(PrivacySettings())
    override val themeSettings = FakeSetting(ThemeSettings(theme = Theme.BLUE))
    override val uiSettings = FakeSetting(UISettings())
    override val signConfig = FakeSetting(SignConfig())
    override val UUIDSettings = FakeSetting("device-uuid-secret")
    override val clientConfig = FakeSetting(
        ClientConfig(
            clientId = "client-secret",
            sampleId = "sample-secret",
            baiduId = "baidu-secret",
            firstInstallTime = 1L,
            lastUpdateTime = 2L,
        )
    )
    override val myLittleTail = FakeSetting("tail")
}

class AppConfigBackupUtilTest {

    @get:Rule
    val mockkRule = MockKRule(this)

    @RelaxedMockK
    private lateinit var blockDao: BlockDao

    @RelaxedMockK
    private lateinit var likedForumDao: LikedForumDao

    private val transaction: TransactionRunner = TransactionRunnerDao

    @Test
    fun exportThenImportRoundTripMergesRulesAndNeverLeaksCredentials() = runTest {
        val repo = FakeSettingsRepository()
        repo.themeSettings.set(
            ThemeSettings(
                theme = Theme.PINK,
                customColor = 0xFF00AAFF.toInt(),
                customVariant = 2,
                transAlpha = 0.8f,
                transBlur = 0.1f,
                transDarkColorMode = true,
            )
        )
        repo.uiSettings.set(UISettings(darkAmoled = true, bottomNavLabel = com.huanchengfly.tieba.post.core.data.model.settings.NavigationLabel.SELECTED))
        repo.habitSettings.set(HabitSettings(hideMedia = true, readStateEnabled = false))
        repo.blockSettings.set(BlockSettings(blockVideo = true, hideBlocked = true))
        repo.privacySettings.set(PrivacySettings(keepHistory = false, readClipBoardLink = false))
        repo.aggregateFeedSettings.set(
            AggregateFeedSettings(
                excludedForums = setOf("ps5吧"),
                maxItemsPerForum = 2,
                maxSharePercent = 30,
            )
        )
        repo.signConfig.set(SignConfig(autoSign = true, autoSignTime = HmTime(hourOfDay = 7, minute = 15)))
        repo.fontScale.set(1.2f)
        repo.myLittleTail.set("——来自贴吧 Lite")

        coEvery { blockDao.getForums() } returns listOf("ps5吧")
        coEvery { blockDao.getAllKeywords() } returns listOf(KeywordCSV("剧透", isRegex = true, whitelisted = false))
        coEvery { blockDao.getAllUsers() } returns listOf(BlockUser(uid = 42L, name = "用户甲", whitelisted = false))
        coEvery { likedForumDao.getPinnedForums() } returns listOf(11L)

        val exportedJson = ByteArrayOutputStream().use { out ->
            AppConfigBackupUtil.export(
                settingsRepository = repo,
                blockDao = blockDao,
                likedForumDao = likedForumDao,
                transaction = transaction,
                timestamp = 1_700_000_000_000L,
                appVersionName = "1.0.4",
                appVersionCode = 391149L,
                output = out,
            )
            out.toString(Charsets.UTF_8.name())
        }

        // Export must never contain credentials / device identifiers / account identity.
        listOf(
            "cookie", "bduss", "stoken", "\"tbs\"", "account_uid",
            "device-uuid-secret", "client-secret", "sample-secret", "baidu-secret",
            "987654321",
        ).forEach { needle ->
            assertFalse("Exported JSON leaked '$needle'", exportedJson.lowercase().contains(needle.lowercase()))
        }
        assertTrue(exportedJson.contains("\"schemaVersion\": 1"))
        assertTrue(exportedJson.contains("\"appVersionName\": \"1.0.4\""))

        val parsed = AppConfigBackupUtil.parseAndValidate(ByteArrayInputStream(exportedJson.toByteArray()))
        assertEquals("PINK", parsed.settings.theme.theme)
        assertEquals(listOf("ps5吧"), parsed.blockRules.forums)
        assertEquals(listOf(11L), parsed.pinnedForumIds)

        // Mutate local state before importing to verify restore + merge semantics.
        repo.themeSettings.set(ThemeSettings(theme = Theme.BLUE))
        repo.myLittleTail.set("changed")
        coEvery { blockDao.getForums() } returns listOf("steam吧")
        coEvery { blockDao.getAllKeywords() } returns listOf(KeywordCSV("剧透", isRegex = true, whitelisted = true))
        coEvery { blockDao.getAllUsers() } returns listOf(
            BlockUser(uid = 42L, name = "旧名", whitelisted = true),
            BlockUser(uid = 99L, name = "保留", whitelisted = true),
        )
        coEvery { likedForumDao.getPinnedForums() } returns listOf(22L)

        val summary = AppConfigBackupUtil.applyImport(
            backup = parsed,
            settingsRepository = repo,
            blockDao = blockDao,
            likedForumDao = likedForumDao,
            transaction = transaction,
        )

        // Preferences overwritten from backup.
        assertEquals(Theme.PINK, repo.themeSettings.snapshot().theme)
        assertEquals(0.8f, repo.themeSettings.snapshot().transAlpha)
        assertEquals("——来自贴吧 Lite", repo.myLittleTail.snapshot())
        assertEquals(1.2f, repo.fontScale.snapshot())
        assertEquals(setOf("ps5吧"), repo.aggregateFeedSettings.snapshot().excludedForums)
        assertEquals(2, repo.aggregateFeedSettings.snapshot().maxItemsPerForum)

        // Credentials / device identifiers untouched.
        assertEquals(987654321L, repo.accountUid.snapshot())
        assertEquals("device-uuid-secret", repo.UUIDSettings.snapshot())
        assertEquals("client-secret", repo.clientConfig.snapshot().clientId)

        // Block rules merged & deduped: existing kept, imported same-key entry wins.
        val expectedForums = arrayOf(BlockForum("steam吧"), BlockForum("ps5吧"))
        val expectedKeywords = arrayOf(BlockKeyword(0L, "剧透", isRegex = true, whitelisted = false))
        val expectedUsers = arrayOf(
            BlockUser(uid = 42L, name = "用户甲", whitelisted = false),
            BlockUser(uid = 99L, name = "保留", whitelisted = true),
        )
        coVerify {
            blockDao.deleteAllForum()
            blockDao.insertForums(*varargArray(expectedForums))
            blockDao.deleteAllKeyword()
            blockDao.insertKeywords(*varargArray(expectedKeywords))
            blockDao.deleteAllUser()
            blockDao.insertUsers(*varargArray(expectedUsers))
            likedForumDao.insertPinnedForums(listOf(TopForum(11L)))
        }
        assertEquals(AppConfigImportSummary(2, 1, 2, 2), summary)
    }

    @Test
    fun invalidBackupIsRejectedBeforeAnyStateIsTouched() = runTest {
        val repo = FakeSettingsRepository()
        val originalTheme = repo.themeSettings.snapshot()
        val backup = AppConfigBackupLogic.createBackup(
            settings = AppConfigSettingsValues(
                themeSettings = ThemeSettings(theme = Theme.BLUE),
                uiSettings = UISettings(),
                habitSettings = HabitSettings(),
                blockSettings = BlockSettings(),
                privacySettings = PrivacySettings(),
                aggregateFeedSettings = AggregateFeedSettings(),
                signConfig = SignConfig(),
                fontScale = 1.0f,
                myLittleTail = "",
            ),
            forums = listOf("ps5吧"),
            keywords = emptyList(),
            users = emptyList(),
            pinnedForumIds = emptyList(),
            exportedAt = 1_700_000_000_000L,
            appVersionName = "1.0.4",
            appVersionCode = 1L,
        )

        // Corrupt JSON rejected by parseAndValidate.
        assertThrows(AppConfigBackupException::class.java) {
            kotlinx.coroutines.runBlocking {
                AppConfigBackupUtil.parseAndValidate(ByteArrayInputStream("{broken".toByteArray()))
            }
        }

        // Structurally invalid payload rejected by applyImport before any DAO/settings access.
        val invalid = backup.copy(settings = backup.settings.copy(fontScale = 9.0f))
        assertThrows(AppConfigBackupException::class.java) {
            kotlinx.coroutines.runBlocking {
                AppConfigBackupUtil.applyImport(invalid, repo, blockDao, likedForumDao, transaction)
            }
        }
        coVerify(exactly = 0) {
            blockDao.getForums()
            blockDao.deleteAllForum()
            blockDao.insertForums(*anyVararg())
            likedForumDao.getPinnedForums()
            likedForumDao.insertPinnedForums(any())
        }
        assertEquals(originalTheme, repo.themeSettings.snapshot())
    }

    @Test
    fun backupFileNameIsTimestampedJson() {
        val name = AppConfigBackupUtil.getBackupFileName(Date(1_700_000_000_000L))
        assertTrue(name.startsWith("TiebaLite_config_"))
        assertTrue(name.endsWith(".json"))
        assertTrue(Regex("""TiebaLite_config_\d{2}-\d{2}-\d{2}_\d{2}-\d{2}-\d{2}\.json""").matches(name))
    }
}
