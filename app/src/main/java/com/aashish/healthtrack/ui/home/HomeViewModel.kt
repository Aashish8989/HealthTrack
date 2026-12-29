package com.aashish.healthtrack.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aashish.healthtrack.data.healthconnect.HealthConnectAvailability
import com.aashish.healthtrack.data.healthconnect.HealthConnectManager
import com.aashish.healthtrack.data.local.BloodPressureEntity
import com.aashish.healthtrack.data.local.BloodSugarEntity
import com.aashish.healthtrack.data.local.FitnessDatabase
import com.aashish.healthtrack.data.local.MedsDatabase
import com.aashish.healthtrack.data.local.ProfileDatabase
import com.aashish.healthtrack.data.local.UserProfileEntity
import com.aashish.healthtrack.data.local.VitalsDatabase
import com.aashish.healthtrack.data.local.WeightLogEntity
import com.aashish.healthtrack.ui.navigation.HealthFormatters
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private data class HealthConnectState(
    val availability: HealthConnectAvailability = HealthConnectAvailability.AVAILABLE,
    val hasStepsPermission: Boolean = false,
    val stepsToday: Long? = null,
    val isSyncing: Boolean = false
)

data class HomeUiState(
    val dosesTakenToday: Int = 0,
    val totalActiveMeds: Int = 0,
    val latestBloodSugar: BloodSugarEntity? = null,
    val latestBloodPressure: BloodPressureEntity? = null,
    val latestWeight: WeightLogEntity? = null,
    val todayCalories: Int = 0,
    val dailyCalorieGoal: Int = 2000,
    val dailyStepGoal: Int = 8000,
    val bpReminderDay: Int = 1,
    val bpReminderHour: Int = 9,
    val bpReminderMinute: Int = 0,
    val healthConnectAvailability: HealthConnectAvailability = HealthConnectAvailability.AVAILABLE,
    val hasStepsPermission: Boolean = false,
    val stepsToday: Long? = null,
    val isSyncingSteps: Boolean = false
)

class HomeViewModel(application: Application) : AndroidViewModel(application) {
    private val profileDao = ProfileDatabase.getInstance(application).profileDao()
    private val medsDao = MedsDatabase.getInstance(application).medsDao()
    private val vitalsDao = VitalsDatabase.getInstance(application).vitalsDao()
    private val fitnessDao = FitnessDatabase.getInstance(application).fitnessDao()
    private val todayRange = HealthFormatters.todayRangeMillis()
    private val healthConnectState = MutableStateFlow(HealthConnectState())

    init {
        refreshHealthConnectSteps()
    }

    fun refreshHealthConnectSteps() {
        viewModelScope.launch {
            val context = getApplication<Application>()
            val availability = HealthConnectManager.checkAvailability(context)
            if (availability != HealthConnectAvailability.AVAILABLE) {
                healthConnectState.value = HealthConnectState(
                    availability = availability,
                    hasStepsPermission = false,
                    stepsToday = null,
                    isSyncing = false
                )
                return@launch
            }

            healthConnectState.value = healthConnectState.value.copy(
                availability = availability,
                isSyncing = true
            )
            val hasPerm = HealthConnectManager.hasStepsPermission(context)
            val steps = if (hasPerm) HealthConnectManager.readTodaySteps(context) else null
            healthConnectState.value = HealthConnectState(
                availability = availability,
                hasStepsPermission = hasPerm,
                stepsToday = steps,
                isSyncing = false
            )
        }
    }

    private val vitalsFlow = combine(
        vitalsDao.observeLatestBloodSugar(),
        vitalsDao.observeLatestBloodPressure(),
        fitnessDao.observeLatestWeight()
    ) { sugar, bp, weight ->
        Triple(sugar, bp, weight)
    }

    private val medsFlow = combine(
        medsDao.observeActiveMedicines(),
        medsDao.observeDoseLogsForRange(todayRange.first, todayRange.second)
    ) { meds, logs ->
        val activeIds = meds.map { it.id }.toSet()
        val takenCount = logs.count { it.medicineId in activeIds && it.status == "TAKEN" }
        takenCount to meds.size
    }

    val uiState: StateFlow<HomeUiState> = combine(
        profileDao.observeUserProfile(),
        medsFlow,
        vitalsFlow,
        fitnessDao.observeCaloriesTotalForRange(todayRange.first, todayRange.second),
        healthConnectState
    ) { profileOrNull, medsPair, vitals, todayCalories, hc ->
        val profile = profileOrNull ?: UserProfileEntity()
        HomeUiState(
            dosesTakenToday = medsPair.first,
            totalActiveMeds = medsPair.second,
            latestBloodSugar = vitals.first,
            latestBloodPressure = vitals.second,
            latestWeight = vitals.third,
            todayCalories = todayCalories,
            dailyCalorieGoal = profile.dailyCalorieGoal,
            dailyStepGoal = profile.dailyStepGoal,
            bpReminderDay = profile.bpReminderDay,
            bpReminderHour = profile.bpReminderHour,
            bpReminderMinute = profile.bpReminderMinute,
            healthConnectAvailability = hc.availability,
            hasStepsPermission = hc.hasStepsPermission,
            stepsToday = hc.stepsToday,
            isSyncingSteps = hc.isSyncing
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState()
    )
}
