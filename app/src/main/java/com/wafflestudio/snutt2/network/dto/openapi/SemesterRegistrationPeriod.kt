// 이 파일은 서버 OpenAPI 스펙에서 생성되었습니다. 직접 수정하지 마세요.
// 재생성: ./gradlew :app:generateOpenApi

package com.wafflestudio.snutt2.network.dto.openapi

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class SemesterRegistrationPeriod(
    val id: String? = null,
    val year: Int,
    /** 허용 값: 1, 2, 3, 4 */
    val semester: Int,
    val registrationPeriods: List<RegistrationDate>,
)
