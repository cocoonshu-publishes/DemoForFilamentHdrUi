package com.kmpabilities.foundation.libabilities.registry

import com.kmpabilities.foundation.libabilities.Ability
import com.kmpabilities.foundation.libabilities.exception.DuplicateAbilityException
import com.kmpabilities.foundation.libabilities.exception.NoSuchAbilityException
import com.kmpabilities.foundation.libabilities.internal.PlatformLock
import com.kmpabilities.foundation.libabilities.internal.withLock
import com.kmpabilities.foundation.libabilities.lease.createLease
import com.kmpabilities.foundation.libabilities.lease.registerCleaner
import com.kmpabilities.foundation.libabilities.lifecycle.ShutdownStrategy
import com.kmpabilities.foundation.libabilities.lifecycle.StartupStrategy
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.reflect.KClass

/**
 * 能力实例注册中心 / 服务定位器。
 *
 * 职责：
 *  - 维护 [AbilityDescriptor] 注册表（描述符模式：注册不创建实例）。
 *  - 根据 [StartupStrategy] 决定实例创建时机。
 *  - 根据 [ShutdownStrategy] 决定实例销毁时机。
 *  - 通过引用计数 + GC Cleaner 兜底跟踪每个 acquire 的生命周期。
 *  - 返回 Lease 实例，业务侧拿到的类型就是能力接口本身。
 *
 * 业务侧主用 API 为顶层扩展函数 [acquire] / [requireAcquire]（带 reified 泛型）；
 * 这里的 [acquireByClass] / [requireAcquireByClass] 用 KClass 显式传入，主要供 KSP/反射/桥接使用。
 */
object AbilityRegistry {

    /** 注册阶段用的轻量锁；register() 是普通 fun，挂起 Mutex 不适用。 */
    private val registerLock = PlatformLock()
    private val entries: MutableMap<KClass<*>, Entry<*>> = mutableMapOf()

    /**
     * 后台调度器：用于运行 factory / onDispose、Startup/Shutdown 延时。
     * 使用 SupervisorJob 避免单个能力的失败拖垮其他能力。
     */
    internal val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** 注册一个能力描述符。重复注册同一能力会抛 [DuplicateAbilityException]。 */
    fun <T : Ability> register(descriptor: AbilityDescriptor<T>) {
        val abilityClass = descriptor.abilityClass
        val entry = Entry(descriptor)
        registerLock.withLock {
            if (entries.containsKey(abilityClass)) {
                throw DuplicateAbilityException(abilityClass)
            }
            entries[abilityClass] = entry
        }
        // 启动策略：DelayedAfterStart 在注册时即调度
        if (descriptor.startup is StartupStrategy.DelayedAfterStart) {
            entry.scheduleDelayedStart(descriptor.startup as StartupStrategy.DelayedAfterStart)
        }
    }

    /** 移除能力注册并立即销毁（如已创建实例）。主要用于测试与热替换。 */
    suspend fun unregister(abilityClass: KClass<out Ability>) {
        val entry = registerLock.withLock { entries.remove(abilityClass) }
        @Suppress("UNCHECKED_CAST")
        (entry as Entry<Ability>?)?.forceDispose()
    }

    /** 清空所有能力注册并销毁（主要供测试用）。 */
    suspend fun reset() {
        val snapshot = registerLock.withLock {
            val copy = entries.values.toList()
            entries.clear()
            copy
        }
        snapshot.forEach { entry ->
            @Suppress("UNCHECKED_CAST")
            (entry as Entry<Ability>).forceDispose()
        }
    }

    /**
     * 获取能力实例的 Lease：
     *  - 无此能力注册时返回 null。
     *  - 触发引用计数 +1；按需创建实例。
     *  - 返回值类型即为能力接口本身（运行时是 Lease 包装）。
     */
    suspend fun <T : Ability> acquireByClass(clazz: KClass<T>): T? {
        @Suppress("UNCHECKED_CAST")
        val entry = registerLock.withLock { entries[clazz] as Entry<T>? } ?: return null
        return entry.acquire()
    }

    /** [acquireByClass] 的非空版本；找不到对应能力时抛 [NoSuchAbilityException]。 */
    suspend fun <T : Ability> requireAcquireByClass(clazz: KClass<T>): T =
        acquireByClass(clazz) ?: throw NoSuchAbilityException(clazz)

    // ============================================================
    //                     内部实现：Entry
    // ============================================================

    private class Entry<T : Ability>(val descriptor: AbilityDescriptor<T>) {

