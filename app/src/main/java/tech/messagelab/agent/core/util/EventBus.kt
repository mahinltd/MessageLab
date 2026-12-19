package tech.messagelab.agent.core.util

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

object EventBus {
    private val _events = MutableSharedFlow<AppEvent>()
    val events = _events.asSharedFlow()

    suspend fun publish(event: AppEvent) {
        _events.emit(event)
    }
}

sealed class AppEvent {
    object TokenCleared : AppEvent()
}
