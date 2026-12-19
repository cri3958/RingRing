package com.hojin.ringring.service

import android.annotation.SuppressLint
import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.provider.CallLog
import android.util.Log


class CallLogObserver(val context: Context, val handler: Handler): ContentObserver(handler){
    @SuppressLint("Range")
    override fun onChange(selfChange: Boolean) {
        super.onChange(selfChange)

        // 새로운 통화 기록이 추가되었는지 확인합니다.
        val cursor = context.contentResolver.query(CallLog.Calls.CONTENT_URI, null, null, null, CallLog.Calls.DATE + " DESC")
        if (cursor?.moveToNext() == true) {
            val lastCallNumber = cursor.getString(cursor.getColumnIndex(CallLog.Calls.NUMBER))
            val lastCallType = cursor.getInt(cursor.getColumnIndex(CallLog.Calls.TYPE))
            val lastCallDate = cursor.getLong(cursor.getColumnIndex(CallLog.Calls.DATE))
            val lastCallDuration = cursor.getLong(cursor.getColumnIndex(CallLog.Calls.DURATION))

            // 새로운 통화 기록 정보를 로그로 출력합니다.
            Log.i("CallLogObserver", "Last call number: $lastCallNumber")
            Log.i("CallLogObserver", "Last call type: $lastCallType")
            Log.i("CallLogObserver", "Last call date: $lastCallDate")
            Log.i("CallLogObserver", "Last call duration: $lastCallDuration")
        }
        cursor?.close()
    }

}