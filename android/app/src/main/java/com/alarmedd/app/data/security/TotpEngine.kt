package com.alarmedd.app.data.security

import java.security.SecureRandom
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlin.experimental.and

/**
 * Offline TOTP engine tied to a specific alarmId and a 10-minute (600s) window.
 * Matches the Windows companion's Web Crypto HMAC-SHA1 implementation byte-for-byte.
 */
object TotpEngine {
    const val WINDOW_SECONDS: Long = 600L // 10 minutes
    private const val BASE32_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"

    fun generateSecretBase32(byteLength: Int = 20): String {
        val bytes = ByteArray(byteLength)
        SecureRandom().nextBytes(bytes)
        return base32Encode(bytes)
    }

    fun currentWindowIndex(epochSeconds: Long = System.currentTimeMillis() / 1000L): Long {
        return epochSeconds / WINDOW_SECONDS
    }

    fun remainingSecondsInWindow(epochSeconds: Long = System.currentTimeMillis() / 1000L): Long {
        val elapsed = epochSeconds % WINDOW_SECONDS
        return WINDOW_SECONDS - elapsed
    }

    fun generateOtp(
        sharedSecretBase32: String,
        alarmId: String,
        windowIndex: Long = currentWindowIndex()
    ): String {
        val keyBytes = base32Decode(sharedSecretBase32)
        val message = "${alarmId.trim()}:$windowIndex".toByteArray(Charsets.UTF_8)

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

    fun verifyOtp(
        sharedSecretBase32: String,
        alarmId: String,
        userInput: String,
        epochSeconds: Long = System.currentTimeMillis() / 1000L
    ): Boolean {
        val clean = userInput.trim()
        if (clean.length != 6 || !clean.all { it.isDigit() }) return false
        val window = currentWindowIndex(epochSeconds)
        val expectedCurrent = generateOtp(sharedSecretBase32, alarmId, window)
        if (constantTimeEquals(clean, expectedCurrent)) return true
        // Small grace for laptop/phone clock skew (previous 10-min bucket)
        val expectedPrev = generateOtp(sharedSecretBase32, alarmId, window - 1)
        return constantTimeEquals(clean, expectedPrev)
    }

    private fun constantTimeEquals(a: String, b: String): Boolean {
        if (a.length != b.length) return false
        var diff = 0
        for (i in a.indices) {
            diff = diff or (a[i].code xor b[i].code)
        }
        return diff == 0
    }

    fun base32Encode(data: ByteArray): String {
        val out = StringBuilder()
        var buffer = 0
        var bitsLeft = 0
        for (b in data) {
            buffer = (buffer shl 8) or (b.toInt() and 0xFF)
            bitsLeft += 8
            while (bitsLeft >= 5) {
                val index = (buffer shr (bitsLeft - 5)) and 0x1F
                out.append(BASE32_ALPHABET[index])
                bitsLeft -= 5
            }
        }
        if (bitsLeft > 0) {
            val index = (buffer shl (5 - bitsLeft)) and 0x1F
            out.append(BASE32_ALPHABET[index])
        }
        return out.toString()
    }

    fun base32Decode(input: String): ByteArray {
        val clean = input.uppercase().replace("=", "").replace(" ", "").replace("-", "")
        val out = ArrayList<Byte>(clean.length * 5 / 8)
        var buffer = 0
        var bitsLeft = 0
        for (c in clean) {
            val value = BASE32_ALPHABET.indexOf(c)
            if (value < 0) continue
            buffer = (buffer shl 5) or value
            bitsLeft += 5
            if (bitsLeft >= 8) {
                out.add(((buffer shr (bitsLeft - 8)) and 0xFF).toByte())
                bitsLeft -= 8
            }
        }
        return out.toByteArray()
    }
}
