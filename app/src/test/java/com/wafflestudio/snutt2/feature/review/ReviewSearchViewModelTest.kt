package com.wafflestudio.snutt2.feature.review

import androidx.paging.testing.asSnapshot
import app.cash.turbine.test
import com.wafflestudio.snutt2.data.Result
import com.wafflestudio.snutt2.data.review.ReviewPagingException
import com.wafflestudio.snutt2.domain.Unknown
import com.wafflestudio.snutt2.domain.model.review.ReviewFilter
import com.wafflestudio.snutt2.fake.FakeDisplayMessageResolver
import com.wafflestudio.snutt2.fake.FakeReviewRepository
import com.wafflestudio.snutt2.fake.FakeUserRepository
import com.wafflestudio.snutt2.fixture.TestFixtures.filterFall2024
import com.wafflestudio.snutt2.fixture.TestFixtures.filterFreshman
import com.wafflestudio.snutt2.fixture.TestFixtures.filterGroupAcademicYear
import com.wafflestudio.snutt2.fixture.TestFixtures.filterGroupCredit
import com.wafflestudio.snutt2.fixture.TestFixtures.filterGroupSemester
import com.wafflestudio.snutt2.fixture.TestFixtures.filterSophomore
import com.wafflestudio.snutt2.fixture.TestFixtures.filterSpring2025
import com.wafflestudio.snutt2.fixture.TestFixtures.filterThreeCredits
import com.wafflestudio.snutt2.fixture.TestFixtures.filterTwoCredits
import com.wafflestudio.snutt2.fixture.TestFixtures.ratedCourse
import com.wafflestudio.snutt2.fixture.TestFixtures.reviewCourse
import com.wafflestudio.snutt2.fixture.TestFixtures.reviewFilterGroups
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ReviewSearchViewModelTest {

    private lateinit var fakeReviewRepository: FakeReviewRepository
    private lateinit var fakeUserRepository: FakeUserRepository
    private lateinit var fakeDisplayMessageResolver: FakeDisplayMessageResolver

    @Before
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        fakeReviewRepository = FakeReviewRepository()
        fakeUserRepository = FakeUserRepository()
        fakeDisplayMessageResolver = FakeDisplayMessageResolver()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel() = ReviewSearchViewModel(
        reviewRepository = fakeReviewRepository,
        errorHandler = ReviewErrorHandler(fakeUserRepository, fakeDisplayMessageResolver),
    )

    // region init

    @Test
    fun `init 시 필터 그룹을 받으면 선택 필터가 표시 순서대로 채워진다`() = runTest {
        fakeReviewRepository.getFilterGroupsResult = Result.Success(reviewFilterGroups)
        fakeReviewRepository.selectedFilters.value = setOf(filterTwoCredits, filterFreshman)

        val viewModel = createViewModel()

        assertEquals(ReviewSearchUiState(selectedFilters = listOf(filterFreshman, filterTwoCredits)), viewModel.uiState.value)
    }

    @Test
    fun `init 시 필터 그룹 조회가 실패해도 선택 필터는 고른 순서대로 보인다`() = runTest {
        fakeReviewRepository.getFilterGroupsResult = Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러"))
        fakeReviewRepository.selectedFilters.value = setOf(filterTwoCredits, filterThreeCredits, filterFreshman)

        val viewModel = createViewModel()

        assertEquals(ReviewSearchUiState(selectedFilters = listOf(filterFreshman, filterTwoCredits, filterThreeCredits)), viewModel.uiState.value)
    }

    // endregion

    // region source: selectedFilters

    @Test
    fun `선택 필터가 바뀌면 선택 필터가 표시 순서대로 갱신된다`() = runTest {
        fakeReviewRepository.getFilterGroupsResult = Result.Success(reviewFilterGroups)
        fakeReviewRepository.selectedFilters.value = setOf(filterFreshman)
        val viewModel = createViewModel()
        val before = viewModel.uiState.value

        fakeReviewRepository.selectedFilters.value = setOf(filterTwoCredits, filterSophomore)

        assertEquals(before.copy(selectedFilters = listOf(filterSophomore, filterTwoCredits)), viewModel.uiState.value)
    }

    // endregion

    // region setQuery

    @Test
    fun `setQuery 시 검색어가 바뀐다`() = runTest {
        val viewModel = createViewModel()
        val before = viewModel.uiState.value

        viewModel.setQuery("자료구조")

        assertEquals(before.copy(query = "자료구조"), viewModel.uiState.value)
    }

    // endregion

    // region search

    @Test
    fun `search 시 앞뒤 공백을 뗀 검색어로 제출하고 제출 횟수가 는다`() = runTest {
        val viewModel = createViewModel()
        viewModel.setQuery("  자료구조 ")
        val before = viewModel.uiState.value

        viewModel.search()

        assertEquals(before.copy(submittedQuery = "자료구조", submitCount = 1), viewModel.uiState.value)
    }

    // endregion

    // region clearQuery

    @Test
    fun `clearQuery 시 검색어와 제출한 검색어를 지운다`() = runTest {
        val viewModel = createViewModel()
        viewModel.setQuery("자료구조")
        viewModel.search()
        val before = viewModel.uiState.value

        viewModel.clearQuery()

        assertEquals(before.copy(query = "", submittedQuery = null), viewModel.uiState.value)
    }

    // endregion

    // region results

    @Test
    fun `검색하기 전에는 검색 결과를 조회하지 않는다`() = runTest {
        fakeReviewRepository.selectedFilters.value = setOf(filterFreshman)
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.results.collect {} }

        viewModel.setQuery("자료구조")

        assertEquals(emptyList<Pair<String, Set<ReviewFilter>>>(), fakeReviewRepository.getCourseSearchResultStreamCalledWith)
    }

    @Test
    fun `search 시 제출한 검색어와 선택 필터로 검색 결과를 조회한다`() = runTest {
        fakeReviewRepository.selectedFilters.value = setOf(filterFreshman, filterThreeCredits)
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.results.collect {} }
        viewModel.setQuery("  자료구조 ")

        viewModel.search()

        assertEquals(listOf("자료구조" to setOf(filterFreshman, filterThreeCredits)), fakeReviewRepository.getCourseSearchResultStreamCalledWith)
    }

    @Test
    fun `같은 검색어를 다시 제출해도 다시 조회한다`() = runTest {
        fakeReviewRepository.selectedFilters.value = emptySet()
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.results.collect {} }
        viewModel.setQuery("자료구조")
        viewModel.search()

        viewModel.search()

        assertEquals(
            listOf("자료구조" to emptySet<ReviewFilter>(), "자료구조" to emptySet()),
            fakeReviewRepository.getCourseSearchResultStreamCalledWith,
        )
    }

    @Test
    fun `검색한 뒤 선택 필터가 바뀌면 바뀐 필터로 다시 조회한다`() = runTest {
        fakeReviewRepository.selectedFilters.value = setOf(filterFreshman)
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.results.collect {} }
        viewModel.setQuery("자료구조")
        viewModel.search()

        fakeReviewRepository.selectedFilters.value = setOf(filterTwoCredits)

        assertEquals(
            listOf("자료구조" to setOf(filterFreshman), "자료구조" to setOf(filterTwoCredits)),
            fakeReviewRepository.getCourseSearchResultStreamCalledWith,
        )
    }

    @Test
    fun `검색어를 지운 뒤 선택 필터가 바뀌면 조회하지 않는다`() = runTest {
        fakeReviewRepository.selectedFilters.value = setOf(filterFreshman)
        val viewModel = createViewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.results.collect {} }
        viewModel.setQuery("자료구조")
        viewModel.search()
        viewModel.clearQuery()

        fakeReviewRepository.selectedFilters.value = setOf(filterTwoCredits)

        assertEquals(listOf("자료구조" to setOf(filterFreshman)), fakeReviewRepository.getCourseSearchResultStreamCalledWith)
    }

    @Test
    fun `search 후 검색 결과는 조회한 강좌 목록이다`() = runTest {
        fakeReviewRepository.selectedFilters.value = emptySet()
        fakeReviewRepository.courseSearchResults = listOf(
            ratedCourse(course = reviewCourse(id = 7, title = "자료구조"), averageRating = 4.2, reviewCount = 12),
            ratedCourse(course = reviewCourse(id = 8, title = "자료구조실습"), averageRating = null, reviewCount = 0),
        )
        val viewModel = createViewModel()
        viewModel.setQuery("자료구조")
        viewModel.search()

        assertEquals(
            listOf(
                ratedCourse(course = reviewCourse(id = 7, title = "자료구조"), averageRating = 4.2, reviewCount = 12),
                ratedCourse(course = reviewCourse(id = 8, title = "자료구조실습"), averageRating = null, reviewCount = 0),
            ),
            viewModel.results.asSnapshot(),
        )
    }

    // endregion

    // region onLoadError

    @Test
    fun `onLoadError 시 강의평 페이징 실패면 Error 이벤트가 발생한다`() = runTest {
        val viewModel = createViewModel()

        viewModel.uiEvent.test {
            viewModel.onLoadError(ReviewPagingException(Unknown(displayTitle = "", displayMessage = "서버 에러")))
            assertEquals(ReviewSearchUiEvent.Error(ReviewErrorAction.ShowToast("서버 에러")), awaitItem())
        }
    }

    // endregion

    // region openFilterSheet

    @Test
    fun `openFilterSheet 시 첫 그룹과 현재 선택으로 필터 시트가 열린다`() = runTest {
        fakeReviewRepository.getFilterGroupsResult = Result.Success(reviewFilterGroups)
        fakeReviewRepository.selectedFilters.value = setOf(filterThreeCredits)
        val viewModel = createViewModel()
        val before = viewModel.uiState.value

        viewModel.openFilterSheet()

        assertEquals(
            before.copy(sheetType = ReviewSheetType.Filter(groups = reviewFilterGroups, selectedType = filterGroupAcademicYear.type, draft = setOf(filterThreeCredits))),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `openFilterSheet 시 OpenSheet 이벤트가 발생한다`() = runTest {
        fakeReviewRepository.getFilterGroupsResult = Result.Success(reviewFilterGroups)
        fakeReviewRepository.selectedFilters.value = setOf(filterThreeCredits)
        val viewModel = createViewModel()

        viewModel.uiEvent.test {
            viewModel.openFilterSheet()
            assertEquals(ReviewSearchUiEvent.OpenSheet, awaitItem())
        }
    }

    @Test
    fun `openFilterSheet 시 필터 그룹을 못 받았으면 시트를 열지 않는다`() = runTest {
        fakeReviewRepository.getFilterGroupsResult = Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러"))
        fakeReviewRepository.selectedFilters.value = emptySet()
        val viewModel = createViewModel()
        val before = viewModel.uiState.value

        viewModel.openFilterSheet()

        assertEquals(before, viewModel.uiState.value)
    }

    @Test
    fun `openFilterSheet 시 필터 그룹을 못 받았으면 다시 받는다`() = runTest {
        fakeReviewRepository.getFilterGroupsResult = Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러"))
        fakeReviewRepository.selectedFilters.value = emptySet()
        val viewModel = createViewModel()

        viewModel.openFilterSheet()

        assertEquals(2, fakeReviewRepository.getFilterGroupsCallCount)
    }

    @Test
    fun `openFilterSheet 시 필터 그룹을 다시 받으면 선택 필터를 그룹 순서대로 둔다`() = runTest {
        fakeReviewRepository.getFilterGroupsResult = Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러"))
        fakeReviewRepository.selectedFilters.value = setOf(filterTwoCredits, filterThreeCredits)
        val viewModel = createViewModel()
        val before = viewModel.uiState.value
        fakeReviewRepository.getFilterGroupsResult = Result.Success(reviewFilterGroups)

        viewModel.openFilterSheet()

        assertEquals(before.copy(selectedFilters = listOf(filterThreeCredits, filterTwoCredits)), viewModel.uiState.value)
    }

    @Test
    fun `openFilterSheet 시 필터 그룹을 다시 받다 실패하면 Error 이벤트가 발생한다`() = runTest {
        fakeReviewRepository.getFilterGroupsResult = Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러"))
        fakeReviewRepository.selectedFilters.value = emptySet()
        val viewModel = createViewModel()

        viewModel.uiEvent.test {
            viewModel.openFilterSheet()
            assertEquals(ReviewSearchUiEvent.Error(ReviewErrorAction.ShowToast("서버 에러")), awaitItem())
        }
    }

    @Test
    fun `openFilterSheet 시 필터 그룹을 다시 받아도 시트는 열지 않는다`() = runTest {
        fakeReviewRepository.getFilterGroupsResult = Result.Fail(Unknown(displayTitle = "", displayMessage = "서버 에러"))
        fakeReviewRepository.selectedFilters.value = emptySet()
        val viewModel = createViewModel()
        fakeReviewRepository.getFilterGroupsResult = Result.Success(reviewFilterGroups)

        viewModel.uiEvent.test {
            viewModel.openFilterSheet()
            expectNoEvents()
        }
    }

    // endregion

    // region selectFilterGroup

    @Test
    fun `selectFilterGroup 시 시트의 그룹이 바뀐다`() = runTest {
        fakeReviewRepository.getFilterGroupsResult = Result.Success(reviewFilterGroups)
        fakeReviewRepository.selectedFilters.value = emptySet()
        val viewModel = createViewModel()
        viewModel.openFilterSheet()
        val before = viewModel.uiState.value

        viewModel.selectFilterGroup(filterGroupCredit.type)

        assertEquals(
            before.copy(sheetType = ReviewSheetType.Filter(groups = reviewFilterGroups, selectedType = filterGroupCredit.type, draft = emptySet())),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `selectFilterGroup 시 시트가 열려 있지 않으면 바뀌지 않는다`() = runTest {
        fakeReviewRepository.getFilterGroupsResult = Result.Success(reviewFilterGroups)
        fakeReviewRepository.selectedFilters.value = emptySet()
        val viewModel = createViewModel()
        val before = viewModel.uiState.value

        viewModel.selectFilterGroup(filterGroupCredit.type)

        assertEquals(before, viewModel.uiState.value)
    }

    // endregion

    // region toggleFilter

    @Test
    fun `toggleFilter 시 선택하지 않은 필터면 임시 선택에 더한다`() = runTest {
        fakeReviewRepository.getFilterGroupsResult = Result.Success(reviewFilterGroups)
        fakeReviewRepository.selectedFilters.value = setOf(filterFreshman)
        val viewModel = createViewModel()
        viewModel.openFilterSheet()
        val before = viewModel.uiState.value

        viewModel.toggleFilter(filterThreeCredits)

        assertEquals(
            before.copy(sheetType = ReviewSheetType.Filter(groups = reviewFilterGroups, selectedType = filterGroupAcademicYear.type, draft = setOf(filterFreshman, filterThreeCredits))),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `toggleFilter 시 선택한 필터면 임시 선택에서 뺀다`() = runTest {
        fakeReviewRepository.getFilterGroupsResult = Result.Success(reviewFilterGroups)
        fakeReviewRepository.selectedFilters.value = setOf(filterFreshman, filterThreeCredits)
        val viewModel = createViewModel()
        viewModel.openFilterSheet()
        val before = viewModel.uiState.value

        viewModel.toggleFilter(filterFreshman)

        assertEquals(
            before.copy(sheetType = ReviewSheetType.Filter(groups = reviewFilterGroups, selectedType = filterGroupAcademicYear.type, draft = setOf(filterThreeCredits))),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `toggleFilter 시 시트가 열려 있지 않으면 바뀌지 않는다`() = runTest {
        fakeReviewRepository.getFilterGroupsResult = Result.Success(reviewFilterGroups)
        fakeReviewRepository.selectedFilters.value = setOf(filterFreshman)
        val viewModel = createViewModel()
        val before = viewModel.uiState.value

        viewModel.toggleFilter(filterThreeCredits)

        assertEquals(before, viewModel.uiState.value)
    }

    @Test
    fun `toggleFilter 시 하나만 고를 수 있는 종류면 같은 종류의 다른 필터를 뺀다`() = runTest {
        fakeReviewRepository.getFilterGroupsResult = Result.Success(reviewFilterGroups + filterGroupSemester)
        fakeReviewRepository.selectedFilters.value = setOf(filterFreshman, filterFall2024)
        val viewModel = createViewModel()
        viewModel.openFilterSheet()
        val before = viewModel.uiState.value

        viewModel.toggleFilter(filterSpring2025)

        assertEquals(
            before.copy(
                sheetType = ReviewSheetType.Filter(
                    groups = reviewFilterGroups + filterGroupSemester,
                    selectedType = filterGroupAcademicYear.type,
                    draft = setOf(filterFreshman, filterSpring2025),
                ),
            ),
            viewModel.uiState.value,
        )
    }

    // endregion

    // region applyFilter

    @Test
    fun `applyFilter 시 임시 선택을 선택 필터로 저장한다`() = runTest {
        fakeReviewRepository.getFilterGroupsResult = Result.Success(reviewFilterGroups)
        fakeReviewRepository.selectedFilters.value = setOf(filterFreshman)
        val viewModel = createViewModel()
        viewModel.openFilterSheet()
        viewModel.toggleFilter(filterTwoCredits)

        viewModel.applyFilter()

        assertEquals(setOf(filterFreshman, filterTwoCredits), fakeReviewRepository.setSelectedFiltersCalledWith)
    }

    @Test
    fun `applyFilter 시 CloseSheet 이벤트가 발생한다`() = runTest {
        fakeReviewRepository.getFilterGroupsResult = Result.Success(reviewFilterGroups)
        fakeReviewRepository.selectedFilters.value = setOf(filterFreshman)
        val viewModel = createViewModel()
        viewModel.openFilterSheet()

        viewModel.uiEvent.test {
            viewModel.applyFilter()
            assertEquals(ReviewSearchUiEvent.CloseSheet, awaitItem())
        }
    }

    @Test
    fun `applyFilter 시 시트가 열려 있지 않으면 저장하지 않는다`() = runTest {
        fakeReviewRepository.getFilterGroupsResult = Result.Success(reviewFilterGroups)
        fakeReviewRepository.selectedFilters.value = setOf(filterFreshman)
        val viewModel = createViewModel()

        viewModel.applyFilter()

        assertEquals(null, fakeReviewRepository.setSelectedFiltersCalledWith)
    }

    @Test
    fun `applyFilter 시 시트가 열려 있지 않으면 CloseSheet 이벤트가 없다`() = runTest {
        fakeReviewRepository.getFilterGroupsResult = Result.Success(reviewFilterGroups)
        fakeReviewRepository.selectedFilters.value = setOf(filterFreshman)
        val viewModel = createViewModel()

        viewModel.uiEvent.test {
            viewModel.applyFilter()
            expectNoEvents()
        }
    }

    // endregion

    // region closeSheet

    @Test
    fun `closeSheet 시 CloseSheet 이벤트가 발생한다`() = runTest {
        fakeReviewRepository.getFilterGroupsResult = Result.Success(reviewFilterGroups)
        fakeReviewRepository.selectedFilters.value = emptySet()
        val viewModel = createViewModel()
        viewModel.openFilterSheet()

        viewModel.uiEvent.test {
            viewModel.closeSheet()
            assertEquals(ReviewSearchUiEvent.CloseSheet, awaitItem())
        }
    }

    @Test
    fun `closeSheet 시 시트가 다 닫히기 전에는 시트 상태를 지우지 않는다`() = runTest {
        fakeReviewRepository.getFilterGroupsResult = Result.Success(reviewFilterGroups)
        fakeReviewRepository.selectedFilters.value = emptySet()
        val viewModel = createViewModel()
        viewModel.openFilterSheet()
        val before = viewModel.uiState.value

        viewModel.closeSheet()

        assertEquals(before, viewModel.uiState.value)
    }

    // endregion

    // region onSheetDismissed

    @Test
    fun `onSheetDismissed 시 시트 상태를 지운다`() = runTest {
        fakeReviewRepository.getFilterGroupsResult = Result.Success(reviewFilterGroups)
        fakeReviewRepository.selectedFilters.value = emptySet()
        val viewModel = createViewModel()
        viewModel.openFilterSheet()
        val before = viewModel.uiState.value

        viewModel.onSheetDismissed()

        assertEquals(before.copy(sheetType = ReviewSheetType.None), viewModel.uiState.value)
    }

    // endregion

    // region removeFilter

    @Test
    fun `removeFilter 시 그 필터를 뺀 선택을 저장한다`() = runTest {
        fakeReviewRepository.getFilterGroupsResult = Result.Success(reviewFilterGroups)
        fakeReviewRepository.selectedFilters.value = setOf(filterFreshman, filterThreeCredits)
        val viewModel = createViewModel()

        viewModel.removeFilter(filterFreshman)

        assertEquals(setOf(filterThreeCredits), fakeReviewRepository.setSelectedFiltersCalledWith)
    }

    // endregion
}
