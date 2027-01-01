package com.huanchengfly.tieba.post.utils

import com.huanchengfly.tieba.post.core.data.model.HmTime
import com.huanchengfly.tieba.post.core.data.model.settings.AggregateFeedSettings
import com.huanchengfly.tieba.post.core.data.model.settings.BlockSettings
import com.huanchengfly.tieba.post.core.data.model.settings.DarkPreference
import com.huanchengfly.tieba.post.core.data.model.settings.ForumSortType
import com.huanchengfly.tieba.post.core.data.model.settings.HabitSettings
import com.huanchengfly.tieba.post.core.data.model.settings.ImageLoadType
import com.huanchengfly.tieba.post.core.data.model.settings.LauncherIcons
import com.huanchengfly.tieba.post.core.data.model.settings.NavigationLabel
import com.huanchengfly.tieba.post.core.data.model.settings.PrivacySettings
import com.huanchengfly.tieba.post.core.data.model.settings.SignConfig
import com.huanchengfly.tieba.post.core.data.model.settings.Theme
import com.huanchengfly.tieba.post.core.data.model.settings.ThemeSettings
import com.huanchengfly.tieba.post.core.data.model.settings.UISettings
import com.huanchengfly.tieba.post.core.data.model.settings.WaterType
import com.huanchengfly.tieba.post.core.database.dao.KeywordCSV
import com.huanchengfly.tieba.post.core.database.model.BlockUser
import com.huanchengfly.tieba.post.utils.AppConfigBackupLogic.toValues
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class AppConfigBackupLogicTest {

    private val sampleValues = AppConfigSettingsValues(
        themeSettings = ThemeSettings(
            theme = Theme.CUSTOM,
            customColor = 0xFF112233.toInt(),
            customVariant = 3,
            transColor = 0xFF445566.toInt(),
            transAlpha = 0.7f,
            transBlur = 0.25f,
            transDarkColorMode = true,
            transBackground = "bg.png",
        ),
        uiSettings = UISettings(
            appIcon = LauncherIcons.OLD_ICON,
            appIconThemed = true,
            bottomNavFloating = false,
            bottomNavLabel = NavigationLabel.SELECTED,
            darkAmoled = true,
            darkPreference = DarkPreference.ALWAYS,
            darkenImage = false,
            hideExplore = true,
            reduceEffect = true,
            reduceMotion = true,
            setupFinished = true,
            homeForumList = true,
            showHistoryInHome = false,
            fullWidthCard = false,
            fullWidthContent = false,
            hideBottomNavOnScroll = false,
        ),
        habitSettings = HabitSettings(
            collectedDesc = true,
            favoriteDesc = true,
            favoriteSeeLz = false,
            forumSortType = ForumSortType.BY_SEND,
            hideMedia = true,
            hideLike = false,
            hideReply = false,
            hideReplyWarning = true,
            imageLoadType = ImageLoadType.ALL_ORIGIN,
            imageWatermarkType = WaterType.USER_NAME,
            showBothName = true,
            stickyHeader = false,
            videoAutoplay = false,
            readStateEnabled = false,
        ),
        blockSettings = BlockSettings(blockVideo = true, hideBlocked = true),
        privacySettings = PrivacySettings(keepHistory = false, readClipBoardLink = false),
        aggregateFeedSettings = AggregateFeedSettings(
            excludedForums = setOf("steam吧", "ps5吧"),
            maxItemsPerForum = 3,
            maxSharePercent = 40,
        ),
        signConfig = SignConfig(
            autoSign = true,
            autoSignSlow = false,
            autoSignTime = HmTime(hourOfDay = 14, minute = 35),
            okSignOfficial = false,
        ),
        fontScale = 1.3f,
        myLittleTail = "——来自贴吧 Lite",
    )

    private fun sampleBackup(): AppConfigBackup = AppConfigBackupLogic.createBackup(
        settings = sampleValues,
        forums = listOf("ps5吧", " steam吧 "),
        keywords = listOf(
            KeywordCSV("剧透", isRegex = true, whitelisted = false),
            KeywordCSV("广告", isRegex = false, whitelisted = true),
        ),
        users = listOf(
            BlockUser(uid = 1001L, name = "用户甲", whitelisted = false),
            BlockUser(uid = 1002L, name = null, whitelisted = true),
        ),
        pinnedForumIds = listOf(11L, 22L, 11L),
        exportedAt = 1_700_000_000_000L,
        appVersionName = "1.0.4",
        appVersionCode = 391149L,
    )

    @Test
    fun jsonRoundTripPreservesAllSettingsAndRules() {
        val backup = sampleBackup()
        assertEquals(AppConfigBackupLogic.SCHEMA_VERSION, backup.schemaVersion)
        assertEquals(listOf("ps5吧", "steam吧"), backup.blockRules.forums)
        assertEquals(listOf(11L, 22L), backup.pinnedForumIds)

        val json = AppConfigBackupLogic.encode(backup)
        assertTrue(json.contains("\"schemaVersion\": 1"))
        assertTrue(json.contains("\"appVersionName\": \"1.0.4\""))
        assertTrue(json.contains("\"exportedAt\": 1700000000000"))

        val decoded = AppConfigBackupLogic.decode(json)
        assertEquals(backup, decoded)
        val restored = decoded.settings.toValues()
        assertEquals(sampleValues.themeSettings, restored.themeSettings)
        assertEquals(sampleValues.uiSettings, restored.uiSettings)
        assertEquals(sampleValues.habitSettings, restored.habitSettings)
        assertEquals(sampleValues.blockSettings, restored.blockSettings)
        assertEquals(sampleValues.privacySettings, restored.privacySettings)
        assertEquals(sampleValues.aggregateFeedSettings, restored.aggregateFeedSettings)
        assertEquals(sampleValues.signConfig, restored.signConfig)
        assertEquals(sampleValues.fontScale, restored.fontScale)
        assertEquals(sampleValues.myLittleTail, restored.myLittleTail)
    }

    @Test
    fun exportedJsonNeverContainsCredentialOrDeviceIdentifierFields() {
        val json = AppConfigBackupLogic.encode(sampleBackup())
        val keys = collectKeys(Json.parseToJsonElement(json))
        val forbidden = AppConfigBackupLogic.FORBIDDEN_FIELD_NAMES.map { it.lowercase() }.toSet()
        val leaked = keys.filter { it in forbidden }
        assertTrue("Unexpected sensitive keys: $leaked", leaked.isEmpty())

        // No account / client / UUID sections at all.
        val lower = json.lowercase()
        assertFalse(lower.contains("\"cookie\""))
        assertFalse(lower.contains("\"bduss\""))
        assertFalse(lower.contains("\"stoken\""))
        assertFalse(lower.contains("\"tbs\""))
        assertFalse(lower.contains("\"account_uid\""))
        assertFalse(lower.contains("\"uuid\""))
    }

    @Test
    fun sensitiveFieldAssertionOnlyInspectsKeysNotValues() {
        // A user-entered value that happens to equal "cookie" must not abort export.
        val backup = sampleBackup().let {
            it.copy(
                settings = it.settings.copy(myLittleTail = "cookie"),
                blockRules = it.blockRules.copy(
                    keywords = it.blockRules.keywords + BlockKeywordBackup("bduss", false, false),
                ),
            )
        }
        val json = AppConfigBackupLogic.encode(backup)
        assertEquals(backup, AppConfigBackupLogic.decode(json))

        assertThrows(AppConfigBackupException::class.java) {
            AppConfigBackupLogic.assertNoSensitiveFields("""{"account":{"cookie":"secret"}}""")
        }
        assertThrows(AppConfigBackupException::class.java) {
            AppConfigBackupLogic.assertNoSensitiveFields("""{"items":[{"sToken":"x"}]}""")
        }
        // Values only: allowed.
        AppConfigBackupLogic.assertNoSensitiveFields("""{"keyword":"cookie","tail":"bduss"}""")
    }

    @Test
    fun decodeRejectsMalformedOrIncompleteJson() {
        listOf(
            "",
            "   ",
            "not json at all",
            "{}",
            """{"schemaVersion":1}""",
            """{"schemaVersion":1,"exportedAt":1,"appVersionName":"1.0.4"}""",
            """{"schemaVersion":"one","exportedAt":1,"appVersionName":"1.0.4","settings":{},"blockRules":{}}""",
            """{"schemaVersion":1,"exportedAt":1,"appVersionName":"1.0.4","settings":[]}""",
        ).forEach { raw ->
            assertThrows("Should reject: $raw", AppConfigBackupException::class.java) {
                AppConfigBackupLogic.decode(raw)
            }
        }
    }

    @Test
    fun decodeRejectsUnsupportedSchemaVersions() {
        val valid = sampleBackup()
        val tooNew = AppConfigBackupLogic.encode(valid.copy(schemaVersion = AppConfigBackupLogic.SCHEMA_VERSION + 1))
        val e1 = assertThrows(AppConfigBackupException::class.java) { AppConfigBackupLogic.decode(tooNew) }
        assertTrue(e1.message.orEmpty().contains("升级"))

        val tooOld = AppConfigBackupLogic.encode(valid.copy(schemaVersion = 0))
        assertThrows(AppConfigBackupException::class.java) { AppConfigBackupLogic.decode(tooOld) }
    }

    @Test
    fun decodeRejectsInvalidFieldValues() {
        val valid = sampleBackup()
        val invalidCases: List<AppConfigBackup> = listOf(
            valid.copy(exportedAt = 0L),
            valid.copy(appVersionName = " "),
            valid.copy(settings = valid.settings.copy(theme = valid.settings.theme.copy(theme = "UNKNOWN_THEME"))),
            valid.copy(settings = valid.settings.copy(theme = valid.settings.theme.copy(transAlpha = 1.5f))),
            valid.copy(settings = valid.settings.copy(theme = valid.settings.theme.copy(transBlur = -0.1f))),
            valid.copy(settings = valid.settings.copy(ui = valid.settings.ui.copy(appIcon = "NO_SUCH_ICON"))),
            valid.copy(settings = valid.settings.copy(ui = valid.settings.ui.copy(bottomNavLabel = "BOGUS"))),
            valid.copy(settings = valid.settings.copy(ui = valid.settings.ui.copy(darkPreference = "BOGUS"))),
            valid.copy(settings = valid.settings.copy(habit = valid.settings.habit.copy(forumSortType = 99))),
            valid.copy(settings = valid.settings.copy(habit = valid.settings.habit.copy(imageLoadType = 99))),
            valid.copy(settings = valid.settings.copy(habit = valid.settings.habit.copy(imageWatermarkType = 99))),
            valid.copy(settings = valid.settings.copy(aggregateFeed = valid.settings.aggregateFeed.copy(maxItemsPerForum = -1))),
            valid.copy(settings = valid.settings.copy(aggregateFeed = valid.settings.aggregateFeed.copy(maxSharePercent = 101))),
            valid.copy(settings = valid.settings.copy(aggregateFeed = valid.settings.aggregateFeed.copy(excludedForums = listOf(" ")))),
            valid.copy(settings = valid.settings.copy(sign = valid.settings.sign.copy(autoSignTimeHour = 24))),
            valid.copy(settings = valid.settings.copy(sign = valid.settings.sign.copy(autoSignTimeMinute = 60))),
            valid.copy(settings = valid.settings.copy(fontScale = 0.1f)),
            valid.copy(settings = valid.settings.copy(fontScale = 5.0f)),
            valid.copy(blockRules = valid.blockRules.copy(forums = listOf("  "))),
            valid.copy(blockRules = valid.blockRules.copy(keywords = listOf(BlockKeywordBackup("  ", false, false)))),
            valid.copy(blockRules = valid.blockRules.copy(users = listOf(BlockUserBackup(0L, "x", false)))),
        )
        invalidCases.forEachIndexed { index, payload ->
            val json = AppConfigBackupLogic.encode(payload)
            assertThrows("Case #$index should be rejected", AppConfigBackupException::class.java) {
                AppConfigBackupLogic.decode(json)
            }
        }
    }

    @Test
    fun decodeNormalizesAndDedupesRules() {
        val valid = sampleBackup()
        val dirty = valid.copy(
            blockRules = BlockRulesBackup(
                forums = listOf(" ps5吧 ", "ps5吧", "steam吧"),
                keywords = listOf(
                    BlockKeywordBackup("剧透", true, false),
                    BlockKeywordBackup(" 剧透 ", true, true),
                    BlockKeywordBackup("广告", false, false),
                ),
                users = listOf(
                    BlockUserBackup(1001L, " 甲 ", false),
                    BlockUserBackup(1001L, "乙", true),
                    BlockUserBackup(1002L, " ", true),
                ),
            ),
            pinnedForumIds = listOf(5L, -1L, 0L, 5L, 9L),
        )
        val decoded = AppConfigBackupLogic.decode(AppConfigBackupLogic.encode(dirty))
        assertEquals(listOf("ps5吧", "steam吧"), decoded.blockRules.forums)
        assertEquals(
            listOf(
                BlockKeywordBackup("剧透", true, true),
                BlockKeywordBackup("广告", false, false),
            ),
            decoded.blockRules.keywords,
        )
        assertEquals(
            listOf(
                BlockUserBackup(1001L, "乙", true),
                BlockUserBackup(1002L, null, true),
            ),
            decoded.blockRules.users,
        )
        assertEquals(listOf(5L, 9L), decoded.pinnedForumIds)
    }

    @Test
    fun mergeForumsKeepsExistingAndDedupesImported() {
        val merged = AppConfigBackupLogic.mergeForums(
            existing = listOf("ps5吧", "steam吧"),
            imported = listOf(" steam吧 ", "原神吧", "原神吧"),
        )
        assertEquals(listOf("ps5吧", "steam吧", "原神吧"), merged)
    }

    @Test
    fun mergeKeywordsImportedWinsOnSameKeyAndNewRulesAppend() {
        val existing = listOf(
            KeywordCSV("剧透", isRegex = true, whitelisted = true),
            KeywordCSV("广告", isRegex = false, whitelisted = false),
        )
        val imported = listOf(
            BlockKeywordBackup("剧透", isRegex = true, whitelisted = false),
            BlockKeywordBackup("新词", isRegex = false, whitelisted = true),
            BlockKeywordBackup("新词", isRegex = false, whitelisted = false),
        )
        val merged = AppConfigBackupLogic.mergeKeywords(existing, imported)
        assertEquals(
            listOf(
                KeywordCSV("剧透", isRegex = true, whitelisted = false),
                KeywordCSV("广告", isRegex = false, whitelisted = false),
                KeywordCSV("新词", isRegex = false, whitelisted = false),
            ),
            merged,
        )
    }

    @Test
    fun mergeUsersDedupesByUidImportedOverrides() {
        val existing = listOf(
            BlockUser(uid = 1L, name = "旧名", whitelisted = false),
            BlockUser(uid = 2L, name = null, whitelisted = true),
        )
        val imported = listOf(
            BlockUserBackup(uid = 1L, name = "新名", whitelisted = true),
            BlockUserBackup(uid = 3L, name = " ", whitelisted = false),
            BlockUserBackup(uid = 3L, name = "丙", whitelisted = false),
        )
        val merged = AppConfigBackupLogic.mergeUsers(existing, imported)
        assertEquals(
            listOf(
                BlockUser(uid = 1L, name = "新名", whitelisted = true),
                BlockUser(uid = 2L, name = null, whitelisted = true),
                BlockUser(uid = 3L, name = "丙", whitelisted = false),
            ),
            merged,
        )
    }

    @Test
    fun mergePinnedForumIdsUnionsAndDedupes() {
        assertEquals(
            listOf(11L, 22L, 33L),
            AppConfigBackupLogic.mergePinnedForumIds(listOf(11L, 22L), listOf(22L, 33L, 33L, 0L, -5L)),
        )
    }

    private fun collectKeys(element: JsonElement): Set<String> {
        val keys = HashSet<String>()
        fun walk(e: JsonElement) {
            when (e) {
                is JsonObject -> e.forEach { (key, value) ->
                    keys += key.lowercase()
                    walk(value)
                }
                is JsonArray -> e.forEach(::walk)
                else -> Unit
            }
        }
        walk(element)
        return keys
    }
}
