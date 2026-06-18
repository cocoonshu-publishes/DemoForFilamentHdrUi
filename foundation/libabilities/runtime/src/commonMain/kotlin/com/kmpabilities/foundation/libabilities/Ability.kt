package com.kmpabilities.foundation.libabilities

/**
 * 所有能力的根接口。
 *
 * - 能力实现类通过实现自定义能力接口（必须继承自 [Ability]）暴露业务方法。
 * - [close] 默认空实现：调用方在能力本身上调用 close 不会产生副作用。
 *   实际"释放对该能力的一次引用"由运行时返回的 Lease 实例覆写——业务调用方
 *   通过 [com.kmpabilities.foundation.libabilities.registry.AbilityRegistry.acquire] 拿到的
 *   是 Lease 实例（仍然类型为目标能力接口），其 [close] 会通知 Registry 引用计数 -1。
 */
interface Ability : AutoCloseable {
    override fun close() {
        // 默认空实现；Lease 会覆写。
    }
}
