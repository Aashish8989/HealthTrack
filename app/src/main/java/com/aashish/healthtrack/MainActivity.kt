package com.aashish.healthtrack

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.aashish.healthtrack.notifications.ReminderScheduler
import com.aashish.healthtrack.ui.navigation.HealthTrackApp
import com.aashish.healthtrack.ui.theme.HealthTrackTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ReminderScheduler.createNotificationChannels(this)
        enableEdgeToEdge()
        setContent {
            HealthTrackTheme {
                HealthTrackApp()
            }
        }
    }
}
