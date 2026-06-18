package com.kmpabilities.framework.dataability

import com.kmpabilities.foundation.logger.Logger
import com.kmpabilities.framework.abilityapi.data.DataAbility
import com.kmpabilities.framework.abilityapi.data.MediaData
import kotlinx.coroutines.delay

/**
 * [DataAbility] 的通用实现（演示用）。
 *
 * 真实业务中可注入 OkHttp / Ktor / NSURLSession 等；这里仅返回内存里 mock 数据，
 * 以便整体脚手架在不引入网络依赖的前提下跑通。
 *
 * 平台特化点通过 [platformSourceName] (expect/actual) 暴露，演示三源码集协作。
 */
class DataAbilityImpl : DataAbility {

    override val sourceDescription: String
        get() = "MockDataSource@${platformSourceName()}"

    override suspend fun loadData(id: String): MediaData? {
        Logger.d(TAG, "loadData(id=$id) on ${platformSourceName()}")
        delay(20)
        if (id.isBlank()) return null
        return MediaData(
            id = id,
            title = "Mock Media #$id",
            durationMs = 60_000L,
            sourceUri = "mock://media/$id",
        )
    }

    private companion object {
        const val TAG = "DataAbility"
    }
}

/**
 * 平台特化的数据源标识；由 androidMain / iosMain 提供 actual。
 *
 * 仅作示例：让能力实现展示完整的三源码集结构。
 */
internal expect fun platformSourceName(): String
