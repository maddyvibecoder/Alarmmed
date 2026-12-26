package com.alarmedd.app.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.alarmedd.app.MainActivity
import com.alarmedd.app.data.model.Alarm
import java.util.Calendar

object AlarmScheduler {
    const val EXTRA_ALARM_ID = "extra_alarm_id"
    const val EXTRA_ALARM_LABEL = "extra_alarm_label"
    const val EXTRA_IS_SNOOZE = "extra_is_snooze"
    const val EXTRA_SNOOZES_USED = "extra_snoozes_used"

    fun schedule(context: Context, alarm: Alarm) {
        if (!alarm.enabled) {
            cancel(context, alarm.id)
            return
        }
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val triggerAt = computeNextTriggerMs(alarm)
        val pendingIntent = buildAlarmPendingIntent(context, alarm.id, alarm.label, isSnooze = false, snoozesUsed = 0)

        val showIntent = PendingIntent.getActivity(
            context,
            alarm.id.hashCode(),
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val info = AlarmManager.AlarmClockInfo(triggerAt, showIntent)
        alarmManager.setAlarmClock(info, pendingIntent)
    }

    fun scheduleSnooze(context: Context, alarmId: String, label: String, minutes: Int, snoozesUsed: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val triggerAt = System.currentTimeMillis() + minutes * 60_000L
        val pendingIntent = buildAlarmPendingIntent(context, alarmId, label, isSnooze = true, snoozesUsed = snoozesUsed)
        val showIntent = PendingIntent.getActivity(
            context,
            alarmId.hashCode(),
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAt, showIntent), pendingIntent)
    }

    fun cancel(context: Context, alarmId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        // Cancel BOTH the scheduled alarm AND any pending snooze for this alarm
        alarmManager.cancel(buildAlarmPendingIntent(context, alarmId, "", isSnooze = false))
        alarmManager.cancel(buildAlarmPendingIntent(context, alarmId, "", isSnooze = true))
    }

    fun cancelSnooze(context: Context, alarmId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(buildAlarmPendingIntent(context, alarmId, "", isSnooze = true))
    }

    private fun buildAlarmPendingIntent(
        context: Context,
        alarmId: String,
        label: String,
        isSnooze: Boolean,
        snoozesUsed: Int = 0
    ): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(EXTRA_ALARM_ID, alarmId)
            putExtra(EXTRA_ALARM_LABEL, label)
            putExtra(EXTRA_IS_SNOOZE, isSnooze)
            putExtra(EXTRA_SNOOZES_USED, snoozesUsed)
        }
        val requestCode = alarmId.hashCode() + if (isSnooze) 1 else 0
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun computeNextTriggerMs(alarm: Alarm, nowMs: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, alarm.hour)
            set(Calendar.MINUTE, alarm.minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        if (alarm.daysOfWeek.isEmpty()) {
            if (cal.timeInMillis <= nowMs) {
                cal.add(Calendar.DAY_OF_YEAR, 1)
            }
            return cal.timeInMillis
        }

        // Convert Calendar day (Sun=1..Sat=7) to ISO day (Mon=1..Sun=7)
        for (offset in 0..7) {
            val candidate = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, offset) }
            val isoDay = when (candidate.get(Calendar.DAY_OF_WEEK)) {
                Calendar.MONDAY -> 1
                Calendar.TUESDAY -> 2
                Calendar.WEDNESDAY -> 3
                Calendar.THURSDAY -> 4
                Calendar.FRIDAY -> 5
                Calendar.SATURDAY -> 6
                Calendar.SUNDAY -> 7
                else -> 1
            }
            if (isoDay in alarm.daysOfWeek && candidate.timeInMillis > nowMs) {
                return candidate.timeInMillis
            }
        }
        return cal.timeInMillis + 24 * 60 * 60 * 1000L
    }
}
