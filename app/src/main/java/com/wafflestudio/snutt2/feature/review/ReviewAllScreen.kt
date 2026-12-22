package com.wafflestudio.snutt2.feature.review

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.Divider
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.wafflestudio.snutt2.R
import com.wafflestudio.snutt2.domain.model.review.CourseId
import com.wafflestudio.snutt2.domain.model.review.Review
import com.wafflestudio.snutt2.domain.model.review.ReviewOrderBy
import com.wafflestudio.snutt2.domain.model.review.ReviewWithCourse
import com.wafflestudio.snutt2.feature.review.components.ReviewCard
import com.wafflestudio.snutt2.feature.review.components.ReviewSearchField
import com.wafflestudio.snutt2.feature.review.components.ReviewSortSelector
import com.wafflestudio.snutt2.ui.components.compose.CenteredTopBar
import com.wafflestudio.snutt2.ui.components.compose.clicks
import com.wafflestudio.snutt2.ui.preview.ReviewPreviewData
import com.wafflestudio.snutt2.ui.preview.SnuttPreview
import com.wafflestudio.snutt2.ui.preview.SnuttPreviewSurface
import com.wafflestudio.snutt2.ui.preview.rememberFakeLazyPagingItems
import com.wafflestudio.snutt2.ui.theme.SNUTTColors
import com.wafflestudio.snutt2.ui.theme.SNUTTTypography
import com.wafflestudio.snutt2.ui.util.formatter.toShortYearFormattedString

@Composable
fun ReviewAllRoute(
    onNavigateSearch: () -> Unit,
    onNavigateDetail: (CourseId) -> Unit,
    onNavigateOnboard: () -> Unit,
    onNavigateEmailVerification: () -> Unit,
    viewModel: ReviewAllViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val reviews = viewModel.reviews.collectAsLazyPagingItems()

    LaunchedEffect(Unit) {
        viewModel.uiEvent.collect { event ->
            when (event) {
                is ReviewAllUiEvent.Error -> context.handleReviewErrorAction(event.action, onNavigateOnboard, onNavigateEmailVerification)
            }
        }
    }

    val refreshState = reviews.loadState.refresh
    LaunchedEffect(refreshState) {
        if (refreshState is LoadState.Error) viewModel.onLoadError(refreshState.error)
    }

    ReviewAllScreen(
        reviews = reviews,
        orderBy = uiState.feed.toOrderBy(),
        onSearchClick = onNavigateSearch,
        // 필터는 검색 결과에만 적용되므로 필터 버튼도 검색 화면으로 보낸다.
        onFilterClick = onNavigateSearch,
        onCourseClick = onNavigateDetail,
        onOrderBySelected = { viewModel.setFeed(it.toFeed()) },
        onLikeClick = viewModel::toggleLike,
    )
}

@Composable
fun ReviewAllScreen(
    reviews: LazyPagingItems<ReviewWithCourse>,
    orderBy: ReviewOrderBy,
    onSearchClick: () -> Unit,
    onFilterClick: () -> Unit,
    onCourseClick: (CourseId) -> Unit,
    onOrderBySelected: (ReviewOrderBy) -> Unit,
    onLikeClick: (Review) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize().background(SNUTTColors.White900)) {
        CenteredTopBar(
            height = 47.dp,
            title = {
                Text(stringResource(R.string.reviews_app_bar_title), style = SNUTTTypography.subtitle1.copy(color = SNUTTColors.Black900))
            },
        )
        LazyColumn {
            item {
                Spacer(Modifier.height(12.dp))
                ReviewSearchField(
                    query = "",
                    isSearching = false,
                    onQueryChange = {},
                    onSearchClick = onSearchClick,
                    onBackClick = {},
                    onClearClick = {},
                    onFilterClick = onFilterClick,
                    onSearchSubmit = {},
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
                Spacer(Modifier.height(12.dp))
                Divider(modifier = Modifier.padding(horizontal = 20.dp), thickness = 0.5.dp, color = SNUTTColors.LineLight)
                Spacer(Modifier.height(16.dp))
                ReviewSortSelector(orderBy, onOrderBySelected, modifier = Modifier.padding(horizontal = 20.dp))
                Spacer(Modifier.height(12.dp))
            }
            items(count = reviews.itemCount, key = reviews.itemKey { it.review.id.value }) { index ->
                val (review, course) = reviews[index] ?: return@items
                ReviewCard(
                    title = course.title,
                    professor = course.instructor,
                    rating = review.rating.toFloat(),
                    content = review.content,
                    semester = review.semester.toShortYearFormattedString(LocalContext.current),
                    likeCount = review.likeCount.toInt(),
                    liked = review.isLiked,
                    onLikeClick = { onLikeClick(review) },
                    modifier = Modifier.padding(horizontal = 20.dp).padding(top = 4.dp).clicks { onCourseClick(course.id) },
                )
                Spacer(Modifier.height(12.dp))
                Divider(modifier = Modifier.padding(horizontal = 20.dp), thickness = 0.5.dp, color = SNUTTColors.LineLight)
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@SnuttPreview
@Composable
private fun ReviewAllScreen_Default() {
    SnuttPreviewSurface {
        ReviewAllScreen(
            reviews = rememberFakeLazyPagingItems(ReviewPreviewData.reviewsWithCourse),
            orderBy = ReviewOrderBy.RECOMMENDED,
            onSearchClick = {},
            onFilterClick = {},
            onCourseClick = {},
            onOrderBySelected = {},
            onLikeClick = {},
        )
    }
}
