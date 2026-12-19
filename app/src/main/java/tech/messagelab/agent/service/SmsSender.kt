package tech.messagelab.agent.service

import android.app.Activity
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.telephony.SmsManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.suspendCancellableCoroutine
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

@Singleton
class SmsSender @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    suspend fun send(jobId: String, recipient: String, messageBody: String): Result<Unit> = suspendCancellableCoroutine { cont ->
        try {
            val smsManager = context.getSystemService(SmsManager::class.java)
            val parts = smsManager.divideMessage(messageBody)
            
            val sentIntents = mutableListOf<PendingIntent>()
            var remainingCount = parts.size
            val failures = mutableListOf<String>()
            
            parts.forEachIndexed { i, _ ->
                val action = "SMS_SENT_${jobId}_$i"
                val intent = Intent(action)
                val pi = PendingIntent.getBroadcast(context, i, intent,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
                sentIntents.add(pi)
                
                context.registerReceiver(object : BroadcastReceiver() {
                    override fun onReceive(ctx: Context?, intent: Intent?) {
                        when (resultCode) {
                            Activity.RESULT_OK -> {}
                            SmsManager.RESULT_ERROR_NO_SERVICE -> failures.add("No service")
                            SmsManager.RESULT_ERROR_RADIO_OFF -> failures.add("Radio off")
                            SmsManager.RESULT_ERROR_NULL_PDU -> failures.add("Null PDU")
                            SmsManager.RESULT_ERROR_GENERIC_FAILURE ->
                                failures.add("Generic failure")
                            else -> failures.add("Unknown error: $resultCode")
                        }
                        context.unregisterReceiver(this)
                        remainingCount--
                        if (remainingCount <= 0) {
                            if (failures.isEmpty()) {
                                if (cont.isActive) cont.resume(Result.success(Unit))
                            } else {
                                if (cont.isActive) cont.resume(Result.failure(Exception(failures.first())))
                            }
                        }
                    }
                }, IntentFilter(action))
            }
            
            if (parts.size == 1) {
                smsManager.sendTextMessage(
                    recipient, null, messageBody, sentIntents[0], null
                )
            } else {
                smsManager.sendMultipartTextMessage(
                    recipient, null, parts, ArrayList(sentIntents), null
                )
            }
        } catch (e: Exception) {
            Timber.e(e, "Fatal SMS error")
            if (cont.isActive) cont.resume(Result.failure(e))
        }
    }
}
