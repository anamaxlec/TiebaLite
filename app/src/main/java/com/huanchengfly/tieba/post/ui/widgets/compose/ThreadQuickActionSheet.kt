package com.huanchengfly.tieba.post.ui.widgets.compose

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.HideSource
import androidx.compose.material.icons.outlined.NoAccounts
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.core.database.model.BlockForum
import com.huanchengfly.tieba.post.core.database.model.BlockUser
import com.huanchengfly.tieba.post.core.designsystem.component.M3EGroupedColumn
import com.huanchengfly.tieba.post.core.designsystem.component.M3ESegmentedItem
import com.huanchengfly.tieba.post.core.designsystem.theme.M3EGroupPosition
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ERadius
import com.huanchengfly.tieba.post.core.designsystem.theme.M3ESpacing
import com.huanchengfly.tieba.post.core.ui.component.M3EModalBottomSheet
import com.huanchengfly.tieba.post.core.ui.component.M3EPillTag
import com.huanchengfly.tieba.post.core.ui.util.toastShort
import com.huanchengfly.tieba.post.repository.BlockRepository
import com.huanchengfly.tieba.post.repository.HistoryRepository
import com.huanchengfly.tieba.post.ui.models.ThreadItem
import com.huanchengfly.tieba.post.utils.StringUtil.normalized
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Rule created by the feed long-press quick actions. Reuses the same predicates as the block
 * repository so the list can respond immediately without waiting for a full refresh.
 */
@Immutable
sealed interface ThreadBlockRule {
    data class Forum(val forumName: String) : ThreadBlockRule
    data class Author(val uid: Long) : ThreadBlockRule
    data class Keyword(val keyword: String) : ThreadBlockRule
}

object ThreadQuickActionLogic {

    private val KEYWORD_SPLIT_REGEX =
        Regex("[\\s\\p{Punct}，。！？、；：“”‘’（）【】《》…—·|#]+")

    fun normalizeForumName(raw: String): String = raw.trim().let { name ->
        if (name.endsWith("吧") && name.length > 1) name.dropLast(1) else name
    }

    fun normalizeKeyword(raw: String): String? =
        raw.normalized().trim().takeIf { it.isNotEmpty() }

    fun extractKeywordCandidates(text: String?, limit: Int = 6): List<String> {
        if (text.isNullOrBlank()) return emptyList()
        return text.split(KEYWORD_SPLIT_REGEX)
            .map { it.trim() }
            .filter { it.length in 2..16 }
            .distinct()
            .take(limit)
    }

    fun suggestKeywords(thread: ThreadItem, limit: Int = 8): List<String> =
        (extractKeywordCandidates(thread.title, limit) +
            extractKeywordCandidates(thread.content?.text, limit))
            .distinct()
            .take(limit)

    fun ruleMatches(rule: ThreadBlockRule, thread: ThreadItem): Boolean = when (rule) {
        is ThreadBlockRule.Forum -> normalizeForumName(thread.simpleForum.second) == rule.forumName
        is ThreadBlockRule.Author -> rule.uid > 0L && thread.author.id == rule.uid
        is ThreadBlockRule.Keyword -> {
            val keyword = rule.keyword
            keyword.isNotEmpty() && (
                thread.title.contains(keyword, ignoreCase = true) ||
                    thread.content?.text?.contains(keyword, ignoreCase = true) == true
                )
        }
    }
}

