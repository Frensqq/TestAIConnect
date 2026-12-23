package com.example.testaiconnect.presentation

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.testaiconnect.presentation.screen.MainScreen
import com.example.testaiconnect.presentation.viewmodels.BookingViewModel
import org.koin.androidx.compose.koinViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        setContent {
            val viewModel: BookingViewModel = koinViewModel()
            MainScreen(viewModel)
        }
    }
}
