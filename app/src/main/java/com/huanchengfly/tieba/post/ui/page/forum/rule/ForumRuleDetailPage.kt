package com.huanchengfly.tieba.post.ui.page.forum.rule

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.models.Author
import com.huanchengfly.tieba.post.ui.page.forum.rule.ForumRuleDetailViewModel.Companion.Factory
import com.huanchengfly.tieba.post.ui.widgets.compose.BackNavigationIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.SharedTransitionUserHeader
import com.huanchengfly.tieba.post.ui.widgets.compose.TitleCentredToolbar
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen

@Composable
fun ForumRuleDetailPage(
    forumId: Long,
    onBack: () -> Unit,
    onNavigateUser: (user: Author) -> Unit,
    viewModel: ForumRuleDetailViewModel = hiltViewModel<ForumRuleDetailViewModel, Factory> {
        it.create(forumId)
    },
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    StateScreen(
        isLoading = uiState.isLoading,
        error = uiState.error,
        onReload = viewModel::reload,
    ) {
        Scaffold(
            topBar = {
                com.huanchengfly.tieba.post.core.ui.component.M3ETopAppBar(
                    title = stringResource(id = R.string.title_forum_rule),
                    onBack = onBack,
                )
            }
        ) { contentPadding ->
            val forumRule = uiState.data ?: return@Scaffold

            val ruleTitleStyle = MaterialTheme.typography.titleMedium
            val ruleContentStyle = MaterialTheme.typography.bodyLarge

            LazyColumn(
                modifier = Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp),
                contentPadding = contentPadding,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Text(text = forumRule.headLine, style = MaterialTheme.typography.titleLarge)
                }

                forumRule.author?.let {
                    item(key = it.id) {
                        SharedTransitionUserHeader(
                            user = it,
                            desc = forumRule.publishTime,
                            onClick = { onNavigateUser(it) },
                        )
                    }
                }

                item {
                    Text(text = forumRule.preface, style = ruleContentStyle)
                }

                item(key = "rule_header_card") {
                    com.huanchengfly.tieba.post.core.designsystem.component.M3EGroupedCard(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        Text(text = forumRule.headLine, style = MaterialTheme.typography.titleLarge)
                        Spacer(modifier = Modifier.height(8.dp))
                        forumRule.author?.let {
                            SharedTransitionUserHeader(
                                user = it,
                                desc = forumRule.publishTime,
                                onClick = { onNavigateUser(it) },
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                        Text(text = forumRule.preface, style = ruleContentStyle)
                    }
                }

                items(
                    items = forumRule.data,
                    key = { it -> it.hashCode() },
                    contentType = { R.string.title_forum_rule }
                ) { section ->
                    com.huanchengfly.tieba.post.core.designsystem.component.M3EGroupedCard(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        Text(text = section.title, style = ruleTitleStyle)
                        section.content?.let { content ->
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(text = content, style = ruleContentStyle)
                        }
                    }
                }
            }
        }
    }
}