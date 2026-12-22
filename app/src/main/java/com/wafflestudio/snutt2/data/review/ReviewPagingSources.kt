package com.wafflestudio.snutt2.data.review

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.wafflestudio.snutt2.domain.DomainError
import com.wafflestudio.snutt2.network.error.toDomainError
import kotlinx.coroutines.CancellationException

/**
 * 강의평 페이징 로드 실패. PagingSource 는 Throwable 로만 실패를 알릴 수 있어서 [DomainError] 를 감싼다.
 * ViewModel 은 `LoadState.Error.error` 를 이 타입으로 꺼내 [error] 를 본다.
 */
class ReviewPagingException(val error: DomainError) : Exception()

/** 커서 한 페이지. [nextCursor] 가 null 이면 마지막 페이지다. */
internal class CursorPage<T>(val items: List<T>, val nextCursor: String?)

/**
 * 서버 커서 페이징. 첫 페이지의 key 는 null 이다.
 *
 * 같은 PagingSource 안에서 이미 내보낸 항목은 다시 내보내지 않는다. 추천순처럼 정렬 키(좋아요 수)가 바뀌는 목록은
 * 스크롤 도중 좋아요를 누르면 같은 항목이 다음 페이지에 다시 올 수 있고, LazyColumn 의 key 가 겹치면 크래시한다.
 */
internal class CursorPagingSource<T : Any, K : Any>(
    private val keyOf: (T) -> K,
    private val fetch: suspend (cursor: String?) -> CursorPage<T>,
) : PagingSource<String, T>() {
    private val seen = mutableSetOf<K>()

    override suspend fun load(params: LoadParams<String>): LoadResult<String, T> = try {
        val page = fetch(params.key)
        val items = synchronized(seen) { page.items.filter { seen.add(keyOf(it)) } }
        LoadResult.Page(data = items, prevKey = null, nextKey = page.nextCursor)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        LoadResult.Error(ReviewPagingException(e.toDomainError()))
    }

    override fun getRefreshKey(state: PagingState<String, T>): String? = null
}
