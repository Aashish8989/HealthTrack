package com.aashish.healthtrack.ui.home

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aashish.healthtrack.data.healthconnect.HealthConnectAvailability
import com.aashish.healthtrack.data.healthconnect.HealthConnectManager
import com.aashish.healthtrack.ui.navigation.HealthFormatters
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onOpenHistory: () -> Unit = {},
    viewModel: HomeViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val healthConnectLauncher = rememberLauncherForActivityResult(
        contract = HealthConnectManager.requestPermissionsContract()
    ) {
        viewModel.refreshHealthConnectSteps()
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = { Text("HealthTrack") },
                actions = {
                    IconButton(onClick = onOpenHistory) {
                        Icon(Icons.Filled.History, contentDescription = "Saved History")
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
                SummaryCard(
                    title = "Medicines Today",
                    primaryValue = if (state.totalActiveMeds == 0) {
                        "No active medicines"
                    } else {
                        "${state.dosesTakenToday} / ${state.totalActiveMeds} taken"
                    },
                    secondaryText = if (state.totalActiveMeds == 0) {
                        "Add medicines in the Meds tab"
                    } else {
                        "Scheduled doses logged for today"
                    }
                )
            }

            item {
                val sugar = state.latestBloodSugar
                SummaryCard(
                    title = "Latest Blood Sugar",
                    primaryValue = if (sugar != null) "${sugar.valueMgDl} mg/dL" else "No readings yet",
                    secondaryText = if (sugar != null) {
                        "${HealthFormatters.sugarContextLabel(sugar.context)} • ${HealthFormatters.formatEpochDateTime(sugar.recordedAtMillis)}"
                    } else {
                        "Log readings in the Vitals tab"
                    }
                )
            }

            item {
                val bp = state.latestBloodPressure
                SummaryCard(
                    title = "Latest Blood Pressure",
                    primaryValue = if (bp != null) "${bp.systolic} / ${bp.diastolic} mmHg" else "No readings yet",
                    secondaryText = if (bp != null) {
                        "Pulse ${bp.pulse} bpm • ${HealthFormatters.formatEpochDateTime(bp.recordedAtMillis)}"
                    } else {
                        "Log readings in the Vitals tab"
                    }
                )
            }

            item {
                val weight = state.latestWeight
                SummaryCard(
                    title = "Latest Weight & BMI",
                    primaryValue = if (weight != null) {
                        String.format(
                            Locale.getDefault(),
                            "%.1f kg • BMI %.1f",
                            weight.weightKg,
                            weight.bmiSnapshot
                        )
                    } else {
                        "No weight logged yet"
                    },
                    secondaryText = if (weight != null) {
                        HealthFormatters.formatEpochDateTime(weight.recordedAtMillis)
                    } else {
                        "Set height and log weight in Fitness"
                    }
                )
            }

            item {
                val goal = state.dailyCalorieGoal.coerceAtLeast(1)
                val progress = (state.todayCalories.toFloat() / goal.toFloat()).coerceIn(0f, 1f)
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Today's Calories",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${state.todayCalories} / ${state.dailyCalorieGoal} kcal",
                            style = MaterialTheme.typography.titleLarge
                        )
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            item {
                DailyStepsCard(
                    state = state,
                    onConnectClick = {
                        healthConnectLauncher.launch(HealthConnectManager.stepsPermissions)
                    },
                    onInstallClick = {
                        HealthConnectManager.openHealthConnectPlayStore(context)
                    },
                    onRefreshClick = {
                        viewModel.refreshHealthConnectSteps()
                    }
                )
            }

            item {
                val dayName = HealthFormatters.dayOfWeekName(state.bpReminderDay)
                val timeStr = HealthFormatters.formatHourMinute(state.bpReminderHour, state.bpReminderMinute)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = "Weekly BP Reminder: Every $dayName, $timeStr",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = onOpenHistory,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("View All Saved History")
                }
            }

            item {
                Text(
                    text = "Personal wellness log — not a medical device and does not diagnose, treat, cure, or prevent any medical condition.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun DailyStepsCard(
    state: HomeUiState,
    onConnectClick: () -> Unit,
    onInstallClick: () -> Unit,
    onRefreshClick: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Daily Steps (Health Connect)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                if (state.healthConnectAvailability == HealthConnectAvailability.AVAILABLE && state.hasStepsPermission) {
                    TextButton(
                        onClick = onRefreshClick,
                        enabled = !state.isSyncingSteps
                    ) {
                        Text(if (state.isSyncingSteps) "Syncing..." else "Sync")
                    }
                }
            }

            when (state.healthConnectAvailability) {
                HealthConnectAvailability.NOT_SUPPORTED -> {
                    Text(
                        text = "Health Connect is not supported on this device.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                HealthConnectAvailability.UPDATE_OR_INSTALL_REQUIRED -> {
                    Text(
                        text = "Health Connect app is required to sync daily steps.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedButton(onClick = onInstallClick) {
                        Text("Install / Update Health Connect")
                    }
                }
                HealthConnectAvailability.AVAILABLE -> {
                    if (!state.hasStepsPermission) {
                        Text(
                            text = "Connect Health Connect to view today's step count.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Button(onClick = onConnectClick) {
                            Text("Connect Health Connect")
                        }
                    } else {
                        val steps = state.stepsToday ?: 0L
                        val goal = state.dailyStepGoal.coerceAtLeast(1)
                        val progress = (steps.toFloat() / goal.toFloat()).coerceIn(0f, 1f)
                        Text(
                            text = "$steps / ${state.dailyStepGoal} steps",
                            style = MaterialTheme.typography.titleLarge
                        )
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(
    title: String,
    primaryValue: String,
    secondaryText: String
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = primaryValue,
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = secondaryText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
