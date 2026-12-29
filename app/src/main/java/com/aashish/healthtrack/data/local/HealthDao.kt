package com.aashish.healthtrack.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {
    @Query("SELECT * FROM user_profile WHERE id = 1")
    fun observeUserProfile(): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profile WHERE id = 1")
    suspend fun getUserProfile(): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUserProfile(profile: UserProfileEntity)
}

@Dao
interface MedsDao {
    @Query("SELECT * FROM medicines WHERE isActive = 1 ORDER BY hour ASC, minute ASC")
    fun observeActiveMedicines(): Flow<List<MedicineEntity>>

    @Query("SELECT * FROM medicines ORDER BY hour ASC, minute ASC")
    fun observeAllMedicines(): Flow<List<MedicineEntity>>

    @Query("SELECT * FROM medicines WHERE isActive = 1")
    suspend fun getActiveMedicinesList(): List<MedicineEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMedicine(medicine: MedicineEntity): Long

    @Query("DELETE FROM medicines WHERE id = :id")
    suspend fun deleteMedicineById(id: Long)

    @Query(
        "SELECT * FROM dose_logs " +
            "WHERE scheduledAtMillis >= :startMillis AND scheduledAtMillis < :endMillis " +
            "ORDER BY scheduledAtMillis DESC"
    )
    fun observeDoseLogsForRange(startMillis: Long, endMillis: Long): Flow<List<DoseLogEntity>>

    @Query("SELECT * FROM dose_logs ORDER BY scheduledAtMillis DESC")
    fun observeAllDoseLogs(): Flow<List<DoseLogEntity>>

    @Query(
        "SELECT * FROM dose_logs " +
            "WHERE medicineId = :medicineId AND scheduledAtMillis >= :startMillis AND scheduledAtMillis < :endMillis " +
            "LIMIT 1"
    )
    suspend fun getDoseLogForMedicineInRange(
        medicineId: Long,
        startMillis: Long,
        endMillis: Long
    ): DoseLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDoseLog(log: DoseLogEntity)

    @Update
    suspend fun updateDoseLog(log: DoseLogEntity)

    @Query("DELETE FROM dose_logs WHERE id = :id")
    suspend fun deleteDoseLogById(id: Long)
}

@Dao
interface VitalsDao {
    @Query("SELECT * FROM blood_sugar_logs ORDER BY recordedAtMillis DESC")
    fun observeBloodSugarLogs(): Flow<List<BloodSugarEntity>>

    @Query("SELECT * FROM blood_sugar_logs ORDER BY recordedAtMillis DESC LIMIT 1")
    fun observeLatestBloodSugar(): Flow<BloodSugarEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBloodSugar(entry: BloodSugarEntity)

    @Query("DELETE FROM blood_sugar_logs WHERE id = :id")
    suspend fun deleteBloodSugarById(id: Long)

    @Query("SELECT * FROM blood_pressure_logs ORDER BY recordedAtMillis DESC")
    fun observeBloodPressureLogs(): Flow<List<BloodPressureEntity>>

    @Query("SELECT * FROM blood_pressure_logs ORDER BY recordedAtMillis DESC LIMIT 1")
    fun observeLatestBloodPressure(): Flow<BloodPressureEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBloodPressure(entry: BloodPressureEntity)

    @Query("DELETE FROM blood_pressure_logs WHERE id = :id")
    suspend fun deleteBloodPressureById(id: Long)
}

@Dao
interface FitnessDao {
    @Query("SELECT * FROM weight_logs ORDER BY recordedAtMillis DESC")
    fun observeWeightLogs(): Flow<List<WeightLogEntity>>

    @Query("SELECT * FROM weight_logs ORDER BY recordedAtMillis DESC LIMIT 1")
    fun observeLatestWeight(): Flow<WeightLogEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWeightLog(entry: WeightLogEntity)

    @Query("DELETE FROM weight_logs WHERE id = :id")
    suspend fun deleteWeightLogById(id: Long)

    @Query(
        "SELECT * FROM calorie_logs " +
            "WHERE recordedAtMillis >= :startMillis AND recordedAtMillis < :endMillis " +
            "ORDER BY recordedAtMillis DESC"
    )
    fun observeCalorieLogsForRange(startMillis: Long, endMillis: Long): Flow<List<CalorieLogEntity>>

    @Query("SELECT * FROM calorie_logs ORDER BY recordedAtMillis DESC")
    fun observeAllCalorieLogs(): Flow<List<CalorieLogEntity>>

    @Query(
        "SELECT COALESCE(SUM(caloriesKcal), 0) FROM calorie_logs " +
            "WHERE recordedAtMillis >= :startMillis AND recordedAtMillis < :endMillis"
    )
    fun observeCaloriesTotalForRange(startMillis: Long, endMillis: Long): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCalorieLog(entry: CalorieLogEntity)

    @Query("DELETE FROM calorie_logs WHERE id = :id")
    suspend fun deleteCalorieLogById(id: Long)
}

@Dao
interface TrackDao {
    @Query("SELECT * FROM workout_sessions ORDER BY startedAtMillis DESC")
    fun observeWorkoutSessions(): Flow<List<WorkoutSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkoutSession(session: WorkoutSessionEntity)

    @Query("DELETE FROM workout_sessions WHERE id = :id")
    suspend fun deleteWorkoutSessionById(id: Long)
}
