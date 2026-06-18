package com.kmpabilities.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.kmpabilities.business.composeexamplepage.ComposeExampleActivity
import com.kmpabilities.business.exampleservice.ExampleService
import com.kmpabilities.business.filamentgallerypage.FilamentGalleryActivity
import com.kmpabilities.business.nativeexamplepage.NativeExampleActivity

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { HomeScreen() }
    }
}

@Composable
private fun HomeScreen() {
    val ctx = LocalContext.current
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("KMP Abilities Demo", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(32.dp))

            Button(onClick = { ctx.startActivity(Intent(ctx, ComposeExampleActivity::class.java)) }) {
                Text("Open Compose Example Page")
            }
            Spacer(Modifier.height(12.dp))

            Button(onClick = { ctx.startActivity(Intent(ctx, NativeExampleActivity::class.java)) }) {
                Text("Open Native Example Page")
            }
            Spacer(Modifier.height(12.dp))

            Button(onClick = { ctx.startActivity(Intent(ctx, FilamentGalleryActivity::class.java)) }) {
                Text("Open Filament Gallery Page")
            }
            Spacer(Modifier.height(12.dp))

            Button(onClick = { ctx.startService(Intent(ctx, ExampleService::class.java)) }) {
                Text("Start Example Service")
            }
        }
    }
}
