package com.example.decibelmeter

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.decibelmeter.ui.DecibelMeterScreen
import com.example.decibelmeter.ui.theme.DecibelMeterTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DecibelMeterTheme {
                DecibelMeterScreen()
            }
        }
    }
}
