package com.aashish.healthtrack.ui.fitness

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
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.aashish.healthtrack.data.local.FoodPresets
import com.aashish.healthtrack.ui.navigation.HealthFormatters
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FitnessScreen(viewModel: FitnessViewModel = viewModel()) {
    val profile by viewModel.userProfile.collectAsStateWithLifecycle()
    val weightLogs by viewModel.weightLogs.collectAsStateWithLifecycle()
    val todayCalorieLogs by viewModel.todayCalorieLogs.collectAsStateWithLifecycle()
    val todayCaloriesTotal by viewModel.todayCaloriesTotal.collectAsStateWithLifecycle()

    var heightText by remember { mutableStateOf("") }
    var calorieGoalText by remember { mutableStateOf(profile.dailyCalorieGoal.toString()) }
    var stepGoalText by remember { mutableStateOf(profile.dailyStepGoal.toString()) }
    var profileFeedback by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(profile.heightCm, profile.dailyCalorieGoal, profile.dailyStepGoal) {
        if (profile.heightCm != null && heightText.isEmpty()) {
            heightText = profile.heightCm.toString()
        }
        calorieGoalText = profile.dailyCalorieGoal.toString()
        stepGoalText = profile.dailyStepGoal.toString()
    }

    var weightText by remember { mutableStateOf("") }
    var weightError by remember { mutableStateOf<String?>(null) }

    var selectedMealType by remember { mutableStateOf("BREAKFAST") }
    var customFoodName by remember { mutableStateOf("") }
    var customCaloriesText by remember { mutableStateOf("") }
    var calorieError by remember { mutableStateOf<String?>(null) }

    val mealTypes = listOf(
        "BREAKFAST" to "Breakfast",
        "LUNCH" to "Lunch",
        "DINNER" to "Dinner",
        "SNACK" to "Snack"
    )

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(title = { Text("Fitness & Nutrition") })
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Profile & Goals Card
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Profile & Goals", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = heightText,
                                onValueChange = { heightText = it; profileFeedback = null },
                                label = { Text("Height (cm)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = calorieGoalText,
                                onValueChange = { calorieGoalText = it; profileFeedback = null },
                                label = { Text("Calorie Goal (kcal)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            value = stepGoalText,
                            onValueChange = { stepGoalText = it; profileFeedback = null },
                            label = { Text("Daily Step Goal") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (profileFeedback != null) {
                            Text(
                                text = profileFeedback!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Button(
                            onClick = {
                                val h = heightText.trim().toFloatOrNull()
                                val goal = calorieGoalText.trim().toIntOrNull()
                                val steps = stepGoalText.trim().toIntOrNull()
                                when {
                                    h == null || h !in 50f..250f ->
                                        profileFeedback = "Enter a valid height (50–250 cm)."
                                    goal == null || goal !in 500..10000 ->
                                        profileFeedback = "Enter a valid calorie goal (500–10000 kcal)."
                                    steps == null || steps !in 500..100000 ->
                                        profileFeedback = "Enter a valid step goal (500–100000)."
                                    else -> {
                                        viewModel.saveProfileGoals(h, goal, steps)
                                        profileFeedback = "Profile & goals saved."
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Save Profile & Goals")
                        }
                    }
                }
            }

            // Weight & BMI Logging Card
            item {
                val hasHeight = profile.heightCm != null && profile.heightCm!! > 0f
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Log Weight & BMI", style = MaterialTheme.typography.titleMedium)
                        if (!hasHeight) {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                                )
                            ) {
                                Text(
                                    text = "Please save your height (cm) above before logging weight so BMI can be calculated.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                        OutlinedTextField(
                            value = weightText,
                            onValueChange = { weightText = it; weightError = null },
                            label = { Text("Weight (kg)") },
                            singleLine = true,
                            enabled = hasHeight,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (weightError != null) {
                            Text(
                                text = weightError!!,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Button(
                            onClick = {
                                val w = weightText.trim().toFloatOrNull()
                                if (w == null || w !in 20f..300f) {
                                    weightError = "Enter a valid weight (20–300 kg)."
                                } else {
                                    viewModel.addWeightLog(w)
                                    weightText = ""
                                    weightError = null
                                }
                            },
                            enabled = hasHeight,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Log Weight")
                        }
                    }
                }
            }

            if (weightLogs.isNotEmpty()) {
                item {
                    Text(
                        text = "Weight History",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                items(weightLogs, key = { "w_${it.id}" }) { entry ->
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
                                    text = String.format(
                                        Locale.getDefault(),
                                        "%.1f kg • BMI %.1f",
                                        entry.weightKg,
                                        entry.bmiSnapshot
                                    ),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = HealthFormatters.formatEpochDateTime(entry.recordedAtMillis),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { viewModel.deleteWeightLog(entry.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete weight entry")
                            }
                        }
                    }
                }
            }

            // Today's Calories Summary & Logger
            item {
                val goal = profile.dailyCalorieGoal.coerceAtLeast(1)
                val progress = (todayCaloriesTotal.toFloat() / goal.toFloat()).coerceIn(0f, 1f)
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Today's Calories", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "$todayCaloriesTotal / ${profile.dailyCalorieGoal} kcal",
                            style = MaterialTheme.typography.titleLarge
                        )
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth()
                        )

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            mealTypes.forEach { (key, label) ->
                                FilterChip(
                                    selected = selectedMealType == key,
                                    onClick = { selectedMealType = key },
                                    label = { Text(label) }
                                )
                            }
                        }

                        Text(
                            text = "Quick-Pick Indian Foods (tap to add to ${HealthFormatters.mealTypeLabel(selectedMealType)})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            FoodPresets.items.forEach { preset ->
                                AssistChip(
                                    onClick = {
                                        viewModel.addCalorieLog(
                                            mealType = selectedMealType,
                                            foodName = "${preset.name} (${preset.servingLabel})",
                                            caloriesKcal = preset.caloriesKcal
                                        )
                                    },
                                    label = { Text("${preset.name} · ${preset.caloriesKcal}") }
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = customFoodName,
                                onValueChange = { customFoodName = it; calorieError = null },
                                label = { Text("Custom Food") },
                                singleLine = true,
                                modifier = Modifier.weight(1.4f)
                            )
                            OutlinedTextField(
                                value = customCaloriesText,
                                onValueChange = { customCaloriesText = it; calorieError = null },
                                label = { Text("kcal") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (calorieError != null) {
                            Text(
                                text = calorieError!!,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        Button(
                            onClick = {
                                val kcal = customCaloriesText.trim().toIntOrNull()
                                when {
                                    customFoodName.isBlank() ->
                                        calorieError = "Enter a food name."
                                    kcal == null || kcal !in 1..5000 ->
                                        calorieError = "Enter valid calories (1–5000 kcal)."
                                    else -> {
                                        viewModel.addCalorieLog(selectedMealType, customFoodName, kcal)
                                        customFoodName = ""
                                        customCaloriesText = ""
                                        calorieError = null
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Add Custom Food")
                        }
                    }
                }
            }

            if (todayCalorieLogs.isNotEmpty()) {
                item {
                    Text(
                        text = "Today's Food Log",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                items(todayCalorieLogs, key = { "c_${it.id}" }) { entry ->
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
                                    text = "${entry.foodName} • ${entry.caloriesKcal} kcal",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "${HealthFormatters.mealTypeLabel(entry.mealType)} • ${HealthFormatters.formatEpochTime(entry.recordedAtMillis)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { viewModel.deleteCalorieLog(entry.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete food entry")
                            }
                        }
                    }
                }
            }
        }
    }
}
