package com.huanchengfly.tieba.post.ui.page.settings

import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.huanchengfly.tieba.post.BuildConfig
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.components.TiebaWebView
import com.huanchengfly.tieba.post.core.designsystem.icon.TbIcons
import com.huanchengfly.tieba.post.core.designsystem.shape.SquircleShape
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ERadius
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ESpacing
import com.huanchengfly.tieba.post.core.designsystem.theme.TiebaLiteTheme
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eCardContainer
import com.huanchengfly.tieba.post.core.ui.component.M3EAlertDialog
import com.huanchengfly.tieba.post.core.ui.component.M3EPillTag
import com.huanchengfly.tieba.post.core.ui.component.M3EStatPillBar
import com.huanchengfly.tieba.post.core.ui.component.M3EStatItem
import com.huanchengfly.tieba.post.core.ui.component.NegativeButton
import com.huanchengfly.tieba.post.core.ui.util.toastShort
import com.huanchengfly.tieba.post.getColorCompat
import com.huanchengfly.tieba.post.ui.page.welcome.UaWebView
import com.huanchengfly.tieba.post.ui.widgets.compose.AlertDialog
import com.huanchengfly.tieba.post.ui.widgets.compose.Container
import com.huanchengfly.tieba.post.ui.widgets.compose.TiebaLiteAppIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.TiebaLiteIconVariant
import com.huanchengfly.tieba.post.ui.widgets.compose.preference.preference
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val URL_PROJECT_GITHUB = "https://github.com/anamaxlec/TiebaLite"
private const val URL_UPSTREAM_GITHUB = "https://github.com/0ranko0P/TiebaLite"

@Composable
fun AboutPage(
    modifier: Modifier = Modifier,
    onBackClicked: () -> Unit = {},
    onDisclaimerClicked: () -> Unit = {},
    onHomePageClicked: () -> Unit = {},
    onLicenseClicked: () -> Unit = {},
    onCheckUpdateClicked: () -> Unit = {},
) {
    val context = LocalContext.current
    val iconVariants = remember { TiebaLiteIconVariant.entries }

    val buildTime = remember {
        val buildDate = Date(BuildConfig.BUILD_TIME * 1000)
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.getDefault()).format(buildDate)
    }

    SettingsScaffold(
        modifier = modifier,
        titleRes = R.string.title_about,
        onBack = onBackClicked,
    ) {
        customPreference {
            AboutHeroCard(
                modifier = Modifier.animateItem(),
                iconVariants = iconVariants,
                buildTime = buildTime,
            )
        }

        group(title = R.string.title_about) {
            preference(
                onClick = onCheckUpdateClicked,
                title = { Text(text = stringResource(R.string.about_check_update)) },
                summary = {
                    Text(
                        text = stringResource(
                            R.string.about_current_version,
                            BuildConfig.VERSION_NAME,
                        )
                    )
                },
                icon = { Icon(Icons.Rounded.Refresh, contentDescription = null) },
            )

            preference(
                onClick = onDisclaimerClicked,
                title = { Text(text = stringResource(R.string.title_disclaimer)) },
                icon = { Icon(Icons.Rounded.Info, contentDescription = null) },
            )

            preference(
                onClick = onHomePageClicked,
                title = { Text(text = stringResource(R.string.about_source_code)) },
                summary = { Text(text = URL_PROJECT_GITHUB) },
                icon = { Icon(TbIcons.GitHub, contentDescription = null) },
            )

            preference(
                onClick = {
                    TiebaWebView.launchCustomTab(context, Uri.parse(URL_UPSTREAM_GITHUB))
                },
                title = { Text(text = "上游项目致谢") },
                summary = { Text(text = "基于上游 0ranko0P/TiebaLite 深度重构") },
                icon = { Icon(TbIcons.GitHub, contentDescription = null) },
            )

            preference(
                onClick = onLicenseClicked,
                title = { Text(text = stringResource(R.string.about_license)) },
                summary = { Text(text = "GNU GENERAL PUBLIC LICENSE Version 3") },
                icon = { Icon(TbIcons.License, contentDescription = null) },
            )
        }
    }
}

