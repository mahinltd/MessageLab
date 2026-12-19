package tech.messagelab.agent.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import tech.messagelab.agent.MainActivity
import tech.messagelab.agent.MessageLab
import tech.messagelab.agent.R
import tech.messagelab.agent.core.network.HeartbeatRequest
import tech.messagelab.agent.core.network.NetworkResult
import tech.messagelab.agent.core.network.SmsJob
import tech.messagelab.agent.core.util.DeviceInfo
import tech.messagelab.agent.data.GatewayRepository
import timber.log.Timber
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

@AndroidEntryPoint
class SmsGatewayService : Service() {

    @Inject lateinit var repository: GatewayRepository
    @Inject lateinit var smsSender: SmsSender

    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var heartbeatJob: Job? = null
    private var pollerJob: Job? = null
    private val sendMutex = Mutex()
    
    private var startTimeMillis: Long = 0

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        instance = this
        startTimeMillis = System.currentTimeMillis()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForegroundService()
        startLoops()
        return START_STICKY
    }

    private fun startForegroundService() {
        val notificationIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, notificationIntent,
            PendingIntent.FLAG_IMMUTABLE,
        )

        val notification: Notification = NotificationCompat.Builder(this, MessageLab.CHANNEL_ID_SERVICE)
            .setContentTitle("MessageLab Gateway")
            .setContentText("Node is active and synchronized")
            .setSmallIcon(R.mipmap.ic_launcher_foreground)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(1, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(1, notification)
        }
    }

    private fun startLoops() {
        heartbeatJob?.cancel()
        pollerJob?.cancel()

        heartbeatJob = serviceScope.launch {
            // Settle Delay: Wait for 3 seconds before first heartbeat to let backend state stabilize
            delay(3.seconds)
            while (isActive) {
                sendHeartbeat()
                delay(1.minutes)
            }
        }

        pollerJob = serviceScope.launch {
            var backoff = 1.seconds
            while (isActive) {
                when (val result = repository.getNextJob()) {
                    is NetworkResult.Success -> {
                        backoff = 1.seconds
                        val jobResponse = result.data
                        if (jobResponse?.job != null) {
                            processJob(jobResponse.job)
                            delay((jobResponse.waitMs ?: 0L).milliseconds)
                        } else {
                            delay((jobResponse?.waitMs ?: 6000L).milliseconds)
                        }
                    }
                    is NetworkResult.Error -> {
                        delay(backoff)
                        backoff = (backoff * 2).coerceAtMost(1.minutes)
                    }
                    else -> delay(6.seconds)
                }
            }
        }
    }

    private suspend fun sendHeartbeat() {
        try {
            val request = HeartbeatRequest(
                batteryLevel = DeviceInfo.getBatteryLevel(applicationContext),
                isCharging = DeviceInfo.isCharging(applicationContext),
                networkType = DeviceInfo.getNetworkType(applicationContext),
                hasSim = DeviceInfo.hasSim(applicationContext),
                smsPermissionGranted = DeviceInfo.isSmsPermissionGranted(applicationContext),
                isSmsCapable = DeviceInfo.isSmsCapable(applicationContext),
                appVersion = DeviceInfo.getAppVersion(),
                simSerial = DeviceInfo.getSimSerial(applicationContext)
            )
            repository.sendHeartbeat(request)
        } catch (e: Exception) {
            Timber.e(e, "Heartbeat failed")
        }
    }

    private suspend fun processJob(job: SmsJob) {
        sendMutex.withLock {
            val result = smsSender.send(job.jobId, job.recipient, job.messageBody)
            if (result.isSuccess) {
                repository.reportJobResult(job.jobId, "sent")
            } else {
                repository.reportJobResult(job.jobId, "failed", result.exceptionOrNull()?.message)
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        instance = null
        serviceScope.cancel()
    }
    
    companion object {
        private var instance: SmsGatewayService? = null
        
        fun getUptime(): Long {
            val start = instance?.startTimeMillis ?: 0
            if (start == 0L) return 0
            return System.currentTimeMillis() - start
        }
    }
}
