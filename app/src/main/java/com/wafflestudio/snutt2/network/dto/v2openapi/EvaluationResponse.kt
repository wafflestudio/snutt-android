// 이 파일은 서버 OpenAPI 스펙에서 생성되었습니다. 직접 수정하지 마세요.
// 재생성: ./gradlew :app:generateV2OpenApi

package com.wafflestudio.snutt2.network.dto.v2openapi

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class EvaluationResponse(
    val id: Long,
    val courseId: Long,
    val courseTitle: String,
    val instructor: String,
    val content: String,
    val gradeSatisfaction: Double? = null,
    val teachingSkill: Double? = null,
    val gains: Double? = null,
    val lifeBalance: Double? = null,
    val rating: Double,
    val likeCount: Long,
    val isLiked: Boolean,
    val fromSnuev: Boolean,
    val year: Int,
    /** 허용 값: 1, 2, 3, 4 */
    val semester: Int,
    val isMine: Boolean,
)
