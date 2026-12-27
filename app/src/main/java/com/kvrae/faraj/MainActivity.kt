package com.kvrae.faraj

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.kvrae.faraj.capture.ProtectionService
import com.kvrae.faraj.ui.PrototypeScreen
import com.kvrae.faraj.ui.theme.FarajTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FarajTheme { PrototypeScreen() }
        }
    }

    override fun onResume() {
        super.onResume()
        // The user came back alone, so don't pull them here if they enable the service later.
        ProtectionService.returnToAppWhenEnabled = false
    }
}
