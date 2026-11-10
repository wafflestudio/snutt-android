package com.wafflestudio.snutt2.feature.review

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wafflestudio.snutt2.ui.util.toast

@Composable
fun ReviewRoute(
    bottomBar: @Composable () -> Unit = {},
    onNavigateSearch: () -> Unit,
    onNavigateAll: () -> Unit,
    onNavigateMy: () -> Unit,
    onNavigateDetail: (String) -> Unit,
    onNavigateWrite: (String) -> Unit,
    onNavigateOnboardAsOrigin: () -> Unit,
    viewModel: ReviewHomeViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LaunchedEffect(viewModel) {
        viewModel.uiEvent.collect { event ->
            when (event) {
                is ReviewHomeUiEvent.ShowToast -> context.toast(event.message)
                ReviewHomeUiEvent.NavigateToOnboard -> onNavigateOnboardAsOrigin()
            }
        }
    }
    ReviewHomeScreen(
        uiState = uiState,
        courses = emptyList(),
        reviewsByCourse = emptyMap(),
        filters = emptyList(),
        semesterTitle = "",
        bottomBar = bottomBar,
        onSearchClick = onNavigateSearch,
        onFilterClick = {},
        onAllClick = onNavigateAll,
        onMyClick = onNavigateMy,
        onReviewClick = onNavigateDetail,
        onWriteClick = onNavigateWrite,
        onRemoveFilter = {},
        onOrderBySelected = viewModel::selectOrderBy,
        onLikeClick = {},
        onMoreClick = {},
    )
}
