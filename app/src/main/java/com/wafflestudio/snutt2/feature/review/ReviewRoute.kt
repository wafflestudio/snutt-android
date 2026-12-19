package com.wafflestudio.snutt2.feature.review

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.wafflestudio.snutt2.domain.model.CourseBook
import com.wafflestudio.snutt2.domain.model.review.CourseId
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
