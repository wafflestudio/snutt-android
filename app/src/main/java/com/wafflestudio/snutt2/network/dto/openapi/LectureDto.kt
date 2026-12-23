// 이 파일은 서버 OpenAPI 스펙에서 생성되었습니다. 직접 수정하지 마세요.
// 재생성: ./gradlew :app:generateOpenApi

package com.wafflestudio.snutt2.network.dto.openapi

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class LectureDto(
    val _id: String? = null,
    val academic_year: String? = null,
    val category: String? = null,
    val class_time_json: List<ClassPlaceAndTimeLegacyDto>,
    val classification: String? = null,
    val credit: Long,
    val department: String? = null,
    val instructor: String? = null,
    val lecture_number: String,
    val quota: Int? = null,
    val freshmanQuota: Int? = null,
    val remark: String? = null,
    /** 허용 값: 1, 2, 3, 4 */
    val semester: Int,
    val year: Int,
    val course_number: String,
    val course_title: String,
    val registrationCount: Int,
    val wasFull: Boolean,
    val snuttEvLecture: SnuttEvLectureSummaryDto? = null,
    val categoryPre2025: String? = null,
)
