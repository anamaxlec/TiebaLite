package com.huanchengfly.tieba.post.ui.page.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.SettingsBackupRestore
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.HideSource
import androidx.compose.material.icons.outlined.NoAccounts
import androidx.compose.material.icons.outlined.VideocamOff
import androidx.compose.material.icons.sharp.Restore
import androidx.compose.material.icons.sharp.SaveAs
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEach
import androidx.compose.ui.util.fastForEachIndexed
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.collectUiEventWithLifecycle
import com.huanchengfly.tieba.post.core.data.model.settings.BlockBackupMetadata
import com.huanchengfly.tieba.post.core.data.model.settings.BlockSettings
import com.huanchengfly.tieba.post.core.data.model.settings.Settings
import com.huanchengfly.tieba.post.core.designsystem.component.M3EGroupedCard
import com.huanchengfly.tieba.post.core.designsystem.component.M3ESegmentedItem
import com.huanchengfly.tieba.post.core.designsystem.icon.TbIcons
import com.huanchengfly.tieba.post.core.designsystem.theme.M3EGroupPosition
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ESpacing
import com.huanchengfly.tieba.post.core.designsystem.theme.m3eGroupedItemContainer
import com.huanchengfly.tieba.post.core.ui.component.M3ELoadingIndicator
import com.huanchengfly.tieba.post.core.network.exception.getErrorMessage
import com.huanchengfly.tieba.post.ui.widgets.compose.AlertDialog
import com.huanchengfly.tieba.post.ui.widgets.compose.DialogNegativeButton
import com.huanchengfly.tieba.post.ui.widgets.compose.DialogPositiveButton
import com.huanchengfly.tieba.post.ui.widgets.compose.DialogState
import com.huanchengfly.tieba.post.ui.widgets.compose.StrongBox
import com.huanchengfly.tieba.post.ui.widgets.compose.SwipeToDismissSnackbarHost
import com.huanchengfly.tieba.post.ui.widgets.compose.dialogs.AnyPopDialogProperties
import com.huanchengfly.tieba.post.ui.widgets.compose.dialogs.DirectionState
import com.huanchengfly.tieba.post.ui.widgets.compose.preference.PreferenceIconTone
import com.huanchengfly.tieba.post.ui.widgets.compose.preference.preference
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberSnackbarHostState
import com.huanchengfly.tieba.post.utils.AppConfigBackup
import com.huanchengfly.tieba.post.utils.AppConfigBackupUtil
import com.huanchengfly.tieba.post.utils.BlockRuleBackupUtil
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BlockSettingsPage(
    settings: Settings<BlockSettings>,
    onBack: () -> Unit = {},
    onNavigateForumBlock: () -> Unit = {},
    onNavigateKeywordBlock: () -> Unit = {},
    onNavigateUserBlock: () -> Unit = {},
    viewModel: BlockSettingsViewModel = hiltViewModel(),
) {
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = rememberSnackbarHostState()
    val blockRuleDialogState = rememberDialogState()
    val configDialogState = rememberDialogState()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    viewModel.uiEvent.collectUiEventWithLifecycle {
        val message = when (it) {
            is BlockSettingsUiEvent.BadBackup -> getString(R.string.toast_bad_backup_rule)

            is BlockSettingsUiEvent.BackupFailed -> it.message

            is BlockSettingsUiEvent.BackupCompleted -> getString(R.string.toast_backup_done)

            is BlockSettingsUiEvent.ConfigBackupCompleted -> getString(R.string.toast_config_backup_done)

            is BlockSettingsUiEvent.ConfigBackupFailed -> it.message

            is BlockSettingsUiEvent.ConfigImportCompleted -> getString(
                R.string.toast_config_import_done,
                it.summary.forumRuleCount + it.summary.keywordRuleCount + it.summary.userRuleCount,
                it.summary.pinnedForumCount,
            )

            is BlockSettingsUiEvent.ConfigImportFailed -> it.message

            else -> it.toString()
        }
        coroutineScope.launch { snackbarHostState.showSnackbar(message) }
    }

    SettingsScaffold(
        titleRes = R.string.title_block_settings,
        onBack = onBack,
        settings = settings,
        initialValue = BlockSettings(),
        snackbarHostState = snackbarHostState,
        snackbarHost = { SwipeToDismissSnackbarHost(snackbarHostState) },
    ) {
        group(title = R.string.settings_group_block) {
            toggleablePreference(
                property = BlockSettings::hideBlocked,
                title = R.string.settings_hide_blocked_content,
                leadingIcon = Icons.Outlined.HideSource,
                iconTone = PreferenceIconTone.Secondary,
            )

            toggleablePreference(
                property = BlockSettings::blockVideo,
                title = R.string.settings_block_video,
                summary = R.string.settings_block_video_summary,
                leadingIcon = Icons.Outlined.VideocamOff,
                iconTone = PreferenceIconTone.Secondary,
            )
        }

        group(title = R.string.settings_group_block_rule) {
            preference(
                title = R.string.settings_block_forum,
                leadingIcon = Icons.Outlined.Forum,
                iconTone = PreferenceIconTone.Primary,
                onClick = onNavigateForumBlock,
            )

            preference(
                title = R.string.settings_block_user,
                leadingIcon = Icons.Outlined.NoAccounts,
                iconTone = PreferenceIconTone.Primary,
                onClick = onNavigateUserBlock
            )

            preference(
                title = R.string.settings_block_keyword,
                leadingIcon = Icons.Outlined.Block,
                iconTone = PreferenceIconTone.Primary,
                onClick = onNavigateKeywordBlock,
            )

            customPreference {
                BlockRuleBackupPreference(
                    modifier = Modifier.animateItem(),
                    onBackup = viewModel::onBackup,
                    onRestore = { uri ->
                        viewModel.onRestoreFilePicked(uri)
                        blockRuleDialogState.show()
                    },
                )
            }
        }

        group(title = R.string.settings_group_config_backup) {
            customPreference {
                ConfigBackupPreference(
                    modifier = Modifier.animateItem(),
                    enabled = !uiState.configBusy && !uiState.loading,
                    onExport = viewModel::onExportConfig,
                    onImport = viewModel::onImportConfigFilePicked,
                )
            }
        }
    }

        StrongBox {
            if (uiState.pendingRestore == null && uiState.error == null && !uiState.loading) {
                LaunchedEffect(blockRuleDialogState.show) {
                    blockRuleDialogState.show = false
                }
            }

            if (blockRuleDialogState.show) {
                BlockRuleRestoreDialog(
                    state = blockRuleDialogState,
                    uiState = uiState,
                    onRestoreClicked = viewModel::onRestore,
                    onCancelClicked = viewModel::onCancelRestore
                )
            }

            // Only show the config import dialog after the picked file passed full validation.
            LaunchedEffect(uiState.pendingConfigImport) {
                if (uiState.pendingConfigImport != null) {
                    configDialogState.show()
                } else {
                    configDialogState.show = false
                }
            }

            if (configDialogState.show) {
                ConfigImportDialog(
                    state = configDialogState,
                    uiState = uiState,
                    onConfirmClicked = viewModel::onConfirmConfigImport,
                    onCancelClicked = viewModel::onCancelConfigImport,
                )
            }
        }
}

