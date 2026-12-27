package com.huanchengfly.tieba.post.ui.page.report

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.core.designsystem.theme.m3ePageCanvas
import com.huanchengfly.tieba.post.core.ui.component.M3ECircularWavyProgress
import com.huanchengfly.tieba.post.core.ui.component.M3ETopAppBar
import com.huanchengfly.tieba.post.ui.page.Destination
import com.huanchengfly.tieba.post.ui.page.report.ReportViewModel.Companion.ReportVmFactory
import com.huanchengfly.tieba.post.ui.page.webview.WebViewPage
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen

@Composable
fun ReportPage(
    postId: Long,
    onBack: () -> Unit,
    onNavigate: (Destination) -> Unit,
    viewModel: ReportViewModel = hiltViewModel<ReportViewModel, ReportVmFactory> { factory ->
        factory.create(postId)
    },
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val reportUrl = uiState.reportUrl

    if (reportUrl != null && uiState.error == null) {
        WebViewPage(initialUrl = reportUrl, customClient = true, onBack, onNavigate)
        return
    }

    MyScaffold(
        backgroundColor = MaterialTheme.colorScheme.m3ePageCanvas,
        topBar = {
            M3ETopAppBar(
                title = stringResource(id = R.string.title_report),
                onBack = onBack,
            )
        },
    ) { contentPadding ->
        StateScreen(
            modifier = Modifier.fillMaxSize(),
            isLoading = reportUrl == null,
            error = uiState.error,
            onReload = viewModel::onRefresh,
            screenPadding = contentPadding,
            loadingScreen = {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    M3ECircularWavyProgress(modifier = Modifier.size(48.dp))
                }
            },
        ) {
        }
    }
}
