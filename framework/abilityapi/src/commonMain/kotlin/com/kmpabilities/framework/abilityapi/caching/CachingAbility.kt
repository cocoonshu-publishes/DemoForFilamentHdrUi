package com.kmpabilities.framework.abilityapi.caching

import com.kmpabilities.foundation.libabilities.Ability

/**
 * 媒体资源缓冲管理能力。
 */
interface CachingAbility : Ability {

    /** 把 [key] -> [bytes] 写入缓存。 */
    suspend fun put(key: String, bytes: ByteArray)

    /** 读取 [key] 对应的缓存；不存在返回 null。 */
    suspend fun get(key: String): ByteArray?

    /** 清空全部缓存。 */
    suspend fun clear()

    /** 当前缓存占用字节数（演示用）。 */
    val usedBytes: Long
}
