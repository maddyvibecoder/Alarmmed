package com.alarmedd.app.data.security

import java.security.SecureRandom
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlin.experimental.and

/**
 * Offline HMAC-SHA1 OTP engine using a short, human-friendly 8-character pairing code
 * (e.g. "K7M4-P9W2") — NO Base32 errors, NO Alarm IDs, NO server required.
 * Matches windows/app.js byte-for-byte.
 */
object TotpEngine {
    const val WINDOW_SECONDS: Long = 600L // 10 minutes
    // Unambiguous alphabet: no 0/O, no 1/I
    private const val CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

    fun generatePairingCode(): String {
        val rng = SecureRandom()
        val chars = CharArray(8) { CODE_ALPHABET[rng.nextInt(CODE_ALPHABET.length)] }
        return "${String(chars, 0, 4)}-${String(chars, 4, 4)}"
    }

    /** Strips dashes/spaces and uppercases so "k7m4 p9w2" == "K7M4-P9W2". */
    fun normalizeCode(raw: String): String {
        return raw.uppercase().filter { it in CODE_ALPHABET || it in 'A'..'Z' || it in '0'..'9' }
    }

    fun formatCode(raw: String): String {
        val clean = normalizeCode(raw).take(8)
        return if (clean.length > 4) "${clean.substring(0, 4)}-${clean.substring(4)}" else clean
    }

    fun currentWindowIndex(epochSeconds: Long = System.currentTimeMillis() / 1000L): Long {
        return epochSeconds / WINDOW_SECONDS
    }

    fun remainingSecondsInWindow(epochSeconds: Long = System.currentTimeMillis() / 1000L): Long {
        val elapsed = epochSeconds % WINDOW_SECONDS
        return WINDOW_SECONDS - elapsed
    }

    fun generateOtp(
        pairingCode: String,
        windowIndex: Long = currentWindowIndex()
    ): String {
        val keyBytes = normalizeCode(pairingCode).toByteArray(Charsets.UTF_8)
        if (keyBytes.isEmpty()) return "000000"
        val message = "ALARMEDD:$windowIndex".toByteArray(Charsets.UTF_8)

        val mac = Mac.getInstance("HmacSHA1")
        mac.init(SecretKeySpec(keyBytes, "HmacSHA1"))
        val hash = mac.doFinal(message)

        val offset = (hash.last() and 0x0F).toInt()
        val binary = ((hash[offset].toInt() and 0x7F) shl 24) or
            ((hash[offset + 1].toInt() and 0xFF) shl 16) or
            ((hash[offset + 2].toInt() and 0xFF) shl 8) or
            (hash[offset + 3].toInt() and 0xFF)

        val otp = binary % 1_000_000
        return otp.toString().padStart(6, '0')
    }

    /**
     * Checks current, previous, and next 10-minute window so minor clock drift
     * between phone and laptop never rejects a valid code at a window rollover.
     */
    fun verifyOtp(
        pairingCode: String,
        userInput: String,
        epochSeconds: Long = System.currentTimeMillis() / 1000L
    ): Boolean {
        val normKey = normalizeCode(pairingCode)
        val clean = userInput.trim()
        if (normKey.length < 4 || clean.length != 6 || !clean.all { it.isDigit() }) return false
        val window = currentWindowIndex(epochSeconds)
        return constantTimeEquals(clean, generateOtp(normKey, window)) ||
            constantTimeEquals(clean, generateOtp(normKey, window - 1)) ||
            constantTimeEquals(clean, generateOtp(normKey, window + 1))
    }

    private fun constantTimeEquals(a: String, b: String): Boolean {
        if (a.length != b.length) return false
        var diff = 0
        for (i in a.indices) {
            diff = diff or (a[i].code xor b[i].code)
        }
        return diff == 0
    }
}
