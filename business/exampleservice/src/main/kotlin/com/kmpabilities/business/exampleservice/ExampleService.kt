package com.kmpabilities.business.exampleservice

import android.app.Service
import android.content.Intent
import android.os.IBinder
import com.kmpabilities.foundation.libabilities.registry.AbilityRegistry
import com.kmpabilities.foundation.libabilities.registry.acquire
import com.kmpabilities.foundation.logger.Logger
import com.kmpabilities.framework.abilityapi.caching.CachingAbility
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Service 类业务模块示例。
 *
 * 演示一个 Android Service 在后台访问 [CachingAbility]：
 * 由 app 模块按需启动 / 绑定；onCreate 时 acquire 能力，onDestroy 时释放。
 *
 * 业务隔离：本模块仅依赖 :framework:abilityapi 与 :foundation:* —— 满足白名单约束。
 */
class ExampleService : Service() {

    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private var workJob: Job? = null
    private var cache: CachingAbility? = null

    override fun onCreate() {
        super.onCreate()
        Logger.i(TAG, "ExampleService onCreate")
        scope.launch {
            cache = AbilityRegistry.acquire<CachingAbility>()
            workJob = launch { doBackgroundWork() }
        }
    }

    private suspend fun doBackgroundWork() {
        cache?.put("hello", byteArrayOf(0x48, 0x49))
        val bytes = cache?.get("hello")
        Logger.d(TAG, "doBackgroundWork loaded ${bytes?.size ?: -1} bytes")
    }

    override fun onDestroy() {
        Logger.i(TAG, "ExampleService onDestroy")
        cache?.close()
        cache = null
        workJob?.cancel()
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private companion object {
        const val TAG = "ExampleService"
    }
}
