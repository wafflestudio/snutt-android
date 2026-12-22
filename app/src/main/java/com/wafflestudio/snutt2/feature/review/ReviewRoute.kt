package com.wafflestudio.snutt2.feature.review

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.wafflestudio.snutt2.domain.model.CourseBook
import com.wafflestudio.snutt2.domain.model.review.CourseId
import com.wafflestudio.snutt2.domain.model.review.ReviewFeed
import com.wafflestudio.snutt2.domain.model.review.ReviewOrderBy
import com.wafflestudio.snutt2.logging.AnalyticsScreen
import com.wafflestudio.snutt2.logging.compose.logImpression

@Composable
fun ReviewRoute(
    bottomBar: @Composable () -> Unit = {},
    onNavigateSearch: () -> Unit,
    onNavigateAll: () -> Unit,
    onNavigateMy: () -> Unit,
    onNavigateDetail: (CourseId) -> Unit,
    /** 수강한 학기를 미리 골라 둔 채 작성 화면으로 간다. */
    onNavigateWrite: (CourseId, CourseBook) -> Unit,
) {
    ReviewHomeScreen(
        previews = emptyList(),
        orderBy = ReviewOrderBy.RECOMMENDED,
        takenCourses = emptyList(),
        filters = emptyList(),
        bottomBar = bottomBar,
        onSearchClick = onNavigateSearch,
        onFilterClick = {},
        onAllClick = onNavigateAll,
        onMyClick = onNavigateMy,
        onCourseClick = onNavigateDetail,
        onWriteClick = { taken -> onNavigateWrite(taken.course.id, taken.takenSemester) },
        onRemoveFilter = {},
        onOrderBySelected = {},
        onLikeClick = {},
        onMoreClick = {},
        modifier = Modifier.logImpression(AnalyticsScreen.ReviewHome),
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
