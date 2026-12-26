package com.alarmedd.app.ui.screens

import android.app.AlarmManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alarmedd.app.data.model.DevicePairing
import com.alarmedd.app.data.security.TotpEngine
import com.alarmedd.app.ui.theme.*
import java.util.UUID

@Composable
fun PairingScreen(
    existingPairing: DevicePairing?,
    defaultRingtoneUri: String?,
    onSetDefaultRingtone: (String?) -> Unit,
    onSavePairing: (DevicePairing) -> Unit,
    onClearPairing: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var currentDefaultUri by remember(defaultRingtoneUri) { mutableStateOf(defaultRingtoneUri) }
    val defaultRingtoneTitle = remember(currentDefaultUri) {
        if (currentDefaultUri.isNullOrBlank()) {
            "System Default Alarm"
        } else {
            runCatching {
                RingtoneManager.getRingtone(context, Uri.parse(currentDefaultUri))?.getTitle(context)
            }.getOrNull() ?: "Custom Default Sound"
        }
    }
    val defaultRingtonePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        @Suppress("DEPRECATION")
        val picked = result.data?.getParcelableExtra<Uri>(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
        if (picked != null) {
            currentDefaultUri = picked.toString()
            onSetDefaultRingtone(currentDefaultUri)
        }
    }
    var pendingCode by remember(existingPairing) {
        mutableStateOf(
            existingPairing?.sharedSecretBase32?.let { TotpEngine.formatCode(it) }
                ?: TotpEngine.generatePairingCode()
        )
    }
    var verifyOtpInput by remember { mutableStateOf("") }
    var feedbackMsg by remember { mutableStateOf<String?>(null) }
    var feedbackIsError by remember { mutableStateOf(false) }

    val exactAlarmOk = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            am.canScheduleExactAlarms()
        } else true
    }

    val batteryOk = remember {
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    val alarmVolume = remember {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        audio.getStreamVolume(AudioManager.STREAM_ALARM)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(InkBackground)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        TextButton(onClick = onBack, contentPadding = PaddingValues(0.dp)) {
            Text("← Back to Alarms", color = AmberGlow)
        }

        Text(
            text = "Laptop Pairing",
            style = MaterialTheme.typography.headlineLarge,
            color = WarmPaper
        )

        if (existingPairing != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(SurfaceCard)
                    .border(1.dp, MintOk, RoundedCornerShape(18.dp))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "✓ VERIFIED & PAIRED",
                    style = MaterialTheme.typography.labelLarge,
                    color = MintOk
                )
                Text(
                    text = "Pairing Code: ${TotpEngine.formatCode(existingPairing.sharedSecretBase32)}",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = WarmPaper
                )
                Text(
                    text = "Your phone confirmed your laptop's live 6-digit code. They are guaranteed in sync.",
                    color = MutedStone,
                    fontSize = 13.sp
                )
                OutlinedButton(
                    onClick = {
                        onClearPairing()
                        pendingCode = TotpEngine.generatePairingCode()
                        verifyOtpInput = ""
                        feedbackMsg = null
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Unpair / Pair a Different Laptop", color = AmberGlow)
                }
            }
        } else {
            // STEP 1: Show short human-friendly 8-character pairing code
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(SurfaceCard)
                    .border(1.dp, Hairline, RoundedCornerShape(18.dp))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "STEP 1 — TYPE ON LAPTOP",
                    style = MaterialTheme.typography.labelLarge,
                    color = Vermilion
                )
                Text(
                    text = "Open Alarmedd on your Windows laptop and enter this short code:",
                    color = MutedStone,
                    fontSize = 14.sp
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(InkBackground)
                        .border(1.dp, AmberGlow.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                        .padding(vertical = 18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = pendingCode,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 3.sp,
                        color = WarmPaper
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText("Alarmedd Code", pendingCode))
                            feedbackMsg = "Copied $pendingCode!"
                            feedbackIsError = false
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Copy Code", color = WarmPaper)
                    }
                    OutlinedButton(
                        onClick = {
                            pendingCode = TotpEngine.generatePairingCode()
                            verifyOtpInput = ""
                            feedbackMsg = null
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("New Code", color = MutedStone)
                    }
                }
            }

            // STEP 2: Mandatory handshake verification!
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(SurfaceCard)
                    .border(1.dp, Hairline, RoundedCornerShape(18.dp))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "STEP 2 — PROVE LAPTOP MATCHES",
                    style = MaterialTheme.typography.labelLarge,
                    color = Vermilion
                )
                Text(
                    text = "Your laptop will immediately show a 6-digit OTP. Enter it below to lock in pairing:",
                    color = MutedStone,
                    fontSize = 14.sp
                )
                OutlinedTextField(
                    value = verifyOtpInput,
                    onValueChange = { v ->
                        if (v.length <= 6 && v.all { it.isDigit() }) {
                            verifyOtpInput = v
                            feedbackMsg = null
                            if (v.length == 6) {
                                val normalized = TotpEngine.normalizeCode(pendingCode)
                                if (TotpEngine.verifyOtp(normalized, v)) {
                                    onSavePairing(
                                        DevicePairing(
                                            deviceId = UUID.randomUUID().toString(),
                                            deviceName = "Windows Laptop",
                                            sharedSecretBase32 = normalized,
                                            pairedAtEpochMs = System.currentTimeMillis()
                                        )
                                    )
                                    feedbackMsg = "Verified and paired!"
                                    feedbackIsError = false
                                } else {
                                    feedbackMsg = "Code didn't match! Make sure the laptop shows '$pendingCode' and both clocks have the right time."
                                    feedbackIsError = true
                                }
                            }
                        }
                    },
                    label = { Text("6-digit code from laptop (auto-checks)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    textStyle = LocalTextStyle.current.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 26.sp,
                        textAlign = TextAlign.Center
                    ),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        val normalized = TotpEngine.normalizeCode(pendingCode)
                        if (verifyOtpInput.length != 6) {
                            feedbackMsg = "Enter all 6 digits shown on your laptop first."
                            feedbackIsError = true
                        } else if (TotpEngine.verifyOtp(normalized, verifyOtpInput)) {
                            onSavePairing(
                                DevicePairing(
                                    deviceId = UUID.randomUUID().toString(),
                                    deviceName = "Windows Laptop",
                                    sharedSecretBase32 = normalized,
                                    pairedAtEpochMs = System.currentTimeMillis()
                                )
                            )
                            feedbackMsg = "Verified and paired!"
                            feedbackIsError = false
                        } else {
                            feedbackMsg = "Code didn't match! Make sure the laptop shows '$pendingCode' and both clocks have the right time."
                            feedbackIsError = true
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Vermilion, contentColor = OnAccent)
                ) {
                    Text("Verify & Pair Laptop", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
                feedbackMsg?.let { msg ->
                    Text(
                        text = msg,
                        color = if (feedbackIsError) Vermilion else MintOk,
                        fontSize = 13.sp
                    )
                }
            }
        }

        // Global Default Ringtone (used by ALL alarms unless overridden)
        Text(
            text = "Default Sound",
            style = MaterialTheme.typography.titleLarge,
            color = WarmPaper
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(SurfaceCard)
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "♪ $defaultRingtoneTitle",
                    color = WarmPaper,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    text = "Applied to every alarm automatically.",
                    color = MutedStone,
                    fontSize = 13.sp
                )
            }
            Row {
                if (!currentDefaultUri.isNullOrBlank()) {
                    TextButton(
                        onClick = {
                            currentDefaultUri = null
                            onSetDefaultRingtone(null)
                        }
                    ) {
                        Text("Reset", color = MutedStone, fontSize = 13.sp)
                    }
                }
                TextButton(
                    onClick = {
                        val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                            putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                            putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Default Sound for All Alarms")
                            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                            if (!currentDefaultUri.isNullOrBlank()) {
                                putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, Uri.parse(currentDefaultUri))
                            }
                        }
                        defaultRingtonePicker.launch(intent)
                    }
                ) {
                    Text("Change", color = Vermilion, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Android Reliability Readiness Checklist
        Text(
            text = "Android Readiness",
            style = MaterialTheme.typography.titleLarge,
            color = WarmPaper
        )

        PermissionRow(
            title = "Alarm Volume",
            granted = alarmVolume > 0,
            description = if (alarmVolume > 0) "Alarm volume is ON." else "Your Alarm volume is MUTED (0%)! Turn it up in Sound settings.",
            onFix = {
                runCatching { context.startActivity(Intent(Settings.ACTION_SOUND_SETTINGS)) }
            }
        )
        PermissionRow(
            title = "Exact Alarms",
            granted = exactAlarmOk,
            description = "Required so alarms fire at the exact second.",
            onFix = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    runCatching { context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)) }
                }
            }
        )
        PermissionRow(
            title = "Battery Optimization Off",
            granted = batteryOk,
            description = "Prevents Doze / Battery Saver from delaying alarms.",
            onFix = {
                val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                    data = Uri.parse("package:${context.packageName}")
                }
                runCatching { context.startActivity(intent) }
            }
        )
    }
}

@Composable
private fun PermissionRow(
    title: String,
    granted: Boolean,
    description: String,
    onFix: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(SurfaceCard)
            .padding(14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (granted) "✓ $title" else "! $title",
                color = if (granted) MintOk else AmberGlow,
                fontWeight = FontWeight.Bold
            )
            Text(text = description, color = MutedStone, fontSize = 13.sp)
        }
        if (!granted) {
            TextButton(onClick = onFix) {
                Text("Fix", color = Vermilion, fontWeight = FontWeight.Bold)
            }
        }
    }
}
