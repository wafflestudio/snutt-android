package com.wafflestudio.snutt2.feature.review

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.Divider
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wafflestudio.snutt2.R
import com.wafflestudio.snutt2.domain.model.review.CourseId
import com.wafflestudio.snutt2.domain.model.review.Review
import com.wafflestudio.snutt2.domain.model.review.ReviewCourse
import com.wafflestudio.snutt2.domain.model.review.ReviewId
import com.wafflestudio.snutt2.feature.review.components.ReviewDetailedCard
import com.wafflestudio.snutt2.feature.review.components.ReviewLoadError
import com.wafflestudio.snutt2.ui.components.compose.CenteredTopBar
import com.wafflestudio.snutt2.ui.components.compose.SnuttIcon
import com.wafflestudio.snutt2.ui.components.compose.clicks
import com.wafflestudio.snutt2.ui.preview.ReviewPreviewData
import com.wafflestudio.snutt2.ui.preview.SnuttPreview
import com.wafflestudio.snutt2.ui.preview.SnuttPreviewSurface
import com.wafflestudio.snutt2.ui.theme.SNUTTColors
import com.wafflestudio.snutt2.ui.theme.SNUTTTypography
import com.wafflestudio.snutt2.ui.util.formatter.toShortYearFormattedString
import com.wafflestudio.snutt2.ui.util.toast

@Composable
fun ReviewMyRoute(
    onNavigateBack: () -> Unit,
    onNavigateEdit: (CourseId, ReviewId) -> Unit,
    onNavigateOnboard: () -> Unit,
    onNavigateEmailVerification: () -> Unit,
    bottomBar: @Composable () -> Unit,
    viewModel: ReviewMyViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val deletedMessage = stringResource(R.string.review_deleted)

    LaunchedEffect(Unit) {
        viewModel.uiEvent.collect { event ->
            when (event) {
                is ReviewMyUiEvent.NavigateEdit -> onNavigateEdit(event.courseId, event.reviewId)
                ReviewMyUiEvent.ReviewDeleted -> context.toast(deletedMessage)
                is ReviewMyUiEvent.Error -> context.handleReviewErrorAction(event.action, onNavigateOnboard, onNavigateEmailVerification)
            }
        }
    }

    ReviewMyScreen(
        contentState = uiState.contentState,
        onBackClick = onNavigateBack,
        onRetryClick = viewModel::retry,
        onLikeClick = viewModel::toggleLike,
        onMoreClick = viewModel::openMenu,
        bottomBar = bottomBar,
    )

    ReviewDialogs(
        state = uiState.dialogState,
        onEditClick = viewModel::onEditClick,
        onDeleteClick = viewModel::onDeleteClick,
        // 나의 강의평에는 남의 강의평이 없어 신고 메뉴가 뜨지 않는다.
        onReportClick = {},
        onConfirmDelete = viewModel::confirmDelete,
        onReportContentChange = {},
        onSubmitReport = {},
        onDismiss = viewModel::dismissDialog,
    )
}

@Composable
fun ReviewMyScreen(
    contentState: ReviewMyUiState.ContentState,
    onBackClick: () -> Unit,
    onRetryClick: () -> Unit,
    onLikeClick: (Review) -> Unit,
    onMoreClick: (ReviewCourse, Review) -> Unit,
    bottomBar: @Composable () -> Unit,
) {
    val sections = (contentState as? ReviewMyUiState.ContentState.Loaded)?.sections.orEmpty()
    Column(modifier = Modifier.fillMaxSize().background(SNUTTColors.White900)) {
        CenteredTopBar(
            height = 47.dp,
            title = { Text(stringResource(R.string.review_my_reviews), style = SNUTTTypography.subtitle1.copy(color = SNUTTColors.Black900)) },
            navigationIcon = {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clicks { onBackClick() }) {
                    SnuttIcon(R.drawable.ic_arrow_back, modifier = Modifier.size(24.dp), colorFilter = ColorFilter.tint(SNUTTColors.Black900))
                    Text(stringResource(R.string.reviews_app_bar_title), style = SNUTTTypography.subtitle1.copy(color = SNUTTColors.Black900))
                }
            },
        )
        LazyColumn(modifier = Modifier.weight(1f)) {
            when (contentState) {
                ReviewMyUiState.ContentState.Error -> item {
                    ReviewLoadError(onRetryClick = onRetryClick, modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp))
                }
                ReviewMyUiState.ContentState.Empty -> item {
                    Text(stringResource(R.string.review_no_reviews), modifier = Modifier.padding(20.dp))
                }
                else -> Unit
            }
            sections.forEach { (semester, reviews) ->
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(58.dp).padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(semester.toShortYearFormattedString(LocalContext.current), style = SNUTTTypography.body1.copy(color = SNUTTColors.TextAlternative))
                        Text(
                            stringResource(R.string.review_count_format, reviews.size),
                            style = SNUTTTypography.body2.copy(fontSize = 13.sp, color = SNUTTColors.TextAlternative),
                        )
                    }
                }
                items(reviews) { (review, course) ->
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(course.title, style = SNUTTTypography.h4.copy(fontSize = 15.sp))
                            Text(
                                course.instructor,
                                style = SNUTTTypography.body2.copy(fontSize = 13.sp, color = SNUTTColors.TextAlternative),
                            )
                        }
                        ReviewDetailedCard(
                            review = review,
                            onLikeClick = { onLikeClick(review) },
                            onMoreClick = { onMoreClick(course, review) },
                            modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 12.dp),
                            showSemester = false,
                        )
                        Divider(modifier = Modifier.padding(horizontal = 20.dp), thickness = 0.5.dp, color = SNUTTColors.LineLight)
                    }
                }
            }
        }
        bottomBar()
    }
}

@SnuttPreview
@Composable
private fun ReviewMyScreen_Default() {
    SnuttPreviewSurface {
        ReviewMyScreen(
            contentState = ReviewMyUiState.ContentState.Loaded(ReviewPreviewData.mySections),
            onBackClick = {},
            onRetryClick = {},
            onLikeClick = {},
            onMoreClick = { _, _ -> },
            bottomBar = {},
        )
    }
}
