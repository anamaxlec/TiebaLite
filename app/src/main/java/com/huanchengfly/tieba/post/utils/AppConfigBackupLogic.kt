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
import com.huanchengfly.tieba.post.utils.StringUtil.normalized
import kotlinx.serialization.SerializationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * Thrown when a full-config backup file is malformed, unsupported or fails validation.
 * The message is user-facing (shown directly in the settings UI).
 */
class AppConfigBackupException(message: String, cause: Throwable? = null) : Exception(message, cause)

/**
 * Full app configuration backup (JSON).
 *
 * SECURITY: this model only carries user-facing preferences and local block/pin configuration.
 * It must never contain account credentials (cookie / BDUSS / STOKEN / tbs), account identity
 * (`account_uid`) or device/telemetry identifiers (`uuid` / `clientId` / `sampleId` / `baiduId`).
 */
@Serializable
data class AppConfigBackup(
    val schemaVersion: Int,
    val exportedAt: Long,
    val appVersionName: String,
    val appVersionCode: Long = 0L,
    val settings: AppConfigSettingsBackup,
    val blockRules: BlockRulesBackup = BlockRulesBackup(),
    val pinnedForumIds: List<Long> = emptyList(),
)

@Serializable
data class AppConfigSettingsBackup(
    val theme: ThemeBackup = ThemeBackup(),
    val ui: UiBackup = UiBackup(),
    val habit: HabitBackup = HabitBackup(),
    val block: BlockSettingsBackup = BlockSettingsBackup(),
    val privacy: PrivacyBackup = PrivacyBackup(),
    val aggregateFeed: AggregateFeedBackup = AggregateFeedBackup(),
    val sign: SignBackup = SignBackup(),
    val fontScale: Float = 1.0f,
    val myLittleTail: String = "",
)

@Serializable
data class ThemeBackup(
    val theme: String = Theme.DYNAMIC.name,
    val customColor: Int? = null,
    val customVariant: Int? = null,
    val transColor: Int? = null,
    val transAlpha: Float = 1.0f,
    val transBlur: Float = 0.0f,
    val transDarkColorMode: Boolean = false,
    val transBackground: String? = null,
)

@Serializable
data class UiBackup(
    val appIcon: String = LauncherIcons.NEW_ICON.name,
    val appIconThemed: Boolean = false,
    val bottomNavFloating: Boolean = true,
    val bottomNavLabel: String = NavigationLabel.NONE.name,
    val darkAmoled: Boolean = false,
    val darkPreference: String = DarkPreference.FOLLOW_SYSTEM.name,
    val darkenImage: Boolean = true,
    val hideExplore: Boolean = false,
    val reduceEffect: Boolean = false,
    val reduceMotion: Boolean = false,
    val setupFinished: Boolean = false,
    val homeForumList: Boolean = false,
    val showHistoryInHome: Boolean = true,
    val fullWidthCard: Boolean = true,
    val fullWidthContent: Boolean = true,
    val hideBottomNavOnScroll: Boolean = true,
)

@Serializable
data class HabitBackup(
    val collectedDesc: Boolean = false,
    val favoriteDesc: Boolean = false,
    val favoriteSeeLz: Boolean = true,
    val forumSortType: Int = ForumSortType.BY_REPLY,
    val hideMedia: Boolean = false,
    val hideLike: Boolean = true,
    val hideReply: Boolean = true,
    val hideReplyWarning: Boolean = false,
    val imageLoadType: Int = ImageLoadType.SMART_ORIGIN,
    val imageWatermarkType: Int = WaterType.FORUM_NAME,
    val showBothName: Boolean = false,
    val stickyHeader: Boolean = true,
    val videoAutoplay: Boolean = true,
    val readStateEnabled: Boolean = true,
)

@Serializable
data class BlockSettingsBackup(
    val blockVideo: Boolean = false,
    val hideBlocked: Boolean = false,
)

@Serializable
data class PrivacyBackup(
    val keepHistory: Boolean = true,
    val readClipBoardLink: Boolean = true,
)

