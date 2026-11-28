// 이 파일은 서버 OpenAPI 스펙에서 생성되었습니다. 직접 수정하지 마세요.
// 재생성: ./gradlew :app:generateOpenApi

package com.wafflestudio.snutt2.network.dto.openapi

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class TimetableLectureDto(
    val id: String? = null,
    val academicYear: String? = null,
    val category: String? = null,
    val classPlaceAndTimes: List<ClassPlaceAndTimeDto>,
    val classification: String? = null,
    val credit: Long? = null,
    val department: String? = null,
    val instructor: String? = null,
    val lectureNumber: String? = null,
    val quota: Int? = null,
    val freshmanQuota: Int? = null,
    val remark: String? = null,
    val courseNumber: String? = null,
    val courseTitle: String,
    val color: ColorSet? = null,
    val colorIndex: Int,
    val lectureId: String? = null,
    val snuttEvLecture: SnuttEvLectureIdDto? = null,
    val categoryPre2025: String? = null,
)