@Composable
private fun BlockRuleBackupPreference(
    modifier: Modifier = Modifier,
    onBackup: (uri: Uri, saveTimestamp: Long) -> Unit,
    onRestore: (Uri) -> Unit,
) {
    var saveTimestamp by rememberSaveable { mutableLongStateOf(0) }
    val saveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/*")
    ) { uri ->
        if (uri != null) onBackup(uri, saveTimestamp)
        saveTimestamp = 0
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onRestore(uri)
    }

    val colorScheme = MaterialTheme.colorScheme

    M3EGroupedCard(
        position = M3EGroupPosition.Single,
        modifier = modifier,
        containerColor = colorScheme.m3eGroupedItemContainer,
        contentPadding = PaddingValues(M3ESpacing.Md),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(M3ESpacing.Sm),
        ) {
            M3EBackupActionButton(
                modifier = Modifier.weight(1f),
                text = stringResource(R.string.button_backup),
                icon = Icons.Rounded.SaveAlt,
                containerColor = colorScheme.secondaryContainer,
                contentColor = colorScheme.onSecondaryContainer,
            ) {
                Date().let { date ->
                    saveTimestamp = date.time
                    val name = BlockRuleBackupUtil.getBackupFileName(date)
                    saveLauncher.launch(name)
                }
            }

            M3EBackupActionButton(
                modifier = Modifier.weight(1f),
                text = stringResource(R.string.button_restore),
                icon = Icons.Rounded.SettingsBackupRestore,
                containerColor = colorScheme.tertiaryContainer,
                contentColor = colorScheme.onTertiaryContainer,
            ) {
                restoreLauncher.launch(arrayOf("*/*"))
            }
        }
    }
}

