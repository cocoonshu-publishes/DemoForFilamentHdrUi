package com.kmpabilities.business.composeexamplepage

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kmpabilities.foundation.libabilities.registry.AbilityRegistry
import com.kmpabilities.foundation.libabilities.registry.acquire
import com.kmpabilities.framework.abilityapi.data.DataAbility
import kotlinx.coroutines.launch
import org.jetbrains.compose.ui.tooling.preview.Preview

/**
 * Compose Multiplatform 共享页面示例：
 * 同一份 Composable 代码运行在 Android 与 iOS 上。
 *
 * 演示通过 [AbilityRegistry] 获取 [DataAbility] 并展示其数据。
 */
@Preview
@Composable
fun ComposeExamplePage(modifier: Modifier = Modifier) {
    var status by remember { mutableStateOf("Idle") }
    var lastTitle by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        status = "Acquiring DataAbility..."
        AbilityRegistry.acquire<DataAbility>()?.use { data ->
            val media = data.loadData("first-launch")
            status = "Source: ${data.sourceDescription}"
            lastTitle = media?.title
        } ?: run {
            status = "DataAbility not registered"
        }
    }

    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Compose Multiplatform Example Page", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(16.dp))
            Text(status)
            Spacer(Modifier.height(8.dp))
            Text(lastTitle ?: "(no media loaded yet)")
            Spacer(Modifier.height(24.dp))
            Button(onClick = {
                scope.launch {
                    AbilityRegistry.acquire<DataAbility>()?.use { data ->
                        val media = data.loadData("manual-${(0..9999).random()}")
                        lastTitle = media?.title ?: "(null)"
                    } ?: run { status = "DataAbility not registered" }
                }
            }) {
                Text("Reload Random Media")
            }
        }
    }
}
