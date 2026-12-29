package com.aashish.healthtrack.ui.vitals

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aashish.healthtrack.data.local.BloodPressureEntity
import com.aashish.healthtrack.data.local.BloodSugarEntity
import com.aashish.healthtrack.data.local.UserProfileEntity
import com.aashish.healthtrack.ui.navigation.HealthFormatters
import com.aashish.healthtrack.ui.navigation.NotificationPermissionBanner
import java.util.Calendar

private enum class VitalsTab { BLOOD_SUGAR, BLOOD_PRESSURE }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VitalsScreen(viewModel: VitalsViewModel = viewModel()) {
    var selectedTab by remember { mutableStateOf(VitalsTab.BLOOD_SUGAR) }
    val sugarLogs by viewModel.bloodSugarLogs.collectAsStateWithLifecycle()
    val bpLogs by viewModel.bloodPressureLogs.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(title = { Text("Vitals") })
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedTab == VitalsTab.BLOOD_SUGAR,
                        onClick = { selectedTab = VitalsTab.BLOOD_SUGAR },
                        label = { Text("Blood Sugar") }
                    )
                    FilterChip(
                        selected = selectedTab == VitalsTab.BLOOD_PRESSURE,
                        onClick = { selectedTab = VitalsTab.BLOOD_PRESSURE },
                        label = { Text("Blood Pressure") }
                    )
                }
            }

            if (selectedTab == VitalsTab.BLOOD_SUGAR) {
                item {
                    BloodSugarEntryCard(
                        onAdd = { value, context, note ->
                            viewModel.addBloodSugar(value, context, note)
                        }
                    )
                }
                if (sugarLogs.isEmpty()) {
                    item {
                        Text(
                            text = "No blood sugar readings logged yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(sugarLogs, key = { it.id }) { entry ->
                        BloodSugarItemCard(
                            entry = entry,
                            onDelete = { viewModel.deleteBloodSugar(entry.id) }
                        )
                    }
                }
            } else {
                item {
                    NotificationPermissionBanner()
                }
                item {
                    WeeklyBpReminderCard(
                        profile = userProfile,
                        onSave = { day, hour, minute ->
                            viewModel.updateBpReminder(day, hour, minute)
                        }
                    )
                }
                item {
                    BloodPressureEntryCard(
                        onAdd = { sys, dia, pulse, note ->
                            viewModel.addBloodPressure(sys, dia, pulse, note)
                        }
                    )
                }
                if (bpLogs.isEmpty()) {
                    item {
                        Text(
                            text = "No blood pressure readings logged yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(bpLogs, key = { it.id }) { entry ->
                        BloodPressureItemCard(
                            entry = entry,
                            onDelete = { viewModel.deleteBloodPressure(entry.id) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BloodSugarEntryCard(
    onAdd: (valueMgDl: Int, context: String, note: String) -> Unit
) {
    var valueText by remember { mutableStateOf("") }
    var selectedContext by remember { mutableStateOf("FASTING") }
    var note by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val contexts = listOf(
        "FASTING" to "Fasting",
        "POST_MEAL" to "Post-Meal",
        "RANDOM" to "Random"
    )

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Log Blood Sugar", style = MaterialTheme.typography.titleMedium)

            OutlinedTextField(
                value = valueText,
                onValueChange = { valueText = it; errorMessage = null },
                label = { Text("Blood Sugar (mg/dL, 20–700)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                contexts.forEach { (key, label) ->
                    FilterChip(
                        selected = selectedContext == key,
                        onClick = { selectedContext = key },
                        label = { Text(label) }
                    )
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Note (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (errorMessage != null) {
                Text(
                    text = errorMessage!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Button(
                onClick = {
                    val value = valueText.trim().toIntOrNull()
                    if (value == null || value !in 20..700) {
                        errorMessage = "Enter a value between 20 and 700 mg/dL."
                    } else {
                        onAdd(value, selectedContext, note)
                        valueText = ""
                        note = ""
                        errorMessage = null
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Reading")
            }
        }
    }
}

@Composable
private fun BloodSugarItemCard(
    entry: BloodSugarEntity,
    onDelete: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "${entry.valueMgDl} mg/dL • ${HealthFormatters.sugarContextLabel(entry.context)}",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = HealthFormatters.formatEpochDateTime(entry.recordedAtMillis),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (entry.note.isNotBlank()) {
                    Text(
                        text = entry.note,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "Delete reading")
            }
        }
    }
}

@Composable
private fun BloodPressureEntryCard(
    onAdd: (systolic: Int, diastolic: Int, pulse: Int, note: String) -> Unit
) {
    var systolicText by remember { mutableStateOf("") }
    var diastolicText by remember { mutableStateOf("") }
    var pulseText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Log Blood Pressure", style = MaterialTheme.typography.titleMedium)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = systolicText,
                    onValueChange = { systolicText = it; errorMessage = null },
                    label = { Text("Systolic") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = diastolicText,
                    onValueChange = { diastolicText = it; errorMessage = null },
                    label = { Text("Diastolic") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = pulseText,
                    onValueChange = { pulseText = it; errorMessage = null },
                    label = { Text("Pulse") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Note (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (errorMessage != null) {
                Text(
                    text = errorMessage!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Button(
                onClick = {
                    val sys = systolicText.trim().toIntOrNull()
                    val dia = diastolicText.trim().toIntOrNull()
                    val pulse = pulseText.trim().toIntOrNull()
                    when {
                        sys == null || sys !in 50..300 ->
                            errorMessage = "Systolic must be 50–300 mmHg."
                        dia == null || dia !in 30..200 ->
                            errorMessage = "Diastolic must be 30–200 mmHg."
                        sys <= dia ->
                            errorMessage = "Systolic must be greater than Diastolic."
                        pulse == null || pulse !in 30..250 ->
                            errorMessage = "Pulse must be 30–250 bpm."
                        else -> {
                            onAdd(sys, dia, pulse, note)
                            systolicText = ""
                            diastolicText = ""
                            pulseText = ""
                            note = ""
                            errorMessage = null
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Reading")
            }
        }
    }
}

@Composable
private fun BloodPressureItemCard(
    entry: BloodPressureEntity,
    onDelete: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "${entry.systolic} / ${entry.diastolic} mmHg • Pulse ${entry.pulse} bpm",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = HealthFormatters.formatEpochDateTime(entry.recordedAtMillis),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (entry.note.isNotBlank()) {
                    Text(
                        text = entry.note,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "Delete reading")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WeeklyBpReminderCard(
    profile: UserProfileEntity,
    onSave: (day: Int, hour: Int, minute: Int) -> Unit
) {
    var selectedDay by remember { mutableIntStateOf(profile.bpReminderDay) }
    var hourText by remember { mutableStateOf(profile.bpReminderHour.toString()) }
    var minuteText by remember { mutableStateOf(profile.bpReminderMinute.toString().padStart(2, '0')) }
    var feedback by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(profile.bpReminderDay, profile.bpReminderHour, profile.bpReminderMinute) {
        selectedDay = profile.bpReminderDay
        hourText = profile.bpReminderHour.toString()
        minuteText = profile.bpReminderMinute.toString().padStart(2, '0')
    }

    val days = listOf(
        Calendar.SUNDAY to "Sun",
        Calendar.MONDAY to "Mon",
        Calendar.TUESDAY to "Tue",
        Calendar.WEDNESDAY to "Wed",
        Calendar.THURSDAY to "Thu",
        Calendar.FRIDAY to "Fri",
        Calendar.SATURDAY to "Sat"
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Weekly BP Reminder", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "Choose your weekly check-in day and time for Blood Pressure notifications.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                days.forEach { (dayInt, shortLabel) ->
                    FilterChip(
                        selected = selectedDay == dayInt,
                        onClick = { selectedDay = dayInt; feedback = null },
                        label = { Text(shortLabel) }
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = hourText,
                    onValueChange = { hourText = it; feedback = null },
                    label = { Text("Hour (0-23)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = minuteText,
                    onValueChange = { minuteText = it; feedback = null },
                    label = { Text("Min (0-59)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }

            if (feedback != null) {
                Text(
                    text = feedback!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Button(
                onClick = {
                    val h = hourText.trim().toIntOrNull()
                    val m = minuteText.trim().toIntOrNull()
                    if (h != null && h in 0..23 && m != null && m in 0..59) {
                        onSave(selectedDay, h, m)
                        feedback = "Saved: Every ${HealthFormatters.dayOfWeekName(selectedDay)}, ${HealthFormatters.formatHourMinute(h, m)}"
                    } else {
                        feedback = "Enter a valid hour (0-23) and minute (0-59)."
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Reminder Preference")
            }
        }
    }
}
