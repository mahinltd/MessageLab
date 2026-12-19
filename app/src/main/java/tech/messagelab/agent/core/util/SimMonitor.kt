package tech.messagelab.agent.core.util

import android.annotation.SuppressLint
import android.content.Context
import android.telephony.SubscriptionInfo
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import javax.inject.Inject

class SimMonitor @Inject constructor(
    private val context: Context
) {
    private val subscriptionManager =
        context.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE) as SubscriptionManager
    
    private val telephonyManager =
        context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager

    @SuppressLint("MissingPermission")
    fun getActiveSimCards(): List<SubscriptionInfo> {
        return try {
            subscriptionManager.activeSubscriptionInfoList ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun getSimOperatorName(slotIndex: Int): String {
        val info = getActiveSimCards().find { it.simSlotIndex == slotIndex }
        return info?.displayName?.toString() ?: "Unknown"
    }
}
