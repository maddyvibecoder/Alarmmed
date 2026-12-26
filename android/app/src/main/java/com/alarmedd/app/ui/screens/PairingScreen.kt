package com.alarmedd.app.ui.screens

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alarmedd.app.data.model.DevicePairing
import com.alarmedd.app.data.security.TotpEngine
import com.alarmedd.app.ui.theme.*
import java.util.UUID

@Composable
fun PairingScreen(
    existingPairing: DevicePairing?,
    onSavePairing: (DevicePairing) -> Unit,
    onClearPairing: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var secretInput by remember {
        mutableStateOf(existingPairing?.sharedSecretBase32 ?: TotpEngine.generateSecretBase32())
    }
    var deviceName by remember {
        mutableStateOf(existingPairing?.deviceName ?: "Windows Laptop")
    }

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
        Text(
            text = "Copy the shared secret below into the Windows Alarmedd companion. Both devices generate the exact same 6-digit OTP offline.",
            style = MaterialTheme.typography.bodyLarge,
            color = MutedStone
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(SurfaceCard)
                .border(1.dp, Hairline, RoundedCornerShape(18.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = deviceName,
                onValueChange = { deviceName = it },
                label = { Text("Laptop name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = secretInput,
                onValueChange = { secretInput = it.uppercase().filter { c -> c.isLetterOrDigit() } },
                label = { Text("Shared Secret (Base32)") },
                textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace, fontSize = 14.sp),
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = { secretInput = TotpEngine.generateSecretBase32() }) {
                    Text("New Secret", color = WarmPaper)
                }
                Button(
                    onClick = {
                        onSavePairing(
                            DevicePairing(
                                deviceId = existingPairing?.deviceId ?: UUID.randomUUID().toString(),
                                deviceName = deviceName.ifBlank { "Windows Laptop" },
                                sharedSecretBase32 = secretInput,
                                pairedAtEpochMs = System.currentTimeMillis()
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Vermilion, contentColor = InkBackground)
                ) {
                    Text("Save Pairing", fontWeight = FontWeight.Bold)
                }
            }
            if (existingPairing != null) {
                TextButton(onClick = onClearPairing) {
                    Text("Unpair device", color = MutedStone)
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
            title = "Exact Alarms",
            granted = exactAlarmOk,
            description = "Required so alarms fire at the exact second.",
            onFix = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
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
        horizontalArrangement = Arrangement.SpaceBetween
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
                Text("Allow", color = Vermilion, fontWeight = FontWeight.Bold)
            }
        }
    }
}
