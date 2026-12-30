package com.aashish.healthtrack.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: Int = 1,
    val heightCm: Float? = null,
    val dailyStepGoal: Int = 8000,
    val dailyCalorieGoal: Int = 2000,
    val bpReminderDay: Int = 1, // Sunday=1, Monday=2, ..., Saturday=7
    val bpReminderHour: Int = 9,
    val bpReminderMinute: Int = 0
)

@Entity(tableName = "medicines")
data class MedicineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val dosage: String,
    val hour: Int,
    val minute: Int,
    val mealTiming: String = "AFTER_BREAKFAST",
    val userType: String = "SELF",
    val isActive: Boolean = true
)

@Entity(
    tableName = "dose_logs",
    foreignKeys = [
        ForeignKey(
            entity = MedicineEntity::class,
            parentColumns = ["id"],
            childColumns = ["medicineId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["medicineId"])]
)
data class DoseLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val medicineId: Long,
    val scheduledAtMillis: Long,
    val actualTakenAtMillis: Long? = null,
    val status: String // "TAKEN" or "SKIPPED"
)

@Entity(tableName = "blood_sugar_logs")
data class BloodSugarEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val valueMgDl: Int,
    val context: String, // "FASTING", "POST_MEAL", "RANDOM"
    val recordedAtMillis: Long,
    val note: String = ""
)

@Entity(tableName = "blood_pressure_logs")
data class BloodPressureEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val systolic: Int,
    val diastolic: Int,
    val pulse: Int,
    val recordedAtMillis: Long,
    val note: String = ""
)

@Entity(tableName = "weight_logs")
data class WeightLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val weightKg: Float,
    val bmiSnapshot: Float,
    val recordedAtMillis: Long
)

@Entity(tableName = "calorie_logs")
data class CalorieLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mealType: String, // "BREAKFAST", "LUNCH", "DINNER", "SNACK"
    val foodName: String,
    val caloriesKcal: Int,
    val recordedAtMillis: Long
)

@Entity(tableName = "workout_sessions")
data class WorkoutSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val activityType: String, // "WALK" or "RUN"
    val startedAtMillis: Long,
    val endedAtMillis: Long,
    val durationSeconds: Long,
    val distanceMeters: Float,
    val avgPaceSecPerKm: Int? = null,
    val routePointsEncoded: String = ""
)
