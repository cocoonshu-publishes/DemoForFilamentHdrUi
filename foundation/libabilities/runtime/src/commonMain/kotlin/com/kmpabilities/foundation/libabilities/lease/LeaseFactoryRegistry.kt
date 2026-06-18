package com.kmpabilities.foundation.libabilities.lease

import com.kmpabilities.foundation.libabilities.Ability
import kotlin.reflect.KClass

/**
 * Lease 工厂的全局注册表。
 *
 * - Android 端不使用本注册表：[createLease] 直接通过 JVM [java.lang.reflect.Proxy] 动态生成 Lease。
 * - iOS / Native 端依赖本注册表：KSP processor 在编译期为每个 [Ability] 子接口生成一个 Lease 类
 *   及自注册函数，由用户在启动阶段统一调用（通常由 `shared:startApp()` 完成）。
 *
 * 直接由 KSP 生成的代码访问，业务代码无需关心。
 */
object LeaseFactoryRegistry {

    private val factories: MutableMap<KClass<*>, LeaseFactory<*>> = mutableMapOf()

    /** 由 KSP 生成的初始化代码调用。重复注册会覆盖。 */
    fun <T : Ability> register(abilityClass: KClass<T>, factory: LeaseFactory<T>) {
        factories[abilityClass] = factory
    }

    @Suppress("UNCHECKED_CAST")
    internal fun <T : Ability> lookup(abilityClass: KClass<T>): LeaseFactory<T>? =
        factories[abilityClass] as LeaseFactory<T>?

    /** 当前已注册的 Lease 工厂数量，供调试。 */
    val size: Int get() = factories.size
}

/**
 * Lease 工厂函数签名：把 (真身, 释放回调) 转成一个实现能力接口的 Lease 实例。
 */
typealias LeaseFactory<T> = (target: T, onRelease: () -> Unit) -> T
