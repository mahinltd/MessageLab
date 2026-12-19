package tech.messagelab.agent.service

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import dagger.hilt.android.qualifiers.ApplicationContext
import tech.messagelab.agent.core.storage.SecurePrefs
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GatewayServiceStarter @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val securePrefs: SecurePrefs
) {
    fun startService() {
        // Only start if token exists AND gateway is enabled
        if (securePrefs.deviceToken == null || !securePrefs.gatewayEnabled) return
        
        if (isServiceRunning()) return // Idempotent

        val intent = Intent(context, SmsGatewayService::class.java)
        try {
            context.startForegroundService(intent)
        } catch (_: Exception) {
            // Log error
        }
    }

    fun stopService() {
        if (!isServiceRunning()) return // Idempotent
        val intent = Intent(context, SmsGatewayService::class.java)
        context.stopService(intent)
    }

    @Suppress("DEPRECATION")
    fun isServiceRunning(): Boolean {
        val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        for (service in manager.getRunningServices(Int.MAX_VALUE)) {
            if (SmsGatewayService::class.java.name == service.service.className) {
                return true
            }
        }
        return false
    }
}
