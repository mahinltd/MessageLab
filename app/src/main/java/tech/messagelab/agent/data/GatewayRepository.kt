package tech.messagelab.agent.data

import tech.messagelab.agent.core.network.*
import tech.messagelab.agent.core.storage.SecurePrefs
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GatewayRepository @Inject constructor(
    private val apiService: ApiService,
    private val securePrefs: SecurePrefs
) {
    suspend fun pair(
        pairingCode: String,
        deviceName: String,
        model: String,
        os: String,
        appVersion: String,
        idempotencyKey: String? = null
    ): NetworkResult<PairResponse> {
        return try {
            val response = apiService.pairDevice(
                PairRequest(
                    pairingCode = pairingCode,
                    deviceName = deviceName,
                    deviceModel = model,
                    androidVersion = os,
                    appVersion = appVersion,
                    clientDeviceId = securePrefs.getStableDeviceId(),
                    idempotencyKey = idempotencyKey
                )
            )
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                securePrefs.deviceToken = body.data.deviceToken
                securePrefs.deviceId = body.data.deviceId
                securePrefs.gatewayEnabled = true
                NetworkResult.Success(body.data)
            } else {
                NetworkResult.Error(body?.message ?: "Pairing failed")
            }
        } catch (e: Exception) {
            NetworkResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun getStatus(): NetworkResult<DeviceStatus> {
        return try {
            val response = apiService.getDeviceStatus()
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                NetworkResult.Success(body.data)
            } else {
                NetworkResult.Error(body?.message ?: "Failed to get status")
            }
        } catch (e: Exception) {
            NetworkResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun enableGateway(): NetworkResult<GatewayStateResponse> {
        return try {
            val response = apiService.enableGateway()
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                securePrefs.deviceToken = body.data.deviceToken
                securePrefs.gatewayEnabled = true
                NetworkResult.Success(body.data)
            } else if (response.code() == 403) {
                NetworkResult.Error(body?.message ?: "Access denied", code = 403)
            } else {
                NetworkResult.Error(body?.message ?: "Failed to enable gateway")
            }
        } catch (e: Exception) {
            NetworkResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun disableGateway(): NetworkResult<Unit> {
        return try {
            val response = apiService.disableGateway()
            val body = response.body()
            if (response.isSuccessful && body?.success == true) {
                securePrefs.gatewayEnabled = false
                NetworkResult.Success(Unit)
            } else {
                securePrefs.gatewayEnabled = false // Proceed locally anyway as per req
                NetworkResult.Error(body?.message ?: "Failed to disable gateway")
            }
        } catch (e: Exception) {
            securePrefs.gatewayEnabled = false
            NetworkResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun sendHeartbeat(request: HeartbeatRequest): NetworkResult<HeartbeatResponse> {
        return try {
            val response = apiService.sendHeartbeat(request)
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                NetworkResult.Success(body.data)
            } else {
                NetworkResult.Error(body?.message ?: "Heartbeat failed")
            }
        } catch (e: Exception) {
            NetworkResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun getNextJob(): NetworkResult<SmsJobResponse> {
        return try {
            val response = apiService.getNextSmsJob()
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                NetworkResult.Success(body.data)
            } else {
                NetworkResult.Error(body?.message ?: "Failed to fetch job")
            }
        } catch (e: Exception) {
            NetworkResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun reportJobResult(jobId: String, status: String, failureReason: String? = null): NetworkResult<Unit> {
        return try {
            val response = apiService.reportSmsResult(SmsReportRequest(jobId, status, failureReason))
            val body = response.body()
            if (response.isSuccessful && body?.success == true) {
                NetworkResult.Success(Unit)
            } else {
                NetworkResult.Error(body?.message ?: "Report failed")
            }
        } catch (e: Exception) {
            NetworkResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun reportIncoming(sender: String, message: String, receivedAt: String): NetworkResult<Unit> {
        return try {
            val response = apiService.reportIncomingSms(IncomingSmsRequest(sender, message, receivedAt))
            val body = response.body()
            if (response.isSuccessful && body?.success == true) {
                NetworkResult.Success(Unit)
            } else {
                NetworkResult.Error(body?.message ?: "Incoming report failed")
            }
        } catch (e: Exception) {
            NetworkResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun disconnect(): NetworkResult<Unit> {
        return try {
            val response = apiService.disconnect()
            val body = response.body()
            if (response.isSuccessful && body?.success == true) {
                securePrefs.clearAll()
                NetworkResult.Success(Unit)
            } else {
                NetworkResult.Error(body?.message ?: "Disconnect failed")
            }
        } catch (e: Exception) {
            NetworkResult.Error(e.message ?: "Network error")
        }
    }

    fun isPaired(): Boolean = securePrefs.deviceToken != null
    fun isGatewayEnabled(): Boolean = securePrefs.gatewayEnabled
}
