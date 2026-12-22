package com.wafflestudio.snutt2.feature.review

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.Divider
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wafflestudio.snutt2.R
import com.wafflestudio.snutt2.domain.model.review.CourseId
import com.wafflestudio.snutt2.domain.model.review.Review
import com.wafflestudio.snutt2.domain.model.review.ReviewCourse
import com.wafflestudio.snutt2.domain.model.review.ReviewFilter
import com.wafflestudio.snutt2.domain.model.review.ReviewOrderBy
import com.wafflestudio.snutt2.domain.model.review.ReviewWithCourse
import com.wafflestudio.snutt2.domain.model.review.TakenCourse
import com.wafflestudio.snutt2.feature.review.ReviewHomeUiState.SectionState
import com.wafflestudio.snutt2.feature.review.components.ReviewCard
import com.wafflestudio.snutt2.feature.review.components.ReviewDetailedCard
import com.wafflestudio.snutt2.feature.review.components.ReviewEmptyCourseCard
import com.wafflestudio.snutt2.feature.review.components.ReviewFilterTag
import com.wafflestudio.snutt2.feature.review.components.ReviewLectureListItem
import com.wafflestudio.snutt2.feature.review.components.ReviewLoadError
import com.wafflestudio.snutt2.feature.review.components.ReviewSearchField
import com.wafflestudio.snutt2.feature.review.components.ReviewSortSelector
import com.wafflestudio.snutt2.feature.review.components.ReviewWriteButton
import com.wafflestudio.snutt2.ui.components.compose.CenteredTopBar
import com.wafflestudio.snutt2.ui.components.compose.SnuttIcon
import com.wafflestudio.snutt2.ui.components.compose.clicks
import com.wafflestudio.snutt2.ui.preview.ReviewPreviewData
import com.wafflestudio.snutt2.ui.preview.SnuttPreview
import com.wafflestudio.snutt2.ui.preview.SnuttPreviewSurface
import com.wafflestudio.snutt2.ui.theme.SNUTTColors
import com.wafflestudio.snutt2.ui.theme.SNUTTTypography
import com.wafflestudio.snutt2.ui.util.formatter.toShortYearFormattedString

@Composable
fun ReviewHomeScreen(
    previews: SectionState<List<ReviewWithCourse>>,
    orderBy: ReviewOrderBy,
    takenCourses: SectionState<List<TakenCourse>>,
    filters: List<ReviewFilter>,
    bottomBar: @Composable () -> Unit,
    onSearchClick: () -> Unit,
    onFilterClick: () -> Unit,
    onAllClick: () -> Unit,
    onMyClick: () -> Unit,
    onRetryClick: () -> Unit,
    onCourseClick: (CourseId) -> Unit,
    onWriteClick: (TakenCourse) -> Unit,
    onRemoveFilter: (ReviewFilter) -> Unit,
    onOrderBySelected: (ReviewOrderBy) -> Unit,
    onLikeClick: (Review) -> Unit,
    onMoreClick: (ReviewCourse, Review) -> Unit,
    modifier: Modifier = Modifier,
) {
    // 최근 수강 강의는 수강 학기별 섹션으로, 최신 학기부터 보여준다. (CourseBook 의 자연 순서가 최신 우선)
    val takenSections = (takenCourses as? SectionState.Loaded)?.data.orEmpty().groupBy { it.takenSemester }.toSortedMap()
    Column(modifier = modifier.fillMaxSize().background(SNUTTColors.White900)) {
        CenteredTopBar(
            height = 47.dp,
            title = {
                Text(stringResource(R.string.reviews_app_bar_title), style = SNUTTTypography.subtitle1.copy(color = SNUTTColors.Black900))
            },
        )
        LazyColumn(modifier = Modifier.weight(1f)) {
            item {
                Spacer(Modifier.height(16.dp))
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
                Spacer(Modifier.height(8.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp),
                ) {
                    items(filters, key = { it.toString() }) { filter -> ReviewFilterTag(filter.label(), onRemove = { onRemoveFilter(filter) }) }
                }
                Spacer(Modifier.height(12.dp))
                Divider(modifier = Modifier.padding(horizontal = 20.dp), color = SNUTTColors.LineLight, thickness = 0.5.dp)
                Spacer(Modifier.height(12.dp))
                ReviewSortSelector(orderBy, onOrderBySelected = onOrderBySelected, modifier = Modifier.padding(horizontal = 20.dp))
            }
            when (previews) {
                SectionState.Error -> item { ReviewLoadError(onRetryClick, Modifier.fillMaxWidth().padding(vertical = 20.dp)) }
                is SectionState.Loaded -> if (previews.data.isEmpty()) {
                    item { Text(stringResource(R.string.review_no_reviews), modifier = Modifier.padding(20.dp)) }
                }
                SectionState.Loading -> Unit
            }
            items((previews as? SectionState.Loaded)?.data.orEmpty(), key = { it.review.id.value }) { (review, course) ->
                Spacer(Modifier.height(12.dp))
                ReviewCard(
                    title = course.title,
                    professor = course.instructor,
                    rating = review.rating.toFloat(),
                    content = review.content,
                    semester = review.semester.toShortYearFormattedString(LocalContext.current),
                    likeCount = review.likeCount.toInt(),
                    liked = review.isLiked,
                    onLikeClick = { onLikeClick(review) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clicks { onCourseClick(course.id) }
                        .padding(horizontal = 20.dp)
                        .padding(top = 4.dp),
                )
                Spacer(Modifier.height(12.dp))
                Divider(modifier = Modifier.padding(horizontal = 20.dp), color = SNUTTColors.LineLight, thickness = 0.5.dp)
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().clicks(onClick = onAllClick).padding(vertical = 16.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.review_view_all),
                        style = SNUTTTypography.body2.copy(color = SNUTTColors.Gray30),
                    )
                    SnuttIcon(
                        R.drawable.ic_arrow_down,
                        modifier = Modifier.size(18.dp).rotate(-90f),
                        colorFilter = ColorFilter.tint(SNUTTColors.Gray30),
                    )
                }
                Divider(color = SNUTTColors.Gray400, thickness = 6.dp)
            }
            takenSections.entries.forEachIndexed { index, (semester, courses) ->
                item(key = "taken-header-${semester.year}-${semester.semester}") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(39.dp)
                            .background(SNUTTColors.MilkMint.copy(alpha = 31f / 255f))
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            stringResource(R.string.review_taken_courses_title, semester.toShortYearFormattedString(LocalContext.current)),
                            style = SNUTTTypography.body1.copy(color = SNUTTColors.DarkMintText),
                        )
                        if (index == 0) {
                            ReviewMyReviewsLink(onMyClick)
                        }
                    }
                }
                items(courses) { taken ->
                    TakenCourseItem(
                        taken = taken,
                        onCourseClick = onCourseClick,
                        onWriteClick = onWriteClick,
                        onLikeClick = onLikeClick,
                        onMoreClick = onMoreClick,
                    )
                    Divider(modifier = Modifier.padding(horizontal = 20.dp), color = SNUTTColors.LineLight, thickness = 0.5.dp)
                }
            }
            if (takenSections.isEmpty()) {
                // 최근 수강 강의가 없거나 못 불러와도 나의 강의평으로는 갈 수 있어야 한다.
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(39.dp).padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ReviewMyReviewsLink(onMyClick)
                    }
                }
            }
            if (takenCourses is SectionState.Error) {
                item { ReviewLoadError(onRetryClick, Modifier.fillMaxWidth().padding(vertical = 20.dp)) }
            }
        }
        bottomBar()
    }
}

