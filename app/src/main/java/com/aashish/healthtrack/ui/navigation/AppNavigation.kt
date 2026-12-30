package com.aashish.healthtrack.ui.navigation

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.aashish.healthtrack.ui.fitness.FitnessScreen
import com.aashish.healthtrack.ui.history.HistoryScreen
import com.aashish.healthtrack.ui.home.HomeScreen
import com.aashish.healthtrack.ui.meds.MedicineScreen
import com.aashish.healthtrack.ui.track.TrackScreen
import com.aashish.healthtrack.ui.vitals.VitalsScreen
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

sealed class BottomNavDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    data object Home : BottomNavDestination("home", "Home", Icons.Filled.Home)
    data object Meds : BottomNavDestination("meds", "Meds", Icons.Filled.Medication)
    data object Vitals : BottomNavDestination("vitals", "Vitals", Icons.Filled.Favorite)
    data object Fitness : BottomNavDestination("fitness", "Fitness", Icons.Filled.FitnessCenter)
    data object Track : BottomNavDestination("track", "Track", Icons.AutoMirrored.Filled.DirectionsRun)
}

@Composable
fun HealthTrackApp() {
    val navController = rememberNavController()
    val destinations = listOf(
        BottomNavDestination.Home,
        BottomNavDestination.Meds,
        BottomNavDestination.Vitals,
        BottomNavDestination.Fitness,
        BottomNavDestination.Track
    )

    Scaffold(
        bottomBar = {
            NavigationBar {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination
                destinations.forEach { destination ->
                    val selected = currentDestination?.hierarchy?.any { it.route == destination.route } == true
                    NavigationBarItem(
                        icon = { Icon(destination.icon, contentDescription = destination.label) },
                        label = { Text(destination.label) },
                        selected = selected,
                        onClick = {
                            navController.navigate(destination.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = BottomNavDestination.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(BottomNavDestination.Home.route) {
                HomeScreen(onOpenHistory = { navController.navigate("history") })
            }
            composable("history") {
                HistoryScreen(onBack = { navController.popBackStack() })
            }
            composable(BottomNavDestination.Meds.route) { MedicineScreen() }
            composable(BottomNavDestination.Vitals.route) { VitalsScreen() }
            composable(BottomNavDestination.Fitness.route) { FitnessScreen() }
            composable(BottomNavDestination.Track.route) { TrackScreen() }
        }
    }
}

internal object HealthFormatters {
    fun todayRangeMillis(): Pair<Long, Long> {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val start = cal.timeInMillis
        cal.add(Calendar.DAY_OF_YEAR, 1)
        val end = cal.timeInMillis
        return start to end
    }

    fun todayAtMillis(hour: Int, minute: Int): Long {
        return Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun formatHourMinute(hour: Int, minute: Int): String =
        String.format(Locale.getDefault(), "%02d:%02d", hour, minute)

    fun formatEpochTime(millis: Long): String {
        val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
        return sdf.format(Date(millis))
    }

    fun formatEpochDateTime(millis: Long): String {
        val sdf = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault())
        return sdf.format(Date(millis))
    }

    fun dayOfWeekName(day: Int): String = when (day) {
        Calendar.SUNDAY -> "Sunday"
        Calendar.MONDAY -> "Monday"
        Calendar.TUESDAY -> "Tuesday"
        Calendar.WEDNESDAY -> "Wednesday"
        Calendar.THURSDAY -> "Thursday"
        Calendar.FRIDAY -> "Friday"
        Calendar.SATURDAY -> "Saturday"
        else -> "Sunday"
    }

    fun sugarContextLabel(context: String): String = when (context) {
        "FASTING" -> "Fasting"
        "POST_MEAL" -> "Post-Meal"
        "RANDOM" -> "Random"
        else -> context
    }

    fun mealTypeLabel(mealType: String): String = when (mealType) {
        "BREAKFAST" -> "Breakfast"
        "LUNCH" -> "Lunch"
        "DINNER" -> "Dinner"
        "SNACK" -> "Snack"
        else -> mealType
    }

    fun medicineTimingLabel(timing: String): String = when (timing) {
        "BEFORE_BREAKFAST" -> "Before Breakfast (Morning)"
        "AFTER_BREAKFAST" -> "After Breakfast (Morning)"
        "BEFORE_LUNCH" -> "Before Lunch"
        "AFTER_LUNCH" -> "After Lunch"
        "BEFORE_DINNER" -> "Before Dinner"
        "AFTER_DINNER" -> "After Dinner"
        "CUSTOM" -> "Custom Time"
        else -> timing
    }

    fun userTypeLabel(userType: String): String = when (userType) {
        "SELF" -> "Self"
        "PARENT" -> "Parent / Senior"
        "CHILD" -> "Child"
        "OTHER" -> "Other"
        else -> userType
    }
}

@Composable
internal fun NotificationPermissionBanner() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val context = LocalContext.current
    var isGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    if (isGranted) return

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        isGranted = granted
    }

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
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = "Notifications disabled",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text(
                    text = "Allow notifications to receive scheduled reminders.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
            Button(onClick = { launcher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                Text("Enable")
            }
        }
    }
}
