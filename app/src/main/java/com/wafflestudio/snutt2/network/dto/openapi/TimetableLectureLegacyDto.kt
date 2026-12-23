// 이 파일은 서버 OpenAPI 스펙에서 생성되었습니다. 직접 수정하지 마세요.
// 재생성: ./gradlew :app:generateOpenApi

package com.wafflestudio.snutt2.network.dto.openapi

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class TimetableLectureLegacyDto(
    val _id: String? = null,
    val academic_year: String? = null,
    val category: String? = null,
    val class_time_json: List<ClassPlaceAndTimeLegacyDto>,
    val classification: String? = null,
    val credit: Long? = null,
    val department: String? = null,
    val instructor: String? = null,
    val lecture_number: String? = null,
    val quota: Int? = null,
    val freshman_quota: Int? = null,
    val remark: String? = null,
    val course_number: String? = null,
    val course_title: String,
    val color: ColorSet? = null,
    val colorIndex: Int,
    val lecture_id: String? = null,
    val snuttEvLecture: SnuttEvLectureIdDto? = null,
    val categoryPre2025: String? = null,
)
