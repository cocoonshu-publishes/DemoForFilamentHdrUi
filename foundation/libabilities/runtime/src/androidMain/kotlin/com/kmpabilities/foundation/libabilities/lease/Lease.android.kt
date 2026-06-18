package com.kmpabilities.foundation.libabilities.lease

import com.kmpabilities.foundation.libabilities.Ability
import java.lang.ref.PhantomReference
import java.lang.ref.Reference
import java.lang.ref.ReferenceQueue
import java.lang.reflect.InvocationHandler
import java.lang.reflect.Method
import java.lang.reflect.Proxy
import java.util.concurrent.ConcurrentHashMap
import kotlin.reflect.KClass

/**
 * Android / JVM 端 Lease 创建实现：
 * 用 [java.lang.reflect.Proxy] 动态生成一个实现了 [abilityClass] 的代理对象。
 *
 * - 业务方法（除 [Ability.close]）直接转发给 [target]。
 * - [Ability.close] 拦截为调用 [onRelease]，通知 Registry 引用计数 -1。
 * - 同时为 lease 注册 [PhantomReference]，被 GC 时也触发 [onRelease]（兜底）。
 */
@Suppress("UNCHECKED_CAST")
internal actual fun <T : Ability> createLease(
    target: T,
    abilityClass: KClass<T>,
    onRelease: () -> Unit,
): T {
    val cls = abilityClass.java
    val classLoader = cls.classLoader ?: ClassLoader.getSystemClassLoader()
    val proxy = Proxy.newProxyInstance(
        classLoader,
        arrayOf(cls),
        LeaseInvocationHandler(target, onRelease),
    )
    return proxy as T
}

internal actual fun registerCleaner(holder: Any, releaser: () -> Unit) {
    PhantomCleaner.register(holder, releaser)
}

private class LeaseInvocationHandler(
    private val target: Any,
    private val onRelease: () -> Unit,
) : InvocationHandler {
    override fun invoke(proxy: Any, method: Method, args: Array<out Any?>?): Any? {
        return when {
            method.name == "close" && (method.parameterCount == 0) -> {
                onRelease()
                null
            }
            else -> {
                val invokeArgs: Array<Any?> = args?.let { it as Array<Any?> } ?: arrayOf()
                try {
                    method.invoke(target, *invokeArgs)
                } catch (e: java.lang.reflect.InvocationTargetException) {
                    throw e.targetException
                }
            }
        }
    }
}

/**
 * 单例 GC 守护：用一个后台守护线程消费 [ReferenceQueue]，触发每个 holder 的 releaser。
 *
 * 兼容 minSdk 24（不用 Java 9+ [java.lang.ref.Cleaner]）。
 */
private object PhantomCleaner {

    private val queue = ReferenceQueue<Any>()
    private val refs: MutableMap<PhantomReference<Any>, () -> Unit> = ConcurrentHashMap()

    init {
        val t = Thread({
            while (true) {
                try {
                    val ref = queue.remove() as? PhantomReference<*>
                    if (ref != null) {
                        @Suppress("UNCHECKED_CAST")
                        val releaser = refs.remove(ref as PhantomReference<Any>)
                        try {
                            releaser?.invoke()
                        } catch (t: Throwable) {
                            // 兜底释放阶段不让异常杀死守护线程
                        }
                        ref.clear()
                    }
                } catch (_: InterruptedException) {
                    return@Thread
                }
            }
        }, "AbilityLease-Cleaner")
        t.isDaemon = true
        t.start()
    }

    fun register(holder: Any, releaser: () -> Unit) {
        val ref = PhantomReference(holder, queue)
        refs[ref] = releaser
    }
}
