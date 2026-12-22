// 이 파일은 서버 OpenAPI 스펙에서 생성되었습니다. 직접 수정하지 마세요.
// 재생성: ./gradlew :app:generateV2OpenApi

package com.wafflestudio.snutt2.network.dto.v2openapi

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class TakenLectureResponse(
    val id: Long,
    val lectureId: Long,
    val title: String,
    val instructor: String,
    val courseNumber: String,
    val department: String? = null,
    val credit: Int? = null,
    val academicYear: String? = null,
    val category: String? = null,
    val classification: String? = null,
    val takenYear: Int,
    /** 허용 값: 1, 2, 3, 4 */
    val takenSemester: Int,
    val avgRating: Double? = null,
    val evalCount: Long,
    /** 해당 강의에 해당 학기(`takenYear`, `takenSemester`)에 본인이 강의평을 썼으면 true, 강의평이 없거나 다른 학기에만 썼으면 false다. */
    val myEvaluationExists: Boolean,
    /** 해당 강의에 달린 강의평 중 최근 학기 순으로 최대 2개다. 수강 학기와 작성자를 구분하지 않는다. */
    val recentEvaluations: List<EvaluationResponse>,
)