        private val mutex = Mutex()
        private var instance: T? = null
        private var refCount: Int = 0
        private var pendingDispose: Job? = null
        private var pendingStart: Job? = null
        private var creating: CompletableDeferred<T>? = null

        suspend fun acquire(): T {
            val target = obtainInstance()
            mutex.withLock {
                refCount += 1
                pendingDispose?.cancel()
                pendingDispose = null
            }
            return wrapInLease(target)
        }

        private suspend fun obtainInstance(): T {
            val (existing, deferred, isOwner) = mutex.withLock {
                val cur = instance
                if (cur != null) {
                    Triple<T?, CompletableDeferred<T>?, Boolean>(cur, null, false)
                } else {
                    val ongoing = creating
                    if (ongoing != null) {
                        Triple<T?, CompletableDeferred<T>?, Boolean>(null, ongoing, false)
                    } else {
                        val d = CompletableDeferred<T>()
                        creating = d
                        Triple<T?, CompletableDeferred<T>?, Boolean>(null, d, true)
                    }
                }
            }
            existing?.let { return it }

            if (isOwner) {
                val d = deferred!!
                return try {
                    val created = descriptor.factory()
                    mutex.withLock {
                        instance = created
                        creating = null
                    }
                    d.complete(created)
                    created
                } catch (t: Throwable) {
                    mutex.withLock { creating = null }
                    d.completeExceptionally(t)
                    throw t
                }
            } else {
                return deferred!!.await()
            }
        }

        private fun wrapInLease(target: T): T {
            // 引用计数释放回调：close() 或 GC 任一触发即生效，保证 release 只跑一次
            val releaseFlag = OneShotFlag()
            val onRelease: () -> Unit = {
                if (releaseFlag.fire()) {
                    AbilityRegistry.scope.launch { releaseRef() }
                }
            }
            val lease = createLease(target, descriptor.abilityClass, onRelease)
            registerCleaner(lease, onRelease)
            return lease
        }

        private suspend fun releaseRef() {
            mutex.withLock {
                if (refCount > 0) refCount -= 1
                if (refCount != 0) return@withLock
                when (val s = descriptor.shutdown) {
                    is ShutdownStrategy.Resident -> Unit
                    is ShutdownStrategy.IdleTimeout -> {
                        pendingDispose?.cancel()
                        pendingDispose = AbilityRegistry.scope.launch {
                            delay(s.delay)
                            disposeIfIdle()
                        }
                    }
                }
            }
        }

        private suspend fun disposeIfIdle() {
            val toDispose = mutex.withLock {
                if (refCount == 0) {
                    val cur = instance
                    instance = null
                    pendingDispose = null
                    cur
                } else null
            }
            if (toDispose != null) {
                runCatching { descriptor.onDispose(toDispose) }
            }
        }

        suspend fun forceDispose() {
            val toDispose = mutex.withLock {
                refCount = 0
                pendingDispose?.cancel()
                pendingDispose = null
                pendingStart?.cancel()
                pendingStart = null
                val cur = instance
                instance = null
                cur
            }
            if (toDispose != null) {
                runCatching { descriptor.onDispose(toDispose) }
            }
        }

        fun scheduleDelayedStart(strategy: StartupStrategy.DelayedAfterStart) {
            pendingStart = AbilityRegistry.scope.launch {
                delay(strategy.delay)
                // 走一次创建路径但不增引用计数
                runCatching { obtainInstance() }
            }
        }
    }
}

/**
 * 一次性触发开关，跨平台轻量幂等保护。
 * 仅用于 Lease 释放回调："手动 close + GC Cleaner" 两路任一首发生效。
 *
 * 在 commonMain 中通过 PlatformLock 同步；竞争极少（一个 lease 实例顶多两路触发）。
 */
internal class OneShotFlag {
    private val lock = PlatformLock()
    private var fired = false
    fun fire(): Boolean = lock.withLock {
        if (fired) false else { fired = true; true }
    }
}

// ===== 顶层便利 API =====（业务侧主用）

/**
 * 获取能力实例（reified 泛型版本，业务主用）。
 *
 * 用法：
 * ```kotlin
 * val data: DataAbility? = AbilityRegistry.acquire<DataAbility>()
 * data?.loadData("123")
 * data?.close()
 * ```
 */
suspend inline fun <reified T : Ability> AbilityRegistry.acquire(): T? =
    acquireByClass(T::class)

/**
 * [acquire] 的非空版本，无对应能力实现时抛 [NoSuchAbilityException]。
 */
suspend inline fun <reified T : Ability> AbilityRegistry.requireAcquire(): T =
    requireAcquireByClass(T::class)