@Composable
private fun ConfigBackupPreference(
    modifier: Modifier = Modifier,
    enabled: Boolean,
    onExport: (uri: Uri, saveTimestamp: Long) -> Unit,
    onImport: (Uri) -> Unit,
) {
    var saveTimestamp by rememberSaveable { mutableLongStateOf(0) }
    val saveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(AppConfigBackupUtil.MIME_TYPE)
    ) { uri ->
        if (uri != null) onExport(uri, saveTimestamp)
        saveTimestamp = 0
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImport(uri)
    }

    val colorScheme = MaterialTheme.colorScheme

    M3EGroupedCard(
        position = M3EGroupPosition.Single,
        modifier = modifier,
        containerColor = colorScheme.m3eGroupedItemContainer,
        contentPadding = PaddingValues(M3ESpacing.Md),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(M3ESpacing.Sm)) {
            Text(
                text = stringResource(R.string.settings_config_backup_summary),
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(M3ESpacing.Sm),
            ) {
                M3EBackupActionButton(
                    modifier = Modifier.weight(1f),
                    text = stringResource(R.string.button_export_config),
                    icon = Icons.Rounded.SaveAlt,
                    containerColor = colorScheme.secondaryContainer,
                    contentColor = colorScheme.onSecondaryContainer,
                    enabled = enabled,
                ) {
                    Date().let { date ->
                        saveTimestamp = date.time
                        saveLauncher.launch(AppConfigBackupUtil.getBackupFileName(date))
                    }
                }

                M3EBackupActionButton(
                    modifier = Modifier.weight(1f),
                    text = stringResource(R.string.button_import_config),
                    icon = Icons.Rounded.SettingsBackupRestore,
                    containerColor = colorScheme.tertiaryContainer,
                    contentColor = colorScheme.onTertiaryContainer,
                    enabled = enabled,
                ) {
                    importLauncher.launch(arrayOf(AppConfigBackupUtil.MIME_TYPE, "text/plain", "*/*"))
                }
            }
        }
    }
}

@Composable
private fun M3EBackupActionButton(
    text: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = CircleShape,
        color = if (enabled) containerColor else containerColor.copy(alpha = 0.5f),
        contentColor = contentColor,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = M3ESpacing.Lg, vertical = M3ESpacing.Md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(M3ESpacing.Sm))
            Text(
                text = text,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}

// title stringRes, rule count, checked state
private typealias SelectableRule = Triple<Int, Int, MutableState<Boolean>>

@Composable
private fun BlockRuleList(
    modifier: Modifier = Modifier,
    metadata: BlockBackupMetadata,
    rules: List<SelectableRule>,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = M3ESpacing.Sm),
        verticalArrangement = Arrangement.spacedBy(M3ESpacing.Xs),
    ) {
        val timestamp = remember(metadata.timestamp) {
            val backupDate = Date(metadata.timestamp)
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.getDefault()).format(backupDate)
        }

        Text(
            text = stringResource(R.string.dialog_content_rule_restore_to, timestamp),
            modifier = Modifier.padding(horizontal = M3ESpacing.Xs, vertical = M3ESpacing.Xs),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )

        val visibleRules = rules.filter { (_, ruleCount, _) -> ruleCount > 0 }
        visibleRules.fastForEachIndexed { index, (title, ruleCount, checkedState) ->
            val (checked, setChecked) = checkedState
            val position = M3EGroupPosition.of(index = index, count = visibleRules.size)
            M3ESegmentedItem(
                position = position,
                headlineContent = { Text(text = stringResource(title)) },
                trailingContent = {
                    Text(
                        text = stringResource(R.string.summary_rules_count, ruleCount),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                leadingContent = {
                    Checkbox(checked = checked, onCheckedChange = setChecked)
                },
                onClick = { setChecked(!checked) },
            )
        }
    }
}

