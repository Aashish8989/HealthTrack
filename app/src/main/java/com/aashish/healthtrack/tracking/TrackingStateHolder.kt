package com.aashish.healthtrack.tracking

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class LatLngPoint(
    val lat: Double,
    val lng: Double
)

data class TrackingLiveState(
    val isTracking: Boolean = false,
    val isPaused: Boolean = false,
    val activityType: String = "WALK",
    val startedAtMillis: Long = 0L,
    val elapsedSeconds: Long = 0L,
    val distanceMeters: Float = 0f,
    val points: List<LatLngPoint> = emptyList(),
    val currentLat: Double? = null,
    val currentLng: Double? = null,
    val accuracyMeters: Float? = null,
    val isLocationEnabled: Boolean = true
)

object TrackingStateHolder {
    private val _state = MutableStateFlow(TrackingLiveState())
    val state: StateFlow<TrackingLiveState> = _state.asStateFlow()

    fun setLocationEnabled(enabled: Boolean) {
        _state.update { it.copy(isLocationEnabled = enabled) }
    }

    fun updatePreviewLocation(lat: Double, lng: Double, accuracy: Float?) {
        _state.update {
            it.copy(
                currentLat = lat,
                currentLng = lng,
                accuracyMeters = accuracy,
                isLocationEnabled = true
            )
        }
    }

    fun start(activityType: String) {
        val prevLat = _state.value.currentLat
        val prevLng = _state.value.currentLng
        val prevAcc = _state.value.accuracyMeters
        _state.value = TrackingLiveState(
            isTracking = true,
            isPaused = false,
            activityType = activityType,
            startedAtMillis = System.currentTimeMillis(),
            elapsedSeconds = 0L,
            distanceMeters = 0f,
            points = if (prevLat != null && prevLng != null) listOf(LatLngPoint(prevLat, prevLng)) else emptyList(),
            currentLat = prevLat,
            currentLng = prevLng,
            accuracyMeters = prevAcc,
            isLocationEnabled = _state.value.isLocationEnabled
        )
    }

    fun setPaused(paused: Boolean) {
        _state.update { it.copy(isPaused = paused) }
    }

    fun incrementSecond() {
        _state.update {
            if (it.isTracking && !it.isPaused) {
                it.copy(elapsedSeconds = it.elapsedSeconds + 1L)
            } else {
                it
            }
        }
    }

    fun addPoint(point: LatLngPoint, addedDistanceMeters: Float, accuracy: Float?) {
        _state.update {
            if (it.isTracking && !it.isPaused) {
                it.copy(
                    distanceMeters = it.distanceMeters + addedDistanceMeters,
                    points = it.points + point,
                    currentLat = point.lat,
                    currentLng = point.lng,
                    accuracyMeters = accuracy,
                    isLocationEnabled = true
                )
            } else {
                it
            }
        }
    }

    fun reset() {
        val prevLat = _state.value.currentLat
        val prevLng = _state.value.currentLng
        val prevAcc = _state.value.accuracyMeters
        val locEnabled = _state.value.isLocationEnabled
        _state.value = TrackingLiveState(
            currentLat = prevLat,
            currentLng = prevLng,
            accuracyMeters = prevAcc,
            isLocationEnabled = locEnabled
        )
    }
}