@Serializable
data class AggregateFeedBackup(
    val excludedForums: List<String> = emptyList(),
    val maxItemsPerForum: Int = 0,
    val maxSharePercent: Int = 0,
)

@Serializable
data class SignBackup(
    val autoSign: Boolean = false,
    val autoSignSlow: Boolean = true,
    val autoSignTimeHour: Int = 9,
    val autoSignTimeMinute: Int = 0,
    val okSignOfficial: Boolean = true,
)

@Serializable
data class BlockRulesBackup(
    val forums: List<String> = emptyList(),
    val keywords: List<BlockKeywordBackup> = emptyList(),
    val users: List<BlockUserBackup> = emptyList(),
)

@Serializable
data class BlockKeywordBackup(
    val keyword: String,
    val isRegex: Boolean,
    val whitelisted: Boolean,
)

@Serializable
data class BlockUserBackup(
    val uid: Long,
    val name: String? = null,
    val whitelisted: Boolean,
)

/**
 * Domain models restored from [AppConfigSettingsBackup].
 */
data class AppConfigSettingsValues(
    val themeSettings: ThemeSettings,
    val uiSettings: UISettings,
    val habitSettings: HabitSettings,
    val blockSettings: BlockSettings,
    val privacySettings: PrivacySettings,
    val aggregateFeedSettings: AggregateFeedSettings,
    val signConfig: SignConfig,
    val fontScale: Float,
    val myLittleTail: String,
)

/**
 * Pure codec / validation / merge rules for full-config JSON backup.
 *
 * No Android dependencies so all behaviour is unit-testable on the JVM.
 */
object AppConfigBackupLogic {

    const val SCHEMA_VERSION = 1
    const val MIN_SUPPORTED_SCHEMA_VERSION = 1

    /** Upper bound for a backup file read into memory (4 MiB of characters). */
    const val MAX_BACKUP_CHARS = 4 * 1024 * 1024

    const val FONT_SCALE_MIN = 0.5f
    const val FONT_SCALE_MAX = 2.0f

    /**
     * Field names that must never appear in an exported config backup. Used by tests and by
     * [assertNoSensitiveFields] as a last line of defence against accidental credential leaks.
     */
    val FORBIDDEN_FIELD_NAMES = listOf(
        "cookie",
        "bduss",
        "stoken",
        "tbs",
        "account_uid",
        "accountUid",
        "client_id",
        "clientId",
        "sample_id",
        "sampleId",
        "baidu_id",
        "baiduId",
        "uuid",
    )

    private val prettyJson = Json {
        prettyPrint = true
        encodeDefaults = true
        ignoreUnknownKeys = true
        isLenient = false
        allowSpecialFloatingPointValues = false
    }

