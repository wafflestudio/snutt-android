// 이 파일은 서버 OpenAPI 스펙에서 생성되었습니다. 직접 수정하지 마세요.
// 재생성: ./gradlew :app:generateOpenApi

package com.wafflestudio.snutt2.network.dto.openapi

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class SearchQueryLegacy(
    val year: Int,
    /** 허용 값: 1, 2, 3, 4 */
    val semester: Int,
    val title: String? = null,
    val classification: List<String>? = null,
    val credit: List<Int>? = null,
    val course_number: List<String>? = null,
    val academic_year: List<String>? = null,
    val department: List<String>? = null,
    val category: List<String>? = null,
    val times: List<SearchTimeDto>? = null,
    val timesToExclude: List<SearchTimeDto>? = null,
    val etc: List<String>? = null,
    val page: Int,
    val offset: Long,
    val limit: Int,
    val sortCriteria: String? = null,
    val categoryPre2025: List<String>? = null,
)