@Composable
private fun AboutHeroCard(
    modifier: Modifier = Modifier,
    iconVariants: List<TiebaLiteIconVariant>,
    buildTime: String,
) {
    var iconIndex by remember { mutableIntStateOf(0) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.m3eCardContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = M3ESpacing.Xl, vertical = M3ESpacing.Xxl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(M3ESpacing.Sm),
        ) {
            TiebaLiteAppIcon(
                modifier = Modifier
                    .size(96.dp)
                    .clickable {
                        iconIndex = (iconIndex + 1).takeIf { it in iconVariants.indices } ?: 0
                    },
                shape = SquircleShape.Classic,
                variant = iconVariants[iconIndex],
                foregroundScale = 1.0f,
            )

            Spacer(modifier = Modifier.height(M3ESpacing.Xs))

            Text(
                text = "TiebaLite",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )

            Text(
                text = stringResource(R.string.welcome_intro_subtitle),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Text(
                text = "基于上游 0ranko0P/TiebaLite 深度重构",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.tertiary,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(M3ESpacing.Xs))

            M3EStatPillBar(
                stats = listOf(
                    M3EStatItem(
                        value = BuildConfig.VERSION_NAME,
                        label = "Version (${BuildConfig.VERSION_CODE})",
                    ),
                    M3EStatItem(
                        value = BuildConfig.BUILD_TYPE.uppercase(),
                        label = "#${BuildConfig.BUILD_GIT}",
                    ),
                ),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            )

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(M3ESpacing.Sm, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(M3ESpacing.Xs),
            ) {
                M3EPillTag(
                    text = "Material 3 Expressive",
                    leadingIcon = Icons.Rounded.Info,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                )
                M3EPillTag(
                    text = buildTime,
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                )
            }
        }
    }
}

@Composable
fun AboutPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val disclaimerDialogState = rememberDialogState()
    val coroutineScope = rememberCoroutineScope()
    val updateClient = remember { GitHubUpdateClient() }
    var updateState by remember { mutableStateOf<UpdateCheckState>(UpdateCheckState.Idle) }
    val checkingHint = stringResource(R.string.about_checking_update)

    fun launchCustomTab(url: String) {
        TiebaWebView.launchCustomTab(context, Uri.parse(url))
    }

    fun checkUpdate() {
        if (updateState is UpdateCheckState.Checking) return
        updateState = UpdateCheckState.Checking
        context.toastShort(checkingHint)
        coroutineScope.launch {
            updateState = updateClient.checkLatest(BuildConfig.VERSION_NAME)
        }
    }

    Container {
        AboutPage(
            onBackClicked = onBack,
            onDisclaimerClicked = disclaimerDialogState::show,
            onHomePageClicked = { launchCustomTab(URL_PROJECT_GITHUB) },
            onLicenseClicked = { launchCustomTab("${URL_PROJECT_GITHUB}/blob/main/LICENSE") },
            onCheckUpdateClicked = ::checkUpdate,
        )
    }

    when (val state = updateState) {
        UpdateCheckState.Idle, UpdateCheckState.Checking -> Unit
        is UpdateCheckState.UpToDate -> M3EAlertDialog(
            onDismissRequest = { updateState = UpdateCheckState.Idle },
            title = stringResource(R.string.about_update_latest_title),
            confirmText = stringResource(R.string.btn_close),
            onConfirm = { updateState = UpdateCheckState.Idle },
            icon = Icons.Rounded.Refresh,
            text = {
                Text(
                    text = stringResource(
                        R.string.about_update_latest_message,
                        state.currentVersion,
                    )
                )
            },
        )

        is UpdateCheckState.UpdateAvailable -> {
            val release = state.release
            M3EAlertDialog(
                onDismissRequest = { updateState = UpdateCheckState.Idle },
                title = stringResource(R.string.about_update_available_title, release.versionName),
                confirmText = stringResource(R.string.about_update_download),
                onConfirm = {
                    updateState = UpdateCheckState.Idle
                    launchCustomTab(release.htmlUrl)
                },
                cancelText = stringResource(R.string.about_update_later),
                onCancel = { updateState = UpdateCheckState.Idle },
                icon = Icons.Rounded.Refresh,
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(M3ESpacing.Sm),
                    ) {
                        if (release.name.isNotBlank() && release.name != release.tagName) {
                            Text(
                                text = release.name,
                                style = MaterialTheme.typography.titleSmall,
                            )
                        }
                        Text(
                            text = release.body ?: stringResource(R.string.about_update_no_notes),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
            )
        }

        is UpdateCheckState.Failed -> M3EAlertDialog(
            onDismissRequest = { updateState = UpdateCheckState.Idle },
            title = stringResource(R.string.about_update_failed_title),
            confirmText = stringResource(R.string.btn_close),
            onConfirm = { updateState = UpdateCheckState.Idle },
            icon = Icons.Rounded.Refresh,
            text = {
                Text(text = stringResource(R.string.about_update_failed_message, state.message))
            },
        )
    }

    AlertDialog(
        dialogState = disclaimerDialogState,
        buttons = {
            NegativeButton(text = stringResource(R.string.btn_close)) {
                disclaimerDialogState.show = false
            }
        }
    ) {
        UaWebView(modifier = Modifier.height(480.dp))
    }
}

@Preview("AboutPage", showBackground = true, backgroundColor = -1L)
@Composable
private fun AboutPagePreview() = TiebaLiteTheme {
    AboutPage()
}
