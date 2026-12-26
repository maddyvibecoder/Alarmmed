package com.alarmedd.app.ui.screens

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.RingtoneManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Laptop
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alarmedd.app.alarm.AlarmScheduler
import com.alarmedd.app.data.model.Alarm
import com.alarmedd.app.data.model.DevicePairing
import com.alarmedd.app.ui.theme.*
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AlarmListScreen(
    alarms: List<Alarm>,
    pairing: DevicePairing?,
    isDarkMode: Boolean,
    onToggleTheme: () -> Unit,
    onAddOrUpdate: (Alarm) -> Unit,
    onDelete: (String) -> Unit,
    onOpenPairing: () -> Unit,
    onTestRing: (Alarm) -> Unit
) {
    val context = LocalContext.current
    var editingAlarm by remember { mutableStateOf<Alarm?>(null) }
    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val alarmVolume = remember(alarms) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        am.getStreamVolume(AudioManager.STREAM_ALARM)
    }

    // #1: Next alarm countdown
    val nextAlarmCountdown = remember(alarms, nowMs / 30_000L) {
        val enabled = alarms.filter { it.enabled }
        if (enabled.isEmpty()) null
        else {
            val nextTrigger = enabled.minOf { AlarmScheduler.computeNextTriggerMs(it, nowMs) }
            val diffMin = ((nextTrigger - nowMs) / 60_000L).coerceAtLeast(0L)
            val h = diffMin / 60L
            val m = diffMin % 60L
            when {
                h > 0 && m > 0 -> "Next alarm in ${h}h ${m}m"
                h > 0 -> "Next alarm in ${h}h"
                m > 0 -> "Next alarm in ${m}m"
                else -> "Next alarm in less than 1m"
            }
        }
    }

    // #4: Live clock strings
    val liveTime = remember(nowMs / 1000L) {
        SimpleDateFormat("h:mm", Locale.getDefault()).format(Date(nowMs))
    }
    val liveSeconds = remember(nowMs / 1000L) {
        SimpleDateFormat(":ss", Locale.getDefault()).format(Date(nowMs))
    }
    val livePeriod = remember(nowMs / 60_000L) {
        SimpleDateFormat("a", Locale.getDefault()).format(Date(nowMs))
    }
    val liveDate = remember(nowMs / 60_000L) {
        SimpleDateFormat("EEEE, MMM d", Locale.getDefault()).format(Date(nowMs))
    }

    Scaffold(
        containerColor = InkBackground,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editingAlarm = Alarm() },
                containerColor = Vermilion,
                contentColor = OnAccent,
                shape = CircleShape
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add alarm")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp)
        ) {
            Spacer(Modifier.height(16.dp))

            // Header with theme toggle (#8) and pair pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "ALARMEDD",
                        style = MaterialTheme.typography.labelLarge,
                        color = Vermilion
                    )
                    Text(
                        text = "Wake up for real.",
                        style = MaterialTheme.typography.headlineLarge,
                        color = WarmPaper
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // #8: Light / Dark theme toggle
                    IconButton(
                        onClick = onToggleTheme,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(SurfaceCard)
                            .border(1.dp, Hairline, RoundedCornerShape(12.dp))
                    ) {
                        Icon(
                            imageVector = if (isDarkMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = "Toggle theme",
                            tint = AmberGlow,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(SurfaceCard)
                            .border(1.dp, if (pairing != null) MintOk else AmberGlow, RoundedCornerShape(14.dp))
                            .clickable { onOpenPairing() }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Laptop,
                                contentDescription = "Pair laptop",
                                tint = if (pairing != null) MintOk else AmberGlow,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (pairing != null) "PAIRED" else "PAIR",
                                style = MaterialTheme.typography.labelLarge,
                                color = WarmPaper
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // #4: Live Clock Card + #1: Next alarm countdown pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(SurfaceCard)
                    .border(1.dp, Hairline, RoundedCornerShape(18.dp))
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = liveTime,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Black,
                            color = WarmPaper,
                            letterSpacing = (-1).sp
                        )
                        Text(
                            text = liveSeconds,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MutedStone,
                            modifier = Modifier.padding(bottom = 4.dp, start = 2.dp)
                        )
                        Text(
                            text = " $livePeriod",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Vermilion,
                            modifier = Modifier.padding(bottom = 5.dp)
                        )
                    }
                    Text(
                        text = liveDate,
                        fontSize = 13.sp,
                        color = MutedStone
                    )
                }

                // #1: Next alarm pill
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (nextAlarmCountdown != null) Vermilion.copy(alpha = 0.14f) else SurfaceElevated)
                        .border(
                            1.dp,
                            if (nextAlarmCountdown != null) Vermilion.copy(alpha = 0.45f) else Hairline,
                            RoundedCornerShape(12.dp)
                        )
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = nextAlarmCountdown ?: "No active alarms",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (nextAlarmCountdown != null) Vermilion else MutedStone
                    )
                }
            }

            if (alarmVolume == 0) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(AmberGlow.copy(alpha = 0.14f))
                        .border(1.dp, AmberGlow.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                        .clickable {
                            runCatching { context.startActivity(Intent(Settings.ACTION_SOUND_SETTINGS)) }
                        }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "⚠ Alarm volume is muted (0%). Tap to turn it up.",
                        color = AmberGlow,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            if (alarms.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "No alarms yet.",
                            style = MaterialTheme.typography.titleLarge,
                            color = WarmPaper
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Tap + to schedule one that only your laptop can stop.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MutedStone
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(alarms, key = { it.id }) { alarm ->
                        AlarmRowCard(
                            alarm = alarm,
                            onToggle = { enabled -> onAddOrUpdate(alarm.copy(enabled = enabled)) },
                            onEdit = { editingAlarm = alarm },
                            onDelete = { onDelete(alarm.id) },
                            onTestRing = { onTestRing(alarm) }
                        )
                    }
                }
            }
        }
    }

    editingAlarm?.let { alarm ->
        AlarmEditorDialog(
            initial = alarm,
            onDismiss = { editingAlarm = null },
            onSave = { updated ->
                onAddOrUpdate(updated)
                editingAlarm = null
            }
        )
    }
}

