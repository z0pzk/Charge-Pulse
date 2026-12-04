package com.example.chargepulse

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val serviceIntent = Intent(context, ChargeMonitorService::class.java)
        if (intent.action == Intent.ACTION_POWER_CONNECTED) {
            serviceIntent.action = ChargeMonitorService.ACTION_TEST_PULSE
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(serviceIntent)
        } else {
            context.startService(serviceIntent)
        }
    }
}
