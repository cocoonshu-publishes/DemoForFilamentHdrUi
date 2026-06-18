package com.kmpabilities.foundation.libabilities.exception

import kotlin.reflect.KClass

/**
 * 当 [com.kmpabilities.foundation.libabilities.registry.AbilityRegistry.requireAcquire]
 * 找不到对应能力实现时抛出。
 */
class NoSuchAbilityException(
    abilityClass: KClass<*>,
) : NoSuchElementException("No ability registered for ${abilityClass.simpleName ?: abilityClass}")

/**
 * 注册重复能力时抛出。
 */
class DuplicateAbilityException(
    abilityClass: KClass<*>,
) : IllegalStateException("Ability ${abilityClass.simpleName ?: abilityClass} has been registered already")
