package com.aashish.healthtrack.ui.vitals

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aashish.healthtrack.data.local.BloodPressureEntity
import com.aashish.healthtrack.data.local.BloodSugarEntity
import com.aashish.healthtrack.data.local.ProfileDatabase
import com.aashish.healthtrack.data.local.UserProfileEntity
import com.aashish.healthtrack.data.local.VitalsDatabase
import com.aashish.healthtrack.notifications.ReminderScheduler
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class VitalsViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = VitalsDatabase.getInstance(application).vitalsDao()
    private val profileDao = ProfileDatabase.getInstance(application).profileDao()

    val bloodSugarLogs: StateFlow<List<BloodSugarEntity>> = dao.observeBloodSugarLogs()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val bloodPressureLogs: StateFlow<List<BloodPressureEntity>> = dao.observeBloodPressureLogs()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val userProfile: StateFlow<UserProfileEntity> = profileDao.observeUserProfile()
        .map { it ?: UserProfileEntity() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = UserProfileEntity()
        )

    fun addBloodSugar(valueMgDl: Int, context: String, note: String) {
        viewModelScope.launch {
            dao.insertBloodSugar(
                BloodSugarEntity(
                    valueMgDl = valueMgDl,
                    context = context,
                    recordedAtMillis = System.currentTimeMillis(),
                    note = note.trim()
                )
            )
        }
    }

    fun deleteBloodSugar(id: Long) {
        viewModelScope.launch {
            dao.deleteBloodSugarById(id)
        }
    }

    fun addBloodPressure(systolic: Int, diastolic: Int, pulse: Int, note: String) {
        viewModelScope.launch {
            dao.insertBloodPressure(
                BloodPressureEntity(
                    systolic = systolic,
                    diastolic = diastolic,
                    pulse = pulse,
                    recordedAtMillis = System.currentTimeMillis(),
                    note = note.trim()
                )
            )
        }
    }

    fun deleteBloodPressure(id: Long) {
        viewModelScope.launch {
            dao.deleteBloodPressureById(id)
        }
    }

    fun updateBpReminder(day: Int, hour: Int, minute: Int) {
        viewModelScope.launch {
            val current = profileDao.getUserProfile() ?: UserProfileEntity()
            profileDao.upsertUserProfile(
                current.copy(
                    bpReminderDay = day,
                    bpReminderHour = hour,
                    bpReminderMinute = minute
                )
            )
            ReminderScheduler.scheduleWeeklyBpReminder(getApplication(), day, hour, minute)
        }
    }
}
