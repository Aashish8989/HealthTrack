package com.aashish.healthtrack.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [UserProfileEntity::class], version = 1, exportSchema = false)
abstract class ProfileDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao

    companion object {
        @Volatile
        private var INSTANCE: ProfileDatabase? = null

        fun getInstance(context: Context): ProfileDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ProfileDatabase::class.java,
                    "healthtrack_profile.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

@Database(entities = [MedicineEntity::class, DoseLogEntity::class], version = 2, exportSchema = false)
abstract class MedsDatabase : RoomDatabase() {
    abstract fun medsDao(): MedsDao

    companion object {
        @Volatile
        private var INSTANCE: MedsDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE medicines ADD COLUMN mealTiming TEXT NOT NULL DEFAULT 'AFTER_BREAKFAST'")
                db.execSQL("ALTER TABLE medicines ADD COLUMN userType TEXT NOT NULL DEFAULT 'SELF'")
            }
        }

        fun getInstance(context: Context): MedsDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MedsDatabase::class.java,
                    "healthtrack_meds.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

@Database(entities = [BloodSugarEntity::class, BloodPressureEntity::class], version = 1, exportSchema = false)
abstract class VitalsDatabase : RoomDatabase() {
    abstract fun vitalsDao(): VitalsDao

    companion object {
        @Volatile
        private var INSTANCE: VitalsDatabase? = null

        fun getInstance(context: Context): VitalsDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    VitalsDatabase::class.java,
                    "healthtrack_vitals.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

@Database(entities = [WeightLogEntity::class, CalorieLogEntity::class], version = 1, exportSchema = false)
abstract class FitnessDatabase : RoomDatabase() {
    abstract fun fitnessDao(): FitnessDao

    companion object {
        @Volatile
        private var INSTANCE: FitnessDatabase? = null

        fun getInstance(context: Context): FitnessDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FitnessDatabase::class.java,
                    "healthtrack_fitness.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

@Database(entities = [WorkoutSessionEntity::class], version = 1, exportSchema = false)
abstract class TrackDatabase : RoomDatabase() {
    abstract fun trackDao(): TrackDao

    companion object {
        @Volatile
        private var INSTANCE: TrackDatabase? = null

        fun getInstance(context: Context): TrackDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TrackDatabase::class.java,
                    "healthtrack_track.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
