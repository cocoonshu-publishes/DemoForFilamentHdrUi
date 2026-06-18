package com.kmpabilities.foundation.libabilities.lifecycle

import kotlin.time.Duration

/**
 * 能力实例的创建时机策略。
 */
sealed interface StartupStrategy {
    /** 首次 acquire 时才创建实例（懒加载）。 */
    data object OnDemand : StartupStrategy

    /** 进程启动后延迟 [delay] 创建实例。 */
    data class DelayedAfterStart(val delay: Duration) : StartupStrategy
}
