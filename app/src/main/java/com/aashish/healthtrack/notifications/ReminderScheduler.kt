package com.aashish.healthtrack.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.aashish.healthtrack.data.local.MedicineEntity
import java.util.Calendar

object ReminderScheduler {
    const val CHANNEL_MEDS = "meds_reminders"
    const val CHANNEL_BP = "bp_reminders"

    const val ACTION_MEDICINE_REMINDER = "com.aashish.healthtrack.ACTION_MEDICINE_REMINDER"
    const val ACTION_BP_REMINDER = "com.aashish.healthtrack.ACTION_BP_REMINDER"

    const val EXTRA_MED_ID = "extra_med_id"
    const val EXTRA_MED_NAME = "extra_med_name"
    const val EXTRA_MED_DOSAGE = "extra_med_dosage"
    const val EXTRA_HOUR = "extra_hour"
    const val EXTRA_MINUTE = "extra_minute"
    const val EXTRA_DAY = "extra_day"

    private const val BP_REQUEST_CODE = 90001

    fun createNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        val medsChannel = NotificationChannel(
            CHANNEL_MEDS,
            "Medicine Reminders",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Daily reminders for scheduled medicines"
        }

        val bpChannel = NotificationChannel(
            CHANNEL_BP,
            "Weekly Blood Pressure Reminders",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Weekly check-in reminders to log blood pressure"
        }

        manager.createNotificationChannel(medsChannel)
        manager.createNotificationChannel(bpChannel)
    }

    fun scheduleMedicineReminder(context: Context, medicine: MedicineEntity) {
        if (!medicine.isActive) return
        createNotificationChannels(context)

        val triggerAt = nextDailyTriggerMillis(medicine.hour, medicine.minute)
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_MEDICINE_REMINDER
            putExtra(EXTRA_MED_ID, medicine.id)
            putExtra(EXTRA_MED_NAME, medicine.name)
            putExtra(EXTRA_MED_DOSAGE, medicine.dosage)
            putExtra(EXTRA_HOUR, medicine.hour)
            putExtra(EXTRA_MINUTE, medicine.minute)
        }
        val requestCode = medicineRequestCode(medicine.id)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleAlarm(context, triggerAt, pendingIntent)
    }

    fun cancelMedicineReminder(context: Context, medicineId: Long) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_MEDICINE_REMINDER
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            medicineRequestCode(medicineId),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    fun scheduleWeeklyBpReminder(context: Context, dayOfWeek: Int, hour: Int, minute: Int) {
        createNotificationChannels(context)

        val triggerAt = nextWeeklyTriggerMillis(dayOfWeek, hour, minute)
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_BP_REMINDER
            putExtra(EXTRA_DAY, dayOfWeek)
            putExtra(EXTRA_HOUR, hour)
            putExtra(EXTRA_MINUTE, minute)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            BP_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleAlarm(context, triggerAt, pendingIntent)
    }

    private fun scheduleAlarm(context: Context, triggerAtMillis: Long, pendingIntent: PendingIntent) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
        if (canExact) {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    private fun medicineRequestCode(medicineId: Long): Int = (10000L + (medicineId % 50000L)).toInt()

    private fun nextDailyTriggerMillis(hour: Int, minute: Int): Long {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (!target.after(now)) {
            target.add(Calendar.DAY_OF_YEAR, 1)
        }
        return target.timeInMillis
    }

    private fun nextWeeklyTriggerMillis(dayOfWeek: Int, hour: Int, minute: Int): Long {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_WEEK, dayOfWeek.coerceIn(Calendar.SUNDAY, Calendar.SATURDAY))
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (!target.after(now)) {
            target.add(Calendar.WEEK_OF_YEAR, 1)
        }
        return target.timeInMillis
    }
}
