package com.example.myapp.calllog

import android.content.ContentResolver
import android.content.Context
import android.provider.CallLog

class MissedCallScanner(private val context: Context) {

    data class MissedCallInfo(
        val callLogId: Long,
        val phoneNumber: String,
        val contactName: String?,
        val missedAt: Long
    )

    fun scanMissedCalls(): List<MissedCallInfo> {
        val missedCalls = mutableListOf<MissedCallInfo>()
        val resolver: ContentResolver = context.contentResolver

        val projection = arrayOf(
            CallLog.Calls._ID,
            CallLog.Calls.NUMBER,
            CallLog.Calls.CACHED_NAME,
            CallLog.Calls.DATE,
            CallLog.Calls.TYPE
        )

        val selection = "${CallLog.Calls.TYPE} = ?"
        val selectionArgs = arrayOf(CallLog.Calls.MISSED_TYPE.toString())

        val sortOrder = "${CallLog.Calls.DATE} DESC"

        resolver.query(
            CallLog.Calls.CONTENT_URI,
            projection,
            selection,
            selectionArgs,
            sortOrder
        )?.use { cursor ->
            val idIndex = cursor.getColumnIndex(CallLog.Calls._ID)
            val numberIndex = cursor.getColumnIndex(CallLog.Calls.NUMBER)
            val nameIndex = cursor.getColumnIndex(CallLog.Calls.CACHED_NAME)
            val dateIndex = cursor.getColumnIndex(CallLog.Calls.DATE)

            while (cursor.moveToNext()) {
                val callLogId = cursor.getLong(idIndex)
                val phoneNumber = cursor.getString(numberIndex) ?: ""
                val contactName = cursor.getString(nameIndex)
                val missedAt = cursor.getLong(dateIndex)

                if (phoneNumber.isNotBlank()) {
                    missedCalls.add(
                        MissedCallInfo(callLogId, phoneNumber, contactName, missedAt)
                    )
                }
            }
        }

        return missedCalls
    }

    fun scanMissedCallsSince(sinceTimeMillis: Long): List<MissedCallInfo> {
        val missedCalls = mutableListOf<MissedCallInfo>()
        val resolver: ContentResolver = context.contentResolver

        val projection = arrayOf(
            CallLog.Calls._ID,
            CallLog.Calls.NUMBER,
            CallLog.Calls.CACHED_NAME,
            CallLog.Calls.DATE,
            CallLog.Calls.TYPE
        )

        val selection = "${CallLog.Calls.TYPE} = ? AND ${CallLog.Calls.DATE} > ?"
        val selectionArgs = arrayOf(
            CallLog.Calls.MISSED_TYPE.toString(),
            sinceTimeMillis.toString()
        )

        val sortOrder = "${CallLog.Calls.DATE} DESC"

        resolver.query(
            CallLog.Calls.CONTENT_URI,
            projection,
            selection,
            selectionArgs,
            sortOrder
        )?.use { cursor ->
            val idIndex = cursor.getColumnIndex(CallLog.Calls._ID)
            val numberIndex = cursor.getColumnIndex(CallLog.Calls.NUMBER)
            val nameIndex = cursor.getColumnIndex(CallLog.Calls.CACHED_NAME)
            val dateIndex = cursor.getColumnIndex(CallLog.Calls.DATE)

            while (cursor.moveToNext()) {
                val callLogId = cursor.getLong(idIndex)
                val phoneNumber = cursor.getString(numberIndex) ?: ""
                val contactName = cursor.getString(nameIndex)
                val missedAt = cursor.getLong(dateIndex)

                if (phoneNumber.isNotBlank()) {
                    missedCalls.add(
                        MissedCallInfo(callLogId, phoneNumber, contactName, missedAt)
                    )
                }
            }
        }

        return missedCalls
    }
}
