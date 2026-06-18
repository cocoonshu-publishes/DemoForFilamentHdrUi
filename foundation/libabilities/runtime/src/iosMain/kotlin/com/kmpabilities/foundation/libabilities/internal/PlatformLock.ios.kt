package com.kmpabilities.foundation.libabilities.internal

import kotlin.concurrent.AtomicInt

/**
 * iOS / Kotlin Native 端的轻量自旋锁实现。
 *
 * 仅用于注册阶段的短临界区与 OneShotFlag 等场景；这些场景竞争极低，
 * 自旋开销可忽略。如果未来出现高竞争需求，可替换为 pthread mutex 包装。
 *
 * 注意：本锁不是可重入的，避免在持锁状态下调用任何可能再次进入同一锁的代码。
 */
internal actual class PlatformLock actual constructor() {

    private val state = AtomicInt(0)

    actual fun lock() {
        while (!state.compareAndSet(0, 1)) {
            // spin
        }
    }

    actual fun unlock() {
        state.value = 0
    }
}
