package com.aashish.healthtrack.ui.meds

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aashish.healthtrack.ui.navigation.HealthFormatters
import com.aashish.healthtrack.ui.navigation.NotificationPermissionBanner

private data class MealTimingOption(
    val key: String,
    val shortLabel: String,
    val defaultHour: Int,
    val defaultMinute: Int
)

private val mealTimingOptions = listOf(
    MealTimingOption("BEFORE_BREAKFAST", "Before Breakfast", 7, 30),
    MealTimingOption("AFTER_BREAKFAST", "After Breakfast", 9, 0),
    MealTimingOption("BEFORE_LUNCH", "Before Lunch", 12, 30),
    MealTimingOption("AFTER_LUNCH", "After Lunch", 14, 0),
    MealTimingOption("BEFORE_DINNER", "Before Dinner", 19, 30),
    MealTimingOption("AFTER_DINNER", "After Dinner", 21, 0),
    MealTimingOption("CUSTOM", "Custom", 8, 0)
)

private val userTypeOptions = listOf(
    "SELF" to "Self",
    "PARENT" to "Parent / Senior",
    "CHILD" to "Child",
    "OTHER" to "Other"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MedicineScreen(viewModel: MedicineViewModel = viewModel()) {
    val medicines by viewModel.medicines.collectAsStateWithLifecycle()
    var showAddDialog by remember { mutableStateOf(false) }
    var selectedUserFilter by remember { mutableStateOf("ALL") }

    val filteredMedicines = remember(medicines, selectedUserFilter) {
        if (selectedUserFilter == "ALL") {
            medicines
        } else {
            medicines.filter { it.medicine.userType == selectedUserFilter }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(title = { Text("Medicines") })
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Filled.Add, contentDescription = "Add Medicine")
            }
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
                NotificationPermissionBanner()
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "User Profile Section",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = selectedUserFilter == "ALL",
                            onClick = { selectedUserFilter = "ALL" },
                            label = { Text("All Users") }
                        )
                        userTypeOptions.forEach { (key, label) ->
                            FilterChip(
                                selected = selectedUserFilter == key,
                                onClick = { selectedUserFilter = key },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }

            if (filteredMedicines.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (medicines.isEmpty()) "No medicines added yet." else "No medicines for this user section.",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Tap + to add a medicine with meal timing.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(filteredMedicines, key = { it.medicine.id }) { item ->
                    val med = item.medicine
                    val log = item.todayLog
                    val scheduledText = HealthFormatters.formatHourMinute(med.hour, med.minute)
                    val timingLabel = HealthFormatters.medicineTimingLabel(med.mealTiming)
                    val userLabel = HealthFormatters.userTypeLabel(med.userType)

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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "$timingLabel • $userLabel",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = med.name,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "${med.dosage} • Scheduled $scheduledText",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { viewModel.deleteMedicine(med.id) }) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = "Delete medicine"
                                    )
                                }
                            }

                            val statusLabel = when (log?.status) {
                                "TAKEN" -> {
                                    val takenAt = log.actualTakenAtMillis?.let {
                                        HealthFormatters.formatEpochTime(it)
                                    } ?: scheduledText
                                    "Taken at $takenAt (Scheduled $scheduledText)"
                                }
                                "SKIPPED" -> "Skipped (Scheduled $scheduledText)"
                                else -> "Pending for today"
                            }

                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = when (log?.status) {
                                    "TAKEN" -> MaterialTheme.colorScheme.primary
                                    "SKIPPED" -> MaterialTheme.colorScheme.error
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { viewModel.markDose(med, "TAKEN") },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Taken")
                                }
                                OutlinedButton(
                                    onClick = { viewModel.markDose(med, "SKIPPED") },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Skip")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddMedicineDialog(
            initialUserType = if (selectedUserFilter == "ALL") "SELF" else selectedUserFilter,
            onDismiss = { showAddDialog = false },
            onSave = { name, dosage, hour, minute, mealTiming, userType ->
                viewModel.addMedicine(name, dosage, hour, minute, mealTiming, userType)
                showAddDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddMedicineDialog(
    initialUserType: String,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        dosage: String,
        hour: Int,
        minute: Int,
        mealTiming: String,
        userType: String
    ) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var dosage by remember { mutableStateOf("") }
    var selectedTiming by remember { mutableStateOf("AFTER_BREAKFAST") }
    var selectedUserType by remember { mutableStateOf(initialUserType) }
    var hourText by remember { mutableStateOf("9") }
    var minuteText by remember { mutableStateOf("00") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Medicine") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMessage = null },
                    label = { Text("Medicine Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dosage,
                    onValueChange = { dosage = it; errorMessage = null },
                    label = { Text("Dosage (e.g., 500 mg)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "For User",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    userTypeOptions.forEach { (key, label) ->
                        FilterChip(
                            selected = selectedUserType == key,
                            onClick = { selectedUserType = key },
                            label = { Text(label) }
                        )
                    }
                }

                Text(
                    text = "Meal Timing",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    mealTimingOptions.forEach { option ->
                        FilterChip(
                            selected = selectedTiming == option.key,
                            onClick = {
                                selectedTiming = option.key
                                if (option.key != "CUSTOM") {
                                    hourText = option.defaultHour.toString()
                                    minuteText = option.defaultMinute.toString().padStart(2, '0')
                                }
                            },
                            label = { Text(option.shortLabel) }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = hourText,
                        onValueChange = { hourText = it; errorMessage = null },
                        label = { Text("Hour (0-23)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minuteText,
                        onValueChange = { minuteText = it; errorMessage = null },
                        label = { Text("Minute (0-59)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val h = hourText.trim().toIntOrNull()
                    val m = minuteText.trim().toIntOrNull()
                    when {
                        name.isBlank() -> errorMessage = "Enter a medicine name."
                        dosage.isBlank() -> errorMessage = "Enter the dosage."
                        h == null || h !in 0..23 -> errorMessage = "Hour must be between 0 and 23."
                        m == null || m !in 0..59 -> errorMessage = "Minute must be between 0 and 59."
                        else -> onSave(name, dosage, h, m, selectedTiming, selectedUserType)
                    }
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
