package com.wafflestudio.snutt2.feature.review

import androidx.compose.runtime.Composable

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
        reviews = emptyList(),
        courses = emptyList(),
        reviewsByCourse = emptyMap(),
        filters = emptyList(),
        semesterTitle = "",
        orderBy = com.wafflestudio.snutt2.domain.model.review.ReviewOrderBy.RECOMMENDED,
        bottomBar = bottomBar,
        onSearchClick = onNavigateSearch,
        onFilterClick = {},
        onAllClick = onNavigateAll,
        onMyClick = onNavigateMy,
        onReviewClick = onNavigateDetail,
        onWriteClick = onNavigateWrite,
        onRemoveFilter = {},
        onOrderBySelected = {},
        onLikeClick = {},
        onMoreClick = {},
    )
}
