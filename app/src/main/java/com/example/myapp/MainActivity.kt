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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.myapp.notifications.ReminderNotificationManager
import com.example.myapp.ui.HomeScreen
import com.example.myapp.ui.PermissionScreen
import com.example.myapp.ui.PrivacyScreen
import com.example.myapp.ui.ReminderViewModel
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
            val viewModel: ReminderViewModel = viewModel()
            var currentScreen by remember { mutableStateOf(Screen.Home) }
            var homeTabIndex by remember { mutableIntStateOf(if (openActiveTab) 0 else 0) }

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
                when (currentScreen) {
                    Screen.Home -> HomeScreen(
                        viewModel = viewModel,
                        onNavigateToSettings = { currentScreen = Screen.Settings },
                        initialTabIndex = homeTabIndex
                    )
                    Screen.Settings -> SettingsScreen(
                        onBack = { currentScreen = Screen.Home },
                        viewModel = viewModel,
                        callLogGranted = callLogGranted,
                        notificationsGranted = notificationsGranted,
                        onNavigateToPrivacy = { currentScreen = Screen.Privacy }
                    )
                    Screen.Privacy -> PrivacyScreen(
                        onBack = { currentScreen = Screen.Settings }
                    )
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

enum class Screen {
    Home, Settings, Privacy
}
