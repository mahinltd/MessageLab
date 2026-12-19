package tech.messagelab.agent.core.network

import androidx.annotation.Keep
import com.google.gson.annotations.SerializedName

@Keep
data class ApiResponse<T>(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String? = null,
    @SerializedName("data") val data: T? = null
)

@Keep
data class PairRequest(
    @SerializedName("pairingCode") val pairingCode: String,
    @SerializedName("deviceName") val deviceName: String,
    @SerializedName("deviceModel") val deviceModel: String,
    @SerializedName("androidVersion") val androidVersion: String,
    @SerializedName("appVersion") val appVersion: String,
    @SerializedName("clientDeviceId") val clientDeviceId: String? = null,
    @SerializedName("idempotencyKey") val idempotencyKey: String? = null
)

@Keep
data class PairResponse(
    @SerializedName("deviceToken") val deviceToken: String,
    @SerializedName("deviceId") val deviceId: String,
    @SerializedName("userId") val userId: String,
    @SerializedName("deviceName") val deviceName: String,
    @SerializedName("alreadyPaired") val alreadyPaired: Boolean = false
)

@Keep
data class HeartbeatRequest(
    @SerializedName("batteryLevel") val batteryLevel: Int,
    @SerializedName("isCharging") val isCharging: Boolean,
    @SerializedName("networkType") val networkType: String,
    @SerializedName("hasSim") val hasSim: Boolean,
    @SerializedName("smsPermissionGranted") val smsPermissionGranted: Boolean,
    @SerializedName("isSmsCapable") val isSmsCapable: Boolean,
    @SerializedName("appVersion") val appVersion: String,
    @SerializedName("simSerial") val simSerial: String?
)

@Keep
data class HeartbeatResponse(
    @SerializedName("status") val status: String,
    @SerializedName("serverTime") val serverTime: String
)

@Keep
data class DeviceStatus(
    @SerializedName("deviceId") val deviceId: String,
    @SerializedName("userId") val userId: String,
    @SerializedName("deviceName") val deviceName: String,
    @SerializedName("status") val status: String,
    @SerializedName("queueLength") val queueLength: Int = 0,
)

@Keep
data class GatewayStateResponse(
    @SerializedName("deviceToken") val deviceToken: String,
    @SerializedName("deviceId") val deviceId: String,
    @SerializedName("userId") val userId: String,
    @SerializedName("deviceName") val deviceName: String,
    @SerializedName("status") val status: String,
    @SerializedName("gatewayState") val gatewayState: String,
    @SerializedName("resumed") val resumed: Boolean = false
)

@Keep
data class SmsJobResponse(
    @SerializedName("job") val job: SmsJob?,
    @SerializedName("waitMs") val waitMs: Long? = 0,
    @SerializedName("message") val message: String? = null
)

@Keep
data class SmsJob(
    @SerializedName("jobId") val jobId: String,
    @SerializedName("recipient") val recipient: String,
    @SerializedName("messageBody") val messageBody: String,
    @SerializedName("smsParts") val smsParts: Int,
    @SerializedName("campaignId") val campaignId: String
)

@Keep
data class SmsReportRequest(
    @SerializedName("jobId") val jobId: String,
    @SerializedName("status") val status: String,
    @SerializedName("failureReason") val failureReason: String? = null
)

@Keep
data class QueueStatus(
    @SerializedName("deviceId") val deviceId: String,
    @SerializedName("queueLength") val queueLength: Int,
    @SerializedName("minDelayMs") val minDelayMs: Long
)

@Keep
data class IncomingSmsRequest(
    @SerializedName("senderNumber") val senderNumber: String,
    @SerializedName("messageBody") val messageBody: String,
    @SerializedName("receivedAt") val receivedAt: String
)
