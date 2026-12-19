package tech.messagelab.agent.core.storage

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SecurePrefs @Inject constructor(@ApplicationContext ctx: Context) {
    private val prefs by lazy {
        val masterKey = MasterKey.Builder(ctx)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            ctx, "messages_lab_secure_prefs", masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    }

    private val plainPrefs = ctx.getSharedPreferences("messages_lab_plain_prefs", Context.MODE_PRIVATE)
    
    var deviceToken: String?
        get() = prefs.getString("device_token", null)
        set(value) = prefs.edit().putString("device_token", value).apply()

    var deviceId: String?
        get() = prefs.getString("device_id", null)
        set(value) = prefs.edit().putString("device_id", value).apply()

    var lastPairingCode: String?
        get() = prefs.getString("last_pairing_code", null)
        set(value) = prefs.edit().putString("last_pairing_code", value).apply()

    var pairingIdempotencyKey: String?
        get() = prefs.getString("pairing_idempotency_key", null)
        set(value) = prefs.edit().putString("pairing_idempotency_key", value).apply()

    var lastPairingTimestamp: Long
        get() = prefs.getLong("last_pairing_timestamp", 0L)
        set(value) = prefs.edit().putLong("last_pairing_timestamp", value).apply()

    var gatewayEnabled: Boolean
        get() {
            // Migration: if deviceToken exists but key missing, default to true
            if (!plainPrefs.contains("gateway_enabled") && deviceToken != null) {
                gatewayEnabled = true
                return true
            }
            return plainPrefs.getBoolean("gateway_enabled", false)
        }
        set(value) = plainPrefs.edit().putBoolean("gateway_enabled", value).apply()

    /**
     * Returns a stable ID for this device installation.
     * Uses the backend-provided deviceId if available, otherwise falls back to a locally generated one.
     */
    fun getStableDeviceId(): String {
        val existing = deviceId
        if (!existing.isNullOrEmpty()) return existing

        val local = prefs.getString("client_device_id", null)
        if (!local.isNullOrEmpty()) return local

        val newLocal = UUID.randomUUID().toString()
        prefs.edit().putString("client_device_id", newLocal).apply()
        return newLocal
    }
    
    fun clearAll() {
        // Clear auth-related and temporary pairing fields.
        // The local 'client_device_id' is preserved across logouts/re-pairs.
        prefs.edit()
            .remove("device_token")
            .remove("device_id")
            .remove("last_pairing_code")
            .remove("pairing_idempotency_key")
            .remove("last_pairing_timestamp")
            .apply()
        
        gatewayEnabled = false
    }
}