@Composable
private fun AlarmRowCard(
    alarm: Alarm,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onTestRing: () -> Unit
) {
    val borderColor by animateColorAsState(
        targetValue = if (alarm.enabled) Vermilion.copy(alpha = 0.5f) else Hairline,
        label = "borderColor"
    )
    val offsetX by animateDpAsState(
        targetValue = if (alarm.enabled) 0.dp else 4.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "slide"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .offset(x = offsetX)
            .clip(RoundedCornerShape(18.dp))
            .background(SurfaceCard)
            .border(1.dp, borderColor, RoundedCornerShape(18.dp))
            .clickable { onEdit() }
            .padding(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = alarm.formattedTime(),
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Black,
                    color = if (alarm.enabled) WarmPaper else MutedStone
                )
                Text(
                    text = "${alarm.label} • ${alarm.repeatSummary()}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MutedStone
                )
            }
            Switch(
                checked = alarm.enabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = OnAccent,
                    checkedTrackColor = Vermilion
                )
            )
        }

        Spacer(Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (alarm.vibrate) "Sound + Vibrate" else "Sound only",
                fontSize = 12.sp,
                color = MutedStone
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onTestRing) {
                    Icon(
                        Icons.Default.NotificationsActive,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = AmberGlow
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Test Ring", color = AmberGlow, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Delete",
                        tint = MutedStone,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AlarmEditorDialog(
    initial: Alarm,
    onDismiss: () -> Unit,
    onSave: (Alarm) -> Unit
) {
    val context = LocalContext.current
    var label by remember { mutableStateOf(initial.label) }
    var days by remember { mutableStateOf(initial.daysOfWeek) }
    var snoozeMinutes by remember { mutableStateOf(initial.snoozeMinutes) }
    var vibrate by remember { mutableStateOf(initial.vibrate) }
    var ringtoneUri by remember { mutableStateOf(initial.ringtoneUri) }

    val ringtoneTitle = remember(ringtoneUri) {
        if (ringtoneUri.isNullOrBlank()) {
            "Using Default Sound (Tap to override)"
        } else {
            runCatching {
                RingtoneManager.getRingtone(context, Uri.parse(ringtoneUri))?.getTitle(context)
            }.getOrNull() ?: "Custom Ringtone"
        }
    }

    val ringtonePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        @Suppress("DEPRECATION")
        val picked = result.data?.getParcelableExtra<Uri>(
            RingtoneManager.EXTRA_RINGTONE_PICKED_URI
        )
        if (picked != null) ringtoneUri = picked.toString()
    }

    val timePickerState = rememberTimePickerState(
        initialHour = initial.hour,
        initialMinute = initial.minute,
        is24Hour = false
    )

    val dayLabels = listOf(1 to "M", 2 to "T", 3 to "W", 4 to "T", 5 to "F", 6 to "S", 7 to "S")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceElevated,
        title = { Text("Set Alarm", color = WarmPaper) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                TimePicker(
                    state = timePickerState,
                    colors = TimePickerDefaults.colors(
                        clockDialColor = SurfaceCard,
                        selectorColor = Vermilion,
                        timeSelectorSelectedContainerColor = Vermilion,
                        timeSelectorSelectedContentColor = OnAccent,
                        timeSelectorUnselectedContainerColor = SurfaceCard,
                        timeSelectorUnselectedContentColor = WarmPaper
                    )
                )
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    dayLabels.forEach { (iso, text) ->
                        val selected = iso in days
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(if (selected) Vermilion else SurfaceCard)
                                .clickable {
                                    days = if (selected) days - iso else days + iso
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = text,
                                color = if (selected) OnAccent else MutedStone,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Vibrate", color = WarmPaper, fontSize = 14.sp)
                    Switch(
                        checked = vibrate,
                        onCheckedChange = { vibrate = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = OnAccent,
                            checkedTrackColor = Vermilion
                        )
                    )
                }
                OutlinedButton(
                    onClick = {
                        val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                            putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                            putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Choose Alarm Sound")
                            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                            if (!ringtoneUri.isNullOrBlank()) {
                                putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, Uri.parse(ringtoneUri))
                            }
                        }
                        ringtonePicker.launch(intent)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "♪ $ringtoneTitle",
                        color = AmberGlow,
                        maxLines = 1
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            label = label.ifBlank { "Alarm" },
                            hour = timePickerState.hour,
                            minute = timePickerState.minute,
                            daysOfWeek = days,
                            snoozeMinutes = snoozeMinutes,
                            vibrate = vibrate,
                            ringtoneUri = ringtoneUri
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = Vermilion, contentColor = OnAccent)
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MutedStone)
            }
        }
    )
}
