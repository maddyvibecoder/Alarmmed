package com.alarmedd.app.data.model

import java.util.UUID

data class Alarm(
    val id: String = UUID.randomUUID().toString(),
    val label: String = "Morning Alarm",
    val hour: Int = 5,
    val minute: Int = 30,
    val daysOfWeek: Set<Int> = setOf(1, 2, 3, 4, 5), // 1 = Mon ... 7 = Sun
    val enabled: Boolean = true,
    val snoozeMinutes: Int = 5,
    val maxSnoozes: Int = 2,
    val vibrate: Boolean = false,
    val ringtoneUri: String? = null
) {
    fun formattedTime(): String {
        val h = if (hour % 12 == 0) 12 else hour % 12
        val m = minute.toString().padStart(2, '0')
        val period = if (hour < 12) "AM" else "PM"
        return "$h:$m $period"
    }

    fun shortId(): String = id.take(8).uppercase()

    fun repeatSummary(): String {
        if (daysOfWeek.isEmpty()) return "Once"
        if (daysOfWeek == setOf(1, 2, 3, 4, 5, 6, 7)) return "Every day"
        if (daysOfWeek == setOf(1, 2, 3, 4, 5)) return "Weekdays"
        if (daysOfWeek == setOf(6, 7)) return "Weekends"
        val names = mapOf(1 to "Mon", 2 to "Tue", 3 to "Wed", 4 to "Thu", 5 to "Fri", 6 to "Sat", 7 to "Sun")
        return daysOfWeek.sorted().mapNotNull { names[it] }.joinToString(", ")
    }
}

data class DevicePairing(
    val deviceId: String,
    val deviceName: String,
    val sharedSecretBase32: String,
    val pairedAtEpochMs: Long
)

data class ActiveAlarmState(
    val alarmId: String,
    val label: String,
    val startedAtEpochMs: Long,
    val snoozeMinutes: Int,
    val maxSnoozes: Int,
    val snoozesUsed: Int = 0
)
