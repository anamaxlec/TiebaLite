package com.huanchengfly.tieba.post.ui.page.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DashboardCustomize
import androidx.compose.material.icons.outlined.FormatPaint
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.DoNotDisturbOff
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.core.data.model.settings.Settings
import com.huanchengfly.tieba.post.core.database.model.Account
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ESpacing
import com.huanchengfly.tieba.post.core.navigation.Navigator
import com.huanchengfly.tieba.post.core.navigation.popUpNavigate
import com.huanchengfly.tieba.post.core.ui.component.M3ELargeTopAppBar
import com.huanchengfly.tieba.post.core.ui.modifier.onCase
import com.huanchengfly.tieba.post.core.ui.util.isListDetail
import com.huanchengfly.tieba.post.ui.page.Destination
import com.huanchengfly.tieba.post.ui.page.settings.SettingsDestination.About
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.LocalSnackbarHostState
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.SwipeToDismissSnackbarHost
import com.huanchengfly.tieba.post.ui.widgets.compose.preference.PreferenceChevron
import com.huanchengfly.tieba.post.ui.widgets.compose.preference.PreferenceIconTone
import com.huanchengfly.tieba.post.ui.widgets.compose.preference.PreferenceLeadingIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.preference.PreferenceLeadingIconContainer
import com.huanchengfly.tieba.post.ui.widgets.compose.preference.SegmentedPrefsScope
import com.huanchengfly.tieba.post.ui.widgets.compose.preference.SegmentedPrefsScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.preference.SegmentedTextPrefsScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.preference.SettingsSegmentedPrefsScope
import com.huanchengfly.tieba.post.ui.widgets.compose.preference.preference
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberSnackbarHostState
import com.huanchengfly.tieba.post.utils.LocalAccount
import com.huanchengfly.tieba.post.utils.StringUtil

private fun Navigator.navigateSetting(navKey: SettingsDestination) {
    popUpNavigate<SettingsDestination.Settings>(navKey)
}

private fun SegmentedPrefsScope.accountPreference(
    account: Account?,
    onManageAccountClicked: () -> Unit,
    onLoginClicked: () -> Unit,
) {
    if (account != null) {
        preference(
            onClick = onManageAccountClicked,
            title = { Text(text = stringResource(R.string.title_account_manage)) },
            summary = {
                val name = account.nickname ?: account.name
                Text(text = stringResource(R.string.summary_now_account, name))
            },
            icon = {
                PreferenceLeadingIconContainer(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ) {
                    Avatar(
                        data = remember { StringUtil.getAvatarUrl(account.portrait) },
                        modifier = Modifier.size(SettingsLeadingIconSize),
                    )
                }
            },
            trailingContent = { PreferenceChevron() },
        )
    } else {
        preference(
            onClick = onLoginClicked,
            title = { Text(text = stringResource(R.string.title_account_manage)) },
            summary = { Text(text = stringResource(R.string.summary_not_logged_in)) },
            icon = { PreferenceLeadingIcon(imageVector = Icons.Rounded.AccountCircle, tone = PreferenceIconTone.Primary) },
            trailingContent = { PreferenceChevron() },
        )
    }
}

@Composable
fun SettingsPage(navigator: Navigator) {
    val account = LocalAccount.current
    MyScaffold { contentPadding ->
        SegmentedTextPrefsScreen(
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding + SettingsContentPadding,
        ) {
            group(verticalPadding = SettingsGroupVerticalPadding) {
                accountPreference(
                    account = account,
                    onManageAccountClicked = {
                        navigator.navigateSetting(SettingsDestination.AccountManage)
                    },
                    onLoginClicked = { navigator.navigate(key = Destination.Login) },
                )

                mainPreference(
                    title = R.string.title_oksign,
                    summary = R.string.summary_settings_oksign,
                    icon = Icons.Rounded.Checklist,
                    iconTone = PreferenceIconTone.Tertiary,
                    enabled = account != null,
                    onClick = { navigator.navigateSetting(SettingsDestination.OKSign) },
                )
            }

            group(verticalPadding = SettingsGroupVerticalPadding) {
                mainPreference(
                    title = R.string.title_block_settings,
                    summary = R.string.summary_block_settings,
                    icon = Icons.Rounded.DoNotDisturbOff,
                    iconTone = PreferenceIconTone.Error,
                    onClick = { navigator.navigateSetting(SettingsDestination.BlockSettings) },
                )
            }

            group(verticalPadding = SettingsGroupVerticalPadding) {
                mainPreference(
                    title = R.string.title_settings_custom,
                    summary = R.string.summary_settings_custom,
                    icon = Icons.Outlined.FormatPaint,
                    iconTone = PreferenceIconTone.Primary,
                    onClick = { navigator.navigateSetting(SettingsDestination.UI) },
                )

                mainPreference(
                    title = R.string.title_settings_read_habit,
                    summary = R.string.summary_settings_habit,
                    icon = Icons.Outlined.DashboardCustomize,
                    iconTone = PreferenceIconTone.Primary,
                    onClick = { navigator.navigateSetting(SettingsDestination.Habit) },
                )
            }

            group(verticalPadding = SettingsGroupVerticalPadding) {
                mainPreference(
                    title = R.string.title_settings_privacy,
                    summary = R.string.summary_settings_privacy,
                    icon = Icons.Outlined.Shield,
                    iconTone = PreferenceIconTone.Secondary,
                    onClick = { navigator.navigateSetting(SettingsDestination.Privacy) },
                )
            }

            group(verticalPadding = SettingsGroupVerticalPadding) {
                mainPreference(
                    title = R.string.title_settings_more,
                    summary = R.string.summary_settings_more,
                    icon = Icons.Rounded.MoreHoriz,
                    iconTone = PreferenceIconTone.Secondary,
                    onClick = { navigator.navigateSetting(SettingsDestination.More) },
                )

                mainPreference(
                    title = R.string.title_about,
                    summary = R.string.summary_settings_about,
                    icon = Icons.Outlined.Info,
                    iconTone = PreferenceIconTone.Secondary,
                    onClick = { navigator.navigateSetting(About) }
                )
            }
        }
    }
}

