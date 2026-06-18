package com.kmpabilities.shared

import com.kmpabilities.foundation.libabilities.generated.initGeneratedLeases

/**
 * 调用 KSP 生成的 [initGeneratedLeases]，把所有 XxxLease 工厂注册到 LeaseFactoryRegistry。
 *
 * 编译期由 `:foundation:libabilities:ksp` 处理 `:framework:abilityapi` 中的 Ability 子接口
 * 生成 `com.kmpabilities.foundation.libabilities.generated.initGeneratedLeases()`。
 *
 * 若 KSP 尚未跑过或没有 Ability 子接口被发现，编译期就会报错——这是预期行为，强制用户配置 KSP。
 */
internal actual fun initIosLeases() {
    initGeneratedLeases()
}
