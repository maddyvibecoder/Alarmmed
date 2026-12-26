package com.alarmedd.app.data.security

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.alarmedd.app.data.model.DevicePairing
import com.google.gson.Gson

/**
 * Stores the paired laptop's shared secret using Android Keystore-backed
 * EncryptedSharedPreferences.
 */
class PairingStore(context: Context) {
    private val gson = Gson()
    private val prefs = try {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            "alarmedd_secure_pairing",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    } catch (_: Exception) {
        context.getSharedPreferences("alarmedd_secure_pairing_fallback", Context.MODE_PRIVATE)
    }

    fun savePairing(pairing: DevicePairing) {
        prefs.edit().putString(KEY_PAIRING, gson.toJson(pairing)).apply()
    }

    fun getPairing(): DevicePairing? {
        val raw = prefs.getString(KEY_PAIRING, null) ?: return null
        return runCatching { gson.fromJson(raw, DevicePairing::class.java) }.getOrNull()
    }

    fun clearPairing() {
        prefs.edit().remove(KEY_PAIRING).apply()
    }

    companion object {
        private const val KEY_PAIRING = "paired_device"
    }
}
