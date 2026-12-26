package com.huanchengfly.tieba.post.ui.page.settings

import android.content.pm.verify.domain.DomainVerificationManager
import android.content.pm.verify.domain.DomainVerificationUserState
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.offset
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.ContentPasteSearch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.getSystemService
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.huanchengfly.tieba.post.BuildConfig
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.core.data.model.settings.PrivacySettings
import com.huanchengfly.tieba.post.core.data.model.settings.Settings
import com.huanchengfly.tieba.post.core.designsystem.icon.TbIcons
import com.huanchengfly.tieba.post.core.ui.util.buildAppSettingsIntent
import com.huanchengfly.tieba.post.ui.widgets.compose.LocalSnackbarHostState
import com.huanchengfly.tieba.post.ui.widgets.compose.Switch
import com.huanchengfly.tieba.post.ui.widgets.compose.preference.PreferenceIconTone
import com.huanchengfly.tieba.post.ui.widgets.compose.preference.PreferenceLeadingIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.preference.SegmentedPreference
import com.huanchengfly.tieba.post.ui.widgets.compose.preference.SettingsSegmentedPrefsScope
import kotlinx.coroutines.launch
import com.huanchengfly.tieba.post.core.ui.R as coreUiR

@Composable
fun PrivacySettingsPage(settings: Settings<PrivacySettings>, onBack: () -> Unit) {
    SettingsScaffold(
        titleRes = R.string.title_settings_privacy,
        onBack = onBack,
        settings = settings,
        initialValue = PrivacySettings(),
    ) {
        appLinkPreference()

        clipboardPreference()

        toggleablePreference(
            property = PrivacySettings::keepHistory,
            title = R.string.settings_keep_history,
            leadingIcon = TbIcons.Incognito,
        iconTone = PreferenceIconTone.Secondary,
        )
    }
}

fun SettingsSegmentedPrefsScope<PrivacySettings>.appLinkPreference() = customPreference { shapes ->
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = LocalSnackbarHostState.current
    val interactionSource = remember { MutableInteractionSource() }

    SegmentedPreference(
        title = { Text(text = stringResource(R.string.title_settings_app_link)) },
        shapes = shapes,
        summary = { Text(text = stringResource(R.string.summary_app_link)) },
        leadingIcon = { PreferenceLeadingIcon(Icons.AutoMirrored.Outlined.OpenInNew, tone = PreferenceIconTone.Primary) },
        trailingContent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) { {
            val checked by opensInAppState()
            if (checked != null) {
                Switch(
                checked = checked!!,
                onCheckedChange = null,
                modifier = Modifier.offset(x = com.huanchengfly.tieba.post.ui.widgets.compose.preference.PreferenceSwitchTrailingCompensation),
                interactionSource = interactionSource,
            )
            }
        } } else {
            null
        },
        interactionSource = interactionSource,
        onClick = {
            runCatching {
                context.startActivity(
                    buildAppSettingsIntent(BuildConfig.APPLICATION_ID).apply {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            action = android.provider.Settings.ACTION_APP_OPEN_BY_DEFAULT_SETTINGS
                        }
                    }
                )
            }
            .onFailure {
                val message = context.getString(coreUiR.string.core_ui_error_open_settings)
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(message)
                }
            }
        }
    )
}

fun SettingsSegmentedPrefsScope<PrivacySettings>.clipboardPreference() {
    toggleablePreference(
        property = PrivacySettings::readClipBoardLink,
        title = R.string.title_settings_clipboard_link,
        summary = R.string.summary_clipboard_link,
        leadingIcon = Icons.Outlined.ContentPasteSearch,
        iconTone = PreferenceIconTone.Secondary,
    )
}

@RequiresApi(Build.VERSION_CODES.S)
@Composable
private fun opensInAppState(): State<Boolean?> {
    val context = LocalContext.current
    val state = remember { mutableStateOf<Boolean?>(null) }
    val domainVerificationMgr = remember { context.getSystemService<DomainVerificationManager>() }
    if (domainVerificationMgr != null) {
        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
            try {
                val userState = domainVerificationMgr.getDomainVerificationUserState(context.packageName)!!
                state.value = when (userState.hostToStateMap["tieba.baidu.com"]) {
                    DomainVerificationUserState.DOMAIN_STATE_SELECTED,
                    DomainVerificationUserState.DOMAIN_STATE_VERIFIED -> true
                    else -> false
                }
            } catch (e: Throwable) {
                e.printStackTrace()
            }
        }
    }
    return state
}
