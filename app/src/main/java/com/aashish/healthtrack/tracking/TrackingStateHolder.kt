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
    val points: List<LatLngPoint> = emptyList()
)

object TrackingStateHolder {
    private val _state = MutableStateFlow(TrackingLiveState())
    val state: StateFlow<TrackingLiveState> = _state.asStateFlow()

    fun start(activityType: String) {
        _state.value = TrackingLiveState(
            isTracking = true,
            isPaused = false,
            activityType = activityType,
            startedAtMillis = System.currentTimeMillis(),
            elapsedSeconds = 0L,
            distanceMeters = 0f,
            points = emptyList()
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

    fun addPoint(point: LatLngPoint, addedDistanceMeters: Float) {
        _state.update {
            if (it.isTracking && !it.isPaused) {
                it.copy(
                    distanceMeters = it.distanceMeters + addedDistanceMeters,
                    points = it.points + point
                )
            } else {
                it
            }
        }
    }

    fun reset() {
        _state.value = TrackingLiveState()
    }
}
