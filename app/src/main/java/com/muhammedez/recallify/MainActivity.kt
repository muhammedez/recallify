package com.muhammedez.recallify

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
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
import com.muhammedez.recallify.notifications.ReminderNotificationManager
import com.muhammedez.recallify.ui.HistoryScreen
import com.muhammedez.recallify.ui.OnboardingScreen
import com.muhammedez.recallify.ui.PermissionScreen
import com.muhammedez.recallify.ui.PrivacyScreen
import com.muhammedez.recallify.ui.ReminderDetailScreen
import com.muhammedez.recallify.ui.ReminderViewModel
import com.muhammedez.recallify.ui.RemindersScreen
import com.muhammedez.recallify.ui.SettingsScreen
import com.muhammedez.recallify.calllog.CallLogObserver
import com.muhammedez.recallify.ui.theme.RecallifyTheme
import com.muhammedez.recallify.worker.MissedCallReminderWorker
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {

    private val notificationManager by lazy { ReminderNotificationManager(this) }
    private var allPermissionsGranted by mutableStateOf(false)
    private var permissionPermanentlyDenied by mutableStateOf(false)
    private var callLogGranted by mutableStateOf(false)
    private var callLogPermanentlyDenied by mutableStateOf(false)
    private var contactsGranted by mutableStateOf(false)
    private var contactsPermanentlyDenied by mutableStateOf(false)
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
        contactsGranted = ContextCompat.checkSelfPermission(
            this, Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
        contactsPermanentlyDenied = !contactsGranted &&
                hasLaunchedPermissionRequest &&
                !shouldShowRequestPermissionRationale(Manifest.permission.READ_CONTACTS)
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
        permissionPermanentlyDenied = callLogPermanentlyDenied || contactsPermanentlyDenied || notificationsPermanentlyDenied
    }

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        hasLaunchedPermissionRequest = true
        updatePermissionState()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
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
            RecallifyTheme {
            val navController = rememberNavController()
            val viewModel: ReminderViewModel = viewModel()
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val scope = rememberCoroutineScope()

            var showSplash by remember { mutableStateOf(true) }
            var selectedTab by remember { mutableIntStateOf(0) }

            val pagerState = rememberPagerState(pageCount = { 3 })

            LaunchedEffect(Unit) {
                delay(1200)
                showSplash = false
            }

            LaunchedEffect(allPermissionsGranted) {
                if (allPermissionsGranted) {
                    viewModel.scanNow(silent = true)
                    viewModel.performHealthCheck()
                }
            }

            LaunchedEffect(openActiveTab) {
                if (openActiveTab) {
                    selectedTab = 0
                    pagerState.scrollToPage(0)
                }
            }

            LaunchedEffect(pagerState.currentPage) {
                selectedTab = pagerState.currentPage
            }

            val lifecycle = LocalLifecycleOwner.current.lifecycle
            val context = LocalContext.current

            DisposableEffect(lifecycle) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        updatePermissionState()
                        if (allPermissionsGranted) {
                            viewModel.scanNow(silent = true)
                        }
                    }
                }
                lifecycle.addObserver(observer)
                onDispose { lifecycle.removeObserver(observer) }
            }

            DisposableEffect(lifecycle, allPermissionsGranted) {
                if (allPermissionsGranted) {
                    val callLogObserver = CallLogObserver(
                        context = context,
                        scope = scope,
                        onCallLogChanged = {
                            viewModel.scanNow(silent = true)
                        }
                    )
                    callLogObserver.register()
                    onDispose { callLogObserver.unregister() }
                } else {
                    onDispose { }
                }
            }

            if (showSplash) {
                SplashScreen()
            } else if (!allPermissionsGranted) {
                PermissionScreen(
                    callLogGranted = callLogGranted,
                    callLogPermanentlyDenied = callLogPermanentlyDenied,
                    contactsGranted = contactsGranted,
                    contactsPermanentlyDenied = contactsPermanentlyDenied,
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
            } else if (!settings.hasCompletedOnboarding) {
                OnboardingScreen(
                    onContinue = { viewModel.onboardingCompleted() }
                )
            } else {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route
                val showBottomBar = currentRoute == "main" || currentRoute == null

                Scaffold(
                    contentWindowInsets = WindowInsets.systemBars
                        .exclude(WindowInsets.navigationBars),
                    bottomBar = {
                        if (showBottomBar) {
                            NavigationBar(
                                modifier = Modifier.height(64.dp),
                                containerColor = Color.Transparent,
                                tonalElevation = 0.dp,
                                windowInsets = WindowInsets(0.dp, 0.dp, 0.dp, 8.dp)
                            ) {
                                bottomNavItems.forEachIndexed { index, navItem ->
                                    val selected = selectedTab == index
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = {
                                            selectedTab = index
                                            scope.launch { pagerState.animateScrollToPage(index) }
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) navItem.selectedIcon else navItem.unselectedIcon,
                                                contentDescription = navItem.label,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        },
                                        label = {
                                            Text(
                                                navItem.label,
                                                fontSize = 11.sp
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = "main",
                        modifier = Modifier.padding(innerPadding)
                    ) {
                        composable("main") {
                            HorizontalPager(
                                state = pagerState,
                                modifier = Modifier.fillMaxSize(),
                                beyondViewportPageCount = 1
                            ) { page ->
                                when (page) {
                                    0 -> RemindersScreen(
                                        viewModel = viewModel,
                                        onNavigateToDetail = { callLogId ->
                                            navController.navigate("reminder_detail/$callLogId")
                                        }
                                    )
                                    1 -> HistoryScreen(viewModel = viewModel)
                                    2 -> SettingsScreen(
                                        viewModel = viewModel,
                                        onNavigateToPrivacy = { navController.navigate("privacy") },
                                        callLogGranted = callLogGranted,
                                        contactsGranted = contactsGranted,
                                        notificationsGranted = notificationsGranted
                                    )
                                }
                            }
                        }
                        composable(
                            route = "reminder_detail/{callLogId}",
                            arguments = listOf(navArgument("callLogId") { type = NavType.LongType })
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
    }

    private fun openAppSettings() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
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
        perms.add(Manifest.permission.READ_CONTACTS)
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
            "recallify_work",
            ExistingPeriodicWorkPolicy.KEEP,
            workRequest
        )

        val immediateWork = OneTimeWorkRequestBuilder<MissedCallReminderWorker>()
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(this).enqueue(immediateWork)
    }
}

@androidx.compose.runtime.Composable
private fun SplashScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Outlined.Notifications,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = "Recallify",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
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
