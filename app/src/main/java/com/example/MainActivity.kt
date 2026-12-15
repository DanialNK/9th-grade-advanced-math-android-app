package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppDatabase
import com.example.data.HistoryRepository
import com.example.data.SettingsRepository
import com.example.ui.MainViewModel
import com.example.ui.RiaziNohomApp
import com.example.ui.theme.RiaziNohomTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.BLACK),
            navigationBarStyle = SystemBarStyle.dark(Color.BLACK),
        )
        val database = AppDatabase.getInstance(applicationContext)
        val repository = HistoryRepository(database.historyDao())
        val settingsRepository = SettingsRepository(applicationContext)

        setContent {
            RiaziNohomTheme {
                val vm: MainViewModel = viewModel(
                    factory = MainViewModel.Factory(repository, settingsRepository)
                )
                RiaziNohomApp(viewModel = vm)
            }
        }
    }
}
