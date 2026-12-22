package com.wafflestudio.snutt2.domain.model.review

import com.wafflestudio.snutt2.domain.model.CourseBook
import org.junit.Assert.assertEquals
import org.junit.Test

class ReviewFilterTest {

    private val freshman = ReviewFilter.AcademicYear("1학년")
    private val sophomore = ReviewFilter.AcademicYear("2학년")
    private val threeCredits = ReviewFilter.Credit(3)
    private val department = ReviewFilter.Department("컴퓨터공학부")
    private val spring2025 = ReviewFilter.Semester(CourseBook(semester = 1, year = 2025))
    private val fall2024 = ReviewFilter.Semester(CourseBook(semester = 2, year = 2024))

    // region toggled

    @Test
    fun `고르지 않은 필터를 뒤집으면 더한다`() {
        assertEquals(setOf<ReviewFilter>(freshman, sophomore), setOf<ReviewFilter>(freshman).toggled(sophomore))
    }

    @Test
    fun `고른 필터를 뒤집으면 뺀다`() {
        assertEquals(setOf<ReviewFilter>(sophomore), setOf<ReviewFilter>(freshman, sophomore).toggled(freshman))
    }

    @Test
    fun `하나만 고를 수 있는 종류는 새로 고르면 같은 종류의 이전 선택을 뺀다`() {
        assertEquals(setOf(freshman, spring2025), setOf(freshman, fall2024).toggled(spring2025))
    }

    @Test
    fun `하나만 고를 수 있는 종류도 고른 것을 다시 누르면 뺀다`() {
        assertEquals(setOf<ReviewFilter>(freshman), setOf(freshman, fall2024).toggled(fall2024))
    }

    // endregion

    // region sortedForDisplay

    @Test
    fun `종류 순서대로, 종류 안에서는 그룹에 담긴 순서대로 보여 준다`() {
        val groups = listOf(
            ReviewFilterGroup(ReviewFilterType.DEPARTMENT, listOf(department)),
            ReviewFilterGroup(ReviewFilterType.ACADEMIC_YEAR, listOf(freshman, sophomore)),
            ReviewFilterGroup(ReviewFilterType.CREDIT, listOf(threeCredits)),
        )

        assertEquals(
            listOf(department, freshman, sophomore, threeCredits),
            setOf(threeCredits, sophomore, department, freshman).sortedForDisplay(groups),
        )
    }

    @Test
    fun `그룹을 모르면 종류 순서대로, 종류 안에서는 고른 순서대로 보여 준다`() {
        assertEquals(
            listOf(department, sophomore, freshman, threeCredits),
            setOf(threeCredits, sophomore, department, freshman).sortedForDisplay(groups = emptyList()),
        )
    }

    @Test
    fun `그룹에 없는 필터는 같은 종류의 맨 뒤에 둔다`() {
        val groups = listOf(ReviewFilterGroup(ReviewFilterType.ACADEMIC_YEAR, listOf(freshman)))

        assertEquals(listOf(freshman, sophomore), setOf<ReviewFilter>(sophomore, freshman).sortedForDisplay(groups))
    }

    // endregion
}
