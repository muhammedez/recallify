package com.muhammedez.recallify.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.muhammedez.recallify.calllog.MissedCallScanner
import com.muhammedez.recallify.data.AppDatabase
import com.muhammedez.recallify.data.DismissReason
import com.muhammedez.recallify.data.MissedCallReminder
import com.muhammedez.recallify.data.ReminderLogic
import com.muhammedez.recallify.data.ReminderRepository
import com.muhammedez.recallify.data.ReminderStatus
import com.muhammedez.recallify.notifications.ReminderNotificationManager
import com.muhammedez.recallify.data.SettingsManager
import com.muhammedez.recallify.settings.SettingsRepository
import com.muhammedez.recallify.worker.MissedCallReminderWorker
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkQuery
import com.muhammedez.recallify.settings.ReminderSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import com.google.common.util.concurrent.ListenableFuture

class ReminderViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: ReminderRepository
    private val notificationManager: ReminderNotificationManager
    private val settingsRepository: SettingsRepository

    val activeReminders: StateFlow<List<MissedCallReminder>>
    val historyReminders: StateFlow<List<MissedCallReminder>>
    val activeReminderCount: StateFlow<Int>
    val settings: StateFlow<ReminderSettings>
    val filteredHistoryReminders: StateFlow<List<MissedCallReminder>>

    private val _events = MutableSharedFlow<UiEvent>()
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _scanningLock = AtomicBoolean(false)

    private val _workerStatus = MutableStateFlow("Loading...")
    val workerStatus: StateFlow<String> = _workerStatus.asStateFlow()

    private val _historyFilter = MutableStateFlow<ReminderStatus?>(null)
    val historyFilter: StateFlow<ReminderStatus?> = _historyFilter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _notificationLog = MutableStateFlow<List<com.muhammedez.recallify.data.NotificationLogEntry>>(emptyList())
    val notificationLog: StateFlow<List<com.muhammedez.recallify.data.NotificationLogEntry>> = _notificationLog.asStateFlow()

    private val _detailReminder = MutableStateFlow<MissedCallReminder?>(null)
    val detailReminder: StateFlow<MissedCallReminder?> = _detailReminder.asStateFlow()

    private val _notificationWarning = MutableStateFlow<String?>(null)
    val notificationWarning: StateFlow<String?> = _notificationWarning.asStateFlow()

    sealed class UiEvent {
        data class ScanResult(val newCount: Int) : UiEvent()
        data class Error(val message: String) : UiEvent()
        data class ActionUndo(val callLogId: Long, val action: String) : UiEvent()
    }

    init {
        val db = AppDatabase.getDatabase(application)
        repository = ReminderRepository(db.reminderDao())
        notificationManager = ReminderNotificationManager(application)
        settingsRepository = SettingsRepository(application)

        activeReminders = repository.getActiveReminders()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

        historyReminders = repository.getHistoryReminders()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

        activeReminderCount = activeReminders
            .map { it.size }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

        settings = settingsRepository.settings
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ReminderSettings())

        filteredHistoryReminders = combine(historyReminders, _historyFilter, _searchQuery) { reminders, filter, query ->
            val statusFiltered = if (filter == null) reminders
            else reminders.filter { it.status == filter }
            if (query.isBlank()) statusFiltered
            else statusFiltered.filter {
                (it.contactName?.contains(query, ignoreCase = true) == true) ||
                it.phoneNumber.contains(query)
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

        loadWorkerStatus()
    }

    private fun loadWorkerStatus() {
        viewModelScope.launch {
            _workerStatus.value = withContext(Dispatchers.IO) {
                val workManager = WorkManager.getInstance(getApplication<Application>())
                val query = WorkQuery.Builder
                    .fromUniqueWorkNames(listOf("recallify_work"))
                    .addStates(listOf(
                        WorkInfo.State.ENQUEUED,
                        WorkInfo.State.RUNNING,
                        WorkInfo.State.SUCCEEDED,
                        WorkInfo.State.FAILED,
                        WorkInfo.State.CANCELLED
                    ))
                    .build()
                try {
                    val list = workManager.getWorkInfos(query).get()
                    if (list.isEmpty()) "Not scheduled"
                    else list.first().state.name.lowercase().replaceFirstChar { it.uppercase() }
                } catch (_: Exception) {
                    "Unknown"
                }
            }
        }
    }

    fun scanNow(silent: Boolean = false) {
        if (!_scanningLock.compareAndSet(false, true)) return
        viewModelScope.launch {
            _isScanning.value = true
            try {
                val settings = settingsRepository.settings.first()
                val sinceTime = if (settings.lastScanTimeMillis > 0) {
                    settings.lastScanTimeMillis
                } else {
                    System.currentTimeMillis() - 24 * 60 * 60 * 1000L
                }

                val scanner = MissedCallScanner(getApplication())
                val now = System.currentTimeMillis()
                val missedCalls = scanner.scanMissedCallsSince(sinceTime)

                var newCount = 0
                for (call in missedCalls) {
                    val existingByCallId = repository.getByCallLogId(call.callLogId)
                    if (existingByCallId != null) continue

                    val activeByPhone = repository.getActiveByPhoneNumber(call.phoneNumber)
                    if (activeByPhone != null) {
                        repository.update(activeByPhone.copy(
                            missedAt = call.missedAt,
                            nextNotifyAt = now
                        ))
                    } else {
                        val reminder = MissedCallReminder(
                            callLogId = call.callLogId,
                            phoneNumber = call.phoneNumber,
                            contactName = call.contactName,
                            missedAt = call.missedAt,
                            status = ReminderStatus.ACTIVE,
                            nextNotifyAt = now,
                            createdAt = now,
                            reminderIntervalMinutes = settings.defaultReminderIntervalMinutes
                        )
                        if (repository.insertIfNotExists(reminder)) {
                            newCount++
                        }
                    }
                }

                settingsRepository.setLastScanTime(now)
                sendNotificationsForDueReminders()
                if (!silent) {
                    _events.emit(UiEvent.ScanResult(newCount))
                }
            } catch (e: SecurityException) {
                _events.emit(UiEvent.Error("Call log permission required"))
            } catch (e: Exception) {
                _events.emit(UiEvent.Error("Scan failed: ${e.message}"))
            } finally {
                _isScanning.value = false
                _scanningLock.set(false)
            }
        }
    }

    private suspend fun sendNotificationsForDueReminders() {
        if (!notificationManager.hasNotificationPermission()) return
        val now = System.currentTimeMillis()
        val currentSettings = settingsRepository.settings.first()

        val dueReminders = repository.getRemindersDueForNotification(now)
        var sentCount = 0
        for (reminder in dueReminders) {
            if (ReminderLogic.shouldAutoDismiss(reminder.repeatCount, currentSettings.maxRepeatCount)) {
                repository.markDismissed(reminder.callLogId, DismissReason.MAX_REPEAT_REACHED)
                continue
            }

            if (currentSettings.quietHoursEnabled) {
                val cal = Calendar.getInstance()
                val currentMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
                if (ReminderLogic.isInQuietHours(currentMinutes, currentSettings.quietHoursStartMinutes, currentSettings.quietHoursEndMinutes)) {
                    continue
                }
            }

            notificationManager.showReminderNotification(reminder, currentSettings)
            repository.insertNotificationLog(
                com.muhammedez.recallify.data.NotificationLogEntry(
                    callLogId = reminder.callLogId,
                    notifiedAt = now,
                    repeatCount = reminder.repeatCount + 1
                )
            )

            val updated = reminder.copy(
                lastNotifiedAt = now,
                nextNotifyAt = now + (reminder.reminderIntervalMinutes * 60_000L),
                repeatCount = reminder.repeatCount + 1
            )
            repository.update(updated)
            sentCount++
        }

        if (sentCount > 0) {
            settingsRepository.setLastNotificationTime(now)
        }
    }

    fun markCompleted(callLogId: Long) {
        viewModelScope.launch {
            repository.markCompleted(callLogId)
            notificationManager.cancelNotification(callLogId)
            _events.emit(UiEvent.ActionUndo(callLogId, "marked done"))
        }
    }

    fun undoMarkCompleted(callLogId: Long) {
        viewModelScope.launch {
            repository.undoComplete(callLogId)
        }
    }

    fun dismissReminder(callLogId: Long) {
        viewModelScope.launch {
            repository.markDismissed(callLogId, DismissReason.USER_DISMISSED)
            notificationManager.cancelNotification(callLogId)
            _events.emit(UiEvent.ActionUndo(callLogId, "dismissed"))
        }
    }

    fun undoDismissReminder(callLogId: Long) {
        viewModelScope.launch {
            repository.undoDismiss(callLogId)
        }
    }

    fun snoozeReminder(callLogId: Long, intervalMinutes: Int = 30) {
        viewModelScope.launch {
            repository.snooze(callLogId, intervalMinutes)
            notificationManager.cancelNotification(callLogId)
            scheduleOneShotWorker(intervalMinutes)
        }
    }

    private fun scheduleOneShotWorker(delayMinutes: Int) {
        val workRequest = OneTimeWorkRequestBuilder<MissedCallReminderWorker>()
            .setInitialDelay(delayMinutes.toLong(), TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(getApplication()).enqueue(workRequest)
    }

    fun addReminder(phoneNumber: String, contactName: String?) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val manualId = -System.nanoTime()
            val settings = settingsRepository.settings.first()
            val reminder = MissedCallReminder(
                callLogId = manualId,
                phoneNumber = phoneNumber,
                contactName = contactName?.takeIf { it.isNotBlank() },
                missedAt = now,
                nextNotifyAt = now,
                reminderIntervalMinutes = settings.defaultReminderIntervalMinutes
            )
            repository.insertIfNotExists(reminder)
            scheduleOneShotWorker(0)
        }
    }

    fun clearAll() {
        viewModelScope.launch {
            repository.deleteAll()
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.deleteHistoryOlderThan(System.currentTimeMillis())
        }
    }

    fun deleteReminder(callLogId: Long) {
        viewModelScope.launch {
            repository.deleteByCallLogId(callLogId)
            notificationManager.cancelNotification(callLogId)
        }
    }

    fun setHistoryFilter(status: ReminderStatus?) {
        _historyFilter.value = status
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun loadNotificationLog(callLogId: Long) {
        viewModelScope.launch {
            _notificationLog.value = withContext(Dispatchers.IO) {
                repository.getNotificationLog(callLogId)
            }
        }
    }

    fun loadReminderByCallLogId(callLogId: Long) {
        viewModelScope.launch {
            _detailReminder.value = activeReminders.value.find { it.callLogId == callLogId }
                ?: historyReminders.value.find { it.callLogId == callLogId }
                ?: repository.getByCallLogId(callLogId)
        }
    }

    fun performHealthCheck() {
        viewModelScope.launch {
            try {
                val workManager = WorkManager.getInstance(getApplication<Application>())
                val query = WorkQuery.Builder
                    .fromUniqueWorkNames(listOf("recallify_work"))
                    .addStates(listOf(WorkInfo.State.ENQUEUED, WorkInfo.State.RUNNING))
                    .build()
                val activeWork = workManager.getWorkInfos(query).get()
                if (activeWork.isEmpty()) {
                    val workRequest = PeriodicWorkRequestBuilder<MissedCallReminderWorker>(
                        15, TimeUnit.MINUTES
                    )
                        .setConstraints(Constraints.Builder().build())
                        .build()
                    workManager.enqueueUniquePeriodicWork(
                        "recallify_work",
                        ExistingPeriodicWorkPolicy.KEEP,
                        workRequest
                    )
                    val immediateWork = OneTimeWorkRequestBuilder<MissedCallReminderWorker>()
                        .build()
                    workManager.enqueue(immediateWork)
                }
            } catch (_: Exception) { }
            loadWorkerStatus()
        }
    }

    fun sendTestNotification() {
        viewModelScope.launch {
            try {
                if (!notificationManager.hasNotificationPermission()) {
                    _events.emit(UiEvent.Error("Notification permission required"))
                    return@launch
                }
                val currentSettings = settingsRepository.settings.first()
                val testReminder = MissedCallReminder(
                    callLogId = -1,
                    phoneNumber = "555-0123",
                    contactName = "Test Reminder",
                    missedAt = System.currentTimeMillis(),
                    status = ReminderStatus.ACTIVE,
                    nextNotifyAt = System.currentTimeMillis()
                )
                notificationManager.showReminderNotification(testReminder, currentSettings)
            } catch (_: Exception) {
                _events.emit(UiEvent.Error("Failed to send test notification"))
            }
        }
    }

    fun runWorkerNow() {
        viewModelScope.launch {
            try {
                val workRequest = OneTimeWorkRequestBuilder<MissedCallReminderWorker>()
                    .build()
                WorkManager.getInstance(getApplication<Application>()).enqueue(workRequest)
            } catch (_: Exception) {
                _events.emit(UiEvent.Error("Failed to run worker"))
            }
        }
    }

    fun runReminderCheckNow() {
        viewModelScope.launch {
            try {
                if (!notificationManager.hasNotificationPermission()) {
                    _events.emit(UiEvent.Error("Notification permission required"))
                    return@launch
                }
                sendNotificationsForDueReminders()
            } catch (_: Exception) {
                _events.emit(UiEvent.Error("Failed to run reminder check"))
            }
        }
    }

    fun resetOnboarding() {
        viewModelScope.launch {
            try {
                settingsRepository.resetOnboarding()
            } catch (_: Exception) { }
        }
    }

    fun onboardingCompleted() {
        viewModelScope.launch {
            try {
                settingsRepository.setOnboardingCompleted(true)
            } catch (_: Exception) { }
        }
    }

    fun setReminderInterval(minutes: Int) {
        SettingsManager(getApplication()).defaultReminderIntervalMinutes = minutes
        viewModelScope.launch {
            try { settingsRepository.setDefaultReminderInterval(minutes) } catch (_: Exception) {}
        }
    }

    fun setMaxRepeatCount(count: Int) {
        viewModelScope.launch {
            try { settingsRepository.setMaxRepeatCount(count) } catch (_: Exception) {}
        }
    }

    fun setQuietHoursEnabled(enabled: Boolean) {
        viewModelScope.launch {
            try { settingsRepository.setQuietHoursEnabled(enabled) } catch (_: Exception) {}
        }
    }

    fun setQuietHoursStart(minutes: Int) {
        viewModelScope.launch {
            try { settingsRepository.setQuietHoursStart(minutes) } catch (_: Exception) {}
        }
    }

    fun setQuietHoursEnd(minutes: Int) {
        viewModelScope.launch {
            try { settingsRepository.setQuietHoursEnd(minutes) } catch (_: Exception) {}
        }
    }

    fun setHistoryCleanupDays(days: Int) {
        viewModelScope.launch {
            try { settingsRepository.setHistoryCleanupDays(days) } catch (_: Exception) {}
        }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch {
            try {
                settingsRepository.setSoundEnabled(enabled)
            } catch (_: Exception) { }
        }
    }

    fun setVibrationEnabled(enabled: Boolean) {
        viewModelScope.launch {
            try {
                settingsRepository.setVibrationEnabled(enabled)
            } catch (_: Exception) { }
        }
    }
}
