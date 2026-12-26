package com.alarmedd.app.data.model

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class AlarmRepository(context: Context) {
    private val prefs = context.getSharedPreferences("alarmedd_alarms", Context.MODE_PRIVATE)
    private val gson = Gson()

    fun getAlarms(): List<Alarm> {
        val raw = prefs.getString(KEY_ALARMS, null) ?: return emptyList()
        val type = object : TypeToken<List<Alarm>>() {}.type
        return runCatching { gson.fromJson<List<Alarm>>(raw, type) }.getOrDefault(emptyList())
    }

    fun saveAlarms(alarms: List<Alarm>) {
        prefs.edit().putString(KEY_ALARMS, gson.toJson(alarms)).apply()
    }

    fun upsert(alarm: Alarm): List<Alarm> {
        val current = getAlarms().toMutableList()
        val idx = current.indexOfFirst { it.id == alarm.id }
        if (idx >= 0) current[idx] = alarm else current.add(alarm)
        val sorted = current.sortedWith(compareBy({ it.hour }, { it.minute }))
        saveAlarms(sorted)
        return sorted
    }

    fun delete(alarmId: String): List<Alarm> {
        val updated = getAlarms().filterNot { it.id == alarmId }
        saveAlarms(updated)
        return updated
    }

    fun getById(alarmId: String): Alarm? = getAlarms().firstOrNull { it.id == alarmId }

    fun setActiveAlarm(state: ActiveAlarmState?) {
        if (state == null) {
            prefs.edit().remove(KEY_ACTIVE).apply()
        } else {
            prefs.edit().putString(KEY_ACTIVE, gson.toJson(state)).apply()
        }
    }

    fun getActiveAlarm(): ActiveAlarmState? {
        val raw = prefs.getString(KEY_ACTIVE, null) ?: return null
        return runCatching { gson.fromJson(raw, ActiveAlarmState::class.java) }.getOrNull()
    }

    fun setDefaultRingtoneUri(uri: String?) {
        if (uri.isNullOrBlank()) {
            prefs.edit().remove(KEY_DEFAULT_RINGTONE).apply()
        } else {
            prefs.edit().putString(KEY_DEFAULT_RINGTONE, uri).apply()
        }
    }

    fun getDefaultRingtoneUri(): String? = prefs.getString(KEY_DEFAULT_RINGTONE, null)

    fun setDarkMode(dark: Boolean) {
        prefs.edit().putBoolean(KEY_DARK_MODE, dark).apply()
    }

    fun isDarkMode(): Boolean = prefs.getBoolean(KEY_DARK_MODE, true)

    companion object {
        private const val KEY_ALARMS = "alarms_json"
        private const val KEY_ACTIVE = "active_alarm_json"
        private const val KEY_DEFAULT_RINGTONE = "default_ringtone_uri"
        private const val KEY_DARK_MODE = "dark_mode_enabled"
    }
}
