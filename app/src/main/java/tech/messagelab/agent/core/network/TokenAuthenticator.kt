package tech.messagelab.agent.core.network

import android.content.Context
import android.content.Intent
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import tech.messagelab.agent.core.storage.SecurePrefs
import tech.messagelab.agent.core.util.AppEvent
import tech.messagelab.agent.core.util.EventBus
import tech.messagelab.agent.service.SmsGatewayService
import timber.log.Timber
import javax.inject.Inject

class TokenAuthenticator @Inject constructor(
    private val prefs: SecurePrefs,
    @ApplicationContext private val appContext: Context
) : Authenticator {
    override fun authenticate(route: Route?, response: Response): Request? {
        if (response.code == 401 && prefs.deviceToken != null) {
            
            // Grace Period: Ignore 401 if it happened within 10 seconds of pairing.
            // This prevents race conditions where background jobs hit the server before auth is fully synchronized.
            val timeSincePairing = System.currentTimeMillis() - prefs.lastPairingTimestamp
            if (timeSincePairing < 10000) {
                Timber.w("Ignored 401 during post-pairing grace period ($timeSincePairing ms)")
                return null
            }

            Timber.e("Auth failed: Token invalid or revoked. Clearing credentials.")
            prefs.clearAll()
            appContext.stopService(Intent(appContext, SmsGatewayService::class.java))
            runBlocking {
                EventBus.publish(AppEvent.TokenCleared)
            }
        }
        return null
    }
}
