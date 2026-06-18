package com.kmpabilities.business.nativeexamplepage

import com.kmpabilities.foundation.libabilities.registry.AbilityRegistry
import com.kmpabilities.foundation.libabilities.registry.acquire
import com.kmpabilities.foundation.logger.Logger
import com.kmpabilities.framework.abilityapi.data.DataAbility
import com.kmpabilities.framework.abilityapi.data.MediaData

/**
 * 跨平台业务逻辑层：原生页面共用的非 UI 部分。
 *
 * androidMain / iosMain 各自的原生 UI 都通过该 controller 取数据。
 * 这是"业务逻辑放 common、UI 各自原生"模式的一个最小示例。
 */
class NativePageController {

    /** 当前媒体；UI 端可订阅或主动 refresh 后读取。 */
    var current: MediaData? = null
        private set

    /** 从 DataAbility 加载一条数据，并更新 [current]。返回是否成功。 */
    suspend fun refresh(id: String): Boolean {
        Logger.d(TAG, "refresh(id=$id)")
        AbilityRegistry.acquire<DataAbility>()?.use { data ->
            current = data.loadData(id)
            return current != null
        }
        Logger.w(TAG, "DataAbility unavailable, refresh skipped")
        return false
    }

    private companion object {
        const val TAG = "NativePage"
    }
}
