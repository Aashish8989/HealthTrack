package com.aashish.healthtrack.ui.track

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aashish.healthtrack.data.local.WorkoutSessionEntity
import com.aashish.healthtrack.tracking.LatLngPoint
import com.aashish.healthtrack.tracking.TrackingLiveState
import com.aashish.healthtrack.ui.navigation.HealthFormatters
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackScreen(viewModel: TrackViewModel = viewModel()) {
    val liveState by viewModel.liveState.collectAsStateWithLifecycle()
    val history by viewModel.workoutHistory.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var selectedActivity by remember { mutableStateOf("WALK") }
    var hasFineLocation by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    var hasAnyLocation by remember {
        mutableStateOf(
            hasFineLocation || ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    LaunchedEffect(hasAnyLocation) {
        if (hasAnyLocation) {
            viewModel.fetchCurrentExactLocation()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val fine = result[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarse = result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasFineLocation = fine
        hasAnyLocation = fine || coarse
        if (hasAnyLocation) {
            viewModel.fetchCurrentExactLocation()
            viewModel.startTracking(selectedActivity)
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = { Text("Track") },
                actions = {
                    if (hasAnyLocation) {
                        IconButton(onClick = { viewModel.fetchCurrentExactLocation() }) {
                            Icon(Icons.Filled.MyLocation, contentDescription = "Refresh exact location")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                RouteCanvasCard(
                    points = liveState.points,
                    currentLat = liveState.currentLat,
                    currentLng = liveState.currentLng,
                    isTracking = liveState.isTracking
                )
            }

            item {
                ExactLocationCard(
                    liveState = liveState,
                    hasAnyLocation = hasAnyLocation,
                    hasFineLocation = hasFineLocation,
                    onRequestPreciseLocation = {
                        permissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    },
                    onOpenLocationSettings = {
                        context.startActivity(
                            Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    },
                    onRefresh = { viewModel.fetchCurrentExactLocation() }
                )
            }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (!liveState.isTracking) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = selectedActivity == "WALK",
                                    onClick = { selectedActivity = "WALK" },
                                    label = { Text("Walk") }
                                )
                                FilterChip(
                                    selected = selectedActivity == "RUN",
                                    onClick = { selectedActivity = "RUN" },
                                    label = { Text("Run") }
                                )
                            }
                        } else {
                            Text(
                                text = if (liveState.activityType == "RUN") "Active Run" else "Active Walk",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            MetricColumn(
                                label = "Distance",
                                value = String.format(Locale.getDefault(), "%.2f km", liveState.distanceMeters / 1000f)
                            )
                            MetricColumn(
                                label = "Duration",
                                value = formatDuration(liveState.elapsedSeconds)
                            )
                            MetricColumn(
                                label = "Pace",
                                value = formatPace(liveState.distanceMeters, liveState.elapsedSeconds)
                            )
                        }

                        if (!liveState.isTracking) {
                            Button(
                                onClick = {
                                    if (hasAnyLocation) {
                                        viewModel.startTracking(selectedActivity)
                                    } else {
                                        permissionLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    if (hasAnyLocation) {
                                        "Start ${if (selectedActivity == "RUN") "Run" else "Walk"}"
                                    } else {
                                        "Grant Location & Start"
                                    }
                                )
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        if (liveState.isPaused) {
                                            viewModel.resumeTracking()
                                        } else {
                                            viewModel.pauseTracking()
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(if (liveState.isPaused) "Resume" else "Pause")
                                }
                                Button(
                                    onClick = { viewModel.stopAndSaveTracking() },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.error
                                    ),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Stop & Save")
                                }
                            }
                        }
                    }
                }
            }

            if (history.isNotEmpty()) {
                item {
                    Text(
                        text = "Recent Workouts",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                items(history, key = { it.id }) { session ->
                    WorkoutHistoryCard(
                        session = session,
                        onDelete = { viewModel.deleteWorkout(session.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ExactLocationCard(
    liveState: TrackingLiveState,
    hasAnyLocation: Boolean,
    hasFineLocation: Boolean,
    onRequestPreciseLocation: () -> Unit,
    onOpenLocationSettings: () -> Unit,
    onRefresh: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Exact GPS Location",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                when {
                    !hasAnyLocation -> {
                        Text(
                            text = "Location permission required",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    !liveState.isLocationEnabled -> {
                        Text(
                            text = "Device GPS / Location is turned off",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    liveState.currentLat != null && liveState.currentLng != null -> {
                        val coords = String.format(
                            Locale.getDefault(),
                            "%.6f, %.6f",
                            liveState.currentLat,
                            liveState.currentLng
                        )
                        val acc = liveState.accuracyMeters?.let { " • ±${it.toInt()} m" } ?: ""
                        Text(
                            text = "$coords$acc",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        if (!hasFineLocation) {
                            Text(
                                text = "Approximate only — grant Precise location for exact GPS",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    else -> {
                        Text(
                            text = "Acquiring GPS fix...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            when {
                !hasFineLocation -> {
                    TextButton(onClick = onRequestPreciseLocation) {
                        Text("Allow Precise")
                    }
                }
                !liveState.isLocationEnabled -> {
                    TextButton(onClick = onOpenLocationSettings) {
                        Text("Turn On GPS")
                    }
                }
                else -> {
                    TextButton(onClick = onRefresh) {
                        Text("Locate")
                    }
                }
            }
        }
    }
}

@Composable
private fun RouteCanvasCard(
    points: List<LatLngPoint>,
    currentLat: Double?,
    currentLng: Double?,
    isTracking: Boolean
) {
    val lineColor = MaterialTheme.colorScheme.primary
    val startColor = MaterialTheme.colorScheme.tertiary
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
    val hasPreviewDot = points.isEmpty() && currentLat != null && currentLng != null

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stepX = size.width / 6f
                val stepY = size.height / 4f
                for (i in 1..5) {
                    drawLine(
                        color = gridColor,
                        start = Offset(stepX * i, 0f),
                        end = Offset(stepX * i, size.height),
                        strokeWidth = 1f
                    )
                }
                for (j in 1..3) {
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, stepY * j),
                        end = Offset(size.width, stepY * j),
                        strokeWidth = 1f
                    )
                }

                if (points.size >= 2) {
                    val minLat = points.minOf { it.lat }
                    val maxLat = points.maxOf { it.lat }
                    val minLng = points.minOf { it.lng }
                    val maxLng = points.maxOf { it.lng }

                    val pad = 28.dp.toPx()
                    val drawWidth = (size.width - pad * 2).coerceAtLeast(1f)
                    val drawHeight = (size.height - pad * 2).coerceAtLeast(1f)

                    val latSpan = (maxLat - minLat).takeIf { it > 1e-6 } ?: 0.0005
                    val lngSpan = (maxLng - minLng).takeIf { it > 1e-6 } ?: 0.0005

                    fun toOffset(p: LatLngPoint): Offset {
                        val x = pad + ((p.lng - minLng) / lngSpan).toFloat() * drawWidth
                        val y = pad + (1f - ((p.lat - minLat) / latSpan).toFloat()) * drawHeight
                        return Offset(x, y)
                    }

                    val path = Path()
                    val first = toOffset(points.first())
                    path.moveTo(first.x, first.y)
                    for (idx in 1 until points.size) {
                        val pt = toOffset(points[idx])
                        path.lineTo(pt.x, pt.y)
                    }

                    drawPath(
                        path = path,
                        color = lineColor,
                        style = Stroke(
                            width = 5.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )

                    drawCircle(color = startColor, radius = 6.dp.toPx(), center = first)
                    val last = toOffset(points.last())
                    drawCircle(color = Color.White, radius = 8.dp.toPx(), center = last)
                    drawCircle(color = lineColor, radius = 5.dp.toPx(), center = last)
                } else if (points.size == 1 || hasPreviewDot) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    drawCircle(color = lineColor.copy(alpha = 0.2f), radius = 18.dp.toPx(), center = center)
                    drawCircle(color = Color.White, radius = 9.dp.toPx(), center = center)
                    drawCircle(color = lineColor, radius = 6.dp.toPx(), center = center)
                }
            }

            if (points.isEmpty() && !hasPreviewDot) {
                Text(
                    text = if (isTracking) "Waiting for GPS signal..." else "Grant location to see your exact position",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun MetricColumn(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge
        )
    }
}

@Composable
private fun WorkoutHistoryCard(
    session: WorkoutSessionEntity,
    onDelete: () -> Unit
) {
    val label = if (session.activityType == "RUN") "Run" else "Walk"
    val km = String.format(Locale.getDefault(), "%.2f km", session.distanceMeters / 1000f)
    val dur = formatDuration(session.durationSeconds)
    val pace = session.avgPaceSecPerKm?.let { "${it / 60}:${(it % 60).toString().padStart(2, '0')} /km" } ?: "--:-- /km"

    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$label • $km",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "$dur • Pace $pace",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = HealthFormatters.formatEpochDateTime(session.startedAtMillis),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "Delete workout")
            }
        }
    }
}

private fun formatDuration(totalSeconds: Long): String {
    val mins = totalSeconds / 60
    val secs = totalSeconds % 60
    return String.format(Locale.getDefault(), "%02d:%02d", mins, secs)
}

private fun formatPace(distanceMeters: Float, elapsedSeconds: Long): String {
    if (distanceMeters < 10f || elapsedSeconds <= 0L) return "--:--"
    val secPerKm = (elapsedSeconds / (distanceMeters / 1000f)).toInt()
    return String.format(Locale.getDefault(), "%d:%02d /km", secPerKm / 60, secPerKm % 60)
}
