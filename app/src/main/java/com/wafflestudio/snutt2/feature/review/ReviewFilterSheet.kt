package com.wafflestudio.snutt2.feature.review

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.ModalBottomSheetLayout
import androidx.compose.material.ModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wafflestudio.snutt2.R
import com.wafflestudio.snutt2.domain.model.review.ReviewFilter
import com.wafflestudio.snutt2.domain.model.review.ReviewFilterGroup
import com.wafflestudio.snutt2.domain.model.review.ReviewFilterType
import com.wafflestudio.snutt2.domain.model.review.toggled
import com.wafflestudio.snutt2.feature.review.components.ReviewFilterOption
import com.wafflestudio.snutt2.feature.review.components.ReviewFilterSheetContent
import com.wafflestudio.snutt2.ui.components.compose.ModalBottomSheetPlaceholder
import com.wafflestudio.snutt2.ui.theme.SNUTTColors
import com.wafflestudio.snutt2.ui.util.formatter.toFormattedString

/** 강의평 홈·검색의 바텀시트. */
sealed interface ReviewSheetType {
    data object None : ReviewSheetType

    /**
     * 필터 선택. [draft] 는 확정 전 임시 선택이고, 필터 고정을 눌러야 반영된다.
     * 닫기·dimmer 로 닫으면 버린다.
     */
    data class Filter(
        val groups: List<ReviewFilterGroup>,
        val selectedType: ReviewFilterType,
        val draft: Set<ReviewFilter>,
    ) : ReviewSheetType {
        val selectedGroup: ReviewFilterGroup? get() = groups.find { it.type == selectedType }

        fun selectGroup(type: ReviewFilterType): Filter = copy(selectedType = type)

        fun toggle(filter: ReviewFilter): Filter = copy(draft = draft.toggled(filter))

        companion object {
            /** 필터 그룹이 하나도 없으면 시트를 열 수 없으므로 null. */
            fun open(groups: List<ReviewFilterGroup>, selectedFilters: Set<ReviewFilter>): Filter? = groups.firstOrNull()?.let { first ->
                Filter(groups = groups, selectedType = first.type, draft = selectedFilters)
            }
        }
    }
}

@Composable
fun ReviewFilterType.label(): String = stringResource(
    when (this) {
        ReviewFilterType.CLASSIFICATION -> R.string.search_option_tag_type_classification
        ReviewFilterType.DEPARTMENT -> R.string.search_option_tag_type_department
        ReviewFilterType.ACADEMIC_YEAR -> R.string.search_option_tag_type_academic_year
        ReviewFilterType.CREDIT -> R.string.search_option_tag_type_credit
        ReviewFilterType.CATEGORY -> R.string.search_option_tag_type_general_category
        ReviewFilterType.CATEGORY_PRE2025 -> R.string.search_option_tag_type_general_category_pre2025
        ReviewFilterType.SEMESTER -> R.string.review_filter_semester
    },
)

/** 필터 칩과 필터 시트에 보여 줄 이름. */
@Composable
fun ReviewFilter.label(): String = when (this) {
    is ReviewFilter.Classification -> name
    is ReviewFilter.Department -> name
    is ReviewFilter.AcademicYear -> name
    is ReviewFilter.Credit -> stringResource(R.string.review_credits, credit)
    is ReviewFilter.Category -> name
    is ReviewFilter.CategoryPre2025 -> name
    is ReviewFilter.Semester -> semester.toFormattedString(LocalContext.current)
}

@Composable
fun ReviewFilterSheetLayout(
    sheetType: ReviewSheetType,
    sheetState: ModalBottomSheetState,
    onGroupSelected: (ReviewFilterType) -> Unit,
    onFilterToggle: (ReviewFilter) -> Unit,
    onApplyClick: () -> Unit,
    onCloseClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    ModalBottomSheetLayout(
        sheetContent = {
            when (sheetType) {
                ReviewSheetType.None -> ModalBottomSheetPlaceholder()
                is ReviewSheetType.Filter -> {
                    val selectedGroup = sheetType.selectedGroup
                    // 시트 컴포넌트는 이름만 주고받으므로, 이름에서 종류·필터를 되찾을 수 있게 짝지어 둔다.
                    val categories = sheetType.groups.map { it.type to it.type.label() }
                    val options = selectedGroup?.filters.orEmpty().map { it to it.label() }
                    ReviewFilterSheetContent(
                        categories = categories.map { (_, label) -> label },
                        selectedCategory = selectedGroup?.type?.label().orEmpty(),
                        options = options.map { (filter, label) -> ReviewFilterOption(label, filter in sheetType.draft) },
                        onCategorySelected = { label -> categories.find { it.second == label }?.let { (type, _) -> onGroupSelected(type) } },
                        onOptionToggle = { label -> options.find { it.second == label }?.let { (filter, _) -> onFilterToggle(filter) } },
                        onApplyClick = onApplyClick,
                        onCloseClick = onCloseClick,
                    )
                }
            }
        },
        sheetState = sheetState,
        sheetShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        scrimColor = SNUTTColors.Black.copy(alpha = 0.32f),
        content = content,
    )
}