    private val compactJson = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
        isLenient = false
        allowSpecialFloatingPointValues = false
    }

    fun encode(backup: AppConfigBackup): String {
        val json = prettyJson.encodeToString(AppConfigBackup.serializer(), backup)
        assertNoSensitiveFields(json)
        return json
    }

    fun decode(raw: String): AppConfigBackup {
        if (raw.isBlank()) throw AppConfigBackupException("备份文件为空")
        if (raw.length > MAX_BACKUP_CHARS) throw AppConfigBackupException("备份文件过大，无法导入")
        val parsed = try {
            compactJson.decodeFromString(AppConfigBackup.serializer(), raw)
        } catch (e: SerializationException) {
            throw AppConfigBackupException("备份文件已损坏或不是有效的配置备份", e)
        } catch (e: IllegalArgumentException) {
            throw AppConfigBackupException("备份文件已损坏或不是有效的配置备份", e)
        }
        return validate(parsed)
    }

    /**
     * Validates a payload and returns a normalized copy (trimmed/deduped rules, clamped lists).
     * Throws [AppConfigBackupException] with a user-facing message on any invalid field.
     */
    fun validate(backup: AppConfigBackup): AppConfigBackup {
        if (backup.schemaVersion < MIN_SUPPORTED_SCHEMA_VERSION) {
            throw AppConfigBackupException("不支持的备份版本：${backup.schemaVersion}")
        }
        if (backup.schemaVersion > SCHEMA_VERSION) {
            throw AppConfigBackupException("备份版本过新（v${backup.schemaVersion}），请先升级应用后再导入")
        }
        if (backup.exportedAt <= 0L) {
            throw AppConfigBackupException("备份缺少有效的导出时间")
        }
        if (backup.appVersionName.isBlank()) {
            throw AppConfigBackupException("备份缺少应用版本信息")
        }

        val settings = backup.settings
        parseEnum<Theme>(settings.theme.theme, "主题")
        if (!settings.theme.transAlpha.isFinite() || settings.theme.transAlpha !in 0f..1f) {
            throw AppConfigBackupException("主题透明背景透明度超出范围")
        }
        if (!settings.theme.transBlur.isFinite() || settings.theme.transBlur !in 0f..1f) {
            throw AppConfigBackupException("主题透明背景模糊度超出范围")
        }
        parseEnum<LauncherIcons>(settings.ui.appIcon, "应用图标")
        parseEnum<NavigationLabel>(settings.ui.bottomNavLabel, "底部导航标签")
        parseEnum<DarkPreference>(settings.ui.darkPreference, "深色模式")
        if (settings.habit.forumSortType != ForumSortType.BY_REPLY &&
            settings.habit.forumSortType != ForumSortType.BY_SEND
        ) {
            throw AppConfigBackupException("吧默认排序方式无效")
        }
        if (settings.habit.imageLoadType !in IMAGE_LOAD_TYPES) {
            throw AppConfigBackupException("图片加载设置无效")
        }
        if (settings.habit.imageWatermarkType !in WATERMARK_TYPES) {
            throw AppConfigBackupException("图片水印设置无效")
        }
        if (settings.aggregateFeed.maxItemsPerForum < 0) {
            throw AppConfigBackupException("聚合单吧条目上限不能为负数")
        }
        if (settings.aggregateFeed.maxSharePercent !in 0..100) {
            throw AppConfigBackupException("聚合单吧占比上限需在 0~100 之间")
        }
        if (settings.sign.autoSignTimeHour !in 0..23 || settings.sign.autoSignTimeMinute !in 0..59) {
            throw AppConfigBackupException("自动签到时间无效")
        }
        if (!settings.fontScale.isFinite() || settings.fontScale !in FONT_SCALE_MIN..FONT_SCALE_MAX) {
            throw AppConfigBackupException("字体缩放比例超出范围")
        }

        val rules = backup.blockRules
        val forums = normalizeForums(rules.forums)
        val keywords = normalizeKeywords(rules.keywords)
        val users = normalizeUsers(rules.users)
        val pinned = backup.pinnedForumIds.filter { it > 0L }.distinct()
        val excludedForums = settings.aggregateFeed.excludedForums.map { it.trim().normalized() }
            .onEach { if (it.isEmpty()) throw AppConfigBackupException("聚合首页排除吧名不能为空") }
            .distinct()

        return backup.copy(
            settings = settings.copy(
                aggregateFeed = settings.aggregateFeed.copy(excludedForums = excludedForums),
            ),
            blockRules = rules.copy(
                forums = forums,
                keywords = keywords,
                users = users,
            ),
            pinnedForumIds = pinned,
        )
    }

    /**
     * Builds a validated backup from live app state. Guaranteed to contain no credentials.
     */
    fun createBackup(
        settings: AppConfigSettingsValues,
        forums: List<String>,
        keywords: List<KeywordCSV>,
        users: List<BlockUser>,
        pinnedForumIds: List<Long>,
        exportedAt: Long,
        appVersionName: String,
        appVersionCode: Long,
    ): AppConfigBackup = validate(
        AppConfigBackup(
            schemaVersion = SCHEMA_VERSION,
            exportedAt = exportedAt,
            appVersionName = appVersionName,
            appVersionCode = appVersionCode,
            settings = settings.toBackup(),
            blockRules = BlockRulesBackup(
                forums = normalizeForums(forums),
                keywords = keywords.map {
                    BlockKeywordBackup(
                        keyword = it.keyword.trim().normalized(),
                        isRegex = it.isRegex,
                        whitelisted = it.whitelisted,
                    )
                },
                users = users.map {
                    BlockUserBackup(
                        uid = it.uid,
                        name = it.name?.trim()?.normalized()?.takeIf(String::isNotEmpty),
                        whitelisted = it.whitelisted,
                    )
                },
            ),
            pinnedForumIds = pinnedForumIds.filter { it > 0L }.distinct(),
        )
    )

    fun mergeForums(existing: List<String>, imported: List<String>): List<String> {
        val merged = LinkedHashMap<String, String>()
        existing.forEach { raw ->
            val name = raw.trim().normalized()
            if (name.isNotEmpty()) merged.putIfAbsent(name, name)
        }
        imported.forEach { raw ->
            val name = raw.trim().normalized()
            if (name.isNotEmpty()) merged.putIfAbsent(name, name)
        }
        return merged.values.toList()
    }

    fun mergeKeywords(existing: List<KeywordCSV>, imported: List<BlockKeywordBackup>): List<KeywordCSV> {
        val merged = LinkedHashMap<Pair<String, Boolean>, KeywordCSV>()
        existing.forEach { rule ->
            val keyword = rule.keyword.trim().normalized()
            if (keyword.isNotEmpty()) {
                merged[keyword to rule.isRegex] = KeywordCSV(keyword, rule.isRegex, rule.whitelisted)
            }
        }
        imported.forEach { rule ->
            val keyword = rule.keyword.trim().normalized()
            if (keyword.isNotEmpty()) {
                merged[keyword to rule.isRegex] = KeywordCSV(keyword, rule.isRegex, rule.whitelisted)
            }
        }
        return merged.values.toList()
    }

    fun mergeUsers(existing: List<BlockUser>, imported: List<BlockUserBackup>): List<BlockUser> {
        val merged = LinkedHashMap<Long, BlockUser>()
        existing.forEach { user ->
            if (user.uid > 0L) {
                merged[user.uid] = user.copy(
                    name = user.name?.trim()?.normalized()?.takeIf(String::isNotEmpty),
                )
            }
        }
        imported.forEach { user ->
            if (user.uid > 0L) {
                merged[user.uid] = BlockUser(
                    uid = user.uid,
                    name = user.name?.trim()?.normalized()?.takeIf(String::isNotEmpty),
                    whitelisted = user.whitelisted,
                )
            }
        }
        return merged.values.toList()
    }

    fun mergePinnedForumIds(existing: List<Long>, imported: List<Long>): List<Long> =
        (existing + imported).filter { it > 0L }.distinct()

    /**
     * Throws [AppConfigBackupException] if the encoded JSON contains any credential-ish object key.
     * Only real JSON keys are inspected so user-entered values (e.g. a blocked keyword) cannot
     * trigger a false positive.
     */
    fun assertNoSensitiveFields(json: String) {
        val root = try {
            Json.parseToJsonElement(json)
        } catch (e: Exception) {
            return
        }
        val keys = HashSet<String>()
        fun collect(element: JsonElement) {
            when (element) {
                is JsonObject -> element.forEach { (key, value) ->
                    keys += key.lowercase()
                    collect(value)
                }
                is JsonArray -> element.forEach(::collect)
                else -> Unit
            }
        }
        collect(root)
        val forbidden = FORBIDDEN_FIELD_NAMES.map { it.lowercase() }.toSet()
        val hit = keys.firstOrNull { it in forbidden } ?: return
        throw AppConfigBackupException("配置备份中检测到敏感字段（$hit），已中止导出")
    }

    fun AppConfigSettingsBackup.toValues(): AppConfigSettingsValues = AppConfigSettingsValues(
        themeSettings = ThemeSettings(
            theme = parseEnum<Theme>(theme.theme, "主题"),
            customColor = theme.customColor,
            customVariant = theme.customVariant,
            transColor = theme.transColor,
            transAlpha = theme.transAlpha,
            transBlur = theme.transBlur,
            transDarkColorMode = theme.transDarkColorMode,
            transBackground = theme.transBackground,
        ),
        uiSettings = UISettings(
            appIcon = parseEnum<LauncherIcons>(ui.appIcon, "应用图标"),
            appIconThemed = ui.appIconThemed,
            bottomNavFloating = ui.bottomNavFloating,
            bottomNavLabel = parseEnum<NavigationLabel>(ui.bottomNavLabel, "底部导航标签"),
            darkAmoled = ui.darkAmoled,
            darkPreference = parseEnum<DarkPreference>(ui.darkPreference, "深色模式"),
            darkenImage = ui.darkenImage,
            hideExplore = ui.hideExplore,
            reduceEffect = ui.reduceEffect,
            reduceMotion = ui.reduceMotion,
            setupFinished = ui.setupFinished,
            homeForumList = ui.homeForumList,
            showHistoryInHome = ui.showHistoryInHome,
            fullWidthCard = ui.fullWidthCard,
            fullWidthContent = ui.fullWidthContent,
            hideBottomNavOnScroll = ui.hideBottomNavOnScroll,
        ),
        habitSettings = HabitSettings(
            collectedDesc = habit.collectedDesc,
            favoriteDesc = habit.favoriteDesc,
            favoriteSeeLz = habit.favoriteSeeLz,
            forumSortType = habit.forumSortType,
            hideMedia = habit.hideMedia,
            hideLike = habit.hideLike,
            hideReply = habit.hideReply,
            hideReplyWarning = habit.hideReplyWarning,
            imageLoadType = habit.imageLoadType,
            imageWatermarkType = habit.imageWatermarkType,
            showBothName = habit.showBothName,
            stickyHeader = habit.stickyHeader,
            videoAutoplay = habit.videoAutoplay,
            readStateEnabled = habit.readStateEnabled,
        ),
        blockSettings = BlockSettings(
            blockVideo = block.blockVideo,
            hideBlocked = block.hideBlocked,
        ),
        privacySettings = PrivacySettings(
            keepHistory = privacy.keepHistory,
            readClipBoardLink = privacy.readClipBoardLink,
        ),
        aggregateFeedSettings = AggregateFeedSettings(
            excludedForums = aggregateFeed.excludedForums.toSet(),
            maxItemsPerForum = aggregateFeed.maxItemsPerForum,
            maxSharePercent = aggregateFeed.maxSharePercent,
        ),
        signConfig = SignConfig(
            autoSign = sign.autoSign,
            autoSignSlow = sign.autoSignSlow,
            autoSignTime = HmTime(hourOfDay = sign.autoSignTimeHour, minute = sign.autoSignTimeMinute),
            okSignOfficial = sign.okSignOfficial,
        ),
        fontScale = fontScale,
        myLittleTail = myLittleTail,
    )

    fun AppConfigSettingsValues.toBackup(): AppConfigSettingsBackup = AppConfigSettingsBackup(
        theme = ThemeBackup(
            theme = themeSettings.theme.name,
            customColor = themeSettings.customColor,
            customVariant = themeSettings.customVariant,
            transColor = themeSettings.transColor,
            transAlpha = themeSettings.transAlpha,
            transBlur = themeSettings.transBlur,
            transDarkColorMode = themeSettings.transDarkColorMode,
            transBackground = themeSettings.transBackground,
        ),
        ui = UiBackup(
            appIcon = uiSettings.appIcon.name,
            appIconThemed = uiSettings.appIconThemed,
            bottomNavFloating = uiSettings.bottomNavFloating,
            bottomNavLabel = uiSettings.bottomNavLabel.name,
            darkAmoled = uiSettings.darkAmoled,
            darkPreference = uiSettings.darkPreference.name,
            darkenImage = uiSettings.darkenImage,
            hideExplore = uiSettings.hideExplore,
            reduceEffect = uiSettings.reduceEffect,
            reduceMotion = uiSettings.reduceMotion,
            setupFinished = uiSettings.setupFinished,
            homeForumList = uiSettings.homeForumList,
            showHistoryInHome = uiSettings.showHistoryInHome,
            fullWidthCard = uiSettings.fullWidthCard,
            fullWidthContent = uiSettings.fullWidthContent,
            hideBottomNavOnScroll = uiSettings.hideBottomNavOnScroll,
        ),
        habit = HabitBackup(
            collectedDesc = habitSettings.collectedDesc,
            favoriteDesc = habitSettings.favoriteDesc,
            favoriteSeeLz = habitSettings.favoriteSeeLz,
            forumSortType = habitSettings.forumSortType,
            hideMedia = habitSettings.hideMedia,
            hideLike = habitSettings.hideLike,
            hideReply = habitSettings.hideReply,
            hideReplyWarning = habitSettings.hideReplyWarning,
            imageLoadType = habitSettings.imageLoadType,
            imageWatermarkType = habitSettings.imageWatermarkType,
            showBothName = habitSettings.showBothName,
            stickyHeader = habitSettings.stickyHeader,
            videoAutoplay = habitSettings.videoAutoplay,
            readStateEnabled = habitSettings.readStateEnabled,
        ),
        block = BlockSettingsBackup(
            blockVideo = blockSettings.blockVideo,
            hideBlocked = blockSettings.hideBlocked,
        ),
        privacy = PrivacyBackup(
            keepHistory = privacySettings.keepHistory,
            readClipBoardLink = privacySettings.readClipBoardLink,
        ),
        aggregateFeed = AggregateFeedBackup(
            excludedForums = aggregateFeedSettings.excludedForums.sorted(),
            maxItemsPerForum = aggregateFeedSettings.maxItemsPerForum,
            maxSharePercent = aggregateFeedSettings.maxSharePercent,
        ),
        sign = SignBackup(
            autoSign = signConfig.autoSign,
            autoSignSlow = signConfig.autoSignSlow,
            autoSignTimeHour = signConfig.autoSignTime.hourOfDay,
            autoSignTimeMinute = signConfig.autoSignTime.minute,
            okSignOfficial = signConfig.okSignOfficial,
        ),
        fontScale = fontScale,
        myLittleTail = myLittleTail,
    )

    private val IMAGE_LOAD_TYPES = setOf(
        ImageLoadType.SMART_ORIGIN,
        ImageLoadType.SMART_LOAD,
        ImageLoadType.ALL_ORIGIN,
    )
    private val WATERMARK_TYPES = setOf(
        WaterType.NO,
        WaterType.USER_NAME,
        WaterType.FORUM_NAME,
    )

    private fun normalizeForums(forums: List<String>): List<String> {
        val result = LinkedHashMap<String, String>()
        forums.forEach { raw ->
            val name = raw.trim().normalized()
            if (name.isEmpty()) throw AppConfigBackupException("屏蔽贴吧名称不能为空")
            result.putIfAbsent(name, name)
        }
        return result.values.toList()
    }

    private fun normalizeKeywords(keywords: List<BlockKeywordBackup>): List<BlockKeywordBackup> {
        val result = LinkedHashMap<Pair<String, Boolean>, BlockKeywordBackup>()
        keywords.forEach { rule ->
            val keyword = rule.keyword.trim().normalized()
            if (keyword.isEmpty()) throw AppConfigBackupException("屏蔽关键词不能为空")
            result[keyword to rule.isRegex] = rule.copy(keyword = keyword)
        }
        return result.values.toList()
    }

    private fun normalizeUsers(users: List<BlockUserBackup>): List<BlockUserBackup> {
        val result = LinkedHashMap<Long, BlockUserBackup>()
        users.forEach { user ->
            if (user.uid <= 0L) throw AppConfigBackupException("屏蔽用户 UID 无效：${user.uid}")
            result[user.uid] = user.copy(
                name = user.name?.trim()?.normalized()?.takeIf(String::isNotEmpty),
            )
        }
        return result.values.toList()
    }

    private inline fun <reified E : Enum<E>> parseEnum(value: String, label: String): E {
        return enumValues<E>().firstOrNull { it.name == value }
            ?: throw AppConfigBackupException("$label 配置项无效：$value")
    }
}
