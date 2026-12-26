package com.alarmedd.app.ui.screens

import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alarmedd.app.data.model.ActiveAlarmState
import com.alarmedd.app.data.model.DevicePairing
import com.alarmedd.app.data.security.TotpEngine
import com.alarmedd.app.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun RingingScreen(
    active: ActiveAlarmState,
    pairing: DevicePairing?,
    onDismissed: () -> Unit,
    onSnooze: () -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }
    var otpInput by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var verified by remember { mutableStateOf(false) }

    // Shake offset for wrong 6-digit code
    val shakeOffset = remember { Animatable(0f) }

    // #7: Auto-verify helper (called immediately when the 6th digit is entered)
    fun verifyCodeNow(code: String) {
        if (verified) return
        val valid = pairing != null && TotpEngine.verifyOtp(
            pairing.sharedSecretBase32,
            code
        )
        if (valid) {
            verified = true
            errorMsg = null
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            scope.launch {
                delay(220L)
                onDismissed()
            }
        } else if (pairing == null) {
            errorMsg = "No laptop paired yet. Use the fallback button below."
        } else {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            errorMsg = "Wrong code — try again."
            scope.launch {
                listOf(-14f, 14f, -10f, 10f, -4f, 4f, 0f).forEach { target ->
                    shakeOffset.animateTo(target, animationSpec = tween(40))
                }
                delay(220L)
                otpInput = "" // Auto-clear so user can retype immediately!
            }
        }
    }

    // Voice count fallback state (ONLY unlocked after 10-minute window fails or unpaired)
    var showVoiceFallback by remember { mutableStateOf(false) }
    var voiceCount by remember { mutableStateOf(0) }
    var isListening by remember { mutableStateOf(false) }
    var fallbackTextInput by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val elapsedSeconds = ((nowMs - active.startedAtEpochMs) / 1000L).coerceAtLeast(0L)
    val remainingSeconds = (TotpEngine.WINDOW_SECONDS - elapsedSeconds).coerceAtLeast(0L)
    val windowExpired = remainingSeconds == 0L || pairing == null
    val timeText = remember(nowMs / 10000L) {
        SimpleDateFormat("h:mm", Locale.getDefault()).format(Date(nowMs))
    }

    val pulse = rememberInfiniteTransition(label = "pulse")
    val pulseScale by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    val speechRecognizer = remember {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else null
    }

    DisposableEffect(Unit) {
        onDispose { speechRecognizer?.destroy() }
    }

    fun startVoiceListening() {
        val sr = speechRecognizer ?: return
        isListening = true
        sr.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { isListening = false }
            override fun onError(error: Int) { isListening = false }
            override fun onResults(results: Bundle?) {
                isListening = false
                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.joinToString(" ") ?: ""
                val digits = Regex("\\d+").findAll(spoken).mapNotNull { it.value.toIntOrNull() }.toList()
                val highest = digits.maxOrNull() ?: 0
                if (highest > voiceCount && highest <= 50) {
                    voiceCount = highest
                } else if (spoken.isNotBlank()) {
                    voiceCount = (voiceCount + 1).coerceAtMost(50)
                }
                if (voiceCount >= 50) onDismissed()
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Count out loud from 1 to 50")
        }
        sr.startListening(intent)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(InkBackground)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top label
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(16.dp))
            Text(
                text = active.label.uppercase(),
                style = MaterialTheme.typography.labelLarge,
                color = Vermilion
            )
            if (pairing != null) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Paired Code: ${TotpEngine.formatCode(pairing.sharedSecretBase32)}",
                    fontFamily = FontFamily.Monospace,
                    color = MutedStone,
                    fontSize = 12.sp
                )
            }
        }

        // Center pulsing time
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .scale(pulseScale)
                    .size(185.dp)
                    .clip(CircleShape)
                    .background(SurfaceCard)
                    .border(3.dp, Vermilion, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = timeText,
                    fontSize = 54.sp,
                    fontWeight = FontWeight.Black,
                    color = WarmPaper
                )
            }

            Spacer(Modifier.height(18.dp))

            Text(
                text = if (showVoiceFallback)
                    "Count from 1 to 50 out loud."
                else
                    "Enter the 6-digit code from your laptop.",
                style = MaterialTheme.typography.titleLarge,
                color = WarmPaper,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(6.dp))

            if (!showVoiceFallback) {
                val mins = remainingSeconds / 60
                val secs = (remainingSeconds % 60).toString().padStart(2, '0')
                Text(
                    text = if (pairing == null)
                        "No laptop paired — fallback unlocked."
                    else if (windowExpired)
                        "10-minute OTP window expired — fallback unlocked."
                    else
                        "Fallback unlocks in $mins:$secs",
                    fontFamily = FontFamily.Monospace,
                    color = if (windowExpired) AmberGlow else MutedStone,
                    fontSize = 13.sp
                )
            }
        }

        // Bottom controls — OTP box ALWAYS visible immediately with numeric-only keyboard
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (showVoiceFallback) {
                Text(
                    text = "$voiceCount / 50",
                    fontSize = 40.sp,
                    fontWeight = FontWeight.Black,
                    color = MintOk
                )
                LinearProgressIndicator(
                    progress = { voiceCount / 50f },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                    color = MintOk,
                    trackColor = SurfaceElevated
                )
                Button(
                    onClick = { startVoiceListening() },
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Vermilion, contentColor = OnAccent)
                ) {
                    Text(if (isListening) "Listening..." else "Tap & Count Aloud", fontWeight = FontWeight.Bold)
                }
                OutlinedTextField(
                    value = fallbackTextInput,
                    onValueChange = { fallbackTextInput = it },
                    label = { Text("Mic issue? Type 'I AM AWAKE' to stop") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (fallbackTextInput.trim().equals("I AM AWAKE", ignoreCase = true)) {
                    Button(
                        onClick = onDismissed,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = MintOk, contentColor = OnAccent)
                    ) {
                        Text("Stop Alarm", fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                OutlinedTextField(
                    value = otpInput,
                    onValueChange = { v ->
                        if (!verified && v.length <= 6 && v.all { it.isDigit() }) {
                            otpInput = v
                            errorMsg = null
                            if (v.length == 6) {
                                // #7: Auto-verify instantly on 6th digit!
                                verifyCodeNow(v)
                            }
                        }
                    },
                    label = {
                        Text(
                            if (verified) "✓ Verified! Stopping..." else "6-digit laptop OTP (auto-checks)"
                        )
                    },
                    isError = errorMsg != null,
                    enabled = !verified,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    textStyle = LocalTextStyle.current.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 28.sp,
                        textAlign = TextAlign.Center,
                        letterSpacing = 8.sp
                    ),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset(x = shakeOffset.value.dp)
                )
                errorMsg?.let { Text(it, color = Vermilion, fontSize = 13.sp, textAlign = TextAlign.Center) }
                Button(
                    onClick = { verifyCodeNow(otpInput) },
                    enabled = !verified && otpInput.length == 6,
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (verified) MintOk else Vermilion,
                        contentColor = OnAccent
                    )
                ) {
                    Text(
                        text = when {
                            verified -> "✓ Alarm Stopped"
                            otpInput.length == 6 -> "Checking..."
                            else -> "Enter ${6 - otpInput.length} more digit${if (6 - otpInput.length == 1) "" else "s"}"
                        },
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            if (windowExpired && !showVoiceFallback) {
                OutlinedButton(
                    onClick = { showVoiceFallback = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Count to 50 to stop", color = AmberGlow, fontWeight = FontWeight.Bold)
                }
            }

            if (active.snoozesUsed < active.maxSnoozes && !showVoiceFallback) {
                TextButton(onClick = onSnooze) {
                    Text(
                        text = "Snooze (${active.snoozeMinutes}m) • ${active.maxSnoozes - active.snoozesUsed} left",
                        color = MutedStone
                    )
                }
            }
        }
    }
}
