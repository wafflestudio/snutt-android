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
}
