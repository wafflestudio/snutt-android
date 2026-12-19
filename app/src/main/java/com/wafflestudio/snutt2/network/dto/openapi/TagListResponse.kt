// 이 파일은 서버 OpenAPI 스펙에서 생성되었습니다. 직접 수정하지 마세요.
// 재생성: ./gradlew :app:generateOpenApi

package com.wafflestudio.snutt2.network.dto.openapi

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class TagListResponse(
    val classification: List<String>,
    val department: List<String>,
    val academic_year: List<String>,
    val credit: List<String>,
    val instructor: List<String>,
    val category: List<String>,
    val sortCriteria: List<String>,
    val updated_at: Long,
    val categoryPre2025: List<String>,
)
