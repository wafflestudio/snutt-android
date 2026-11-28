package openapi

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class NamingTest {
    @Test
    fun `JSON 키를 그대로 프로퍼티명으로 쓴다`() {
        assertEquals("_id", Naming.propertyName("_id"))
        assertEquals("class_time_json", Naming.propertyName("class_time_json"))
        assertEquals("colorIndex", Naming.propertyName("colorIndex"))
        assertNotEquals(Naming.propertyName("hiddenDays"), Naming.propertyName("hidden_days"))
        assertThrows<IllegalArgumentException> { Naming.propertyName("display-name") }
    }

    @Test
    fun `enum 타입명은 PascalCase 다`() {
        assertEquals("Status", Naming.enumTypeName("status"))
        assertEquals("NodeType", Naming.enumTypeName("nodeType"))
        assertEquals("AuthProvider", Naming.enumTypeName("auth_provider"))
    }

    @Test
    fun `method 와 path 로 함수명을 만든다`() {
        assertEquals("get_v1_tables", Naming.operationName("get", "/v1/tables"))
        assertEquals(
            "post_v1_tables__timetableId_lecture__lectureId",
            Naming.operationName("post", "/v1/tables/{timetableId}/lecture/{lectureId}"),
        )
        assertEquals("patch_v1_friends__friendId_display___name", Naming.operationName("patch", "/v1/friends/{friendId}/display-name"))
        assertEquals("get_v1_course____books_official", Naming.operationName("get", "/v1/course_books/official"))
    }

    @Test
    fun `구분자가 다른 path 는 다른 함수명이 된다`() {
        val paths = listOf(
            "/v1/auth/login_apple",
            "/v1/auth/login/apple",
            "/v1/auth/login-apple",
            "/v1/auth/login/{apple}",
            "/v1/auth/loginapple",
            "/v1/a/{b}",
            "/v1/a-b",
            "/v1/a_b",
            "/v1/a/b",
        )
        val names = paths.map { Naming.operationName("post", it) }
        assertEquals(paths.size, names.toSet().size, names.toString())
    }

    @Test
    fun `구분자가 연속되는 path 는 거부한다`() {
        assertThrows<IllegalArgumentException> { Naming.operationName("get", "/v1/a_/b") }
        assertThrows<IllegalArgumentException> { Naming.operationName("get", "/v1/a/_b") }
        assertThrows<IllegalArgumentException> { Naming.operationName("get", "/v1/a--b") }
        assertThrows<IllegalArgumentException> { Naming.operationName("get", "/v1//a") }
        assertThrows<IllegalArgumentException> { Naming.operationName("get", "/v1/a/") }
        assertThrows<IllegalArgumentException> { Naming.operationName("get", "/v1/a{b}") }
    }

    @Test
    fun `예약어는 backtick 으로 감싼다`() {
        assertEquals("`object`", Naming.escape("object"))
        assertEquals("name", Naming.escape("name"))
        assertFalse(Naming.isValidEnumConstant("in"))
    }
}
