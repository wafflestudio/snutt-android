package com.wafflestudio.snutt2.feature.review

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.Divider
import androidx.compose.material.ModalBottomSheetValue
import androidx.compose.material.Text
import androidx.compose.material.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.wafflestudio.snutt2.R
import com.wafflestudio.snutt2.domain.model.review.CourseId
import com.wafflestudio.snutt2.domain.model.review.RatedCourse
import com.wafflestudio.snutt2.domain.model.review.ReviewFilter
import com.wafflestudio.snutt2.feature.review.components.ReviewFilterTag
import com.wafflestudio.snutt2.feature.review.components.ReviewLectureListItem
import com.wafflestudio.snutt2.feature.review.components.ReviewSearchField
import com.wafflestudio.snutt2.ui.components.compose.BottomSheetDismissEffect
import com.wafflestudio.snutt2.ui.preview.ReviewPreviewData
import com.wafflestudio.snutt2.ui.preview.SnuttPreview
import com.wafflestudio.snutt2.ui.preview.SnuttPreviewSurface
import com.wafflestudio.snutt2.ui.preview.rememberEmptyFakeLazyPagingItems
import com.wafflestudio.snutt2.ui.preview.rememberFakeLazyPagingItems
import com.wafflestudio.snutt2.ui.theme.SNUTTColors
import com.wafflestudio.snutt2.ui.theme.SNUTTTypography
import kotlinx.coroutines.launch

@Composable
fun ReviewSearchRoute(
    onNavigateBack: () -> Unit,
    onNavigateDetail: (CourseId) -> Unit,
    onNavigateOnboard: () -> Unit,
    onNavigateEmailVerification: () -> Unit,
    bottomBar: @Composable () -> Unit,
    viewModel: ReviewSearchViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val results = viewModel.results.collectAsLazyPagingItems()
    val sheetState = rememberModalBottomSheetState(
        initialValue = ModalBottomSheetValue.Hidden,
        skipHalfExpanded = true,
    )

    BackHandler(enabled = uiState.sheetType != ReviewSheetType.None) {
        viewModel.closeSheet()
    }

    BottomSheetDismissEffect(sheetState, viewModel::onSheetDismissed)

    LaunchedEffect(Unit) {
        viewModel.uiEvent.collect { event ->
            when (event) {
                // show()/hide() 는 서로 끼어들면 CancellationException 을 던지므로 collector 밖에서 돌린다.
                ReviewSearchUiEvent.OpenSheet -> scope.launch { sheetState.show() }
                ReviewSearchUiEvent.CloseSheet -> scope.launch { sheetState.hide() }
                is ReviewSearchUiEvent.Error -> context.handleReviewErrorAction(event.action, onNavigateOnboard, onNavigateEmailVerification)
            }
        }
    }

    val refreshState = results.loadState.refresh
    LaunchedEffect(refreshState) {
        if (refreshState is LoadState.Error) viewModel.onLoadError(refreshState.error)
    }

    ReviewFilterSheetLayout(
        sheetType = uiState.sheetType,
        sheetState = sheetState,
        onGroupSelected = viewModel::selectFilterGroup,
        onFilterToggle = viewModel::toggleFilter,
        onApplyClick = viewModel::applyFilter,
        onCloseClick = viewModel::closeSheet,
    ) {
        ReviewSearchScreen(
            query = uiState.query,
            searched = uiState.submittedQuery != null,
            results = results,
            filters = uiState.selectedFilters,
            onQueryChange = viewModel::setQuery,
            onBackClick = onNavigateBack,
            onFilterClick = viewModel::openFilterSheet,
            onClearClick = viewModel::clearQuery,
            onSearchSubmit = viewModel::search,
            onResultClick = onNavigateDetail,
            onRemoveFilter = viewModel::removeFilter,
            bottomBar = bottomBar,
        )
    }
}

@Composable
fun ReviewSearchScreen(
    query: String,
    /** 검색을 한 번이라도 했는지. 안 했으면 결과 대신 검색 안내를 보인다. */
    searched: Boolean,
    results: LazyPagingItems<RatedCourse>,
    filters: List<ReviewFilter>,
    onQueryChange: (String) -> Unit,
    onBackClick: () -> Unit,
    onFilterClick: () -> Unit,
    onClearClick: () -> Unit,
    onSearchSubmit: () -> Unit,
    onResultClick: (CourseId) -> Unit,
    onRemoveFilter: (ReviewFilter) -> Unit,
    bottomBar: @Composable () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize().background(SNUTTColors.White900)) {
        Spacer(Modifier.height(12.dp))
        ReviewSearchField(
            query = query,
            isSearching = true,
            onQueryChange = onQueryChange,
            onSearchClick = {},
            onBackClick = onBackClick,
            onClearClick = onClearClick,
            onFilterClick = onFilterClick,
            onSearchSubmit = onSearchSubmit,
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        Spacer(Modifier.height(8.dp))
        LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(filters, key = { it.toString() }) { filter -> ReviewFilterTag(filter.label(), onRemove = { onRemoveFilter(filter) }) }
        }
        Spacer(Modifier.height(16.dp))
        if (!searched || (results.loadState.refresh is LoadState.NotLoading && results.itemCount == 0)) {
            Box(modifier = Modifier.weight(1f).fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(24.dp)) {
                    Image(
                        painter = painterResource(R.drawable.img_search_big),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(SNUTTColors.Gray10),
                        modifier = Modifier.size(95.dp),
                    )
                    Text(
                        text = stringResource(if (!searched) R.string.review_search_empty else R.string.review_search_no_results),
                        style = SNUTTTypography.subtitle1.copy(fontSize = 18.sp, color = SNUTTColors.TextAssistive),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 20.dp)) {
                item { Divider(thickness = 0.5.dp, color = SNUTTColors.LineLight) }
                items(count = results.itemCount, key = results.itemKey { it.course.id.value }) { index ->
                    val (course, rating) = results[index] ?: return@items
                    ReviewLectureListItem(
                        title = course.title,
                        professor = course.instructor,
                        rating = rating.averageRating,
                        reviewCount = rating.reviewCount.toInt(),
                        onClick = { onResultClick(course.id) },
                    )
                    Divider(thickness = 0.5.dp, color = SNUTTColors.LineLight)
                }
            }
        }
        bottomBar()
    }
}

@SnuttPreview
@Composable
private fun ReviewSearchScreen_Results() {
    SnuttPreviewSurface {
        ReviewSearchScreen(
            query = "인공지능",
            searched = true,
            results = rememberFakeLazyPagingItems(ReviewPreviewData.searchResults),
            filters = ReviewPreviewData.filters,
            onQueryChange = {},
            onBackClick = {},
            onFilterClick = {},
            onClearClick = {},
            onSearchSubmit = {},
            onResultClick = {},
            onRemoveFilter = {},
            bottomBar = {},
        )
    }
}

@SnuttPreview
@Composable
private fun ReviewSearchScreen_Empty() {
    SnuttPreviewSurface {
        ReviewSearchScreen(
            query = "",
            searched = false,
            results = rememberEmptyFakeLazyPagingItems(),
            filters = ReviewPreviewData.filters,
            onQueryChange = {},
            onBackClick = {},
            onFilterClick = {},
            onClearClick = {},
            onSearchSubmit = {},
            onResultClick = {},
            onRemoveFilter = {},
            bottomBar = {},
        )
    }
}