/** Extra padding to be applied to the [SegmentedPrefsScreen] */
private val SettingsContentPadding: PaddingValues = PaddingValues(
    start = M3ESpacing.ScreenHorizontal,
    end = M3ESpacing.ScreenHorizontal,
    top = M3ESpacing.Xs,
    bottom = M3ESpacing.Xxl,
)

private val SettingsGroupVerticalPadding: Dp = 8.dp

private val SettingsLeadingIconSize: Dp = 40.dp

private fun SegmentedPrefsScope.mainPreference(
    @StringRes title: Int,
    @StringRes summary: Int,
    icon: ImageVector,
    iconTone: PreferenceIconTone = PreferenceIconTone.Secondary,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    preference(
        onClick = onClick,
        title = { Text(text = stringResource(id = title)) },
        summary = { Text(text = stringResource(id = summary)) },
        icon = { PreferenceLeadingIcon(imageVector = icon, tone = iconTone) },
        trailingContent = { PreferenceChevron() },
        enabled = enabled,
    )
}

@Composable
fun <T> SettingsScaffold(
    modifier: Modifier = Modifier,
    @StringRes titleRes: Int,
    titleHorizontalAlignment: Alignment.Horizontal = Alignment.Start,
    onBack: () -> Unit,
    settings: Settings<T>,
    initialValue: T,
    snackbarHostState: SnackbarHostState = rememberSnackbarHostState(),
    snackbarHost: @Composable () -> Unit = { SwipeToDismissSnackbarHost(LocalSnackbarHostState.current) },
    content: SettingsSegmentedPrefsScope<T>.() -> Unit
) {
    val isListDetail = isListDetail()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    MyScaffold(
        modifier = modifier,
        topBar = {
            if (isListDetail) return@MyScaffold
            SettingsTopAppBar(
                titleRes = titleRes,
                onBack = onBack,
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHostState = snackbarHostState,
        snackbarHost = snackbarHost,
    ) { contentPadding ->
        SegmentedPrefsScreen(
            modifier = Modifier
                .fillMaxHeight()
                .onCase(!isListDetail) { nestedScroll(scrollBehavior.nestedScrollConnection) },
            settings = settings,
            initialValue = initialValue,
            contentPadding = contentPadding + SettingsContentPadding,
            content = content
        )
    }
}

@Composable
fun SettingsScaffold(
    modifier: Modifier = Modifier,
    @StringRes titleRes: Int,
    titleHorizontalAlignment: Alignment.Horizontal = Alignment.Start,
    onBack: () -> Unit,
    snackbarHostState: SnackbarHostState = rememberSnackbarHostState(),
    snackbarHost: @Composable () -> Unit = { SwipeToDismissSnackbarHost(LocalSnackbarHostState.current) },
    content: SegmentedPrefsScope.() -> Unit
) {
    val isListDetail = isListDetail()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    MyScaffold(
        modifier = modifier,
        topBar = {
            if (isListDetail) return@MyScaffold
            SettingsTopAppBar(
                titleRes = titleRes,
                onBack = onBack,
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHostState = snackbarHostState,
        snackbarHost = snackbarHost,
    ) { contentPadding ->
        SegmentedTextPrefsScreen(
            modifier = Modifier
                .fillMaxHeight()
                .onCase(!isListDetail) { nestedScroll(scrollBehavior.nestedScrollConnection) },
            contentPadding = contentPadding + SettingsContentPadding,
            content = content
        )
    }
}

@Composable
private fun SettingsTopAppBar(
    modifier: Modifier = Modifier,
    @StringRes titleRes: Int,
    onBack: () -> Unit = {},
    scrollBehavior: TopAppBarScrollBehavior? = null,
) {
    M3ELargeTopAppBar(
        modifier = modifier,
        title = stringResource(id = titleRes),
        onBack = onBack,
        scrollBehavior = scrollBehavior,
    )
}
