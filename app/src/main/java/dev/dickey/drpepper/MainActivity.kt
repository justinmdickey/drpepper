package dev.dickey.drpepper

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.dickey.drpepper.ui.AppRoot
import dev.dickey.drpepper.ui.UpdateBanner
import dev.dickey.drpepper.ui.PepperTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as PepperApp
        setContent {
            val vm: PepperViewModel = viewModel(factory = object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    PepperViewModel(app) as T
            })
            val settings by vm.appSettings.collectAsState()
            PepperTheme(mode = settings.themeMode, accentName = settings.accent) {
                UpdateBanner(app = app) {
                    AppRoot(app = app, vm = vm)
                }
            }
        }
    }
}