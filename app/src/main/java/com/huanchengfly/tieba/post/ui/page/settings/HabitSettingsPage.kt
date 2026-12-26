package com.huanchengfly.tieba.post.ui.page.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.BrandingWatermark
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.outlined.CalendarViewDay
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.PhotoSizeSelectActual
import androidx.compose.material.icons.outlined.SecurityUpdateWarning
import androidx.compose.material.icons.outlined.SpeakerNotesOff
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.runtime.Composable
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.core.data.model.settings.ForumSortType
import com.huanchengfly.tieba.post.core.data.model.settings.HabitSettings
import com.huanchengfly.tieba.post.core.data.model.settings.ImageLoadType
import com.huanchengfly.tieba.post.core.data.model.settings.Settings
import com.huanchengfly.tieba.post.core.data.model.settings.WaterType
import com.huanchengfly.tieba.post.core.designsystem.icon.TbIcons
import com.huanchengfly.tieba.post.ui.widgets.compose.preference.PreferenceIconTone
import com.huanchengfly.tieba.post.ui.widgets.compose.preference.SettingsSegmentedPrefsScope
import com.huanchengfly.tieba.post.ui.widgets.compose.preference.preference
import com.huanchengfly.tieba.post.ui.widgets.compose.preference.toggleablePreference
import kotlinx.collections.immutable.persistentMapOf

@Composable
fun HabitSettingsPage(
    habitSettings: Settings<HabitSettings>,
    onStickyHeaderClicked: () -> Unit,
    onBack: () -> Unit,
) {
    SettingsScaffold(
        titleRes = R.string.title_settings_read_habit,
        onBack = onBack,
        settings = habitSettings,
        initialValue = HabitSettings()
    ) {
        group(title = R.string.settings_group_media) {
            imageLoadPreference()

            listPref(
                property = HabitSettings::imageWatermarkType,
                title = R.string.title_settings_image_watermark,
                options = persistentMapOf(
                    WaterType.NO to R.string.title_image_watermark_none,
                    WaterType.USER_NAME to R.string.title_image_watermark_user_name,
                    WaterType.FORUM_NAME to R.string.title_image_watermark_forum_name
                ),
                leadingIcon = Icons.AutoMirrored.Outlined.BrandingWatermark,
                iconTone = PreferenceIconTone.Secondary,
            )

            toggleablePreference(
                property = HabitSettings::hideMedia,
                title = R.string.title_hide_media,
                leadingIcon = Icons.Rounded.UnfoldLess,
                iconTone = PreferenceIconTone.Primary,
            )

            toggleablePreference(
                property = HabitSettings::videoAutoplay,
                title = R.string.settings_video_autoplay,
                leadingIcon = TbIcons.Autoplay,
                iconTone = PreferenceIconTone.Primary,
                enabled = !currentPreference.hideMedia,
            )
        }

        group(title = R.string.settings_group_forum) {
            forumSortPreference()
        }

        group(title = R.string.settings_group_thread) {
            toggleablePreference(
                property = HabitSettings::showBothName,
                title = R.string.title_show_both_username_and_nickname,
                leadingIcon = Icons.Outlined.Verified,
                iconTone = PreferenceIconTone.Secondary,
            )

            preference(
                title = R.string.title_settings_sticky_header,
                summary = R.string.tip_sticky_header,
                onClick = onStickyHeaderClicked,
                leadingIcon = TbIcons.PageHeader,
                iconTone = PreferenceIconTone.Tertiary,
            )

            collectSeeLzPreference() // 收藏贴自动只看楼主

            toggleablePreference(
                property = HabitSettings::collectedDesc,
                title = R.string.settings_collect_thread_desc_sort,
                leadingIcon = Icons.AutoMirrored.Rounded.Sort,
                iconTone = PreferenceIconTone.Primary,
                summaryOn = R.string.tip_collect_thread_desc_sort_on,
                summaryOff = R.string.tip_collect_thread_desc_sort
            )
        }

        group(title = R.string.settings_group_reply) {
            hideReplyPreference()
            hideLikePreference()

            toggleablePreference(
                property = HabitSettings::hideReplyWarning,
                title = R.string.title_hide_reply_warning,
                enabled = !currentPreference.hideReply,
                leadingIcon = Icons.Outlined.SecurityUpdateWarning,
                iconTone = PreferenceIconTone.Primary,
            )
        }
    }
}

fun SettingsSegmentedPrefsScope<HabitSettings>.imageLoadPreference() {
    listPref(
        property = HabitSettings::imageLoadType,
        title = R.string.title_settings_image_load_type,
        options = persistentMapOf(
            ImageLoadType.SMART_ORIGIN to R.string.title_image_load_type_smart_origin,
            ImageLoadType.SMART_LOAD to R.string.title_image_load_type_smart_load,
            ImageLoadType.ALL_ORIGIN to R.string.title_image_load_type_all_origin,
        ),
        leadingIcon = Icons.Outlined.PhotoSizeSelectActual,
        iconTone = PreferenceIconTone.Secondary,
    )
}

fun SettingsSegmentedPrefsScope<HabitSettings>.forumSortPreference() {
    listPref(
        property = HabitSettings::forumSortType,
        title = R.string.title_settings_default_sort_type,
        options = persistentMapOf(
            ForumSortType.BY_REPLY to R.string.title_sort_by_reply,
            ForumSortType.BY_SEND to R.string.title_sort_by_send,
        ),
        leadingIcon = Icons.Outlined.CalendarViewDay,
        iconTone = PreferenceIconTone.Secondary,
    )
}

fun SettingsSegmentedPrefsScope<HabitSettings>.collectSeeLzPreference() {
    toggleablePreference(
        property = HabitSettings::collectedDesc,
        title = R.string.settings_collect_thread_see_lz,
        leadingIcon = Icons.Outlined.StarOutline,
        iconTone = PreferenceIconTone.Tertiary,
        summaryOn = R.string.tip_collect_thread_see_lz_on,
        summaryOff = R.string.tip_collect_thread_see_lz
    )
}

fun SettingsSegmentedPrefsScope<HabitSettings>.hideReplyPreference() {
    toggleablePreference(
        property = HabitSettings::hideReply,
        title = R.string.title_hide_reply,
        summary = R.string.summary_like_reply_risk_control,
        leadingIcon = Icons.Outlined.SpeakerNotesOff,
        iconTone = PreferenceIconTone.Tertiary,
    )
}

fun SettingsSegmentedPrefsScope<HabitSettings>.hideLikePreference() {
    toggleablePreference(
        property = HabitSettings::hideLike,
        title = R.string.title_hide_like,
        summary = R.string.summary_like_reply_risk_control,
        leadingIcon = Icons.Outlined.FavoriteBorder,
        iconTone = PreferenceIconTone.Tertiary,
    )
}
