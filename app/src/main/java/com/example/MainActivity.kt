package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.notifications.NourReminderScheduler
import com.example.ui.navigation.AppContent
import com.example.ui.theme.NourTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        NourReminderScheduler.ensureChannels(this)
        setContent {
            AppContent()
        }
    }
}
