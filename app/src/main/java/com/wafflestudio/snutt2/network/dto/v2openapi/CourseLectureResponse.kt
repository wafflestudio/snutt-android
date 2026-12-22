// 이 파일은 서버 OpenAPI 스펙에서 생성되었습니다. 직접 수정하지 마세요.
// 재생성: ./gradlew :app:generateV2OpenApi

package com.wafflestudio.snutt2.network.dto.v2openapi

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class CourseLectureResponse(
    val id: Long,
    val lectureNumber: String,
    val courseTitle: String,
    val credit: Int,
    val academicYear: String? = null,
    val classification: String? = null,
    val category: String? = null,
    val department: String? = null,
    val year: Int,
    /** 허용 값: 1, 2, 3, 4 */
    val semester: Int,
    val myEvaluationExists: Boolean,
)