@Composable
private fun BlockRuleRestoreDialog(
    state: DialogState = rememberDialogState(),
    uiState: BlockSettingsUiState,
    onRestoreClicked: (forum: Boolean, keyword: Boolean, user: Boolean) -> Unit,
    onCancelClicked: () -> Unit,
) {
    val metadata: BlockBackupMetadata? = uiState.pendingRestore?.first
    // Restore all by default
    val restoreForum = rememberSaveable { mutableStateOf(true) }
    val restoreKeyword = rememberSaveable { mutableStateOf(true) }
    val restoreUser = rememberSaveable { mutableStateOf(true) }

    AlertDialog(
        modifier = Modifier.padding(horizontal = 16.dp), // Make Dialog compact
        dialogState = state,
        dialogProperties = AnyPopDialogProperties(
            direction = DirectionState.CENTER,
            dismissOnBackPress = false,
            dismissOnClickOutside = false
        ),
        title = {
            val titleRes = when {
                uiState.error != null -> R.string.error_tip
                uiState.pendingRestore != null -> R.string.dialog_restore_select_rules
                else -> R.string.text_please_wait
            }
            Text(text = stringResource(titleRes))
        },
        buttons = {
            AnimatedVisibility(
                visible = !uiState.loading,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DialogNegativeButton(text = stringResource(R.string.button_cancel), onClick = onCancelClicked)

                    if (uiState.error == null && uiState.pendingRestore != null) {
                        val enabled by remember {
                            computedStateOf { restoreForum.value || restoreKeyword.value || restoreUser.value }
                        }
                        DialogPositiveButton(
                            text = stringResource(R.string.button_sure),
                            enabled = enabled,
                        ) {
                            onRestoreClicked(restoreForum.value, restoreKeyword.value, restoreUser.value)
                        }
                    }
                }
            }
        }
    ) {
        if (uiState.error != null) {
            Text(
                text = uiState.error.getErrorMessage(),
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        } else if (uiState.loading) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = M3ESpacing.Lg),
                horizontalArrangement = Arrangement.spacedBy(M3ESpacing.Lg),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                M3ELoadingIndicator()
                Text(
                    text = stringResource(if (metadata == null) R.string.title_loading_data else R.string.dialog_content_wait),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        } else if (metadata != null)  {
            val selectableRules = remember(metadata) {
                listOf(
                    Triple(R.string.title_restore_forum, metadata.forumRuleCount, restoreForum),
                    Triple(R.string.title_restore_keyword, metadata.keywordRuleCount, restoreKeyword),
                    Triple(R.string.title_restore_user, metadata.userRuleCount, restoreUser),
                ).apply {
                    // Unselect empty rules for RestoreButton
                    fastForEach { (_, ruleCount, checked) -> if (ruleCount <= 0) checked.value = false }
                }
            }

            BlockRuleList(metadata = metadata, rules = selectableRules)
        }
    }
}

@Composable
private fun ConfigImportDialog(
    state: DialogState = rememberDialogState(),
    uiState: BlockSettingsUiState,
    onConfirmClicked: () -> Unit,
    onCancelClicked: () -> Unit,
) {
    val backup = uiState.pendingConfigImport
    AlertDialog(
        modifier = Modifier.padding(horizontal = 16.dp),
        dialogState = state,
        dialogProperties = AnyPopDialogProperties(
            direction = DirectionState.CENTER,
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
        ),
        title = {
            val titleRes = when {
                uiState.configError != null -> R.string.error_tip
                uiState.configBusy -> R.string.text_please_wait
                else -> R.string.dialog_config_import_title
            }
            Text(text = stringResource(titleRes))
        },
        buttons = {
            AnimatedVisibility(
                visible = !uiState.configBusy,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DialogNegativeButton(text = stringResource(R.string.button_cancel), onClick = onCancelClicked)
                    if (uiState.configError == null && backup != null) {
                        DialogPositiveButton(
                            text = stringResource(R.string.button_sure),
                            onClick = onConfirmClicked,
                        )
                    }
                }
            }
        },
    ) {
        when {
            uiState.configError != null -> Text(
                text = uiState.configError,
                modifier = Modifier.padding(horizontal = 16.dp),
            )

            uiState.configBusy -> Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = M3ESpacing.Lg),
                horizontalArrangement = Arrangement.spacedBy(M3ESpacing.Lg),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                M3ELoadingIndicator()
                Text(
                    text = stringResource(R.string.dialog_content_wait),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            backup != null -> ConfigImportSummary(backup)
        }
    }
}

@Composable
private fun ConfigImportSummary(backup: AppConfigBackup) {
    val exportedAt = remember(backup.exportedAt) {
        val backupDate = Date(backup.exportedAt)
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(backupDate)
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(M3ESpacing.Sm),
    ) {
        Text(
            text = stringResource(
                R.string.dialog_config_import_source,
                exportedAt,
                backup.appVersionName,
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = stringResource(
                R.string.dialog_config_import_rules,
                backup.blockRules.forums.size,
                backup.blockRules.keywords.size,
                backup.blockRules.users.size,
                backup.pinnedForumIds.size,
            ),
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            text = stringResource(R.string.dialog_config_import_notice),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
