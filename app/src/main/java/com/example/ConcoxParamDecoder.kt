package com.example

import android.util.Log

/**
 * Data class representing the human-readable configuration state of your Probox tracker.
 */
data class TrackerParamConfig(
    val rawPayload: String,
    val uploadIntervalMovingSeconds: Int? = null,    // C
    val uploadIntervalStaticSeconds: Int? = null,    // O
    val heartbeatIntervalMinutes: Int? = null,       // H
    val gsmSignalLevel: Int? = null,                 // CS
    val gpsStatus: String = "UNKNOWN",               // GP
    val batteryLowThresholdPct: Double? = null,       // 5Y
    val overspeedAlarmEnabled: Boolean = false,      // 1H / 3H
    val parsedMap: Map<String, String> = emptyMap()
)

object ConcoxParamDecoder {
    private const val TAG = "ConcoxDecoder"

    /**
     * Parses raw response strings like:
     * "<*C:30*O:300*C2:30*O2:300*H:180*CS:0*1H:1*2A:1*3U:0*3Z:0*GP:NO*60:0*5Y:10.0*3H:1*9E:00:00*1H:1*68:1>"
     */
    fun decode(rawResponse: String): TrackerParamConfig {
        val cleanMap = mutableMapOf<String, String>()
        
        try {
            // 1. Strip the outer brackets if they exist
            var cleaned = rawResponse.trim()
            if (cleaned.startsWith("<") && cleaned.endsWith(">")) {
                cleaned = cleaned.substring(1, cleaned.length - 1)
            }

            // 2. Split into parameter blocks using the '*' separator token
            // Splitting "*C:30*O:300" results in ["C:30", "O:300"]
            val blocks = cleaned.split("*")
            for (block in blocks) {
                if (block.isBlank() || !block.contains(":")) continue
                
                val parts = block.split(":", limit = 2)
                if (parts.size == 2) {
                    val key = parts[0].trim()
                    val value = parts[1].trim()
                    cleanMap[key] = value
                }
            }

            // 3. Map the raw internal firmware key tags to explicit telemetry fields
            return TrackerParamConfig(
                rawPayload = rawResponse,
                uploadIntervalMovingSeconds = cleanMap["C"]?.toIntOrNull(),
                uploadIntervalStaticSeconds = cleanMap["O"]?.toIntOrNull(),
                heartbeatIntervalMinutes = cleanMap["H"]?.toIntOrNull(),
                gsmSignalLevel = cleanMap["CS"]?.toIntOrNull(),
                gpsStatus = when (cleanMap["GP"]?.uppercase()) {
                    "YES" -> "FIXED_OK"
                    "NO" -> "NO_FIX_SEARCHING"
                    else -> cleanMap["GP"] ?: "UNKNOWN"
                },
                batteryLowThresholdPct = cleanMap["5Y"]?.toDoubleOrNull(),
                // 1H or 3H generally denote active alarm states/flags in standard Concox cores
                overspeedAlarmEnabled = cleanMap["1H"] == "1" || cleanMap["3H"] == "1",
                parsedMap = cleanMap
            )

        } catch (e: Exception) {
            Log.e(TAG, "Fatal parsing failure on raw stream: ${e.message}")
            return TrackerParamConfig(rawPayload = rawResponse, parsedMap = cleanMap)
        }
    }
}
