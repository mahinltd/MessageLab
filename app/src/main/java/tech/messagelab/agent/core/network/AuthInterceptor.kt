package tech.messagelab.agent.core.network

import okhttp3.Interceptor
import okhttp3.Response
import tech.messagelab.agent.core.storage.SecurePrefs
import javax.inject.Inject

class AuthInterceptor @Inject constructor(private val prefs: SecurePrefs) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val req = chain.request()
        val token = prefs.deviceToken
        return if (token != null && !req.url.encodedPath.contains("/pair")) {
            chain.proceed(req.newBuilder()
                .header("Authorization", "DeviceToken $token")
                .build())
        } else chain.proceed(req)
    }
}