@HiltViewModel
class ThreadQuickActionViewModel @Inject constructor(
    private val blockRepository: BlockRepository,
    private val historyRepository: HistoryRepository,
) : ViewModel() {

    fun blockForum(thread: ThreadItem, onSuccess: (ThreadBlockRule.Forum) -> Unit) {
        val rule = ThreadBlockRule.Forum(
            ThreadQuickActionLogic.normalizeForumName(thread.simpleForum.second)
        )
        viewModelScope.launch {
            blockRepository.upsertForum(BlockForum(name = rule.forumName))
            onSuccess(rule)
        }
    }

    fun blockAuthor(thread: ThreadItem, onSuccess: (ThreadBlockRule.Author) -> Unit) {
        // Anonymous / missing author (uid <= 0) must never be written as a block rule.
        if (thread.author.id <= 0L) return
        val rule = ThreadBlockRule.Author(uid = thread.author.id)
        viewModelScope.launch {
            blockRepository.upsertUser(
                BlockUser(uid = rule.uid, name = thread.author.name, whitelisted = false)
            )
            onSuccess(rule)
        }
    }

    fun blockKeyword(rawKeyword: String, onSuccess: (ThreadBlockRule.Keyword) -> Unit) {
        val keyword = ThreadQuickActionLogic.normalizeKeyword(rawKeyword) ?: return
        val rule = ThreadBlockRule.Keyword(keyword)
        viewModelScope.launch {
            blockRepository.addKeyword(keyword = keyword, isRegex = false, whitelisted = false)
            onSuccess(rule)
        }
    }

    fun markRead(thread: ThreadItem, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            historyRepository.markThreadRead(thread)
            onSuccess()
        }
    }

    fun clearRead(thread: ThreadItem, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            historyRepository.clearThreadRead(thread.id)
            onSuccess()
        }
    }
}

/**
 * Hosts the long-press quick action bottom sheet for a single [ThreadItem].
 * Keeps sheet animation state alive while dismissing, and renders nothing when [thread] is null.
 */
@Composable
fun ThreadQuickActionHost(
    thread: ThreadItem?,
    onDismissRequest: () -> Unit,
    onBlocked: (ThreadBlockRule) -> Unit,
    viewModel: ThreadQuickActionViewModel = hiltViewModel(),
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    var renderedThread by remember { mutableStateOf<ThreadItem?>(null) }

    LaunchedEffect(thread?.id) {
        if (thread != null) {
            renderedThread = thread
            sheetState.show()
        } else if (renderedThread != null) {
            sheetState.hide()
            renderedThread = null
        }
    }

    val activeThread = thread ?: renderedThread ?: return
    ThreadQuickActionSheet(
        thread = activeThread,
        sheetState = sheetState,
        viewModel = viewModel,
        onDismissRequest = onDismissRequest,
        onBlocked = onBlocked,
    )
}

