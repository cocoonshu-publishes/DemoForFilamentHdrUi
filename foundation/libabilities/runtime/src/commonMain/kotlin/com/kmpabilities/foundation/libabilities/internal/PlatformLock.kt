package com.kmpabilities.foundation.libabilities.internal

/**
 * 跨平台轻量同步原语，仅用于 [com.kmpabilities.foundation.libabilities.registry.AbilityRegistry]
 * 内 register/snapshot 与 OneShotFlag 等极短临界区。
 *
 * - JVM/Android：actual 基于 [java.util.concurrent.locks.ReentrantLock]。
 * - iOS/Native：actual 基于 POSIX mutex 包装（kotlinx.atomicfu 不引入下的最简实现）。
 *
 * 注意：本类型不可用于持有协程挂起期间的同步；协程内请使用
 * [kotlinx.coroutines.sync.Mutex]。
 */
internal expect class PlatformLock() {
    fun lock()
    fun unlock()
}

internal inline fun <R> PlatformLock.withLock(block: () -> R): R {
    lock()
    try {
        return block()
    } finally {
        unlock()
    }
}
