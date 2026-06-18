package com.kmpabilities.foundation.libabilities.registry

import com.kmpabilities.foundation.libabilities.Ability
import com.kmpabilities.foundation.libabilities.lifecycle.ShutdownStrategy
import com.kmpabilities.foundation.libabilities.lifecycle.StartupStrategy
import kotlin.reflect.KClass
import kotlin.time.Duration.Companion.seconds

/**
 * 能力的注册描述符——只描述"怎么造、何时造、何时关"，注册阶段不会创建实例。
 *
 * @param T 能力接口类型，必须继承 [Ability]。
 * @param abilityClass 能力接口的 KClass，用于在 Registry 中索引。
 * @param factory 实例工厂；首次 acquire 或 [StartupStrategy.DelayedAfterStart] 触发时调用。
 * @param onDispose 实例销毁回调；引用计数归零并触发关闭后调用，释放资源。
 * @param startup 启动策略，见 [StartupStrategy]。
 * @param shutdown 关闭策略，见 [ShutdownStrategy]。
 */
class AbilityDescriptor<T : Ability>(
    val abilityClass: KClass<T>,
    val factory: suspend () -> T,
    val onDispose: suspend (T) -> Unit = {},
    val startup: StartupStrategy = StartupStrategy.OnDemand,
    val shutdown: ShutdownStrategy = ShutdownStrategy.IdleTimeout(30.seconds),
)
