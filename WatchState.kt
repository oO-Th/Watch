package com.othmane.watch

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class AppUiStyle {
    MINIMAL_BLACK,
    CYBER_2027
}

data class WhatsAppAlert(
    val sender: String,
    val message: String,
    val time: String
)

data class WatchUiState(
    val watchMac: String = "EA:A0:01:3C:81:77",
    val watchName: String = "Othmane SmartWatch",
    val isConnected: Boolean = false,
    val connectionStatus: String = "ما مكونيكطياش",
    val batteryLevel: Int = -1,
    val heartRateBpm: Int = 0,
    val steps: Int = 0,
    val distanceKm: Double = 0.0,
    val torchOn: Boolean = false,
    val antiTheftEnabled: Boolean = false,
    val antiTheftAlarmRinging: Boolean = false,
    val mediaTitle: String = "ما كاين حتى ديسك مطلوق دابا",
    val mediaArtist: String = "شغّل Spotify أو YouTube",
    val forwardMusicAsAlert: Boolean = true,
    val whatsappEnabled: Boolean = true,
    val recentAlerts: List<WhatsAppAlert> = emptyList(),
    val selectedWatchfaceFile: String = "ما مختارش ملف .bin",
    val uiStyle: AppUiStyle = AppUiStyle.CYBER_2027,
    val discoveredServices: List<String> = emptyList()
)

object WatchRepository {
    private val _state = MutableStateFlow(WatchUiState())
    val state: StateFlow<WatchUiState> = _state.asStateFlow()

    fun update(block: (WatchUiState) -> WatchUiState) {
        _state.update(block)
    }

    fun addWhatsAppAlert(sender: String, message: String, time: String) {
        _state.update { current ->
            val updated = (listOf(WhatsAppAlert(sender, message, time)) + current.recentAlerts).take(6)
            current.copy(recentAlerts = updated)
        }
    }
}
