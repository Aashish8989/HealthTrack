package com.aashish.healthtrack.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.aashish.healthtrack.data.local.MedsDatabase
import com.aashish.healthtrack.data.local.ProfileDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val medsDao = MedsDatabase.getInstance(context).medsDao()
                medsDao.getActiveMedicinesList().forEach { medicine ->
                    ReminderScheduler.scheduleMedicineReminder(context, medicine)
                }
                val profile = ProfileDatabase.getInstance(context).profileDao().getUserProfile()
                if (profile != null) {
                    ReminderScheduler.scheduleWeeklyBpReminder(
                        context,
                        profile.bpReminderDay,
                        profile.bpReminderHour,
                        profile.bpReminderMinute
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