@Composable
private fun ThreadQuickActionSheet(
    thread: ThreadItem,
    sheetState: SheetState,
    viewModel: ThreadQuickActionViewModel,
    onDismissRequest: () -> Unit,
    onBlocked: (ThreadBlockRule) -> Unit,
) {
    val context = LocalContext.current
    var keywordMode by remember(thread.id) { mutableStateOf(false) }
    var keywordInput by remember(thread.id) { mutableStateOf("") }
    val suggestions = remember(thread.id) { ThreadQuickActionLogic.suggestKeywords(thread) }

    val blockedForumToast = stringResource(R.string.toast_blocked_forum)
    val blockedAuthorToast = stringResource(R.string.toast_blocked_author)
    val blockedKeywordToast = stringResource(R.string.toast_blocked_keyword)
    val markedReadToast = stringResource(R.string.toast_marked_read)
    val clearedReadToast = stringResource(R.string.toast_cleared_read)
    val forumName = thread.simpleForum.second

    fun finish(message: String, rule: ThreadBlockRule? = null) {
        context.toastShort(message)
        keywordMode = false
        if (rule != null) onBlocked(rule)
        onDismissRequest()
    }

    M3EModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        title = stringResource(R.string.quick_action_title),
        subtitle = thread.title,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = M3ESpacing.Xl,
            end = M3ESpacing.Xl,
            bottom = M3ESpacing.Xl,
        ),
    ) {
        if (!keywordMode) {
            M3EGroupedColumn {
                val itemCount = 5
                M3ESegmentedItem(
                    position = M3EGroupPosition.of(0, itemCount),
                    headlineContent = { Text(text = stringResource(R.string.quick_action_block_forum)) },
                    supportingContent = {
                        Text(
                            text = stringResource(
                                R.string.quick_action_block_forum_summary,
                                forumName,
                            )
                        )
                    },
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Outlined.Block,
                            contentDescription = null,
                            modifier = Modifier.padding(end = M3ESpacing.Md),
                        )
                    },
                    onClick = {
                        if (forumName.isBlank()) return@M3ESegmentedItem
                        viewModel.blockForum(thread) { rule ->
                            finish(blockedForumToast, rule)
                        }
                    },
                )
                M3ESegmentedItem(
                    position = M3EGroupPosition.of(1, itemCount),
                    headlineContent = { Text(text = stringResource(R.string.quick_action_block_author)) },
                    supportingContent = {
                        Text(
                            text = stringResource(
                                R.string.quick_action_block_author_summary,
                                thread.author.name,
                            )
                        )
                    },
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Outlined.NoAccounts,
                            contentDescription = null,
                            modifier = Modifier.padding(end = M3ESpacing.Md),
                        )
                    },
                    onClick = {
                        viewModel.blockAuthor(thread) { rule ->
                            finish(blockedAuthorToast, rule)
                        }
                    },
                )
                M3ESegmentedItem(
                    position = M3EGroupPosition.of(2, itemCount),
                    headlineContent = { Text(text = stringResource(R.string.quick_action_block_keyword)) },
                    supportingContent = {
                        Text(text = stringResource(R.string.quick_action_block_keyword_summary))
                    },
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Outlined.HideSource,
                            contentDescription = null,
                            modifier = Modifier.padding(end = M3ESpacing.Md),
                        )
                    },
                    onClick = { keywordMode = true },
                )
                M3ESegmentedItem(
                    position = M3EGroupPosition.of(3, itemCount),
                    headlineContent = { Text(text = stringResource(R.string.quick_action_mark_read)) },
                    supportingContent = {
                        Text(text = stringResource(R.string.quick_action_mark_read_summary))
                    },
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.padding(end = M3ESpacing.Md),
                        )
                    },
                    onClick = {
                        viewModel.markRead(thread) {
                            finish(markedReadToast)
                        }
                    },
                )
                M3ESegmentedItem(
                    position = M3EGroupPosition.of(4, itemCount),
                    headlineContent = { Text(text = stringResource(R.string.quick_action_clear_read)) },
                    supportingContent = {
                        Text(text = stringResource(R.string.quick_action_clear_read_summary))
                    },
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = null,
                            modifier = Modifier.padding(end = M3ESpacing.Md),
                        )
                    },
                    onClick = {
                        viewModel.clearRead(thread) {
                            finish(clearedReadToast)
                        }
                    },
                )
            }
        } else {
            KeywordBlockEditor(
                threadTitle = thread.title,
                keywordInput = keywordInput,
                onKeywordInputChange = { keywordInput = it },
                suggestions = suggestions,
                onSuggestionClick = { keywordInput = it },
                onCancel = {
                    keywordMode = false
                    keywordInput = ""
                },
                onConfirm = {
                    viewModel.blockKeyword(keywordInput) { rule ->
                        keywordInput = ""
                        finish(blockedKeywordToast, rule)
                    }
                },
            )
        }
    }
}

@Composable
private fun KeywordBlockEditor(
    threadTitle: String,
    keywordInput: String,
    onKeywordInputChange: (String) -> Unit,
    suggestions: List<String>,
    onSuggestionClick: (String) -> Unit,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
) {
    val normalizedInput = ThreadQuickActionLogic.normalizeKeyword(keywordInput)
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(M3ESpacing.Md),
    ) {
        Text(
            text = threadTitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (suggestions.isNotEmpty()) {
            Text(
                text = stringResource(R.string.quick_action_keyword_suggestions),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(M3ESpacing.Sm),
                verticalArrangement = Arrangement.spacedBy(M3ESpacing.Sm),
            ) {
                suggestions.forEach { suggestion ->
                    val selected = normalizedInput == suggestion
                    M3EPillTag(
                        text = suggestion,
                        onClick = { onSuggestionClick(suggestion) },
                        containerColor = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        contentColor = if (selected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }
        }
        OutlinedTextField(
            value = keywordInput,
            onValueChange = onKeywordInputChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(M3ERadius.GroupOuter),
            placeholder = {
                Text(text = stringResource(R.string.quick_action_keyword_hint))
            },
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(M3ESpacing.Sm, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onCancel) {
                Text(text = stringResource(R.string.button_cancel))
            }
            Button(
                onClick = onConfirm,
                enabled = normalizedInput != null,
            ) {
                Text(text = stringResource(R.string.quick_action_keyword_confirm))
            }
        }
    }
}
