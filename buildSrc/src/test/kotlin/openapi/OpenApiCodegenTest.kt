package openapi

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class OpenApiCodegenTest {
    private val config = OpenApiCodegen.Config(
        dtoPackage = "test.dto",
        apiPackage = "test.api",
        apiInterfaceName = "TestApi",
        excludedPathPrefixes = emptyList(),
        opaqueSchemas = emptySet(),
        regenerateCommand = "regenerate",
    )

    /** `GET /v1/items` 가 [schemas] 의 첫 스키마를 반환하는 스펙. */
    private fun spec(schemas: Map<String, Any?>): Map<String, Any?> = mapOf(
        "paths" to mapOf(
            "/v1/items" to mapOf(
                "get" to mapOf(
                    "responses" to mapOf(
                        "200" to mapOf(
                            "content" to mapOf(
                                "application/json" to mapOf(
                                    "schema" to mapOf("\$ref" to "#/components/schemas/${schemas.keys.first()}"),
                                ),
                            ),
                        ),
                    ),
                ),
            ),
        ),
        "components" to mapOf("schemas" to schemas),
    )

    private fun objectSchema(vararg properties: Pair<String, Any?>): Map<String, Any?> = mapOf(
        "type" to "object",
        "required" to properties.map { it.first },
        "properties" to mapOf(*properties),
    )

    private fun stringEnum(vararg values: String): Map<String, Any?> = mapOf("type" to "string", "enum" to values.toList())

    private fun ref(name: String): Map<String, Any?> = mapOf("\$ref" to "#/components/schemas/$name")

    private fun generate(schemas: Map<String, Any?>): Map<String, String> =
        OpenApiCodegen(spec(schemas), config).generate().associate { it.fileName to it.content }

    @Test
    fun `생성 enum 에 UNKNOWN 상수를 추가한다`() {
        val files = generate(mapOf("ItemDto" to objectSchema("status" to stringEnum("BASIC", "DOWNLOADED"))))

        val dto = files.getValue("ItemDto.kt")
        val constants = Regex("""enum class Status \{(.*?)\n    }""", RegexOption.DOT_MATCHES_ALL).find(dto)!!.groupValues[1]
            .lines().map { it.trim() }.filter { it.endsWith(",") }
        assertEquals(listOf("BASIC,", "DOWNLOADED,", "UNKNOWN,"), constants)
    }

    @Test
    fun `모든 생성 enum 에 UNKNOWN fallback adapter 를 등록한다`() {
        val files = generate(
            mapOf(
                "ItemDto" to objectSchema(
                    "status" to stringEnum("BASIC"),
                    "child" to ref("ChildDto"),
                ),
                "ChildDto" to objectSchema(
                    "types" to mapOf("type" to "array", "items" to stringEnum("NORMAL")),
                ),
            ),
        )

        val adapters = files.getValue("GeneratedEnumAdapters.kt")
        assertTrue("package test.dto" in adapters)
        assertTrue("fun Moshi.Builder.addGeneratedEnumAdapters(): Moshi.Builder = this" in adapters)
        val registered = Regex("""\.addUnknownFallback\((\S+)::class\.java, (\S+)\)""").findAll(adapters)
            .map { it.groupValues[1] to it.groupValues[2] }.toList()
        assertEquals(
            listOf(
                "ChildDto.Types" to "ChildDto.Types.UNKNOWN",
                "ItemDto.Status" to "ItemDto.Status.UNKNOWN",
            ),
            registered,
        )
        assertTrue("EnumJsonAdapter.create(type).withUnknownFallback(unknown).nullSafe()" in adapters)
    }

    @Test
    fun `생성 enum 이 없으면 아무것도 등록하지 않는다`() {
        val files = generate(mapOf("ItemDto" to objectSchema("name" to mapOf("type" to "string"))))

        val adapters = files.getValue("GeneratedEnumAdapters.kt")
        assertTrue("fun Moshi.Builder.addGeneratedEnumAdapters(): Moshi.Builder = this" in adapters)
        assertFalse("addUnknownFallback" in adapters)
        assertFalse("EnumJsonAdapter" in adapters)
    }

    @Test
    fun `스펙의 enum 에 UNKNOWN 값이 있으면 생성을 실패시킨다`() {
        val e = assertThrows<OpenApiCodegenException> {
            generate(mapOf("ItemDto" to objectSchema("status" to stringEnum("BASIC", "UNKNOWN"))))
        }
        assertTrue("UNKNOWN" in e.message!!)
    }

    @Test
    fun `스키마 이름이 enum adapter 파일과 겹치면 생성을 실패시킨다`() {
        assertThrows<OpenApiCodegenException> {
            generate(mapOf("GeneratedEnumAdapters" to objectSchema("name" to mapOf("type" to "string"))))
        }
    }

    @Test
    fun `3_1 의 nullable 타입 배열은 nullable 타입이 된다`() {
        val dto = generate(
            mapOf(
                "ItemDto" to objectSchema(
                    "name" to mapOf("type" to listOf("string", "null")),
                    "count" to mapOf("type" to listOf("integer", "null"), "format" to "int64"),
                    "ids" to mapOf("type" to listOf("array", "null"), "items" to mapOf("type" to "integer")),
                    "title" to mapOf("type" to "string"),
                ),
            ),
        ).getValue("ItemDto.kt")

        assertTrue("val name: String?," in dto, dto)
        assertTrue("val count: Long?," in dto, dto)
        assertTrue("val ids: List<Int>?," in dto, dto)
        assertTrue("val title: String," in dto, dto)
    }

    @Test
    fun `null 이 아닌 타입이 여러 개인 타입 배열은 생성을 실패시킨다`() {
        assertThrows<OpenApiCodegenException> {
            generate(mapOf("ItemDto" to objectSchema("value" to mapOf("type" to listOf("string", "integer")))))
        }
    }

    @Test
    fun `nullable 타입 배열의 optional query parameter 는 물음표를 한 번만 붙인다`() {
        val spec = mapOf(
            "paths" to mapOf(
                "/v1/items" to mapOf(
                    "get" to mapOf(
                        "parameters" to listOf(
                            mapOf("name" to "cursor", "in" to "query", "schema" to mapOf("type" to listOf("string", "null"))),
                            mapOf("name" to "page", "in" to "query", "required" to true, "schema" to mapOf("type" to listOf("integer", "null"))),
                        ),
                        "responses" to mapOf("200" to mapOf("description" to "ok")),
                    ),
                ),
            ),
            "components" to mapOf("schemas" to emptyMap<String, Any?>()),
        )
        val api = OpenApiCodegen(spec, config).generate().single { it.fileName == "TestApi.kt" }.content

        assertTrue("@Query(\"cursor\") cursor: String? = null," in api, api)
        assertTrue("@Query(\"page\") page: Int?," in api, api)
    }

    /** [parameters] 를 받는 `GET /v1/items`, `GET /v1/others` 가 있는 스펙의 생성 인터페이스. */
    private fun generateApi(vararg parameters: Pair<String, List<Map<String, Any?>>>): String {
        val spec = mapOf(
            "paths" to parameters.associate { (path, params) ->
                path to mapOf("get" to mapOf("parameters" to params, "responses" to mapOf("200" to mapOf("description" to "ok"))))
            },
            "components" to mapOf("schemas" to emptyMap<String, Any?>()),
        )
        return OpenApiCodegen(spec, config).generate().single { it.fileName == "TestApi.kt" }.content
    }

    private fun sortParam(vararg values: String) =
        mapOf("name" to "sort", "in" to "query", "schema" to mapOf("type" to "string", "enum" to values.toList()))

    @Test
    fun `string enum parameter 는 값을 toString 으로 보내는 nested enum 이 된다`() {
        val api = generateApi("/v1/items" to listOf(sortParam("latest", "recommended")))

        assertTrue("@Query(\"sort\") sort: Sort? = null," in api, api)
        assertTrue("enum class Sort(private val value: String) {" in api, api)
        assertTrue("LATEST(\"latest\")," in api, api)
        assertTrue("RECOMMENDED(\"recommended\")," in api, api)
        assertTrue("override fun toString(): String = value" in api, api)
        assertFalse("UNKNOWN" in api, api)
    }

    @Test
    fun `같은 이름 같은 값의 parameter enum 은 하나를 함께 쓴다`() {
        val api = generateApi("/v1/items" to listOf(sortParam("latest")), "/v1/others" to listOf(sortParam("latest")))

        assertEquals(1, Regex("enum class Sort").findAll(api).count(), api)
    }

    @Test
    fun `같은 이름 다른 값의 parameter enum 은 생성을 실패시킨다`() {
        assertThrows<OpenApiCodegenException> {
            generateApi("/v1/items" to listOf(sortParam("latest")), "/v1/others" to listOf(sortParam("LATEST", "RECOMMENDED")))
        }
    }

    @Test
    fun `includedPathPrefixes 가 있으면 그 prefix 의 path 만 생성한다`() {
        fun op(schema: String) = mapOf(
            "get" to mapOf(
                "responses" to mapOf(
                    "200" to mapOf("content" to mapOf("application/json" to mapOf("schema" to ref(schema)))),
                ),
            ),
        )
        val spec = mapOf(
            "paths" to mapOf("/v1/ev/items" to op("EvItemDto"), "/v1/tables" to op("TableDto")),
            "components" to mapOf(
                "schemas" to mapOf(
                    "EvItemDto" to objectSchema("id" to mapOf("type" to "integer")),
                    "TableDto" to objectSchema("id" to mapOf("type" to "integer")),
                ),
            ),
        )
        val files = OpenApiCodegen(spec, config.copy(includedPathPrefixes = listOf("/v1/ev/"))).generate().associate { it.fileName to it.content }

        assertTrue("EvItemDto.kt" in files)
        assertFalse("TableDto.kt" in files)
        val api = files.getValue("TestApi.kt")
        assertTrue("get_v1_ev_items" in api, api)
        assertFalse("get_v1_tables" in api, api)
    }
}
