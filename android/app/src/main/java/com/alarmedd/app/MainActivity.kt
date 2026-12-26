package com.alarmedd.app

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import com.alarmedd.app.alarm.AlarmRingingService
import com.alarmedd.app.alarm.AlarmScheduler
import com.alarmedd.app.data.model.ActiveAlarmState
import com.alarmedd.app.data.model.Alarm
import com.alarmedd.app.data.model.AlarmRepository
import com.alarmedd.app.data.security.PairingStore
import com.alarmedd.app.ui.screens.AlarmListScreen
import com.alarmedd.app.ui.screens.PairingScreen
import com.alarmedd.app.ui.screens.RingingScreen
import com.alarmedd.app.ui.theme.AlarmeddTheme
import com.alarmedd.app.ui.theme.InkBackground

class MainActivity : ComponentActivity() {
    private var refreshTrigger = mutableStateOf(0)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        refreshTrigger.value++
    }

    override fun onResume() {
        super.onResume()
        refreshTrigger.value++
    }

    private fun formatDurationUntil(targetMs: Long): String {
        val diffMin = ((targetMs - System.currentTimeMillis()) / 60_000L).coerceAtLeast(0L)
        val hours = diffMin / 60L
        val mins = diffMin % 60L
        return when {
            hours > 0 && mins > 0 -> "${hours}h ${mins}m"
            hours > 0 -> "${hours}h"
            mins > 0 -> "${mins}m"
            else -> "less than 1m"
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val repo = AlarmRepository(this)
        val pairingStore = PairingStore(this)

        setContent {
            var isDarkMode by remember { mutableStateOf(repo.isDarkMode()) }
            AlarmeddTheme(darkTheme = isDarkMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = InkBackground
                ) {
                    val trigger by refreshTrigger
                    var alarms by remember { mutableStateOf(repo.getAlarms()) }
                    var activeAlarm by remember { mutableStateOf(repo.getActiveAlarm()) }
                    var pairing by remember { mutableStateOf(pairingStore.getPairing()) }
                    var showPairing by remember { mutableStateOf(false) }

                    LaunchedEffect(trigger) {
                        activeAlarm = repo.getActiveAlarm()
                        pairing = pairingStore.getPairing()
                        alarms = repo.getAlarms()
                    }

                    fun stopAlarmService() {
                        val stopIntent = Intent(this@MainActivity, AlarmRingingService::class.java).apply {
                            action = AlarmRingingService.ACTION_STOP
                        }
                        startService(stopIntent)
                        repo.setActiveAlarm(null)
                        activeAlarm = null
                    }

                    when {
                        activeAlarm != null -> {
                            RingingScreen(
                                active = activeAlarm!!,
                                pairing = pairing,
                                onDismissed = {
                                    activeAlarm?.let { AlarmScheduler.cancelSnooze(this@MainActivity, it.alarmId) }
                                    stopAlarmService()
                                },
                                onSnooze = {
                                    val state = activeAlarm!!
                                    if (state.snoozesUsed < state.maxSnoozes) {
                                        AlarmScheduler.scheduleSnooze(
                                            this@MainActivity,
                                            state.alarmId,
                                            state.label,
                                            state.snoozeMinutes,
                                            snoozesUsed = state.snoozesUsed + 1
                                        )
                                        stopAlarmService()
                                    }
                                }
                            )
                        }
                        showPairing -> {
                            PairingScreen(
                                existingPairing = pairing,
                                defaultRingtoneUri = repo.getDefaultRingtoneUri(),
                                onSetDefaultRingtone = { uri -> repo.setDefaultRingtoneUri(uri) },
                                onSavePairing = { newPairing ->
                                    pairingStore.savePairing(newPairing)
                                    pairing = newPairing
                                },
                                onClearPairing = {
                                    pairingStore.clearPairing()
                                    pairing = null
                                },
                                onBack = { showPairing = false }
                            )
                        }
                        else -> {
                            AlarmListScreen(
                                alarms = alarms,
                                pairing = pairing,
                                isDarkMode = isDarkMode,
                                onToggleTheme = {
                                    isDarkMode = !isDarkMode
                                    repo.setDarkMode(isDarkMode)
                                },
                                onAddOrUpdate = { alarm: Alarm ->
                                    alarms = repo.upsert(alarm)
                                    AlarmScheduler.schedule(this@MainActivity, alarm)
                                    val msg = if (alarm.enabled) {
                                        val triggerMs = AlarmScheduler.computeNextTriggerMs(alarm)
                                        "Alarm set for ${formatDurationUntil(triggerMs)} from now"
                                    } else {
                                        "Alarm turned off"
                                    }
                                    Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
                                },
                                onDelete = { alarmId ->
                                    AlarmScheduler.cancel(this@MainActivity, alarmId)
                                    alarms = repo.delete(alarmId)
                                    if (activeAlarm?.alarmId == alarmId) {
                                        stopAlarmService()
                                    }
                                },
                                onOpenPairing = { showPairing = true },
                                onTestRing = { alarm ->
                                    val state = ActiveAlarmState(
                                        alarmId = alarm.id,
                                        label = alarm.label,
                                        startedAtEpochMs = System.currentTimeMillis(),
                                        snoozeMinutes = alarm.snoozeMinutes,
                                        maxSnoozes = alarm.maxSnoozes
                                    )
                                    repo.setActiveAlarm(state)
                                    activeAlarm = state

                                    // Actually start the ringing service so user hears the real sound!
                                    val serviceIntent = Intent(this@MainActivity, AlarmRingingService::class.java).apply {
                                        action = AlarmRingingService.ACTION_START
                                        putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarm.id)
                                        putExtra(AlarmScheduler.EXTRA_ALARM_LABEL, alarm.label)
                                        putExtra(AlarmRingingService.EXTRA_VIBRATE, alarm.vibrate)
                                        putExtra(
                                            AlarmRingingService.EXTRA_RINGTONE_URI,
                                            alarm.ringtoneUri ?: repo.getDefaultRingtoneUri()
                                        )
                                    }
                                    ContextCompat.startForegroundService(this@MainActivity, serviceIntent)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
