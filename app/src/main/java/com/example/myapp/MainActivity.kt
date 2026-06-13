package com.example.myapp

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.myapp.notifications.ReminderNotificationManager
import com.example.myapp.ui.HistoryScreen
import com.example.myapp.ui.PermissionScreen
import com.example.myapp.ui.PrivacyScreen
import com.example.myapp.ui.ReminderDetailScreen
import com.example.myapp.ui.ReminderViewModel
import com.example.myapp.ui.RemindersScreen
import com.example.myapp.ui.SettingsScreen
import com.example.myapp.worker.MissedCallReminderWorker
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {

    private val notificationManager by lazy { ReminderNotificationManager(this) }
    private var allPermissionsGranted by mutableStateOf(false)
    private var permissionPermanentlyDenied by mutableStateOf(false)
    private var callLogGranted by mutableStateOf(false)
    private var callLogPermanentlyDenied by mutableStateOf(false)
    private var notificationsGranted by mutableStateOf(true)
    private var notificationsPermanentlyDenied by mutableStateOf(false)
    private var hasLaunchedPermissionRequest = false

    private fun updatePermissionState() {
        allPermissionsGranted = checkAllPermissions()
        callLogGranted = ContextCompat.checkSelfPermission(
            this, Manifest.permission.READ_CALL_LOG
        ) == PackageManager.PERMISSION_GRANTED
        callLogPermanentlyDenied = !callLogGranted &&
                hasLaunchedPermissionRequest &&
                !shouldShowRequestPermissionRationale(Manifest.permission.READ_CALL_LOG)
        notificationsGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                this, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        notificationsPermanentlyDenied = !notificationsGranted &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                hasLaunchedPermissionRequest &&
                !shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)
        permissionPermanentlyDenied = callLogPermanentlyDenied || notificationsPermanentlyDenied
    }

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        hasLaunchedPermissionRequest = true
        updatePermissionState()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        notificationManager.createNotificationChannel()
        scheduleWorkManager()
        updatePermissionState()

        if (!allPermissionsGranted && !permissionPermanentlyDenied) {
            requestPermissionLauncher.launch(getRequiredPermissions())
        }

        val openActiveTab = intent.getBooleanExtra(
            ReminderNotificationManager.EXTRA_OPEN_ACTIVE_TAB, false
        )

        setContent {
            val navController = rememberNavController()
            val viewModel: ReminderViewModel = viewModel()

            LaunchedEffect(allPermissionsGranted) {
                if (allPermissionsGranted) {
                    viewModel.scanNow()
                }
            }

            if (!allPermissionsGranted) {
                PermissionScreen(
                    callLogGranted = callLogGranted,
                    callLogPermanentlyDenied = callLogPermanentlyDenied,
                    notificationsGranted = notificationsGranted,
                    notificationsPermanentlyDenied = notificationsPermanentlyDenied,
                    onRequestPermissions = {
                        if (permissionPermanentlyDenied) {
                            openAppSettings()
                        } else {
                            requestPermissionLauncher.launch(getRequiredPermissions())
                        }
                    }
                )
            } else {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route

                val topLevelRoutes = listOf("reminders", "history", "settings")
                val showBottomBar = currentRoute in topLevelRoutes

                if (openActiveTab) {
                    LaunchedEffect(Unit) {
                        navController.navigate("reminders") {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                }

                Scaffold(
                    bottomBar = {
                        if (showBottomBar) {
                            NavigationBar {
                                topLevelRoutes.forEach { route ->
                                    val item = bottomNavItems.find { it.route == route }!!
                                    val selected = currentRoute == route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = {
                                            navController.navigate(route) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = item.label
                                            )
                                        },
                                        label = { Text(item.label) }
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = "reminders",
                        modifier = Modifier.padding(innerPadding)
                    ) {
                        composable("reminders") {
                            RemindersScreen(
                                viewModel = viewModel,
                                onNavigateToDetail = { callLogId ->
                                    navController.navigate("reminder_detail/$callLogId")
                                }
                            )
                        }
                        composable("history") {
                            HistoryScreen(viewModel = viewModel)
                        }
                        composable("settings") {
                            SettingsScreen(
                                viewModel = viewModel,
                                onNavigateToPrivacy = {
                                    navController.navigate("privacy")
                                },
                                callLogGranted = callLogGranted,
                                notificationsGranted = notificationsGranted
                            )
                        }
                        composable(
                            route = "reminder_detail/{callLogId}",
                            arguments = listOf(
                                navArgument("callLogId") { type = NavType.LongType }
                            )
                        ) { backStackEntry ->
                            val callLogId = backStackEntry.arguments?.getLong("callLogId") ?: 0L
                            ReminderDetailScreen(
                                callLogId = callLogId,
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable("privacy") {
                            PrivacyScreen(onBack = { navController.popBackStack() })
                        }
                    }
                }
            }
        }
    }

    private fun openAppSettings() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:$packageName")
        }
        startActivity(intent)
    }

    private fun checkAllPermissions(): Boolean {
        return getRequiredPermissions().all { perm ->
            ContextCompat.checkSelfPermission(this, perm) ==
                    PackageManager.PERMISSION_GRANTED
        }
    }

    private fun getRequiredPermissions(): Array<String> {
        val perms = mutableListOf(Manifest.permission.READ_CALL_LOG)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        return perms.toTypedArray()
    }

    private fun scheduleWorkManager() {
        val constraints = Constraints.Builder().build()

        val workRequest = PeriodicWorkRequestBuilder<MissedCallReminderWorker>(
            15, TimeUnit.MINUTES
        )
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "call_nudge_work",
            ExistingPeriodicWorkPolicy.KEEP,
            workRequest
        )

        val immediateWork = OneTimeWorkRequestBuilder<MissedCallReminderWorker>()
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(this).enqueue(immediateWork)
    }
}

private data class BottomNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val bottomNavItems = listOf(
    BottomNavItem("reminders", "Reminders", Icons.Filled.Notifications, Icons.Outlined.Notifications),
    BottomNavItem("history", "History", Icons.Filled.History, Icons.Outlined.History),
    BottomNavItem("settings", "Settings", Icons.Filled.Settings, Icons.Outlined.Settings)
)
