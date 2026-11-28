package com.wafflestudio.snutt2.data.lecturesearch

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.wafflestudio.snutt2.data.mapper.toDto
import com.wafflestudio.snutt2.data.mapper.toSearchedLecture
import com.wafflestudio.snutt2.domain.model.SearchTag
import com.wafflestudio.snutt2.domain.model.SearchTime
import com.wafflestudio.snutt2.domain.model.SearchedLecture
import com.wafflestudio.snutt2.domain.model.TagType
import com.wafflestudio.snutt2.network.api.openapi.SNUTTRestApi
import com.wafflestudio.snutt2.network.dto.openapi.SearchQueryLegacy
import kotlinx.coroutines.CancellationException

class LectureSearchPagingSource(
    private val api: SNUTTRestApi,
    year: Long,
    semester: Long,
    title: String,
    tags: List<SearchTag>,
    times: List<SearchTime>?,
    timesToExclude: List<SearchTime>?,
) : PagingSource<Long, SearchedLecture>() {

    // NOTE: offset, limit 은 load 에서 채운다.
    // page 는 서버가 offset 기본값 계산에만 쓰고 offset, limit 을 항상 보내므로 0 을 넣는다.
    private val queryParam: SearchQueryLegacy = SearchQueryLegacy(
        year = year.toInt(),
        semester = semester.toInt(),
        title = title,
        classification = tags.extractTagString(TagType.CLASSIFICATION),
        credit = tags.extractTagString(TagType.CREDIT).map { it.toCreditNumber().toInt() },
        academic_year = tags.extractTagString(TagType.ACADEMIC_YEAR),
        department = tags.extractTagString(TagType.DEPARTMENT),
        category = tags.extractTagString(TagType.CATEGORY),
        categoryPre2025 = tags.extractTagString(TagType.CATEGORY_PRE2025),
        times = times?.map { it.toDto() },
        timesToExclude = timesToExclude?.map { it.toDto() },
        etc = tags.mapNotNull {
            when (it) {
                SearchTag.EtcEng -> "E"
                SearchTag.EtcMilitary -> "MO"
                SearchTag.EtcRecommended -> "R"
                else -> null
            }
        }.ifEmpty { null },
        page = 0,
        offset = LECTURE_SEARCH_STARTING_PAGE_INDEX,
        limit = 0,
        sortCriteria = tags.extractTagString(TagType.SORT_CRITERIA).lastOrNull(), // 중복 선택 불가능
    )

    override suspend fun load(params: LoadParams<Long>): LoadResult<Long, SearchedLecture> {
        val offset = params.key ?: LECTURE_SEARCH_STARTING_PAGE_INDEX
        return try {
            val response = api.post_v1_search____query(
                queryParam.copy(
                    offset = offset,
                    limit = params.loadSize,
                ),
            )
            LoadResult.Page(
                data = response.map { it.toSearchedLecture() },
                prevKey = null,
                nextKey = if (response.size < params.loadSize) null else offset + response.size,
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            LoadResult.Error(e)
        }
    }

    override fun getRefreshKey(state: PagingState<Long, SearchedLecture>): Long? = null

    private fun List<SearchTag>.extractTagString(type: TagType): List<String> = filterIsInstance<SearchTag.Regular>().filter { it.type == type }.map { it.name }

    companion object {
        const val LECTURE_SEARCH_STARTING_PAGE_INDEX: Long = 0
    }
}

// FIXME: 서버 인터페이스 수정 필요, 클라단에서 불필요한 컨버팅으로 보임
internal fun String.toCreditNumber(): Long = Regex("^\\s*(\\d+)")
    .find(this)
    ?.groupValues
    ?.get(1)
    ?.toLongOrNull()
    ?: throw IllegalArgumentException("Invalid credit tag: $this")
