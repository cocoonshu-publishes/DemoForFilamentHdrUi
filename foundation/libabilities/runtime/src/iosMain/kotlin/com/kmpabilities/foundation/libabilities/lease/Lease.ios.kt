package com.kmpabilities.foundation.libabilities.lease

import com.kmpabilities.foundation.libabilities.Ability
import kotlin.reflect.KClass

/**
 * iOS / Kotlin Native 端 Lease 创建实现：
 *
 * Kotlin Native 没有 [java.lang.reflect.Proxy] 那样的运行时动态代理，
 * 所以由 `:foundation:libabilities:ksp` 在编译期为每个继承 [Ability] 的接口生成：
 *  - `XxxLease` 类（实现接口、`by` 委托业务方法、覆写 close 调用 onRelease）
 *  - `private val cleaner = kotlin.native.ref.createCleaner(onRelease) { it.invoke() }`
 *    字段，把 GC 兜底直接挂在 Lease 对象自身上（Lease 被 GC 时自动 release）
 *  - 自注册到 [LeaseFactoryRegistry] 的初始化函数
 *
 * 业务侧应在启动时调用生成的 `initGeneratedLeases()`（通常由 `shared:startApp()` 完成），
 * 保证表已就绪。
 *
 * 若调用本函数时表中没有对应工厂，抛 [IllegalStateException]，提示能力作者执行 KSP 生成。
 */
internal actual fun <T : Ability> createLease(
    target: T,
    abilityClass: KClass<T>,
    onRelease: () -> Unit,
): T {
    val factory = LeaseFactoryRegistry.lookup(abilityClass)
        ?: error(
            "Lease factory not found for ${abilityClass.simpleName ?: abilityClass}. " +
                "Did you forget to call the generated initGeneratedLeases() at startup, or to apply " +
                "ksp(:foundation:libabilities:ksp) on the module declaring this ability interface?",
        )
    return factory.invoke(target, onRelease)
}

/**
 * iOS 端 no-op：GC 兜底由 KSP 生成的 Lease 类内部的 cleaner 字段直接承担。
 *
 * `kotlin.native.ref.createCleaner` 必须以"挂在某个持久对象的字段"形式存在才能正常追踪 GC，
 * 所以不能在这里基于任意 [holder] 注册外挂式的 cleaner。
 * 详见 [createLease] 的文档说明。
 */
internal actual fun registerCleaner(holder: Any, releaser: () -> Unit) {
    // no-op on iOS / Kotlin Native
}
