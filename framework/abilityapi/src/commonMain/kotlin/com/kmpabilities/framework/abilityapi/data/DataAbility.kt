package com.kmpabilities.framework.abilityapi.data

import com.kmpabilities.foundation.libabilities.Ability

/**
 * 媒体数据管理能力。
 *
 * 演示用接口：负责从数据源加载媒体元信息。
 */
interface DataAbility : Ability {

    /**
     * 根据 id 加载媒体数据。
     *
     * @return [MediaData] 表示加载到的媒体元信息；不存在时返回 null。
     */
    suspend fun loadData(id: String): MediaData?

    /** 当前数据源连接状态描述（演示用）。 */
    val sourceDescription: String

    companion object {
        /** 单次加载默认超时（毫秒）。 */
        const val DEFAULT_TIMEOUT_MS: Long = 5_000L
    }
}
