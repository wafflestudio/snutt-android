package com.wafflestudio.snutt2.data.review

import androidx.paging.PagingConfig
import androidx.paging.PagingSource
import androidx.paging.PagingState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.io.IOException
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertSame

class ReviewPagingSourceTest {
    @Test
    fun `첫 조회는 커서 없이 요청하고 다음 커서를 보존한다`() = runTest {
        val requestedKeys = mutableListOf<String?>()
        val source = ReviewPagingSource<String, String> { key ->
            requestedKeys += key
            ReviewPage(content = listOf("첫 강의평"), nextKey = "next-cursor")
        }

        val result = source.load(refresh())

        val page = assertIs<PagingSource.LoadResult.Page<String, String>>(result)
        assertEquals(listOf<String?>(null), requestedKeys.toList())
        assertEquals(listOf("첫 강의평"), page.data)
        assertNull(page.prevKey)
        assertEquals("next-cursor", page.nextKey)
    }

    @Test
    fun `추가 조회는 받은 커서를 그대로 전송하고 마지막 페이지에서 종료한다`() = runTest {
        val requestedKeys = mutableListOf<String?>()
        val source = ReviewPagingSource<String, String> { key ->
            requestedKeys += key
            ReviewPage(content = listOf("마지막 강의평"), nextKey = null)
        }

        val result = source.load(append("opaque:cursor/with+symbols="))

        val page = assertIs<PagingSource.LoadResult.Page<String, String>>(result)
        assertEquals(listOf<String?>("opaque:cursor/with+symbols="), requestedKeys.toList())
        assertEquals(listOf("마지막 강의평"), page.data)
        assertNull(page.nextKey)
    }

    @Test
    fun `유효한 항목이 없는 페이지도 다음 키가 있으면 조회를 이어간다`() = runTest {
        val source = ReviewPagingSource<Int, String> {
            ReviewPage(content = emptyList(), nextKey = 2)
        }

        val result = source.load(
            PagingSource.LoadParams.Append(key = 1, loadSize = 20, placeholdersEnabled = false),
        )

        val page = assertIs<PagingSource.LoadResult.Page<Int, String>>(result)
        assertEquals(emptyList(), page.data)
        assertEquals(2, page.nextKey)
    }

    @Test
    fun `응답 커서가 요청 커서와 같으면 무한 조회 대신 오류를 반환한다`() = runTest {
        val source = ReviewPagingSource<String, String> {
            ReviewPage(content = listOf("강의평"), nextKey = "same")
        }

        val result = source.load(append("same"))

        val error = assertIs<PagingSource.LoadResult.Error<String, String>>(result)
        assertIs<IllegalStateException>(error.throwable)
    }

    @Test
    fun `네트워크 실패는 Error로 전달하고 같은 페이지를 재시도할 수 있다`() = runTest {
        val failure = IOException("network unavailable")
        val requestedKeys = mutableListOf<String?>()
        val source = ReviewPagingSource<String, String> { key ->
            requestedKeys += key
            if (requestedKeys.size == 1) throw failure
            ReviewPage(content = listOf("재시도 결과"), nextKey = null)
        }

        val failedResult = source.load(append("retry-cursor"))
        val retryResult = source.load(append("retry-cursor"))

        assertSame(failure, assertIs<PagingSource.LoadResult.Error<String, String>>(failedResult).throwable)
        assertEquals(listOf<String?>("retry-cursor", "retry-cursor"), requestedKeys.toList())
        assertEquals(
            listOf("재시도 결과"),
            assertIs<PagingSource.LoadResult.Page<String, String>>(retryResult).data,
        )
    }

    @Test
    fun `조회 취소를 로딩 오류로 바꾸지 않고 전파한다`() = runTest {
        val cancellation = CancellationException("new query")
        val source = ReviewPagingSource<String, String> { throw cancellation }

        val thrown = assertFailsWith<CancellationException> {
            source.load(refresh())
        }

        assertSame(cancellation, thrown)
    }

    @Test
    fun `새로고침은 현재 위치의 커서 대신 처음부터 시작한다`() {
        val source = ReviewPagingSource<String, String> {
            ReviewPage(content = emptyList(), nextKey = null)
        }
        val state = PagingState(
            pages = listOf(
                PagingSource.LoadResult.Page(
                    data = listOf("현재 강의평"),
                    prevKey = "previous-cursor",
                    nextKey = "next-cursor",
                ),
            ),
            anchorPosition = 0,
            config = PagingConfig(pageSize = 20, enablePlaceholders = false),
            leadingPlaceholderCount = 0,
        )

        assertNull(source.getRefreshKey(state))
    }

    private fun refresh() = PagingSource.LoadParams.Refresh<String>(
        key = null,
        loadSize = 20,
        placeholdersEnabled = false,
    )

    private fun append(key: String) = PagingSource.LoadParams.Append(
        key = key,
        loadSize = 20,
        placeholdersEnabled = false,
    )
}
