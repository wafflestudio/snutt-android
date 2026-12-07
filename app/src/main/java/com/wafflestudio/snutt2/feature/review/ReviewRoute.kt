package com.wafflestudio.snutt2.feature.review

import androidx.compose.runtime.Composable
import com.wafflestudio.snutt2.domain.model.review.ReviewOrderBy

@Composable
fun ReviewRoute(
    bottomBar: @Composable () -> Unit = {},
    onNavigateSearch: () -> Unit,
    onNavigateAll: () -> Unit,
    onNavigateMy: () -> Unit,
    onNavigateDetail: (String) -> Unit,
    onNavigateWrite: (String) -> Unit,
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
        onCourseClick = { courseId -> onNavigateDetail(courseId.value.toString()) },
        onWriteClick = { taken -> onNavigateWrite(taken.course.id.value.toString()) },
        onRemoveFilter = {},
        onOrderBySelected = {},
        onLikeClick = {},
        onMoreClick = {},
    )
}
