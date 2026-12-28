package com.example.service

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class StreamConnectionState(val label: String) {
    STOPPED("Standby"),
    CONNECTING("Connecting…"),
    STREAMING("Live WSS"),
    RECONNECTING("Reconnecting…"),
    ERROR("Offline")
}

data class MonitorStreamStatus(
    val isServiceRunning: Boolean = false,
    val connectionState: StreamConnectionState = StreamConnectionState.STOPPED,
    val latestBlockNumber: Long = 0L,
    val watchedAddressCount: Int = 0,
    val eventsReceived: Int = 0,
    val lastEventAtMs: Long = 0L,
    val lastAlertHeadline: String? = null,
    val lastMessage: String = "Tap Start Monitor for live WebSocket streaming"
)

/**
 * Shared in-process state hub connecting BlockchainMonitorService (WebSocket foreground service)
 * with the UI layer cleanly without binding boilerplate.
 */
object MonitorStatusHub {
    private val _status = MutableStateFlow(MonitorStreamStatus())
    val status: StateFlow<MonitorStreamStatus> = _status.asStateFlow()

    fun update(transform: (MonitorStreamStatus) -> MonitorStreamStatus) {
        _status.update(transform)
    }

    fun resetStopped() {
        _status.update {
            it.copy(
                isServiceRunning = false,
                connectionState = StreamConnectionState.STOPPED,
                lastMessage = "Background monitor paused"
            )
        }
    }
}
