package tech.messagelab.agent.ui.settings

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import tech.messagelab.agent.BuildConfig
import tech.messagelab.agent.core.storage.SecurePrefs
import tech.messagelab.agent.data.GatewayRepository
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: GatewayRepository,
    private val securePrefs: SecurePrefs,
    @param:ApplicationContext private val context: Context,
) : ViewModel() {

    private val _state = MutableStateFlow(SettingsState())
    val state = _state.asStateFlow()

    init {
        loadSettings()
    }

    fun loadSettings() {
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        _state.value = SettingsState(
            deviceName = Build.MODEL,
            deviceId = securePrefs.deviceId ?: "Unknown",
            serverUrl = BuildConfig.API_BASE_URL,
            appVersion = BuildConfig.VERSION_NAME,
            buildNumber = BuildConfig.VERSION_CODE.toString(),
            sendSmsPermission = isPermissionGranted(Manifest.permission.SEND_SMS),
            receiveSmsPermission = isPermissionGranted(Manifest.permission.RECEIVE_SMS),
            phoneStatePermission = isPermissionGranted(Manifest.permission.READ_PHONE_STATE),
            notificationPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                isPermissionGranted(Manifest.permission.POST_NOTIFICATIONS)
            } else true,
            batteryOptimizationDisabled = pm.isIgnoringBatteryOptimizations(context.packageName),
        )
    }

    private fun isPermissionGranted(permission: String): Boolean {
        return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }

    fun disconnect() {
        viewModelScope.launch {
            repository.disconnect()
        }
    }
}

data class SettingsState(
    val deviceName: String = "",
    val deviceId: String = "",
    val serverUrl: String = "",
    val appVersion: String = "",
    val buildNumber: String = "",
    val sendSmsPermission: Boolean = false,
    val receiveSmsPermission: Boolean = false,
    val phoneStatePermission: Boolean = false,
    val notificationPermission: Boolean = false,
    val batteryOptimizationDisabled: Boolean = false
)
