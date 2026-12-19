package com.wafflestudio.snutt2.data.mapper

import com.wafflestudio.snutt2.di.ApplicationModule
import com.wafflestudio.snutt2.domain.model.BuiltInTheme
import com.wafflestudio.snutt2.domain.model.CustomTheme
import com.wafflestudio.snutt2.domain.model.ThemeColor
import com.wafflestudio.snutt2.network.dto.openapi.ColorSet
import com.wafflestudio.snutt2.network.dto.openapi.TimetableThemeDto
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ThemeMapperTest {

    private val adapter = ApplicationModule.provideMoshi().adapter(TimetableThemeDto::class.java)

    private fun theme(isCustom: Boolean, status: String, theme: Int = 0) = adapter.fromJson(
        """
            {"id":"t1","userId":"u1","theme":$theme,"name":"내 테마",
             "colors":[{"bg":"#1BD0C8","fg":"#FFFFFF"}],
             "isDefault":false,"isCustom":$isCustom,"status":"$status"}
        """.trimIndent(),
    )!!.toTableTheme()

    @Test
    fun `커스텀 테마를 도메인으로 바꾼다`() {
        val custom = theme(isCustom = true, status = "DOWNLOADED") as CustomTheme

        assertEquals("t1", custom.id)
        assertEquals("내 테마", custom.name)
        assertTrue(custom.isFromMarket)
        assertEquals(listOf(ThemeColor(foreground = 0xFFFFFFFF.toInt(), background = 0xFF1BD0C8.toInt())), custom.getColors())
    }

    @Test
    fun `모르는 status 는 마켓 테마가 아니다`() {
        assertFalse((theme(isCustom = true, status = "ARCHIVED") as CustomTheme).isFromMarket)
        assertFalse((theme(isCustom = true, status = "PRIVATE") as CustomTheme).isFromMarket)
    }

    @Test
    fun `기본 테마는 theme 코드로 바꾼다`() {
        assertEquals(BuiltInTheme.fromCode(3), theme(isCustom = false, status = "BASIC", theme = 3))
    }

    @Test
    fun `요청 색은 6자리 hex 로 보낸다`() {
        assertEquals(
            ColorSet(fg = "#FFFFFF", bg = "#1BD0C8"),
            ThemeColor(foreground = 0xFFFFFFFF.toInt(), background = 0xFF1BD0C8.toInt()).toColorSet(),
        )
    }
}
