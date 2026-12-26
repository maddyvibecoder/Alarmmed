package com.alarmedd.app.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.alarmedd.app.data.model.AlarmRepository

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val validActions = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED
        )
        if (intent.action !in validActions) return

        val repo = AlarmRepository(context)
        repo.getAlarms().filter { it.enabled }.forEach { alarm ->
            AlarmScheduler.schedule(context, alarm)
        }
    }
}