@Composable
private fun ReviewMyReviewsLink(onClick: () -> Unit) {
    Row(
        modifier = Modifier.clicks(onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.review_my_reviews),
            style = SNUTTTypography.body2.copy(fontSize = 13.sp, color = SNUTTColors.TextAlternative),
        )
        SnuttIcon(
            R.drawable.ic_arrow_down,
            modifier = Modifier.size(18.dp).rotate(-90f),
            colorFilter = ColorFilter.tint(SNUTTColors.TextAlternative),
        )
    }
}

@Composable
private fun TakenCourseItem(
    taken: TakenCourse,
    onCourseClick: (CourseId) -> Unit,
    onWriteClick: (TakenCourse) -> Unit,
    onLikeClick: (Review) -> Unit,
    onMoreClick: (ReviewCourse, Review) -> Unit,
) {
    val course = taken.course
    if (taken.recentReviews.isEmpty()) {
        ReviewEmptyCourseCard(
            course = course,
            onCourseClick = { onCourseClick(course.id) },
            onWriteClick = { onWriteClick(taken) },
            modifier = Modifier.padding(horizontal = 20.dp).padding(top = 8.dp, bottom = 20.dp),
        )
        return
    }
    Row(
        modifier = Modifier.fillMaxWidth().height(91.dp).padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ReviewLectureListItem(
            title = course.title,
            professor = course.instructor,
            rating = taken.rating.averageRating,
            reviewCount = taken.rating.reviewCount.toInt(),
            onClick = { onCourseClick(course.id) },
            modifier = Modifier.weight(1f),
        )
        // 이 수강 학기에 이미 강의평을 썼으면 작성 버튼을 숨긴다.
        if (!taken.hasMyReview) {
            ReviewWriteButton(onClick = { onWriteClick(taken) }, cornerRadius = 4.dp)
        }
    }
    taken.recentReviews.forEach { review ->
        ReviewDetailedCard(
            review = review,
            onLikeClick = { onLikeClick(review) },
            onMoreClick = { onMoreClick(course, review) },
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
        )
    }
}

@SnuttPreview
@Composable
private fun ReviewHomeScreen_Default() {
    SnuttPreviewSurface {
        ReviewHomeScreen(
            previews = SectionState.Loaded(ReviewPreviewData.reviewsWithCourse),
            orderBy = ReviewOrderBy.RECOMMENDED,
            takenCourses = SectionState.Loaded(ReviewPreviewData.takenCourses),
            filters = ReviewPreviewData.filters,
            bottomBar = {},
            onSearchClick = {},
            onFilterClick = {},
            onAllClick = {},
            onMyClick = {},
            onRetryClick = {},
            onCourseClick = {},
            onWriteClick = {},
            onRemoveFilter = {},
            onOrderBySelected = {},
            onLikeClick = {},
            onMoreClick = { _, _ -> },
        )
    }
}
