package com.wafflestudio.snutt2.data.review

import java.util.concurrent.ConcurrentHashMap

/**
 * 같은 version 동안만 유효한 조회 결과 캐시. version 이 달라지면 다시 조회한다.
 * 실패(예외)는 저장하지 않으므로 다음 호출이 다시 시도한다.
 */
internal class VersionedCache<K : Any, V : Any> {
    private val entries = ConcurrentHashMap<K, Entry<V>>()

    suspend fun getOrFetch(key: K, version: Int, fetch: suspend () -> V): V {
        entries[key]?.takeIf { it.version == version }?.let { return it.value }
        return fetch().also { entries[key] = Entry(version, it) }
    }

    private class Entry<V>(val version: Int, val value: V)
}
