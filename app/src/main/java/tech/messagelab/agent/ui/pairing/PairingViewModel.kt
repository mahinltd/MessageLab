package tech.messagelab.agent.ui.pairing

import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import tech.messagelab.agent.core.network.NetworkResult
import tech.messagelab.agent.core.storage.SecurePrefs
import tech.messagelab.agent.data.GatewayRepository
import tech.messagelab.agent.service.GatewayServiceStarter
import timber.log.Timber
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject

@HiltViewModel
class PairingViewModel @Inject constructor(
    private val repository: GatewayRepository,
    private val securePrefs: SecurePrefs,
    private val serviceStarter: GatewayServiceStarter,
) : ViewModel() {

    private val _uiState = MutableStateFlow<PairingUiState>(PairingUiState.Idle)
    val uiState = _uiState.asStateFlow()

    private val pairingInProgress = AtomicBoolean(false)
    private var currentAttemptId: String? = null
    private var lastDeviceName: String? = null

    fun pair(code: String, deviceName: String) {
        // Success Lock: If already succeeded, ignore further requests
        if (_uiState.value is PairingUiState.Success) {
            Timber.d("Pairing already successful. Ignoring request.")
            return
        }

        // Persistent Idempotency: Reuse key from SecurePrefs if it's the same code (even across resets)
        val key = if ((code == securePrefs.lastPairingCode) && (securePrefs.pairingIdempotencyKey != null)) {
            securePrefs.pairingIdempotencyKey!!
        } else {
            val newKey = UUID.randomUUID().toString()
            securePrefs.lastPairingCode = code
            securePrefs.pairingIdempotencyKey = newKey
            newKey
        }
        
        Timber.d("pair() called")
        startPairing(code, deviceName, key)
    }

    private fun startPairing(code: String, deviceName: String, idempotencyKey: String) {
        if (!pairingInProgress.compareAndSet(false, true)) {
            Timber.d("Pairing already in progress. Dropping request.")
            return
        }

        val attemptId = UUID.randomUUID().toString()
        currentAttemptId = attemptId
        lastDeviceName = deviceName

        viewModelScope.launch {
            Timber.d("Starting API call for attempt: $attemptId")
            _uiState.value = PairingUiState.Connecting
            
            val result = repository.pair(
                pairingCode = code,
                deviceName = deviceName,
                model = Build.MODEL,
                os = Build.VERSION.RELEASE,
                appVersion = "1.0.0",
                idempotencyKey = idempotencyKey,
            )
            
            // Discard stale responses if a new attempt was started (though guarded by pairingInProgress)
            if (currentAttemptId != attemptId) {
                Timber.d("Discarding stale response for attempt: $attemptId")
                return@launch
            }
            
            // Re-check Success Lock inside coroutine to prevent race conditions
            if (_uiState.value is PairingUiState.Success) {
                Timber.d("Already in Success state. Locking outcome.")
                pairingInProgress.set(false)
                return@launch
            }

            when (result) {
                is NetworkResult.Success -> {
                    val data = result.data
                    if ((data != null) && data.deviceToken.isNotEmpty()) {
                        Timber.d("Pairing successful for device: ${data.deviceName}")
                        securePrefs.deviceToken = data.deviceToken
                        securePrefs.deviceId = data.deviceId
                        
                        // Mark successful pairing time for TokenAuthenticator grace period
                        securePrefs.lastPairingTimestamp = System.currentTimeMillis()
                        
                        serviceStarter.startService()
                        _uiState.value = PairingUiState.Success(data.deviceName)
                    } else {
                        Timber.e("Success response but missing token")
                        _uiState.value = PairingUiState.Error("Pairing failed: No device token received")
                    }
                }
                is NetworkResult.Error -> {
                    Timber.e("API Error: ${result.message}")
                    _uiState.value = PairingUiState.Error(result.message ?: "Pairing failed")
                }
                else -> {
                    Timber.d("Unknown result state")
                }
            }
            pairingInProgress.set(false)
        }
    }

    fun retry() {
        val code = securePrefs.lastPairingCode ?: return
        val name = lastDeviceName ?: return
        val key = securePrefs.pairingIdempotencyKey ?: UUID.randomUUID().toString()
        startPairing(code, name, key)
    }

    fun resetForRescan() {
        currentAttemptId = null
        securePrefs.pairingIdempotencyKey = null
        securePrefs.lastPairingCode = null
        pairingInProgress.set(false)
        _uiState.value = PairingUiState.Idle
    }
}

sealed class PairingUiState {
    data object Idle : PairingUiState()
    data object Connecting : PairingUiState()
    data class Success(val deviceName: String) : PairingUiState()
    data class Error(val message: String) : PairingUiState()
}
