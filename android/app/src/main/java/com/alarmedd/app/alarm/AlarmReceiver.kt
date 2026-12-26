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
        val snoozesUsed = intent.getIntExtra(AlarmScheduler.EXTRA_SNOOZES_USED, 0)

        val repo = AlarmRepository(context)
        val alarm = repo.getById(alarmId)

        // Never ring a ghost alarm that was deleted (or disabled before a non-snooze fire)
        if (alarm == null) return
        if (!isSnooze && !alarm.enabled) return

        // Reschedule the next occurrence if this is a repeating alarm (not a snooze)
        if (!isSnooze && alarm.enabled) {
            if (alarm.daysOfWeek.isNotEmpty()) {
                AlarmScheduler.schedule(context, alarm)
            } else {
                repo.upsert(alarm.copy(enabled = false))
            }
        }

        val activeState = ActiveAlarmState(
            alarmId = alarmId,
            label = alarm.label.ifBlank { label },
            startedAtEpochMs = System.currentTimeMillis(),
            snoozeMinutes = alarm.snoozeMinutes,
            maxSnoozes = alarm.maxSnoozes,
            snoozesUsed = snoozesUsed
        )
        repo.setActiveAlarm(activeState)

        val serviceIntent = Intent(context, AlarmRingingService::class.java).apply {
            action = AlarmRingingService.ACTION_START
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, activeState.alarmId)
            putExtra(AlarmScheduler.EXTRA_ALARM_LABEL, activeState.label)
            putExtra(AlarmRingingService.EXTRA_VIBRATE, alarm.vibrate)
            putExtra(
                AlarmRingingService.EXTRA_RINGTONE_URI,
                alarm.ringtoneUri ?: repo.getDefaultRingtoneUri()
            )
        }
        ContextCompat.startForegroundService(context, serviceIntent)
    }
}
