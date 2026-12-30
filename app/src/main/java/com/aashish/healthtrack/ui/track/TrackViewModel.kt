package com.aashish.healthtrack.ui.track

import android.Manifest
import android.annotation.SuppressLint
import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aashish.healthtrack.data.local.TrackDatabase
import com.aashish.healthtrack.data.local.WorkoutSessionEntity
import com.aashish.healthtrack.tracking.LocationTrackingService
import com.aashish.healthtrack.tracking.TrackingLiveState
import com.aashish.healthtrack.tracking.TrackingStateHolder
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TrackViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = TrackDatabase.getInstance(application).trackDao()
    private val fusedClient = LocationServices.getFusedLocationProviderClient(application)

    val liveState: StateFlow<TrackingLiveState> = TrackingStateHolder.state

    val workoutHistory: StateFlow<List<WorkoutSessionEntity>> = dao.observeWorkoutSessions()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    @SuppressLint("MissingPermission")
    fun fetchCurrentExactLocation() {
        val context = getApplication<Application>()
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        val gpsEnabled = locationManager?.isProviderEnabled(LocationManager.GPS_PROVIDER) == true ||
            locationManager?.isProviderEnabled(LocationManager.NETWORK_PROVIDER) == true
        TrackingStateHolder.setLocationEnabled(gpsEnabled)
        if (!gpsEnabled) return

        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasFine && !hasCoarse) return

        val tokenSource = CancellationTokenSource()
        fusedClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, tokenSource.token)
            .addOnSuccessListener { location ->
                if (location != null) {
                    TrackingStateHolder.updatePreviewLocation(
                        lat = location.latitude,
                        lng = location.longitude,
                        accuracy = if (location.hasAccuracy()) location.accuracy else null
                    )
                }
            }

        fusedClient.lastLocation.addOnSuccessListener { location ->
            if (location != null && TrackingStateHolder.state.value.currentLat == null) {
                TrackingStateHolder.updatePreviewLocation(
                    lat = location.latitude,
                    lng = location.longitude,
                    accuracy = if (location.hasAccuracy()) location.accuracy else null
                )
            }
        }
    }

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
