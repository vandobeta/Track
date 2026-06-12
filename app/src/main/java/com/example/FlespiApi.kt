package com.example

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class FlespiTelemetryResponse(
    val result: List<FlespiTelemetryData>
)

@JsonClass(generateAdapter = true)
data class FlespiTelemetryData(
    @Json(name = "position.latitude") val positionLatitude: Double? = null,
    @Json(name = "position.longitude") val positionLongitude: Double? = null,
    @Json(name = "position.speed") val positionSpeed: Double? = null,
    @Json(name = "engine.ignition.status") val engineIgnitionStatus: Boolean? = null,
    @Json(name = "external.powersource.voltage") val externalPowersourceVoltage: Double? = null,
    @Json(name = "battery.level") val batteryLevel: Double? = null
)

@JsonClass(generateAdapter = true)
data class FlespiMessageResponse(
    val result: List<FlespiMessageData>
)

@JsonClass(generateAdapter = true)
data class FlespiMessageData(
    @Json(name = "position.latitude") val positionLatitude: Double? = null,
    @Json(name = "position.longitude") val positionLongitude: Double? = null
)

@JsonClass(generateAdapter = true)
data class FlespiCommandPayloadProperty(
    val payload: String
)

@JsonClass(generateAdapter = true)
data class FlespiCommandPayload(
    val name: String = "custom",
    val properties: FlespiCommandPayloadProperty
)

interface FlespiApi {

    @GET("/gw/devices/8389024/telemetry/position.latitude,position.longitude,position.speed,engine.ignition.status,external.powersource.voltage,battery.level")
    suspend fun getTelemetry(
        @Header("Authorization") token: String = "FlespiToken ${BuildConfig.FLESPI_TOKEN}"
    ): FlespiTelemetryResponse

    @GET("/gw/devices/8389024/messages")
    suspend fun getMessages(
        @Header("Authorization") token: String = "FlespiToken ${BuildConfig.FLESPI_TOKEN}",
        @Query("from") from: Long,
        @Query("to") to: Long,
        @Query("fields") fields: String = "position.latitude,position.longitude",
        @Query("limit") limit: Int = 1000
    ): FlespiMessageResponse

    @POST("/gw/devices/8389024/commands")
    suspend fun sendCommand(
        @Body payload: List<FlespiCommandPayload>,
        @Header("Authorization") token: String = "FlespiToken ${BuildConfig.FLESPI_TOKEN}"
    )

    @POST("/gw/devices/8389024/commands-queue")
    suspend fun queueCommand(
        @Body payload: List<FlespiCommandPayload>,
        @Header("Authorization") token: String = "FlespiToken ${BuildConfig.FLESPI_TOKEN}"
    )
}

