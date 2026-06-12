package com.example

import android.telephony.SmsManager
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.osmdroid.util.GeoPoint

class ProboxViewModel : ViewModel() {
    private val api = Network.flespiApi

    private val _isLiveView = MutableStateFlow(true)
    val isLiveView = _isLiveView.asStateFlow()

    private val _isTrackerOnline = MutableStateFlow(false)
    val isTrackerOnline = _isTrackerOnline.asStateFlow()

    private val _speed = MutableStateFlow(0.0)
    val speed = _speed.asStateFlow()

    private val _mainBattery = MutableStateFlow(0.0)
    val mainBattery = _mainBattery.asStateFlow()

    private val _trackerBackup = MutableStateFlow(0.0)
    val trackerBackup = _trackerBackup.asStateFlow()

    private val _location = MutableStateFlow<GeoPoint?>(null)
    val location = _location.asStateFlow()

    private val _isEngineOn = MutableStateFlow(false)
    val isEngineOn = _isEngineOn.asStateFlow()

    private val _historicalRoute = MutableStateFlow<List<GeoPoint>>(emptyList())
    val historicalRoute = _historicalRoute.asStateFlow()

    private val _isSmsMode = MutableStateFlow(false)
    val isSmsMode = _isSmsMode.asStateFlow()

    private val _flashMessage = MutableStateFlow<String?>(null)
    val flashMessage = _flashMessage.asStateFlow()

    private val _isEngineCut = MutableStateFlow(false)
    val isEngineCut = _isEngineCut.asStateFlow()

    private var lastPollTimeMs: Long = 0
    private var pollJob: Job? = null

    init {
        startPolling()
    }

    fun toggleViewMode(live: Boolean) {
        _isLiveView.value = live
        if (live) {
            startPolling()
            _historicalRoute.value = emptyList()
        } else {
            pollJob?.cancel()
            fetchHistoricalRoute()
        }
    }

    fun toggleSmsMode() {
        _isSmsMode.value = !_isSmsMode.value
    }

    private fun startPolling() {
        pollJob?.cancel()
        pollJob = viewModelScope.launch {
            while (_isLiveView.value) {
                try {
                    val response = api.getTelemetry()
                    val data = response.result.firstOrNull()
                    if (data != null) {
                        lastPollTimeMs = System.currentTimeMillis()
                        _isTrackerOnline.value = true
                        _speed.value = data.positionSpeed ?: 0.0
                        _mainBattery.value = data.externalPowersourceVoltage ?: 0.0
                        _trackerBackup.value = data.batteryLevel ?: 0.0
                        _isEngineOn.value = data.engineIgnitionStatus ?: false
                        val lat = data.positionLatitude
                        val lon = data.positionLongitude
                        if (lat != null && lon != null) {
                            _location.value = GeoPoint(lat, lon)
                        }
                    }
                } catch (e: Exception) {
                    Log.e("Telemetry", "Error polling telemetry", e)
                }

                // Check offline status
                if (System.currentTimeMillis() - lastPollTimeMs > 30_000) {
                    _isTrackerOnline.value = false
                }

                delay(4000)
            }
        }
    }

    private fun fetchHistoricalRoute() {
        viewModelScope.launch {
            try {
                // User requirement: Current System Milliseconds minus 86,400,000
                // but Flespi API often accepts Unix seconds
                val nowSecs = System.currentTimeMillis() / 1000
                val startSecs = nowSecs - 86400
                val response = api.getMessages(from = startSecs, to = nowSecs)
                val points = response.result.mapNotNull { 
                    if (it.positionLatitude != null && it.positionLongitude != null) {
                        GeoPoint(it.positionLatitude, it.positionLongitude)
                    } else null
                }
                _historicalRoute.value = points
            } catch (e: Exception) {
                Log.e("Telemetry", "Error fetching history", e)
            }
        }
    }

    fun killEngine(smsManager: SmsManager? = null) {
        if (_speed.value > 20.0) {
            flash("CRITICAL VEHICLE SAFEGUARD: Engine immobilization aborted. Probox speed exceeds the secure 20 km/h road safety threshold!")
            return
        }

        if (_isSmsMode.value) {
            SmsHardwareController.sendCommand(smsManager, "RELAY,1#")
            flash("SMS Command Sent: RELAY,1#")
            _isEngineCut.value = true
            return
        }

        viewModelScope.launch {
            try {
                val payload = listOf(FlespiCommandPayload(properties = FlespiCommandPayloadProperty("RELAY,1#")))
                if (_isTrackerOnline.value) {
                    api.sendCommand(payload)
                    flash("Fuel cut-off command sent via Flespi.")
                } else {
                    api.queueCommand(payload)
                    flash("Tracker Offline: Fuel cut-off command successfully queued in Flespi Cloud. Circuit isolation will execute automatically the exact millisecond the vehicle re-establishes cell network coverage.")
                }
                _isEngineCut.value = true
            } catch (e: Exception) {
                flash("Error sending command: ${e.message}")
            }
        }
    }

    fun restoreEngine(smsManager: SmsManager? = null) {
        if (_isSmsMode.value) {
            SmsHardwareController.sendCommand(smsManager, "RELAY,0#")
            flash("SMS Command Sent: RELAY,0#")
            _isEngineCut.value = false
            return
        }

        viewModelScope.launch {
            try {
                val payload = listOf(FlespiCommandPayload(properties = FlespiCommandPayloadProperty("RELAY,0#")))
                if (_isTrackerOnline.value) {
                    api.sendCommand(payload)
                    flash("Engine restore command sent via Flespi.")
                } else {
                    api.queueCommand(payload)
                    flash("Engine restore command queued.")
                }
                _isEngineCut.value = false
            } catch (e: Exception) {
                flash("Error sending command: ${e.message}")
            }
        }
    }

    fun flash(message: String) {
        _flashMessage.value = message
        viewModelScope.launch {
            delay(5000)
            if (_flashMessage.value == message) {
                _flashMessage.value = null
            }
        }
    }
    
    fun clearFlash() {
        _flashMessage.value = null
    }
}
