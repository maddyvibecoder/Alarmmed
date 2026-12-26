package com.alarmedd.app.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Laptop
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alarmedd.app.data.model.Alarm
import com.alarmedd.app.data.model.DevicePairing
import com.alarmedd.app.ui.theme.*

@Composable
fun AlarmListScreen(
    alarms: List<Alarm>,
    pairing: DevicePairing?,
    onAddOrUpdate: (Alarm) -> Unit,
    onDelete: (String) -> Unit,
    onOpenPairing: () -> Unit,
    onTestRing: (Alarm) -> Unit
) {
    var editingAlarm by remember { mutableStateOf<Alarm?>(null) }

    Scaffold(
        containerColor = InkBackground,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editingAlarm = Alarm() },
                containerColor = Vermilion,
                contentColor = InkBackground,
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
            Spacer(Modifier.height(18.dp))

            // Header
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

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(SurfaceCard)
                        .border(1.dp, if (pairing != null) MintOk else Hairline, RoundedCornerShape(14.dp))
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

            Spacer(Modifier.height(20.dp))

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
                    checkedThumbColor = InkBackground,
                    checkedTrackColor = Vermilion
                )
            )
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "ID: ${alarm.shortId()}",
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                color = AmberGlow
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onTestRing) {
                    Icon(
                        Icons.Default.NotificationsActive,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = AmberGlow
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Test Ring", color = AmberGlow, fontSize = 12.sp)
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
    var label by remember { mutableStateOf(initial.label) }
    var days by remember { mutableStateOf(initial.daysOfWeek) }
    var snoozeMinutes by remember { mutableStateOf(initial.snoozeMinutes) }
    var vibrate by remember { mutableStateOf(initial.vibrate) }
    var ringtoneUri by remember { mutableStateOf(initial.ringtoneUri) }

    val ringtonePicker = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val picked = result.data?.getParcelableExtra<android.net.Uri>(
            android.media.RingtoneManager.EXTRA_RINGTONE_PICKED_URI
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
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                TimePicker(
                    state = timePickerState,
                    colors = TimePickerDefaults.colors(
                        clockDialColor = SurfaceCard,
                        selectorColor = Vermilion,
                        timeSelectorSelectedContainerColor = Vermilion,
                        timeSelectorSelectedContentColor = InkBackground,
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
                                color = if (selected) InkBackground else MutedStone,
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
                            checkedThumbColor = InkBackground,
                            checkedTrackColor = Vermilion
                        )
                    )
                }
                OutlinedButton(
                    onClick = {
                        val intent = android.content.Intent(android.media.RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                            putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_TYPE, android.media.RingtoneManager.TYPE_ALARM)
                            putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_TITLE, "Choose Alarm Sound")
                            putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                        }
                        ringtonePicker.launch(intent)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (ringtoneUri != null) "Custom Ringtone Selected" else "Choose Custom Ringtone",
                        color = AmberGlow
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
                colors = ButtonDefaults.buttonColors(containerColor = Vermilion, contentColor = InkBackground)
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
