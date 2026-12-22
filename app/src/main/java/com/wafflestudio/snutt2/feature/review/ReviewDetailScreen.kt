package com.wafflestudio.snutt2.feature.review

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.wafflestudio.snutt2.R
import com.wafflestudio.snutt2.domain.model.review.Review
import com.wafflestudio.snutt2.domain.model.review.ReviewId
import com.wafflestudio.snutt2.domain.model.review.ReviewOrderBy
import com.wafflestudio.snutt2.feature.review.components.ReviewDetailedCard
import com.wafflestudio.snutt2.feature.review.components.ReviewEmptyReviewPrompt
import com.wafflestudio.snutt2.feature.review.components.ReviewLoadError
import com.wafflestudio.snutt2.feature.review.components.ReviewSortSelector
import com.wafflestudio.snutt2.feature.review.components.ReviewStarRating
import com.wafflestudio.snutt2.feature.review.components.ReviewWriteButton
import com.wafflestudio.snutt2.logging.AnalyticsScreen
import com.wafflestudio.snutt2.logging.ReviewDetailParameter
import com.wafflestudio.snutt2.logging.compose.logImpression
import com.wafflestudio.snutt2.ui.components.compose.CenteredTopBar
import com.wafflestudio.snutt2.ui.components.compose.SnuttIcon
import com.wafflestudio.snutt2.ui.components.compose.clicks
import com.wafflestudio.snutt2.ui.preview.ReviewPreviewData
import com.wafflestudio.snutt2.ui.preview.SnuttPreview
import com.wafflestudio.snutt2.ui.preview.SnuttPreviewSurface
import com.wafflestudio.snutt2.ui.preview.rememberFakeLazyPagingItems
import com.wafflestudio.snutt2.ui.theme.SNUTTColors
import com.wafflestudio.snutt2.ui.theme.SNUTTTypography
import com.wafflestudio.snutt2.ui.util.toast

