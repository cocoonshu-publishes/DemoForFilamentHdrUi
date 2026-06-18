package com.kmpabilities.shared

import com.kmpabilities.foundation.libabilities.lifecycle.ShutdownStrategy
import com.kmpabilities.foundation.libabilities.lifecycle.StartupStrategy
import com.kmpabilities.foundation.libabilities.registry.AbilityDescriptor
import com.kmpabilities.foundation.libabilities.registry.AbilityRegistry
import com.kmpabilities.foundation.logger.Logger
import com.kmpabilities.framework.abilityapi.caching.CachingAbility
import com.kmpabilities.framework.abilityapi.data.DataAbility
import com.kmpabilities.framework.abilityapi.decoding.DecodingAbility
import com.kmpabilities.framework.cachingability.CachingAbilityImpl
import com.kmpabilities.framework.dataability.DataAbilityImpl
import com.kmpabilities.framework.decodingability.DecodingAbilityImpl
import kotlin.time.Duration.Companion.seconds

/**
 * iOS 端启动入口：由 iosApp 在应用启动早期调用一次。
 *
 * 职责：
 *  1. 调用 KSP 生成的 `initGeneratedLeases()` 把 iOS 端的 Lease 工厂表填充就绪
 *     （Android 端不需要，走 JVM Proxy）。
 *  2. 注册所有能力描述符——只描述、不创建实例。
 *
 * Android 端 Application 已经做同样的能力注册，不必调用本函数。
 */
fun startApp() {
    Logger.i("SharedStart", "shared startApp() begin")
    initIosLeases()
    registerAbilities()
    Logger.i("SharedStart", "shared startApp() done")
}

/**
 * 调用 KSP 生成的 Lease 自注册函数。
 *
 * 该函数体由各平台 actual 提供：
 *  - iosMain  : 调用 generated package 下的 initGeneratedLeases()
 *  - androidMain: no-op（Android 不依赖 LeaseFactoryRegistry）
 */
internal expect fun initIosLeases()

private fun registerAbilities() {
    AbilityRegistry.register(
        AbilityDescriptor(
            abilityClass = DataAbility::class,
            factory = { DataAbilityImpl() },
            startup = StartupStrategy.DelayedAfterStart(5.seconds),
            shutdown = ShutdownStrategy.IdleTimeout(60.seconds),
        ),
    )
    AbilityRegistry.register(
        AbilityDescriptor(
            abilityClass = CachingAbility::class,
            factory = { CachingAbilityImpl() },
            startup = StartupStrategy.OnDemand,
            shutdown = ShutdownStrategy.Resident,
        ),
    )
    AbilityRegistry.register(
        AbilityDescriptor(
            abilityClass = DecodingAbility::class,
            factory = { DecodingAbilityImpl() },
            startup = StartupStrategy.OnDemand,
            shutdown = ShutdownStrategy.IdleTimeout(30.seconds),
        ),
    )
}
