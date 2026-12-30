package com.aashish.healthtrack.tracking

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.os.Build
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.aashish.healthtrack.MainActivity
import com.aashish.healthtrack.R
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

class LocationTrackingService : Service() {

    companion object {
        const val ACTION_START = "com.aashish.healthtrack.tracking.START"
        const val ACTION_PAUSE = "com.aashish.healthtrack.tracking.PAUSE"
        const val ACTION_RESUME = "com.aashish.healthtrack.tracking.RESUME"
        const val ACTION_STOP = "com.aashish.healthtrack.tracking.STOP"
        const val EXTRA_ACTIVITY_TYPE = "extra_activity_type"

        private const val CHANNEL_ID = "tracking_channel"
        private const val NOTIFICATION_ID = 70001
    }

    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var timerJob: Job? = null
    private var lastLocation: Location? = null

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            val state = TrackingStateHolder.state.value
            if (!state.isTracking || state.isPaused) return

            for (location in result.locations) {
                processLocation(location)
            }
            updateNotification()
        }
    }

    private fun processLocation(location: Location) {
        val accuracy = if (location.hasAccuracy()) location.accuracy else null
        TrackingStateHolder.updatePreviewLocation(location.latitude, location.longitude, accuracy)

        // Allow up to 100m accuracy for initial lock, 65m for ongoing route points
        val maxAllowedAccuracy = if (lastLocation == null) 100f else 65f
        if (accuracy != null && accuracy > maxAllowedAccuracy) return

        val prev = lastLocation
        val deltaMeters = if (prev != null) prev.distanceTo(location) else 0f
        if (prev != null && deltaMeters > 200f) return

        // Avoid duplicate stationary jitter (< 1.5m) once initial point is recorded
        if (prev != null && deltaMeters < 1.5f) return

        lastLocation = location
        TrackingStateHolder.addPoint(
            point = LatLngPoint(location.latitude, location.longitude),
            addedDistanceMeters = deltaMeters,
            accuracy = accuracy
        )
    }

    override fun onCreate() {
        super.onCreate()
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val activityType = intent.getStringExtra(EXTRA_ACTIVITY_TYPE) ?: "WALK"
                lastLocation = null
                TrackingStateHolder.start(activityType)
                startForeground(NOTIFICATION_ID, buildNotification())
                startLocationUpdates()
                startTimer()
            }
            ACTION_PAUSE -> {
                TrackingStateHolder.setPaused(true)
                updateNotification()
            }
            ACTION_RESUME -> {
                TrackingStateHolder.setPaused(false)
                updateNotification()
            }
            ACTION_STOP -> {
                stopTracking()
            }
        }
        return START_NOT_STICKY
    }

    @SuppressLint("MissingPermission")
    private fun startLocationUpdates() {
        val hasFine = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasFine && !hasCoarse) {
            stopTracking()
            return
        }

        // Immediately request exact current fix so user doesn't wait for movement
        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
            .addOnSuccessListener { location ->
                if (location != null && TrackingStateHolder.state.value.isTracking) {
                    processLocation(location)
                    updateNotification()
                }
            }

        fusedLocationClient.lastLocation
            .addOnSuccessListener { location ->
                if (location != null && lastLocation == null && TrackingStateHolder.state.value.isTracking) {
                    processLocation(location)
                    updateNotification()
                }
            }

        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 2000L)
            .setMinUpdateIntervalMillis(1000L)
            .setMinUpdateDistanceMeters(0f)
            .setWaitForAccurateLocation(false)
            .build()

        fusedLocationClient.requestLocationUpdates(
            request,
            locationCallback,
            Looper.getMainLooper()
        )
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = serviceScope.launch {
            while (true) {
                delay(1000L)
                val current = TrackingStateHolder.state.value
                if (!current.isTracking) break
                if (!current.isPaused) {
                    TrackingStateHolder.incrementSecond()
                    updateNotification()
                }
            }
        }
    }

    private fun stopTracking() {
        timerJob?.cancel()
        fusedLocationClient.removeLocationUpdates(locationCallback)
        TrackingStateHolder.reset()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Workout Tracking",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Live GPS walk and run tracking"
        }
        getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val state = TrackingStateHolder.state.value
        val km = state.distanceMeters / 1000f
        val mins = state.elapsedSeconds / 60
        val secs = state.elapsedSeconds % 60
        val status = if (state.isPaused) "Paused" else "Active"
        val title = "${if (state.activityType == "RUN") "Run" else "Walk"} ($status)"
        val content = String.format(Locale.getDefault(), "%.2f km • %02d:%02d", km, mins, secs)

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            NOTIFICATION_ID,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(content)
            .setOngoing(true)
            .setContentIntent(pendingIntent)
            .build()
    }

    private fun updateNotification() {
        getSystemService(NotificationManager::class.java)
            ?.notify(NOTIFICATION_ID, buildNotification())
    }

    override fun onDestroy() {
        timerJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
