package com.kmpabilities.framework.cachingability

import com.kmpabilities.foundation.logger.Logger
import com.kmpabilities.framework.abilityapi.caching.CachingAbility
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * [CachingAbility] 的演示实现：纯内存 Map 缓存。
 *
 * 真实业务可在 androidMain / iosMain 用 OkHttp DiskCache / NSCache 等平台 API 加速。
 */
class CachingAbilityImpl : CachingAbility {

    private val mutex = Mutex()
    private val storage: MutableMap<String, ByteArray> = mutableMapOf()
    private var _usedBytes: Long = 0L

    override val usedBytes: Long get() = _usedBytes

    override suspend fun put(key: String, bytes: ByteArray) = mutex.withLock {
        val prev = storage.put(key, bytes)
        _usedBytes += bytes.size.toLong() - (prev?.size?.toLong() ?: 0L)
        Logger.d(TAG, "put(key=$key, size=${bytes.size}) usedBytes=$_usedBytes")
    }

    override suspend fun get(key: String): ByteArray? = mutex.withLock { storage[key] }

    override suspend fun clear() = mutex.withLock {
        storage.clear()
        _usedBytes = 0L
        Logger.d(TAG, "cache cleared")
    }

    private companion object {
        const val TAG = "CachingAbility"
    }
}
