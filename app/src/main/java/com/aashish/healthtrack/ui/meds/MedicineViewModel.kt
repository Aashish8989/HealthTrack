package com.aashish.healthtrack.ui.meds

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aashish.healthtrack.data.local.DoseLogEntity
import com.aashish.healthtrack.data.local.MedicineEntity
import com.aashish.healthtrack.data.local.MedsDatabase
import com.aashish.healthtrack.notifications.ReminderScheduler
import com.aashish.healthtrack.ui.navigation.HealthFormatters
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MedicineWithTodayStatus(
    val medicine: MedicineEntity,
    val todayLog: DoseLogEntity?
)

class MedicineViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = MedsDatabase.getInstance(application).medsDao()
    private val todayRange = HealthFormatters.todayRangeMillis()

    val medicines: StateFlow<List<MedicineWithTodayStatus>> = combine(
        dao.observeActiveMedicines(),
        dao.observeDoseLogsForRange(todayRange.first, todayRange.second)
    ) { meds, logs ->
        val logsByMedId = logs.associateBy { it.medicineId }
        meds.map { med ->
            MedicineWithTodayStatus(
                medicine = med,
                todayLog = logsByMedId[med.id]
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun addMedicine(
        name: String,
        dosage: String,
        hour: Int,
        minute: Int,
        mealTiming: String,
        userType: String
    ) {
        viewModelScope.launch {
            val entity = MedicineEntity(
                name = name.trim(),
                dosage = dosage.trim(),
                hour = hour,
                minute = minute,
                mealTiming = mealTiming,
                userType = userType,
                isActive = true
            )
            val id = dao.insertMedicine(entity)
            ReminderScheduler.scheduleMedicineReminder(getApplication(), entity.copy(id = id))
        }
    }

    fun markDose(medicine: MedicineEntity, status: String) {
        viewModelScope.launch {
            val range = HealthFormatters.todayRangeMillis()
            val existing = dao.getDoseLogForMedicineInRange(medicine.id, range.first, range.second)
            val now = System.currentTimeMillis()
            val scheduledAt = HealthFormatters.todayAtMillis(medicine.hour, medicine.minute)
            val actualTakenAt = if (status == "TAKEN") now else null

            if (existing != null) {
                dao.updateDoseLog(
                    existing.copy(
                        status = status,
                        actualTakenAtMillis = actualTakenAt
                    )
                )
            } else {
                dao.insertDoseLog(
                    DoseLogEntity(
                        medicineId = medicine.id,
                        scheduledAtMillis = scheduledAt,
                        actualTakenAtMillis = actualTakenAt,
                        status = status
                    )
                )
            }
        }
    }

    fun deleteMedicine(id: Long) {
        viewModelScope.launch {
            ReminderScheduler.cancelMedicineReminder(getApplication(), id)
            dao.deleteMedicineById(id)
        }
    }
}
