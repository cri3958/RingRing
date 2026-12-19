package com.hojin.ringring.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.app.NotificationManager
import android.media.AudioManager
import android.telephony.TelephonyManager
import android.util.Log
import com.hojin.ringring.util.DBHelper

class CallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return

        val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE)
        if (state != TelephonyManager.EXTRA_STATE_RINGING) return

        // Android can send a second RINGING broadcast with the number populated.
        // Do not deduplicate by call state before checking this extra.
        val incomingNumber = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER)
        if (incomingNumber.isNullOrBlank()) {
            Log.w("CallReceiver", "Incoming number unavailable; check Phone and Call Log permissions")
            return
        }

        val incomingKey = phoneNumberKey(incomingNumber)
        if (incomingKey.isEmpty()) return

        val dbHelper = DBHelper(context)
        val isEnabledContact = dbHelper.getPhoneBookLIST().any { phone ->
            phone.getUsing() == "true" && phoneNumberKey(phone.getNumber().orEmpty()) == incomingKey
        }
        if (!isEnabledContact) {
            Log.d("CallReceiver", "Incoming number is not an enabled contact")
            return
        }

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (!notificationManager.isNotificationPolicyAccessGranted) {
            Log.e("CallReceiver", "Notification Policy Access is not granted")
            return
        }

        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        try {
            if (audioManager.ringerMode != AudioManager.RINGER_MODE_NORMAL) {
                audioManager.ringerMode = AudioManager.RINGER_MODE_NORMAL
            }
            val targetVolume = (audioManager.getStreamMaxVolume(AudioManager.STREAM_RING) * 0.8)
                .toInt()
                .coerceAtLeast(1)
            audioManager.setStreamVolume(AudioManager.STREAM_RING, targetVolume, AudioManager.FLAG_PLAY_SOUND)
            Log.i("CallReceiver", "Ringer enabled for an allowed contact")
        } catch (e: SecurityException) {
            Log.e("CallReceiver", "Unable to change ringer mode", e)
        }
    }

    private fun phoneNumberKey(number: String): String {
        val digits = number.filter(Char::isDigit)
        return when {
            digits.startsWith("0082") -> "0" + digits.drop(4)
            digits.startsWith("82") -> "0" + digits.drop(2)
            else -> digits
        }
    }
}
