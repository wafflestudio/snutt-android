// 이 파일은 서버 OpenAPI 스펙에서 생성되었습니다. 직접 수정하지 마세요.
// 재생성: ./gradlew :app:generateV2OpenApi

package com.wafflestudio.snutt2.network.dto.v2openapi

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class CourseResponse(
    val id: Long,
    val title: String,
    val instructor: String,
    val courseNumber: String,
    val evaluation: CourseEvaluationSummaryResponse,
)
