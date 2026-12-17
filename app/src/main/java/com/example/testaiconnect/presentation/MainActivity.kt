package com.example.testaiconnect.presentation

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.testaiconnect.DI.networkModule
import com.example.testaiconnect.presentation.screen.MainScreen
import com.example.testaiconnect.presentation.viewmodels.BookingViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.compose.koinViewModel
import org.koin.core.context.startKoin

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        startKoin {
            androidContext(this@MainActivity)
            modules(networkModule)
        }

        enableEdgeToEdge()
        setContent {
            val viewModel: BookingViewModel = koinViewModel()
            MainScreen(viewModel)
        }
    }
}
