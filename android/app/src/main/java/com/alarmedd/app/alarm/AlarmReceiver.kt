package com.alarmedd.app.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.alarmedd.app.data.model.ActiveAlarmState
import com.alarmedd.app.data.model.AlarmRepository

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val alarmId = intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_ID) ?: return
        val label = intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_LABEL) ?: "Alarm"
        val isSnooze = intent.getBooleanExtra(AlarmScheduler.EXTRA_IS_SNOOZE, false)

        val repo = AlarmRepository(context)
        val alarm = repo.getById(alarmId)

        // Reschedule the next occurrence if this is a repeating alarm (not a snooze)
        if (!isSnooze && alarm != null && alarm.enabled) {
            if (alarm.daysOfWeek.isNotEmpty()) {
                AlarmScheduler.schedule(context, alarm)
            } else {
                repo.upsert(alarm.copy(enabled = false))
            }
        }

        val activeState = ActiveAlarmState(
            alarmId = alarmId,
            label = alarm?.label ?: label,
            startedAtEpochMs = System.currentTimeMillis(),
            snoozeMinutes = alarm?.snoozeMinutes ?: 5,
            maxSnoozes = alarm?.maxSnoozes ?: 2
        )
        repo.setActiveAlarm(activeState)

        val serviceIntent = Intent(context, AlarmRingingService::class.java).apply {
            action = AlarmRingingService.ACTION_START
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, activeState.alarmId)
            putExtra(AlarmScheduler.EXTRA_ALARM_LABEL, activeState.label)
            putExtra(AlarmRingingService.EXTRA_VIBRATE, alarm?.vibrate ?: false)
            putExtra(AlarmRingingService.EXTRA_RINGTONE_URI, alarm?.ringtoneUri)
        }
        ContextCompat.startForegroundService(context, serviceIntent)
    }
}
