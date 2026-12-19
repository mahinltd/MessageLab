package tech.messagelab.agent.core.network

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface ApiService {

    @POST("device-agent/pair")
    suspend fun pairDevice(
        @Body request: PairRequest
    ): Response<ApiResponse<PairResponse>>

    @POST("device-agent/heartbeat")
    suspend fun sendHeartbeat(
        @Body request: HeartbeatRequest
    ): Response<ApiResponse<HeartbeatResponse>>

    @GET("device-agent/status")
    suspend fun getDeviceStatus(): Response<ApiResponse<DeviceStatus>>

    @POST("device-agent/gateway/enable")
    suspend fun enableGateway(): Response<ApiResponse<GatewayStateResponse>>

    @POST("device-agent/gateway/disable")
    suspend fun disableGateway(): Response<ApiResponse<Unit>>

    @GET("device-agent/sms/next")
    suspend fun getNextSmsJob(): Response<ApiResponse<SmsJobResponse>>

    @POST("device-agent/sms/report")
    suspend fun reportSmsResult(
        @Body request: SmsReportRequest
    ): Response<ApiResponse<Unit>>

    @POST("device-agent/sms/incoming")
    suspend fun reportIncomingSms(
        @Body request: IncomingSmsRequest
    ): Response<ApiResponse<Unit>>

    @GET("device-agent/sms/queue-status")
    suspend fun getQueueStatus(): Response<ApiResponse<QueueStatus>>

    @POST("device-agent/disconnect")
    suspend fun disconnect(): Response<ApiResponse<Unit>>
}
