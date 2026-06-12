package com.example

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.telephony.SmsManager
import kotlinx.coroutines.flow.MutableStateFlow
import org.osmdroid.util.GeoPoint

object SmsHardwareController {
    var trackerPhoneNumber: String = "+256740010071"
    val messages = MutableStateFlow<List<String>>(emptyList())
    val parsedConfig = MutableStateFlow<TrackerParamConfig?>(null)
    val parsedLocation = MutableStateFlow<GeoPoint?>(null)

    fun sendCommand(smsManager: SmsManager?, command: String) {
        try {
            smsManager?.sendTextMessage(trackerPhoneNumber, null, command, null, null)
            val current = messages.value.toMutableList()
            current.add(0, "Sent: $command")
            messages.value = current
        } catch (e: Exception) {
            val current = messages.value.toMutableList()
            current.add(0, "Failed to send: $command")
            messages.value = current
        }
    }

    fun handleIncomingSms(body: String) {
        val current = messages.value.toMutableList()
        current.add(0, "Received: $body")
        messages.value = current

        // Parse PARAM# response (e.g. <*C:30*O:300...>)
        if (body.startsWith("<*") && body.endsWith(">")) {
            parsedConfig.value = ConcoxParamDecoder.decode(body)
        }

        // Parse WHERE# response (Google Maps URL)
        val urlRegex = "http://maps\\.google\\.com[a-zA-Z0-9/=?_&.,%+-]+".toRegex()
        val match = urlRegex.find(body)
        if (match != null) {
            val url = match.value
            try {
                val qIndex = url.indexOf("q=")
                if (qIndex != -1) {
                    val coordsStr = url.substring(qIndex + 2)
                    val latLng = coordsStr.split(",")
                    if (latLng.size >= 2) {
                        var latStr = latLng[0]
                        var lngStr = latLng[1]
                        
                        var latMultiplier = 1.0
                        var lngMultiplier = 1.0
                        if (latStr.startsWith("N", ignoreCase = true)) { latStr = latStr.drop(1); latMultiplier = 1.0 }
                        else if (latStr.startsWith("S", ignoreCase = true)) { latStr = latStr.drop(1); latMultiplier = -1.0 }
                        
                        if (lngStr.startsWith("E", ignoreCase = true)) { lngStr = lngStr.drop(1); lngMultiplier = 1.0 }
                        else if (lngStr.startsWith("W", ignoreCase = true)) { lngStr = lngStr.drop(1); lngMultiplier = -1.0 }
                        
                        val lat = latStr.toDoubleOrNull()?.times(latMultiplier)
                        val lng = lngStr.substringBefore("&").toDoubleOrNull()?.times(lngMultiplier)
                        
                        if (lat != null && lng != null) {
                            parsedLocation.value = GeoPoint(lat, lng)
                        }
                    }
                }
            } catch (e: Exception) {
                // Ignore parse errors
            }
        }
    }

    fun initializeTracker(smsManager: SmsManager?, apn: String, host: String, port: String) {
        sendCommand(smsManager, "APN,$apn#")
        sendCommand(smsManager, "SERVER,1,$host,$port,0#")
        sendCommand(smsManager, "SERVER#")
    }
}

class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Telephony.Sms.Intents.SMS_RECEIVED_ACTION) {
            val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
            for (sms in messages) {
                val sender = sms.originatingAddress ?: continue
                if (sender.contains(SmsHardwareController.trackerPhoneNumber.removePrefix("+")) || 
                    SmsHardwareController.trackerPhoneNumber.contains(sender.removePrefix("+"))) {
                    val body = sms.displayMessageBody
                    
                    abortBroadcast()
                    
                    SmsHardwareController.handleIncomingSms(body)
                }
            }
        }
    }
}
