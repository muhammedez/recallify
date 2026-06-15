package com.muhammedez.recallify.calllog

import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.CallLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class CallLogObserver(
    private val context: Context,
    private val scope: CoroutineScope,
    private val onCallLogChanged: suspend () -> Unit
) {
    private var contentObserver: ContentObserver? = null
    private var debounceJob: Job? = null

    fun register() {
        if (contentObserver != null) return

        contentObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                debounceJob?.cancel()
                debounceJob = scope.launch {
                    delay(DEBOUNCE_MS)
                    onCallLogChanged()
                }
            }
        }

        context.contentResolver.registerContentObserver(
            CallLog.Calls.CONTENT_URI,
            true,
            contentObserver!!
        )
    }

    fun unregister() {
        debounceJob?.cancel()
        debounceJob = null
        contentObserver?.let {
            context.contentResolver.unregisterContentObserver(it)
        }
        contentObserver = null
    }

    companion object {
        private const val DEBOUNCE_MS = 1500L
    }
}