@Composable
fun ReviewDetailRoute(
    onNavigateBack: () -> Unit,
    onNavigateWrite: () -> Unit,
    onNavigateEdit: (ReviewId) -> Unit,
    onNavigateOnboard: () -> Unit,
    onNavigateEmailVerification: () -> Unit,
    modifier: Modifier = Modifier.fillMaxHeight(0.95f),
    /** 강의평 기능 밖에서 바텀시트로 열었을 때의 review_detail 노출 로그. */
    impressionParameter: ReviewDetailParameter? = null,
    viewModel: ReviewDetailViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val reviews = viewModel.reviews.collectAsLazyPagingItems()
    val deletedMessage = stringResource(R.string.review_deleted)
    val reportedMessage = stringResource(R.string.review_reported)

    LaunchedEffect(Unit) {
        viewModel.uiEvent.collect { event ->
            when (event) {
                is ReviewDetailUiEvent.NavigateEdit -> onNavigateEdit(event.reviewId)
                ReviewDetailUiEvent.ReviewDeleted -> context.toast(deletedMessage)
                ReviewDetailUiEvent.ReviewReported -> context.toast(reportedMessage)
                is ReviewDetailUiEvent.Error -> context.handleReviewErrorAction(event.action, onNavigateOnboard, onNavigateEmailVerification)
            }
        }
    }

    val refreshState = reviews.loadState.refresh
    LaunchedEffect(refreshState) {
        if (refreshState is LoadState.Error) viewModel.onLoadError(refreshState.error)
    }

    ReviewDetailScreen(
        contentState = uiState.contentState,
        reviews = reviews,
        orderBy = uiState.orderBy,
        onBackClick = onNavigateBack,
        onWriteClick = onNavigateWrite,
        onRetryClick = {
            viewModel.retry()
            reviews.retry()
        },
        onOrderBySelected = viewModel::setOrderBy,
        onLikeClick = viewModel::toggleLike,
        onMoreClick = viewModel::openMenu,
        modifier = impressionParameter
            ?.let { modifier.logImpression(AnalyticsScreen.ReviewDetail(it)) }
            ?: modifier,
    )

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

@Composable
fun ReviewDetailScreen(
    contentState: ReviewDetailUiState.ContentState,
    reviews: LazyPagingItems<Review>,
    orderBy: ReviewOrderBy,
    onBackClick: () -> Unit,
    onWriteClick: () -> Unit,
    onRetryClick: () -> Unit,
    onOrderBySelected: (ReviewOrderBy) -> Unit,
    onLikeClick: (Review) -> Unit,
    onMoreClick: (Review) -> Unit,
    highlightedReviewId: ReviewId? = null,
    modifier: Modifier = Modifier,
) {
    val loaded = contentState as? ReviewDetailUiState.ContentState.Loaded
    val summary = loaded?.summary
    val canWriteReview = loaded?.canWriteReview == true
    Column(modifier = modifier.fillMaxSize().background(SNUTTColors.White900)) {
        CenteredTopBar(
            height = 47.dp,
            title = { Text(stringResource(R.string.review_detail_title), style = SNUTTTypography.subtitle1.copy(color = SNUTTColors.Black900)) },
            navigationIcon = {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clicks { onBackClick() }) {
                    SnuttIcon(R.drawable.ic_arrow_back, modifier = Modifier.size(24.dp), colorFilter = ColorFilter.tint(SNUTTColors.Black900))
                    Text(stringResource(R.string.reviews_app_bar_title), style = SNUTTTypography.subtitle1.copy(color = SNUTTColors.Black900))
                }
            },
        )
        if (contentState is ReviewDetailUiState.ContentState.Error) {
            ReviewLoadError(onRetryClick = onRetryClick, modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp))
        }
        if (summary != null) {
            val course = summary.course
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                Spacer(Modifier.height(32.dp))
                Text(course.title, style = SNUTTTypography.h2.copy(fontSize = 18.sp), maxLines = 1)
                Spacer(Modifier.height(4.dp))
                Text(course.instructor, style = SNUTTTypography.body1.copy(color = SNUTTColors.TextAlternative))
                Spacer(Modifier.height(4.dp))
                Text(
                    listOfNotNull(
                        summary.department?.takeIf { it.isNotBlank() },
                        summary.category?.takeIf { it.isNotBlank() },
                        summary.credit?.let { stringResource(R.string.review_credits, it) },
                    ).joinToString(" · "),
                    style = SNUTTTypography.body2.copy(fontSize = 13.sp, color = SNUTTColors.TextAlternative),
                )
                Spacer(Modifier.height(28.dp))
                Divider(thickness = 0.5.dp, color = SNUTTColors.LineLight)
                Spacer(Modifier.height(28.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = summary.rating.averageRating?.let { "%.1f".format(it) } ?: "--",
                                style = SNUTTTypography.h2.copy(fontSize = 20.sp),
                            )
                            Text(
                                text = "(${summary.rating.reviewCount})",
                                style = SNUTTTypography.body2.copy(color = SNUTTColors.TextAlternative),
                            )
                        }
                        ReviewStarRating(rating = summary.rating.averageRating?.toFloat() ?: 0f, onRatingChange = null, starSize = 18.dp, starSpacing = 1.dp)
                    }
                    summary.averageMetrics.let { metrics ->
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                ReviewSummaryMetric(stringResource(R.string.review_metric_grade), metrics.gradeSatisfaction)
                                ReviewSummaryMetric(stringResource(R.string.review_metric_usefulness), metrics.gains)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                ReviewSummaryMetric(stringResource(R.string.review_metric_teaching), metrics.teachingSkill)
                                ReviewSummaryMetric(stringResource(R.string.review_metric_ease), metrics.lifeBalance)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
            Divider(thickness = 7.dp, color = SNUTTColors.Gray400)
        }
        ReviewSortSelector(
            orderBy = orderBy,
            onOrderBySelected = onOrderBySelected,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
        )
        Box(modifier = Modifier.weight(1f)) {
            LazyColumn {
                val reviewsLoaded = reviews.loadState.refresh is LoadState.NotLoading
                if (reviewsLoaded && reviews.itemCount == 0 && summary != null && canWriteReview) {
                    item {
                        ReviewEmptyReviewPrompt(
                            courseTitle = summary.course.title,
                            onClick = onWriteClick,
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                    }
                }
                items(count = reviews.itemCount, key = reviews.itemKey { it.id.value }) { index ->
                    val review = reviews[index] ?: return@items
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (review.id == highlightedReviewId) SNUTTColors.MainBlue.copy(alpha = 0.04f) else SNUTTColors.White900,
                            ),
                    ) {
                        ReviewDetailedCard(
                            review = review,
                            onLikeClick = { onLikeClick(review) },
                            onMoreClick = { onMoreClick(review) },
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                        )
                    }
                    Divider(modifier = Modifier.padding(horizontal = 20.dp), thickness = 0.5.dp, color = SNUTTColors.LineLight)
                }
            }
        }
        // 쓸 수 있는 학기가 하나도 남지 않았으면 작성 버튼을 숨긴다.
        if (canWriteReview) {
            ReviewWriteButton(onClick = onWriteClick, modifier = Modifier.align(Alignment.CenterHorizontally))
        }
        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun ReviewSummaryMetric(label: String, value: Double?) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        SnuttIcon(R.drawable.ic_star_filled, modifier = Modifier.size(14.dp), colorFilter = ColorFilter.tint(SNUTTColors.Yellow))
        Text(value?.let { "%.1f".format(it) } ?: "-", style = SNUTTTypography.body1.copy(fontWeight = FontWeight.SemiBold))
        Text(label, style = SNUTTTypography.body2.copy(fontSize = 13.sp, color = SNUTTColors.TextAlternative))
    }
}

@SnuttPreview
@Composable
private fun ReviewDetailScreen_Default() {
    SnuttPreviewSurface {
        ReviewDetailScreen(
            contentState = ReviewDetailUiState.ContentState.Loaded(ReviewPreviewData.courseSummary, canWriteReview = true),
            reviews = rememberFakeLazyPagingItems(ReviewPreviewData.reviews),
            orderBy = ReviewOrderBy.RECOMMENDED,
            onBackClick = {},
            onWriteClick = {},
            onRetryClick = {},
            onOrderBySelected = {},
            onLikeClick = {},
            onMoreClick = {},
        )
    }
}

@SnuttPreview
@Composable
private fun ReviewDetailScreen_Submitted() {
    SnuttPreviewSurface {
        ReviewDetailScreen(
            contentState = ReviewDetailUiState.ContentState.Loaded(ReviewPreviewData.courseSummary, canWriteReview = true),
            reviews = rememberFakeLazyPagingItems(ReviewPreviewData.reviews),
            orderBy = ReviewOrderBy.RECOMMENDED,
            onBackClick = {},
            onWriteClick = {},
            onRetryClick = {},
            onOrderBySelected = {},
            onLikeClick = {},
            onMoreClick = {},
            highlightedReviewId = ReviewPreviewData.reviews.first().id,
        )
    }
}
