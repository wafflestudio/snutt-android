package com.wafflestudio.snutt2.data.review

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.io.IOException
import kotlin.test.assertFailsWith

class VersionedCacheTest {

    private lateinit var cache: VersionedCache<String, String>
    private var fetchCount = 0

    @Before
    fun setup() {
        cache = VersionedCache()
        fetchCount = 0
    }

    private suspend fun fetch(key: String, version: Int): String = cache.getOrFetch(key, version) {
        fetchCount++
        "$key@$version#$fetchCount"
    }

    @Test
    fun `같은 키를 같은 version 에 다시 찾으면 조회하지 않고 받아 둔 값을 준다`() = runTest {
        fetch(key = "RECENT", version = 0)

        assertEquals("RECENT@0#1", fetch(key = "RECENT", version = 0))
    }

    @Test
    fun `version 이 바뀌면 다시 조회한다`() = runTest {
        fetch(key = "RECENT", version = 0)

        assertEquals("RECENT@1#2", fetch(key = "RECENT", version = 1))
    }

    @Test
    fun `키가 다르면 따로 조회한다`() = runTest {
        fetch(key = "RECENT", version = 0)

        assertEquals("RECOMMENDED@0#2", fetch(key = "RECOMMENDED", version = 0))
    }

    @Test
    fun `다른 키를 조회해도 받아 둔 값은 남아 있다`() = runTest {
        fetch(key = "RECENT", version = 0)
        fetch(key = "RECOMMENDED", version = 0)

        assertEquals("RECENT@0#1", fetch(key = "RECENT", version = 0))
    }

    @Test
    fun `조회가 실패하면 그 실패를 던진다`() = runTest {
        assertFailsWith<IOException> { cache.getOrFetch("RECENT", version = 0) { throw IOException("timeout") } }
    }

    @Test
    fun `실패는 저장하지 않아 다음에 다시 조회한다`() = runTest {
        runCatching { cache.getOrFetch("RECENT", version = 0) { throw IOException("timeout") } }

        assertEquals("RECENT@0#1", fetch(key = "RECENT", version = 0))
    }
}
