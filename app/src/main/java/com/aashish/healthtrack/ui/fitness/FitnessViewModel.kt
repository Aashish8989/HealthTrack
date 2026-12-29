package com.aashish.healthtrack.ui.fitness

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aashish.healthtrack.data.local.CalorieLogEntity
import com.aashish.healthtrack.data.local.FitnessDatabase
import com.aashish.healthtrack.data.local.ProfileDatabase
import com.aashish.healthtrack.data.local.UserProfileEntity
import com.aashish.healthtrack.data.local.WeightLogEntity
import com.aashish.healthtrack.ui.navigation.HealthFormatters
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class FitnessViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = FitnessDatabase.getInstance(application).fitnessDao()
    private val profileDao = ProfileDatabase.getInstance(application).profileDao()
    private val todayRange = HealthFormatters.todayRangeMillis()

    val userProfile: StateFlow<UserProfileEntity> = profileDao.observeUserProfile()
        .map { it ?: UserProfileEntity() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = UserProfileEntity()
        )

    val weightLogs: StateFlow<List<WeightLogEntity>> = dao.observeWeightLogs()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val todayCalorieLogs: StateFlow<List<CalorieLogEntity>> =
        dao.observeCalorieLogsForRange(todayRange.first, todayRange.second)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList()
            )

    val todayCaloriesTotal: StateFlow<Int> =
        dao.observeCaloriesTotalForRange(todayRange.first, todayRange.second)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = 0
            )

    fun saveProfileGoals(heightCm: Float, dailyCalorieGoal: Int, dailyStepGoal: Int) {
        viewModelScope.launch {
            val current = profileDao.getUserProfile() ?: UserProfileEntity()
            profileDao.upsertUserProfile(
                current.copy(
                    heightCm = heightCm,
                    dailyCalorieGoal = dailyCalorieGoal,
                    dailyStepGoal = dailyStepGoal
                )
            )
        }
    }

    fun addWeightLog(weightKg: Float) {
        viewModelScope.launch {
            val profile = profileDao.getUserProfile() ?: return@launch
            val heightCm = profile.heightCm ?: return@launch
            if (heightCm <= 0f) return@launch
            val heightM = heightCm / 100f
            val bmi = weightKg / (heightM * heightM)
            dao.insertWeightLog(
                WeightLogEntity(
                    weightKg = weightKg,
                    bmiSnapshot = bmi,
                    recordedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun deleteWeightLog(id: Long) {
        viewModelScope.launch {
            dao.deleteWeightLogById(id)
        }
    }

    fun addCalorieLog(mealType: String, foodName: String, caloriesKcal: Int) {
        viewModelScope.launch {
            dao.insertCalorieLog(
                CalorieLogEntity(
                    mealType = mealType,
                    foodName = foodName.trim(),
                    caloriesKcal = caloriesKcal,
                    recordedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun deleteCalorieLog(id: Long) {
        viewModelScope.launch {
            dao.deleteCalorieLogById(id)
        }
    }
}
