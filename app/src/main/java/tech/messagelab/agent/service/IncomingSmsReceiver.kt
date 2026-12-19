package tech.messagelab.agent.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import tech.messagelab.agent.core.storage.SecurePrefs
import tech.messagelab.agent.data.GatewayRepository
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

@AndroidEntryPoint
class IncomingSmsReceiver : BroadcastReceiver() {

    @Inject lateinit var repository: GatewayRepository
    @Inject lateinit var securePrefs: SecurePrefs
    
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        
        // Point 2.3: forward to backend ONLY when gateway_enabled == true
        if (!securePrefs.gatewayEnabled) return

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        val grouped = messages.groupBy { it.originatingAddress ?: "unknown" }
        
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }

        grouped.forEach { (sender, parts) ->
            val fullBody = parts.joinToString("") { it.messageBody ?: "" }
            val receivedAt = sdf.format(Date())
            
            scope.launch {
                repository.reportIncoming(sender, fullBody, receivedAt)
            }
        }
    }
}
