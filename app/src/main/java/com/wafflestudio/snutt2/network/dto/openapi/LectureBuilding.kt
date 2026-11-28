// 이 파일은 서버 OpenAPI 스펙에서 생성되었습니다. 직접 수정하지 마세요.
// 재생성: ./gradlew :app:generateOpenApi

package com.wafflestudio.snutt2.network.dto.openapi

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class LectureBuilding(
    val id: String? = null,
    val buildingNumber: String,
    val buildingNameKor: String,
    val buildingNameEng: String,
    val locationInDMS: GeoCoordinate? = null,
    val locationInDecimal: GeoCoordinate? = null,
    val campus: LectureBuilding.Campus,
) {
    enum class Campus {
        GWANAK,
        YEONGEON,
        PYEONGCHANG,
    }
}
