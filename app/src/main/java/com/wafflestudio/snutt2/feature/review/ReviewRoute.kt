package com.wafflestudio.snutt2.feature.review

import androidx.activity.compose.BackHandler
import androidx.compose.material.ModalBottomSheetValue
import androidx.compose.material.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wafflestudio.snutt2.R
import com.wafflestudio.snutt2.domain.model.CourseBook
import com.wafflestudio.snutt2.domain.model.review.CourseId
import com.wafflestudio.snutt2.domain.model.review.ReviewFeed
import com.wafflestudio.snutt2.domain.model.review.ReviewId
import com.wafflestudio.snutt2.domain.model.review.ReviewOrderBy
import com.wafflestudio.snutt2.logging.AnalyticsScreen
import com.wafflestudio.snutt2.logging.compose.logImpression
import com.wafflestudio.snutt2.ui.components.compose.BottomSheetDismissEffect
import com.wafflestudio.snutt2.ui.util.toast
import kotlinx.coroutines.launch

@Composable
fun ReviewRoute(
    bottomBar: @Composable () -> Unit = {},
    onNavigateSearch: () -> Unit,
    /** 홈에서 고른 피드를 이어서 보여 준다. */
    onNavigateAll: (ReviewFeed) -> Unit,
    onNavigateMy: () -> Unit,
    onNavigateDetail: (CourseId) -> Unit,
    /** 수강한 학기를 미리 골라 둔 채 작성 화면으로 간다. */
    onNavigateWrite: (CourseId, CourseBook) -> Unit,
    onNavigateEdit: (CourseId, ReviewId) -> Unit,
    onNavigateOnboard: () -> Unit,
    onNavigateEmailVerification: () -> Unit,
    viewModel: ReviewHomeViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(
        initialValue = ModalBottomSheetValue.Hidden,
        skipHalfExpanded = true,
    )
    val deletedMessage = stringResource(R.string.review_deleted)
    val reportedMessage = stringResource(R.string.review_reported)

    BackHandler(enabled = uiState.sheetType != ReviewSheetType.None) {
        viewModel.closeSheet()
    }

    BottomSheetDismissEffect(sheetState, viewModel::onSheetDismissed)

    LaunchedEffect(Unit) {
        viewModel.uiEvent.collect { event ->
            when (event) {
                is ReviewHomeUiEvent.NavigateEdit -> onNavigateEdit(event.courseId, event.reviewId)
                ReviewHomeUiEvent.ReviewDeleted -> context.toast(deletedMessage)
                ReviewHomeUiEvent.ReviewReported -> context.toast(reportedMessage)
                // show()/hide() 는 서로 끼어들면 CancellationException 을 던지므로 collector 밖에서 돌린다.
                ReviewHomeUiEvent.OpenSheet -> scope.launch { sheetState.show() }
                ReviewHomeUiEvent.CloseSheet -> scope.launch { sheetState.hide() }
                is ReviewHomeUiEvent.Error -> context.handleReviewErrorAction(event.action, onNavigateOnboard, onNavigateEmailVerification)
            }
        }
    }

    ReviewFilterSheetLayout(
        sheetType = uiState.sheetType,
        sheetState = sheetState,
        onGroupSelected = viewModel::selectFilterGroup,
        onFilterToggle = viewModel::toggleFilter,
        onApplyClick = viewModel::applyFilter,
        onCloseClick = viewModel::closeSheet,
    ) {
        ReviewHomeScreen(
            previews = uiState.previews,
            orderBy = uiState.feed.toOrderBy(),
            takenCourses = uiState.takenCourses,
            filters = uiState.selectedFilters,
            bottomBar = bottomBar,
            onSearchClick = onNavigateSearch,
            onFilterClick = viewModel::openFilterSheet,
            onAllClick = { onNavigateAll(uiState.feed) },
            onMyClick = onNavigateMy,
            onRetryClick = viewModel::retry,
            onCourseClick = onNavigateDetail,
            onWriteClick = { taken -> onNavigateWrite(taken.course.id, taken.takenSemester) },
            onRemoveFilter = viewModel::removeFilter,
            onOrderBySelected = { viewModel.setFeed(it.toFeed()) },
            onLikeClick = viewModel::toggleLike,
            onMoreClick = viewModel::openMenu,
            modifier = Modifier.logImpression(AnalyticsScreen.ReviewHome),
        )
    }

    ReviewDialogs(
        state = uiState.dialogState,
        onEditClick = viewModel::onEditClick,
        onDeleteClick = viewModel::onDeleteClick,
        onReportClick = viewModel::onReportClick,
        onConfirmDelete = viewModel::confirmDelete,
        onReportContentChange = viewModel::setReportContent,
        onSubmitReport = viewModel::submitReport,
        onDismiss = viewModel::dismissDialog,
    )
}

// 피드 선택은 정렬 선택기 UI(추천순/최신순)를 빌려 쓴다. 문구가 정해지면 피드 전용 선택기로 바꾼다.
internal fun ReviewFeed.toOrderBy(): ReviewOrderBy = when (this) {
    ReviewFeed.RECOMMENDED -> ReviewOrderBy.RECOMMENDED
    ReviewFeed.RECENT -> ReviewOrderBy.LATEST
}

internal fun ReviewOrderBy.toFeed(): ReviewFeed = when (this) {
    ReviewOrderBy.RECOMMENDED -> ReviewFeed.RECOMMENDED
    ReviewOrderBy.LATEST -> ReviewFeed.RECENT
}
