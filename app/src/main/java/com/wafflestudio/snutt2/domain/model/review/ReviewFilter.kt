package com.wafflestudio.snutt2.domain.model.review

import com.wafflestudio.snutt2.domain.model.CourseBook

/** 강의평 검색 필터의 종류. 화면에 보이는 순서대로 둔다. */
enum class ReviewFilterType(
    /** true 면 이 종류에서는 필터를 하나만 고를 수 있다. */
    val isExclusive: Boolean,
) {
    CLASSIFICATION(false),
    DEPARTMENT(false),
    ACADEMIC_YEAR(false),
    CREDIT(false),
    CATEGORY(false),
    CATEGORY_PRE2025(false),

    /** 그 학기에 열린 강좌만. 서버가 학기 하나만 받는다. */
    SEMESTER(true),
}

/** 강의평 검색 필터 하나. 같은 종류를 여럿 고르면 그중 하나에만 맞아도 되고, 종류가 다르면 모두 맞아야 한다. */
sealed interface ReviewFilter {
    data class Classification(val name: String) : ReviewFilter
    data class Department(val name: String) : ReviewFilter
    data class AcademicYear(val name: String) : ReviewFilter
    data class Credit(val credit: Int) : ReviewFilter
    data class Category(val name: String) : ReviewFilter
    data class CategoryPre2025(val name: String) : ReviewFilter
    data class Semester(val semester: CourseBook) : ReviewFilter

    val type: ReviewFilterType
        get() = when (this) {
            is Classification -> ReviewFilterType.CLASSIFICATION
            is Department -> ReviewFilterType.DEPARTMENT
            is AcademicYear -> ReviewFilterType.ACADEMIC_YEAR
            is Credit -> ReviewFilterType.CREDIT
            is Category -> ReviewFilterType.CATEGORY
            is CategoryPre2025 -> ReviewFilterType.CATEGORY_PRE2025
            is Semester -> ReviewFilterType.SEMESTER
        }
}

/** 한 종류의 필터 목록. [filters] 는 표시 순서대로 담는다. */
data class ReviewFilterGroup(
    val type: ReviewFilterType,
    val filters: List<ReviewFilter>,
)

/**
 * 선택한 필터를 [filter] 로 뒤집는다. 선택돼 있으면 빼고, 아니면 더한다.
 * 하나만 고를 수 있는 종류면 같은 종류의 다른 필터는 뺀다.
 */
fun Set<ReviewFilter>.toggled(filter: ReviewFilter): Set<ReviewFilter> = when {
    filter in this -> this - filter
    filter.type.isExclusive -> filterNot { it.type == filter.type }.toSet() + filter
    else -> this + filter
}

/** 선택한 필터를 보여 줄 순서. 종류 순서([ReviewFilterType]), 종류 안에서는 [groups] 의 순서. [groups] 에 없는 필터는 그 종류의 맨 뒤. */
fun Set<ReviewFilter>.sortedForDisplay(groups: List<ReviewFilterGroup>): List<ReviewFilter> {
    val positions = groups.flatMap { it.filters }.withIndex().associate { (index, filter) -> filter to index }
    return sortedWith(compareBy<ReviewFilter> { it.type }.thenBy { positions[it] ?: Int.MAX_VALUE })
}
