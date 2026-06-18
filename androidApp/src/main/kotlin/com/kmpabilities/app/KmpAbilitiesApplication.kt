package com.kmpabilities.app

import android.app.Application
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
 * 应用入口：唯一的"能力描述符注册中心"。
 *
 * - 这里只描述每个能力的工厂与生命周期策略，不创建任何能力实例。
 * - 实际实例化由 [AbilityRegistry] 在 acquire 时按 Startup/Shutdown 策略懒触发。
 */
class KmpAbilitiesApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        Logger.i(TAG, "Application onCreate, registering ability descriptors...")
        registerAbilities()
    }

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

    private companion object {
        const val TAG = "AbilitiesApp"
    }
}
