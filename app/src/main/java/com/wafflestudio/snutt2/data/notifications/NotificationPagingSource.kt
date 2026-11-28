package com.wafflestudio.snutt2.data.notifications

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.wafflestudio.snutt2.network.api.openapi.SNUTTRestApi
import com.wafflestudio.snutt2.network.dto.openapi.NotificationResponse
import kotlinx.coroutines.CancellationException
import javax.inject.Inject

class NotificationPagingSource @Inject constructor(
    private val api: SNUTTRestApi,
) : PagingSource<Int, NotificationResponse>() {

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, NotificationResponse> {
        val offset = params.key ?: NOTIFICATION_STARTING_PAGE_INDEX
        return try {
            val response = api.get_v1_notification(
                offset = offset.toLong(),
                limit = params.loadSize,
                explicit = 1,
            )
            LoadResult.Page(
                data = response,
                prevKey = null,
                nextKey = if (response.size < params.loadSize) null else offset + response.size,
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            LoadResult.Error(e)
        }
    }

    override fun getRefreshKey(state: PagingState<Int, NotificationResponse>): Int? = null

    companion object {
        const val NOTIFICATION_STARTING_PAGE_INDEX = 0
    }
}
