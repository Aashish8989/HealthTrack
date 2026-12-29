package com.aashish.healthtrack.ui.history

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aashish.healthtrack.data.local.FitnessDatabase
import com.aashish.healthtrack.data.local.MedsDatabase
import com.aashish.healthtrack.data.local.TrackDatabase
import com.aashish.healthtrack.data.local.VitalsDatabase
import com.aashish.healthtrack.ui.navigation.HealthFormatters
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale

enum class HistoryCategory(val label: String) {
    ALL("All"),
    MEDS("Meds"),
    SUGAR("Sugar"),
    BP("BP"),
    WEIGHT("Weight"),
    CALORIES("Calories"),
    WORKOUTS("Workouts")
}

data class HistoryRecord(
    val key: String,
    val rawId: Long,
    val category: HistoryCategory,
    val title: String,
    val subtitle: String,
    val timestampMillis: Long
)

class HistoryViewModel(application: Application) : AndroidViewModel(application) {
    private val medsDao = MedsDatabase.getInstance(application).medsDao()
    private val vitalsDao = VitalsDatabase.getInstance(application).vitalsDao()
    private val fitnessDao = FitnessDatabase.getInstance(application).fitnessDao()
    private val trackDao = TrackDatabase.getInstance(application).trackDao()

    private val medsRecords = combine(
        medsDao.observeAllMedicines(),
        medsDao.observeAllDoseLogs()
    ) { meds, logs ->
        val medMap = meds.associateBy { it.id }
        logs.map { log ->
            val med = medMap[log.medicineId]
            val medName = med?.name ?: "Medicine #${log.medicineId}"
            val ts = log.actualTakenAtMillis ?: log.scheduledAtMillis
            HistoryRecord(
                key = "med_${log.id}",
                rawId = log.id,
                category = HistoryCategory.MEDS,
                title = "$medName • ${log.status}",
                subtitle = med?.dosage ?: "",
                timestampMillis = ts
            )
        }
    }

    private val vitalsRecords = combine(
        vitalsDao.observeBloodSugarLogs(),
        vitalsDao.observeBloodPressureLogs()
    ) { sugars, bps ->
        val sugarItems = sugars.map {
            HistoryRecord(
                key = "sugar_${it.id}",
                rawId = it.id,
                category = HistoryCategory.SUGAR,
                title = "${it.valueMgDl} mg/dL • ${HealthFormatters.sugarContextLabel(it.context)}",
                subtitle = it.note,
                timestampMillis = it.recordedAtMillis
            )
        }
        val bpItems = bps.map {
            HistoryRecord(
                key = "bp_${it.id}",
                rawId = it.id,
                category = HistoryCategory.BP,
                title = "${it.systolic}/${it.diastolic} mmHg • Pulse ${it.pulse} bpm",
                subtitle = it.note,
                timestampMillis = it.recordedAtMillis
            )
        }
        sugarItems + bpItems
    }

    private val fitnessRecords = combine(
        fitnessDao.observeWeightLogs(),
        fitnessDao.observeAllCalorieLogs()
    ) { weights, calories ->
        val weightItems = weights.map {
            HistoryRecord(
                key = "weight_${it.id}",
                rawId = it.id,
                category = HistoryCategory.WEIGHT,
                title = String.format(Locale.getDefault(), "%.1f kg • BMI %.1f", it.weightKg, it.bmiSnapshot),
                subtitle = "Weight & BMI",
                timestampMillis = it.recordedAtMillis
            )
        }
        val calorieItems = calories.map {
            HistoryRecord(
                key = "cal_${it.id}",
                rawId = it.id,
                category = HistoryCategory.CALORIES,
                title = "${it.foodName} • ${it.caloriesKcal} kcal",
                subtitle = HealthFormatters.mealTypeLabel(it.mealType),
                timestampMillis = it.recordedAtMillis
            )
        }
        weightItems + calorieItems
    }

    private val workoutRecords = trackDao.observeWorkoutSessions().let { flow ->
        combine(flow) { array ->
            array[0].map { session ->
                val type = if (session.activityType == "RUN") "Run" else "Walk"
                val km = String.format(Locale.getDefault(), "%.2f km", session.distanceMeters / 1000f)
                val mins = session.durationSeconds / 60
                val secs = session.durationSeconds % 60
                HistoryRecord(
                    key = "track_${session.id}",
                    rawId = session.id,
                    category = HistoryCategory.WORKOUTS,
                    title = "$type • $km",
                    subtitle = String.format(Locale.getDefault(), "Duration %02d:%02d", mins, secs),
                    timestampMillis = session.startedAtMillis
                )
            }
        }
    }

    val allRecords: StateFlow<List<HistoryRecord>> = combine(
        medsRecords,
        vitalsRecords,
        fitnessRecords,
        workoutRecords
    ) { meds, vitals, fitness, workouts ->
        (meds + vitals + fitness + workouts).sortedByDescending { it.timestampMillis }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun deleteRecord(record: HistoryRecord) {
        viewModelScope.launch {
            when (record.category) {
                HistoryCategory.MEDS -> medsDao.deleteDoseLogById(record.rawId)
                HistoryCategory.SUGAR -> vitalsDao.deleteBloodSugarById(record.rawId)
                HistoryCategory.BP -> vitalsDao.deleteBloodPressureById(record.rawId)
                HistoryCategory.WEIGHT -> fitnessDao.deleteWeightLogById(record.rawId)
                HistoryCategory.CALORIES -> fitnessDao.deleteCalorieLogById(record.rawId)
                HistoryCategory.WORKOUTS -> trackDao.deleteWorkoutSessionById(record.rawId)
                HistoryCategory.ALL -> Unit
            }
        }
    }
}
