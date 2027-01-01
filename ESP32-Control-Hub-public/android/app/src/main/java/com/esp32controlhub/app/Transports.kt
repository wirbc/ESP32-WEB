package com.esp32controlhub.app

import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

/** App-facing contract. UI code selects a transport without depending on its implementation. */
interface Esp32Transport {
    suspend fun health(): JSONObject
    suspend fun command(deviceId: String, command: JSONObject): JSONObject
    suspend fun status(deviceId: String): JSONObject
    suspend fun telemetry(deviceId: String): JSONObject = status(deviceId).optJSONObject("telemetry") ?: JSONObject()
}

class MockTransport : Esp32Transport {
    override suspend fun health() = JSONObject().put("ok", true)
    override suspend fun command(deviceId: String, command: JSONObject) = JSONObject().put("success", true).put("echo", command)
    override suspend fun status(deviceId: String) = JSONObject().put("online", true).put("telemetry", JSONObject().put("temperature",24.8).put("humidity",48.0).put("rssi",-52).put("uptime",7200).put("freeHeap",180000).put("firmware","0.1.0"))
}

/** Direct LAN transport. Retries use the same commandId, making retries safe for the firmware deduplication window. */
class WifiDeviceTransport(private val baseUrl: String, private val deviceToken: String, private val maxAttempts: Int = 3) : Esp32Transport {
    override suspend fun health() = request("/health", "GET", null)
    override suspend fun command(deviceId: String, command: JSONObject) = request("/command", "POST", command)
    override suspend fun status(deviceId: String) = request("/status", "GET", null)
    override suspend fun telemetry(deviceId: String) = request("/telemetry", "GET", null)
    suspend fun firmwareUpdate(manifest: JSONObject) = request("/ota", "POST", JSONObject().put("manifest",manifest), 180_000)
    private suspend fun request(path: String, method: String, body: JSONObject?, timeoutMs: Int = 3500): JSONObject {
        var last: Exception? = null
        for (attempt in 0 until maxAttempts) {
            try { return withContext(Dispatchers.IO) {
                val c = URL(baseUrl.trimEnd('/') + path).openConnection() as HttpURLConnection
                c.requestMethod = method; c.connectTimeout = 2500; c.readTimeout = timeoutMs
                c.setRequestProperty("X-Device-Token", deviceToken)
                if (body != null) { c.doOutput = true; c.setRequestProperty("Content-Type","application/json"); c.outputStream.use { it.write(body.toString().toByteArray()) } }
                val code = c.responseCode
                val stream = if (code in 200..299) c.inputStream else c.errorStream
                val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                c.disconnect()
                if (code !in 200..299) throw IllegalStateException("ESP32 HTTP $code: $text")
                JSONObject(text)
            } } catch (e: Exception) { last = e; if (attempt + 1 < maxAttempts) delay(retryDelayMs(attempt)) }
        }
        throw last ?: IllegalStateException("ESP32 request failed")
    }
}

/** User session, never a device/server secret. Worker authorizes each request against device ownership. */
class CloudDeviceTransport(private val baseUrl: String, private val sessionToken: String) : Esp32Transport {
    override suspend fun health() = request("/api/health", "GET", null)
    override suspend fun command(deviceId: String, command: JSONObject) = request("/api/devices/$deviceId/command", "POST", command)
    override suspend fun status(deviceId: String) = request("/api/devices/$deviceId/status", "GET", null)
    private suspend fun request(path: String, method: String, body: JSONObject?): JSONObject = withContext(Dispatchers.IO) {
        val c = URL(baseUrl.trimEnd('/') + path).openConnection() as HttpURLConnection
        c.requestMethod = method; c.connectTimeout = 4000; c.readTimeout = 5000
        c.setRequestProperty("Authorization", "Bearer $sessionToken")
        if (body != null) { c.doOutput = true; c.setRequestProperty("Content-Type", "application/json"); c.outputStream.use { it.write(body.toString().toByteArray()) } }
        val code = c.responseCode; val stream = if (code in 200..299) c.inputStream else c.errorStream
        val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty(); c.disconnect()
        if (code !in 200..299) throw IllegalStateException("Cloud API HTTP $code: $text")
        JSONObject(text)
    }
}

fun retryDelayMs(attempt: Int): Long = (250L shl attempt.coerceIn(0, 5)).coerceAtMost(8000L)
fun commandEnvelope(command: String, value: Boolean): JSONObject = JSONObject().put("commandId", UUID.randomUUID().toString()).put("command", command.lowercase()).put("value", value)

class DeviceRepository(private val transport: Esp32Transport = MockTransport()) {
    suspend fun send(id: String, command: String, value: Boolean) = transport.command(id, commandEnvelope(command, value))
    suspend fun refresh(id: String) = transport.status(id)
}
