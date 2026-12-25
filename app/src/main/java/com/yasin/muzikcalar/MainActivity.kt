package com.yasin.muzikcalar

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.lifecycleScope
import com.yasin.muzikcalar.player.SleepTimer
import com.yasin.muzikcalar.ui.AppTheme
import com.yasin.muzikcalar.ui.MainScreen
import com.yasin.muzikcalar.ui.MainViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            AppTheme {
                MainScreen(viewModel = viewModel)
            }
        }
        lifecycleScope.launch {
            SleepTimer.finished.collect {
                finishAndRemoveTask()
            }
        }
    }

    override fun onStart() {
        super.onStart()
        // Uygulama her öne geldiğinde klasörlere eklenen ya da silinen dosyaları yakala.
        viewModel.rescanAll()
    }
}
