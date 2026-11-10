package com.wafflestudio.snutt2.data.review

import androidx.paging.PagingSource
import androidx.paging.PagingState
import kotlinx.coroutines.CancellationException

internal data class ReviewPage<Key : Any, Value : Any>(
    val content: List<Value>,
    val nextKey: Key?,
)

internal class ReviewPagingSource<Key : Any, Value : Any>(
    private val loadPage: suspend (Key?) -> ReviewPage<Key, Value>,
) : PagingSource<Key, Value>() {
    override suspend fun load(params: LoadParams<Key>): LoadResult<Key, Value> = try {
        val page = loadPage(params.key)
        check(page.nextKey == null || page.nextKey != params.key) { "Review pagination did not advance" }
        LoadResult.Page(data = page.content, prevKey = null, nextKey = page.nextKey)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        LoadResult.Error(e)
    }

    // 서버의 커서는 이전 페이지로 이동할 수 없으므로 새로고침은 첫 페이지부터 시작한다.
    override fun getRefreshKey(state: PagingState<Key, Value>): Key? = null
}
