package com.digivice.retro

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.digivice.retro.testing.TestHooks
import com.digivice.retro.ui.DigiviceScreen

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val hooks = TestHooks.fromIntent(intent)
        val viewModel: DigiviceViewModel by viewModels {
            DigiviceViewModel.factory(applicationContext, hooks)
        }
        setContent {
            val ui by viewModel.ui.collectAsState()
            // 全 App 只用 A/B/C，吞掉系統返回鍵。
            BackHandler(enabled = true) { }
            DigiviceScreen(
                ui = ui,
                onKey = viewModel::onKey,
                onPressed = viewModel::onPressed,
            )
        }
    }
}
