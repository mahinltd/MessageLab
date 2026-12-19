package tech.messagelab.agent.ui.home

import android.content.Context
import android.os.BatteryManager
import android.Manifest
import android.content.pm.PackageManager
import android.telephony.TelephonyManager
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import tech.messagelab.agent.core.network.NetworkResult
import tech.messagelab.agent.core.storage.SecurePrefs
import tech.messagelab.agent.data.GatewayRepository
import tech.messagelab.agent.service.GatewayServiceStarter
import tech.messagelab.agent.service.SmsGatewayService
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: GatewayRepository,
    private val securePrefs: SecurePrefs,
    private val serviceStarter: GatewayServiceStarter,
    @param:ApplicationContext private val context: Context,
) : ViewModel() {

    private val _state = MutableStateFlow(HomeState())
    val state = _state.asStateFlow()

    init {
        refresh()
        startPeriodicRefresh()
    }

    private fun startPeriodicRefresh() {
        viewModelScope.launch {
            while (true) {
                updateLocalStatus()
                delay(5.seconds)
            }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isRefreshing = true)
            
            val result = repository.getStatus()
            updateLocalStatus()
            
            when (result) {
                is NetworkResult.Success -> {
                    val data = result.data!!
                    _state.value = _state.value.copy(
                        deviceName = data.deviceName,
                        gatewayStatus = when (data.status.lowercase()) {
                            "active" -> GatewayStatus.ACTIVE
                            "offline" -> GatewayStatus.OFFLINE
                            "paused" -> GatewayStatus.PAUSED
                            "disabled" -> GatewayStatus.DISABLED
                            else -> GatewayStatus.ERROR
                        },
                        queueLength = data.queueLength,
                        isRefreshing = false,
                    )
                }
                is NetworkResult.Error -> {
                    _state.value = _state.value.copy(
                        gatewayStatus = if (securePrefs.gatewayEnabled) GatewayStatus.OFFLINE else GatewayStatus.PAUSED,
                        isRefreshing = false
                    )
                }
                else -> {
                    _state.value = _state.value.copy(isRefreshing = false)
                }
            }
        }
    }

    private fun updateLocalStatus() {
        val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        val batteryLevel = batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        
        val telephonyManager = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
        val hasSim = telephonyManager.simState == TelephonyManager.SIM_STATE_READY
        
        val smsPermission = ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED
        
        val isGatewayEnabled = securePrefs.gatewayEnabled
        val isServiceRunning = serviceStarter.isServiceRunning()
        
        // Calculate Uptime
        val uptimeMillis = SmsGatewayService.getUptime()
        val hours = (uptimeMillis / (1000 * 60 * 60))
        val minutes = (uptimeMillis / (1000 * 60)) % 60
        val uptimeStr = if (uptimeMillis > 0 && isServiceRunning) "${hours}h ${minutes}m" else "Gateway Idle"
        
        val currentStatus = if (!isGatewayEnabled) GatewayStatus.PAUSED else _state.value.gatewayStatus

        _state.value = _state.value.copy(
            batteryLevel = batteryLevel,
            simStatus = hasSim,
            smsPermissionGranted = smsPermission,
            isServiceRunning = isServiceRunning,
            isGatewayEnabled = isGatewayEnabled,
            uptime = uptimeStr,
            gatewayStatus = currentStatus,
            lastHeartbeat = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        )
    }

    fun toggleGateway(enabled: Boolean) {
        viewModelScope.launch {
            if (enabled) {
                _state.value = _state.value.copy(isRefreshing = true)
                val result = repository.enableGateway()
                when (result) {
                    is NetworkResult.Success -> {
                        serviceStarter.startService()
                        refresh()
                    }
                    is NetworkResult.Error -> {
                        if (result.code == 403) {
                            securePrefs.clearAll() // Point 2.2: navigate to Pairing
                            _state.value = _state.value.copy(
                                gatewayStatus = GatewayStatus.DISABLED,
                                showReconnectDialog = true,
                                errorMessage = result.message
                            )
                        } else {
                            _state.value = _state.value.copy(
                                isRefreshing = false,
                                errorMessage = result.message
                            )
                        }
                    }
                    else -> {}
                }
            } else {
                _state.value = _state.value.copy(isRefreshing = true)
                repository.disableGateway()
                serviceStarter.stopService()
                updateLocalStatus()
                _state.value = _state.value.copy(isRefreshing = false)
            }
        }
    }

    fun onReconnectHandled() {
        _state.value = _state.value.copy(showReconnectDialog = false)
    }

    fun clearError() {
        _state.value = _state.value.copy(errorMessage = null)
    }
}

data class HomeState(
    val deviceName: String = "Connecting...",
    val gatewayStatus: GatewayStatus = GatewayStatus.OFFLINE,
    val uptime: String = "0h 0m",
    val queueLength: Int = 0,
    val batteryLevel: Int = 0,
    val isCharging: Boolean = false,
    val networkType: String = "WiFi",
    val simStatus: Boolean = false,
    val smsPermissionGranted: Boolean = false,
    val lastHeartbeat: String = "-",
    val appVersion: String = "1.0.0",
    val isRefreshing: Boolean = false,
    val isServiceRunning: Boolean = false,
    val isGatewayEnabled: Boolean = false,
    val showReconnectDialog: Boolean = false,
    val errorMessage: String? = null
)

enum class GatewayStatus(val label: String, val color: Color) {
    ACTIVE("Active", Color(0xFF10B981)),
    OFFLINE("Offline", Color(0xFFF59E0B)),
    PAUSED("Gateway Paused", Color(0xFF64748B)),
    DISABLED("Disabled", Color(0xFFEF4444)),
    ERROR("Error", Color(0xFFEF4444))
}
