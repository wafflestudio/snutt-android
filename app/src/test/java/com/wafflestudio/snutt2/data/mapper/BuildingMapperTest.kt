package com.wafflestudio.snutt2.data.mapper

import com.wafflestudio.snutt2.di.ApplicationModule
import com.wafflestudio.snutt2.domain.model.Building
import com.wafflestudio.snutt2.domain.model.Campus
import com.wafflestudio.snutt2.domain.model.GeoCoordinate
import com.wafflestudio.snutt2.network.dto.openapi.ListResponseLectureBuilding
import org.junit.Test
import kotlin.test.assertEquals

/** `GET /v1/buildings` 응답 → 도메인 [Building]. 지도에 표시할 수 없는 강의동은 제외한다. */
class BuildingMapperTest {

    private val adapter = ApplicationModule.provideMoshi().adapter(ListResponseLectureBuilding::class.java)

    @Test
    fun `좌표가 없거나 캠퍼스를 모르는 강의동은 제외한다`() {
        val json = """
            {"content":[
              {"buildingNumber":"301","buildingNameKor":"제1공학관","buildingNameEng":"Eng 1",
               "locationInDMS":{"latitude":37.45,"longitude":126.95},
               "locationInDecimal":{"latitude":1.0,"longitude":2.0},"campus":"GWANAK"},
              {"buildingNumber":"302","buildingNameKor":"제2공학관","buildingNameEng":"Eng 2",
               "locationInDecimal":{"latitude":1.0,"longitude":2.0},"campus":"GWANAK"},
              {"buildingNumber":"900","buildingNameKor":"새 캠퍼스","buildingNameEng":"New",
               "locationInDMS":{"latitude":1.0,"longitude":2.0},"campus":"SIHEUNG"}
            ],"totalCount":3}
        """.trimIndent()

        val buildings = adapter.fromJson(json)!!.content.toDomain()

        assertEquals(
            listOf(
                Building(
                    campus = Campus.GWANAK,
                    buildingNumber = "301",
                    buildingNameKor = "제1공학관",
                    buildingNameEng = "Eng 1",
                    coordinate = GeoCoordinate(latitude = 37.45, longitude = 126.95),
                ),
            ),
            buildings,
        )
    }

    @Test
    fun `모두 제외되면 빈 목록이다`() {
        val json = """
            {"content":[
              {"buildingNumber":"302","buildingNameKor":"a","buildingNameEng":"b","campus":"GWANAK"}
            ],"totalCount":1}
        """.trimIndent()

        assertEquals(emptyList(), adapter.fromJson(json)!!.content.toDomain())
    }
}
