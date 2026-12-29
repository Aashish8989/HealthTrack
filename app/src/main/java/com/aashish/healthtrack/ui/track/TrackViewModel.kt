package com.aashish.healthtrack.ui.track

import android.app.Application
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aashish.healthtrack.data.local.TrackDatabase
import com.aashish.healthtrack.data.local.WorkoutSessionEntity
import com.aashish.healthtrack.tracking.LocationTrackingService
import com.aashish.healthtrack.tracking.TrackingLiveState
import com.aashish.healthtrack.tracking.TrackingStateHolder
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TrackViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = TrackDatabase.getInstance(application).trackDao()

    val liveState: StateFlow<TrackingLiveState> = TrackingStateHolder.state

    val workoutHistory: StateFlow<List<WorkoutSessionEntity>> = dao.observeWorkoutSessions()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun startTracking(activityType: String) {
        val context = getApplication<Application>()
        val intent = Intent(context, LocationTrackingService::class.java).apply {
            action = LocationTrackingService.ACTION_START
            putExtra(LocationTrackingService.EXTRA_ACTIVITY_TYPE, activityType)
        }
        ContextCompat.startForegroundService(context, intent)
    }

    fun pauseTracking() {
        sendServiceAction(LocationTrackingService.ACTION_PAUSE)
    }

    fun resumeTracking() {
        sendServiceAction(LocationTrackingService.ACTION_RESUME)
    }

    fun stopAndSaveTracking() {
        val snapshot = TrackingStateHolder.state.value
        if (snapshot.isTracking && (snapshot.elapsedSeconds > 0 || snapshot.points.isNotEmpty())) {
            val endedAt = System.currentTimeMillis()
            val paceSecPerKm = if (snapshot.distanceMeters >= 10f && snapshot.elapsedSeconds > 0L) {
                ((snapshot.elapsedSeconds.toDouble() / (snapshot.distanceMeters / 1000.0))).toInt()
            } else {
                null
            }
            val encodedPoints = snapshot.points.joinToString(";") { "${it.lat},${it.lng}" }
            viewModelScope.launch {
                dao.insertWorkoutSession(
                    WorkoutSessionEntity(
                        activityType = snapshot.activityType,
                        startedAtMillis = snapshot.startedAtMillis,
                        endedAtMillis = endedAt,
                        durationSeconds = snapshot.elapsedSeconds,
                        distanceMeters = snapshot.distanceMeters,
                        avgPaceSecPerKm = paceSecPerKm,
                        routePointsEncoded = encodedPoints
                    )
                )
            }
        }
        sendServiceAction(LocationTrackingService.ACTION_STOP)
    }

    fun deleteWorkout(id: Long) {
        viewModelScope.launch {
            dao.deleteWorkoutSessionById(id)
        }
    }

    private fun sendServiceAction(actionName: String) {
        val context = getApplication<Application>()
        val intent = Intent(context, LocationTrackingService::class.java).apply {
            action = actionName
        }
        context.startService(intent)
    }
}
