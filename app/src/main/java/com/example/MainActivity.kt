package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.ui.ParkPinApp
import com.example.ui.ParkPinViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: ParkPinViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ParkPinApp(viewModel = viewModel)
        }
    }
}
