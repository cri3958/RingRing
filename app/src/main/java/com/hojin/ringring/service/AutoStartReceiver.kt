package com.hojin.ringring.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import com.hojin.ringring.util.DBHelper


class AutoStartReceiver : BroadcastReceiver() {
    //재부팅시 동작
    override fun onReceive(context: Context, intent: Intent) {
        val dbHelper = DBHelper(context)
        if(dbHelper.getStatus() != "ON")
            return

        val ACTION_AUTOSTART_SERVICE: String = "android.intent.action.BOOT_COMPLETED"
        val action = intent.action.toString()
        if (action == ACTION_AUTOSTART_SERVICE) {
            Toast.makeText(context.applicationContext, "start with AutoStartReceiver", Toast.LENGTH_SHORT).show()
            val intent: Intent = Intent(context.applicationContext, RingService::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            }
        }
    }
}
