// 이 파일은 서버 OpenAPI 스펙에서 생성되었습니다. 직접 수정하지 마세요.
// 재생성: ./gradlew :app:generateV2OpenApi

package com.wafflestudio.snutt2.network.dto.v2openapi

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class CourseEvaluationDetailsResponse(
    val courseId: Long,
    val evalCount: Long,
    val avgGradeSatisfaction: Double? = null,
    val avgTeachingSkill: Double? = null,
    val avgGains: Double? = null,
    val avgLifeBalance: Double? = null,
    val avgRating: Double? = null,
)
