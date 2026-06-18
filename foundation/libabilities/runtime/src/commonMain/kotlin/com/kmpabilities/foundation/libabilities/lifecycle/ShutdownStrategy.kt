package com.kmpabilities.foundation.libabilities.lifecycle

import kotlin.time.Duration

/**
 * 能力实例的关闭时机策略。
 */
sealed interface ShutdownStrategy {
    /** 一旦创建即常驻，不自动关闭。 */
    data object Resident : ShutdownStrategy

    /**
     * 引用计数归零后延迟 [delay] 关闭。
     *
     * 在延迟窗口内若被再次 acquire，则取消关闭任务，复用现有实例。
     */
    data class IdleTimeout(val delay: Duration) : ShutdownStrategy
}
