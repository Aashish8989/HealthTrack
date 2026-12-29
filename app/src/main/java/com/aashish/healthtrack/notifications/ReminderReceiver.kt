package com.aashish.healthtrack.notifications

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.aashish.healthtrack.MainActivity
import com.aashish.healthtrack.R
import com.aashish.healthtrack.data.local.MedicineEntity
import java.util.Calendar

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        ReminderScheduler.createNotificationChannels(context)

        when (intent.action) {
            ReminderScheduler.ACTION_MEDICINE_REMINDER -> {
                val medId = intent.getLongExtra(ReminderScheduler.EXTRA_MED_ID, -1L)
                val name = intent.getStringExtra(ReminderScheduler.EXTRA_MED_NAME) ?: "Medicine"
                val dosage = intent.getStringExtra(ReminderScheduler.EXTRA_MED_DOSAGE) ?: ""
                val hour = intent.getIntExtra(ReminderScheduler.EXTRA_HOUR, 8)
                val minute = intent.getIntExtra(ReminderScheduler.EXTRA_MINUTE, 0)

                if (medId != -1L) {
                    postNotification(
                        context = context,
                        channelId = ReminderScheduler.CHANNEL_MEDS,
                        notificationId = (20000L + (medId % 50000L)).toInt(),
                        title = "Medicine Reminder: $name",
                        text = if (dosage.isNotBlank()) "Scheduled dose: $dosage" else "Time for your scheduled dose"
                    )
                    ReminderScheduler.scheduleMedicineReminder(
                        context,
                        MedicineEntity(
                            id = medId,
                            name = name,
                            dosage = dosage,
                            hour = hour,
                            minute = minute,
                            isActive = true
                        )
                    )
                }
            }

            ReminderScheduler.ACTION_BP_REMINDER -> {
                val day = intent.getIntExtra(ReminderScheduler.EXTRA_DAY, Calendar.SUNDAY)
                val hour = intent.getIntExtra(ReminderScheduler.EXTRA_HOUR, 9)
                val minute = intent.getIntExtra(ReminderScheduler.EXTRA_MINUTE, 0)

                postNotification(
                    context = context,
                    channelId = ReminderScheduler.CHANNEL_BP,
                    notificationId = 90001,
                    title = "Weekly Blood Pressure Check-in",
                    text = "Log today's blood pressure reading in HealthTrack."
                )
                ReminderScheduler.scheduleWeeklyBpReminder(context, day, hour, minute)
            }
        }
    }

    private fun postNotification(
        context: Context,
        channelId: String,
        notificationId: Int,
        title: String,
        text: String
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            notificationId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(text)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        context.getSystemService(NotificationManager::class.java)
            ?.notify(notificationId, notification)
    }
}
