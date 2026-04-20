package com.hollidayhq.openclaw.gateway

import com.google.gson.Gson
import com.google.gson.JsonParser
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import okhttp3.*
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

/**
 * OpenClaw Gateway WebSocket client.
 * Speaks the Gateway Protocol v3 (JSON frames over WS).
 */
class GatewayClient(
    private val gatewayUrl: String,
    private val authToken: String
) {
    private val gson = Gson()
    private val client = OkHttpClient.Builder()
        .pingInterval(15_000)
        .build()
    private var ws: WebSocket? = null
    private val requestId = AtomicLong(0)
    private val pendingRequests = ConcurrentHashMap<String, CompletableDeferred<GatewayResponse>>()
    private val _events = MutableSharedFlow<GatewayEvent>(extraBufferCapacity = 64)
    private val _connectionState = MutableStateFlow(ConnectionState.DISCONNECTED)

    val events: SharedFlow<GatewayEvent> = _events.asSharedFlow()
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()
    val isConnected: Boolean get() = connectionState.value == ConnectionState.CONNECTED

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    enum class ConnectionState {
        DISCONNECTED, CONNECTING, CONNECTED, FAILED
    }

    fun connect() {
        if (_connectionState.value == ConnectionState.CONNECTING) return
        _connectionState.value = ConnectionState.CONNECTING

        val request = Request.Builder().url(gatewayUrl).build()
        ws = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                // Wait for the challenge, then send connect frame
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                scope.launch { handleMessage(text) }
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                _connectionState.value = ConnectionState.DISCONNECTED
                webSocket.close(1000, null)
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                _connectionState.value = ConnectionState.FAILED
                _events.tryEmit(GatewayEvent.Error(t.message ?: "Connection failed"))
            }
        })
    }

    fun disconnect() {
        ws?.close(1000, "Client disconnect")
        ws = null
        _connectionState.value = ConnectionState.DISCONNECTED
        scope.cancel()
    }

    private suspend fun handleMessage(text: String) {
        try {
            val json = JsonParser.parseString(text).asJsonObject
            when (json.get("type")?.asString) {
                "event" -> handleEvent(json)
                "res" -> handleResponse(json)
            }
        } catch (e: Exception) {
            _events.tryEmit(GatewayEvent.Error("Parse error: ${e.message}"))
        }
    }

    private suspend fun handleEvent(json: com.google.gson.JsonObject) {
        val event = json.get("event")?.asString ?: return
        val payload = json.get("payload")?.toString() ?: "{}"

        when (event) {
            "connect.challenge" -> handleChallenge(payload)
            else -> _events.tryEmit(GatewayEvent.Generic(event, payload))
        }
    }

    private fun handleResponse(json: com.google.gson.JsonObject) {
        val id = json.get("id")?.asString ?: return
        val ok = json.get("ok")?.asBoolean ?: false
        val deferred = pendingRequests.remove(id) ?: return

        if (ok) {
            val payload = json.get("payload")?.toString() ?: "{}"
            deferred.complete(GatewayResponse.Ok(payload))
        } else {
            val error = json.get("error")?.asString ?: "Unknown error"
            deferred.complete(GatewayResponse.Err(error))
        }
    }

    private fun handleChallenge(payload: String) {
        val challenge = gson.fromJson(payload, ChallengePayload::class.java)
        val connectFrame = GatewayFrame.Connect(
            id = requestId.incrementAndGet().toString(),
            params = ConnectParams(
                minProtocol = 3,
                maxProtocol = 3,
                client = ClientInfo(
                    id = "openclaw-android",
                    version = "1.0.0",
                    platform = "android",
                    mode = "operator"
                ),
                role = "operator",
                scopes = listOf("operator.read", "operator.write", "operator.admin"),
                auth = AuthInfo(token = authToken)
            )
        )
        val json = gson.toJson(mapOf(
            "type" to "req",
            "id" to connectFrame.id,
            "method" to "connect",
            "params" to connectFrame.params
        ))
        ws?.send(json)
    }

    suspend fun request(method: String, params: Map<String, Any?> = emptyMap()): GatewayResponse {
        val id = requestId.incrementAndGet().toString()
        val deferred = CompletableDeferred<GatewayResponse>()
        pendingRequests[id] = deferred

        val frame = mapOf(
            "type" to "req",
            "id" to id,
            "method" to method,
            "params" to params
        )
        ws?.send(gson.toJson(frame))

        return withTimeoutOrNull(30_000) {
            deferred.await()
        } ?: GatewayResponse.Err("Request timed out").also {
            pendingRequests.remove(id)
        }
    }

    // Convenience methods
    suspend fun getStatus() = request("status")
    suspend fun getHealth() = request("health")
    suspend fun getModels() = request("models.list")
    suspend fun getSessions() = request("sessions.list")
    suspend fun getUsage() = request("usage.status")
    suspend fun getConfig() = request("config.get")
    suspend fun getLogs(cursor: String? = null, limit: Int = 100) =
        request("logs.tail", mapOf("cursor" to cursor, "limit" to limit))
    suspend fun getCronJobs() = request("cron.list")
    suspend fun getSkills() = request("skills.list")
    suspend fun getPresence() = request("system-presence")
    suspend fun getChannels() = request("channels.status")

    suspend fun chatSend(sessionKey: String, message: String) =
        request("chat.send", mapOf("sessionKey" to sessionKey, "message" to message))

    suspend fun configGet(key: String) =
        request("config.get", mapOf("key" to key))

    suspend fun configSet(key: String, value: String) =
        request("config.set", mapOf("key" to key, "value" to value))
}

// Data classes
data class ChallengePayload(val nonce: String, val ts: Long)
data class ConnectParams(
    val minProtocol: Int,
    val maxProtocol: Int,
    val client: ClientInfo,
    val role: String,
    val scopes: List<String>,
    val caps: List<String> = emptyList(),
    val commands: List<String> = emptyList(),
    val permissions: Map<String, Boolean> = emptyMap(),
    val auth: AuthInfo
)
data class ClientInfo(val id: String, val version: String, val platform: String, val mode: String)
data class AuthInfo(val token: String)

sealed class GatewayFrame {
    data class Connect(val id: String, val params: ConnectParams) : GatewayFrame()
}

sealed class GatewayResponse {
    data class Ok(val payload: String) : GatewayResponse()
    data class Err(val error: String) : GatewayResponse()
}

sealed class GatewayEvent {
    data class ChatMessage(val payload: String) : GatewayEvent()
    data class Generic(val event: String, val payload: String) : GatewayEvent()
    data class Error(val message: String) : GatewayEvent()
    data object Connected : GatewayEvent()
}
