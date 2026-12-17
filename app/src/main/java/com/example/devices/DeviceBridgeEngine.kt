package com.example.devices

import com.example.data.local.PcDeviceEntity
import com.example.data.local.SmartDeviceEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

class DeviceBridgeEngine {
    private val client = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private val jsonType = "application/json; charset=utf-8".toMediaType()

    suspend fun pingPcDevice(device: PcDeviceEntity, authToken: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = buildBaseUrl(device.hostAddress, device.port)
            val req = Request.Builder()
                .url("$baseUrl/ping")
                .header("X-ARFIN-Pairing", device.pairingCode)
                .apply { if (authToken.isNotBlank()) header("Authorization", "Bearer $authToken") }
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) throw IllegalStateException("PC companion returned HTTP ${resp.code}")
                resp.body?.string()?.ifBlank { "Connected" } ?: "Connected"
            }
        }
    }

    suspend fun sendTaskToPc(device: PcDeviceEntity, command: String, authToken: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val baseUrl = buildBaseUrl(device.hostAddress, device.port)
                val payload = JSONObject().apply {
                    put("command", command)
                    put("pairingCode", device.pairingCode)
                }
                val req = Request.Builder()
                    .url("$baseUrl/task")
                    .header("X-ARFIN-Pairing", device.pairingCode)
                    .apply { if (authToken.isNotBlank()) header("Authorization", "Bearer $authToken") }
                    .post(payload.toString().toRequestBody(jsonType))
                    .build()
                client.newCall(req).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) throw IllegalStateException("PC task rejected (${resp.code}): $body")
                    body.ifBlank { "Task accepted by ${device.deviceName}" }
                }
            }
        }

    suspend fun uploadFileToPc(device: PcDeviceEntity, file: File, authToken: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val baseUrl = buildBaseUrl(device.hostAddress, device.port)
                val multipart = MultipartBody.Builder()
                    .setType(MultipartBody.FORM)
                    .addFormDataPart("file", file.name, file.asRequestBody("application/octet-stream".toMediaType()))
                    .build()
                val req = Request.Builder()
                    .url("$baseUrl/upload")
                    .header("X-ARFIN-Pairing", device.pairingCode)
                    .apply { if (authToken.isNotBlank()) header("Authorization", "Bearer $authToken") }
                    .post(multipart)
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) throw IllegalStateException("Transfer failed (HTTP ${resp.code})")
                    "Transferred ${file.name} to ${device.deviceName}"
                }
            }
        }

    suspend fun triggerSmartDeviceWebhook(
        device: SmartDeviceEntity,
        turnOn: Boolean,
        hubToken: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val targetUrl = if (turnOn) device.webhookOnUrl else device.webhookOffUrl
        if (targetUrl.isBlank()) {
            return@withContext Result.failure(
                IllegalStateException("No local/IoT webhook URL configured for ${device.name}. Configure device endpoint in Smart Home.")
            )
        }
        runCatching {
            val payload = JSONObject().apply {
                put("device", device.name)
                put("type", device.deviceType)
                put("state", if (turnOn) "ON" else "OFF")
                put("level", device.levelPercent)
            }
            val req = Request.Builder()
                .url(targetUrl)
                .apply { if (hubToken.isNotBlank()) header("Authorization", "Bearer $hubToken") }
                .post(payload.toString().toRequestBody(jsonType))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) throw IllegalStateException("Smart device HTTP ${resp.code}")
                "${device.name} -> ${if (turnOn) "ON" else "OFF"} (HTTP ${resp.code})"
            }
        }
    }

    private fun buildBaseUrl(host: String, port: Int): String {
        val clean = host.trim().removeSuffix("/")
        return if (clean.startsWith("http://") || clean.startsWith("https://")) {
            if (clean.substringAfter("://").contains(":")) clean else "$clean:$port"
        } else {
            "http://$clean:$port"
        }
    }
}
