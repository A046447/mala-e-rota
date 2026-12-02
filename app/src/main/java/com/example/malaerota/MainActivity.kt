package com.example.malaerota

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.example.malaerota.ui.theme.MalaERotaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MalaERotaTheme {
                TripListScreen()
            }
        }
    }
}

