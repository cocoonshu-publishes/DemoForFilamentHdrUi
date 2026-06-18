package com.kmpabilities.foundation.libabilities.lease

import com.kmpabilities.foundation.libabilities.Ability
import kotlin.reflect.KClass

/**
 * 平台相关的 Lease 创建入口。
 *
 * - Android：基于 [java.lang.reflect.Proxy] 动态生成代理，能力作者零代码。
 * - iOS / Native：调用 KSP 编译期生成的 LeaseFactoryTable，按 [abilityClass] 查表构造。
 *
 * Lease 实例：
 *  - 类型与 [abilityClass] 相同（实现该能力接口）。
 *  - 业务方法通过委托转发到 [target]。
 *  - [Ability.close] 被覆写为调用 [onRelease]，由 Registry 进行引用计数 -1。
 *
 * @param target 真身实例，方法调用最终落到它身上。
 * @param abilityClass 能力接口的 KClass。
 * @param onRelease close 或 GC 兜底触发时的释放回调；保证只会被调用一次。
 */
internal expect fun <T : Ability> createLease(
    target: T,
    abilityClass: KClass<T>,
    onRelease: () -> Unit,
): T

/**
 * 注册 GC Cleaner：当 [holder] 被 GC 时，触发 [releaser]。
 *
 * 用于"业务方忘了 close" 的兜底——Lease 被回收时自动释放引用计数。
 * 与显式 [createLease] 中的 onRelease 互斥幂等。
 *
 * @param holder 被监视的对象（通常是 Lease 实例本身）。
 * @param releaser GC 触发时的回调；实现内部需保证幂等。
 */
internal expect fun registerCleaner(holder: Any, releaser: () -> Unit)
