package com.countrylink.app.core.realtime

import com.countrylink.app.core.config.EnvironmentConfig
import com.countrylink.app.core.network.MessageDto
import io.socket.client.IO
import io.socket.client.Socket
import io.socket.emitter.Emitter
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Thin wrapper around the Socket.IO client. The server authenticates with the JWT passed
 * in the handshake `auth` payload (see docs/SOCKET_EVENTS.md).
 *
 * The backend's socket handlers are currently known-broken at runtime, so every call is
 * defensive: connection failures are surfaced as events and the UI keeps working through
 * polling/refresh instead of assuming a live channel.
 */
@Singleton
class RealtimeClient @Inject constructor(
    private val config: EnvironmentConfig,
    private val json: Json
) {
    private var socket: Socket? = null
    private var currentToken: String? = null

    private val _events = MutableSharedFlow<RealtimeEvent>(extraBufferCapacity = 128)
    val events: SharedFlow<RealtimeEvent> = _events.asSharedFlow()

    private val _connected = MutableStateFlow(false)
    val connected: StateFlow<Boolean> = _connected.asStateFlow()

    @Synchronized
    fun connect(token: String) {
        if (socket?.connected() == true && token == currentToken) return
        disconnect()
        currentToken = token
        runCatching {
            val options = IO.Options().apply {
                auth = mapOf("token" to token)
                reconnection = true
                forceNew = true
            }
            val newSocket = IO.socket(config.socketUrl, options)
            registerListeners(newSocket)
            socket = newSocket
            newSocket.connect()
        }.onFailure { error ->
            emit(RealtimeEvent.ConnectionState(false, error.message))
        }
    }

    @Synchronized
    fun disconnect() {
        runCatching {
            socket?.off()
            socket?.disconnect()
            socket?.close()
        }
        socket = null
        currentToken = null
        _connected.value = false
    }

    fun joinConversation(conversationId: Long) {
        socket?.emit(EVENT_JOIN, JSONObject().put("conversation_id", conversationId))
    }

    fun leaveConversation(conversationId: Long) {
        socket?.emit(EVENT_LEAVE, JSONObject().put("conversation_id", conversationId))
    }

    fun sendTyping(conversationId: Long, started: Boolean) {
        socket?.emit(if (started) EVENT_TYPING_START else EVENT_TYPING_STOP, JSONObject().put("conversation_id", conversationId))
    }

    private fun registerListeners(socket: Socket) {
        socket.on(Socket.EVENT_CONNECT) {
            _connected.value = true
            emit(RealtimeEvent.ConnectionState(true))
        }
        socket.on(Socket.EVENT_CONNECT_ERROR, Emitter.Listener { args ->
            _connected.value = false
            emit(RealtimeEvent.ConnectionState(false, args.firstOrNull()?.toString()))
        })
        socket.on(Socket.EVENT_DISCONNECT, Emitter.Listener { args ->
            _connected.value = false
            emit(RealtimeEvent.ConnectionState(false, args.firstOrNull()?.toString()))
        })
        socket.on(EVENT_MESSAGE_NEW, Emitter.Listener { args -> parseMessageNew(args.firstOrNull()) })
        socket.on(EVENT_MESSAGE_STATUS, Emitter.Listener { args -> parseMessageStatus(args.firstOrNull()) })
        socket.on(EVENT_CONVERSATION_UPDATED, Emitter.Listener { args ->
            val payload = args.firstOrNull()?.toJsonObject() ?: return@Listener
            emit(RealtimeEvent.ConversationUpdated(payload.conversationId()))
        })
        socket.on(EVENT_CONVERSATION_READ, Emitter.Listener { args ->
            val payload = args.firstOrNull()?.toJsonObject() ?: return@Listener
            emit(RealtimeEvent.ConversationRead(payload.conversationId()))
        })
    }

    private fun parseMessageNew(raw: Any?) {
        val payload = raw.toJsonObject() ?: return
        val nested = payload["data"]?.asJsonObjectOrNull()
        val messageElement = payload["message"] ?: nested?.get("message")
        val message = messageElement?.let {
            runCatching { json.decodeFromJsonElement<MessageDto>(it) }.getOrNull()
        }
        val conversationId = payload.conversationId() ?: nested?.conversationId()
        emit(RealtimeEvent.MessageNew(conversationId, message))
    }

    private fun parseMessageStatus(raw: Any?) {
        val payload = raw.toJsonObject() ?: return
        val nested = payload["data"]?.asJsonObjectOrNull()
        val source = nested ?: payload
        emit(
            RealtimeEvent.MessageStatus(
                conversationId = payload.conversationId() ?: nested?.conversationId(),
                messageId = source.stringOrNull("whatsapp_message_id") ?: source.stringOrNull("message_id"),
                status = source.stringOrNull("status") ?: source.stringOrNull("delivery_status")
            )
        )
    }

    private fun emit(event: RealtimeEvent) {
        _events.tryEmit(event)
    }

    private fun Any?.toJsonObject(): JsonObject? = runCatching {
        when (this) {
            null -> null
            is JsonObject -> this
            is JSONObject -> json.parseToJsonElement(toString()).jsonObject
            is Map<*, *> -> json.parseToJsonElement(JSONObject(this).toString()).jsonObject
            else -> json.parseToJsonElement(toString()).jsonObject
        }
    }.getOrNull()

    private fun JsonObject.conversationId(): Long? {
        val direct = stringOrNull("conversation_id")?.toLongOrNull()
        if (direct != null) return direct
        val nested = this["data"]?.asJsonObjectOrNull()
        return nested?.stringOrNull("conversation_id")?.toLongOrNull()
            ?: nested?.stringOrNull("id")?.toLongOrNull()
            ?: stringOrNull("id")?.toLongOrNull()
    }

    private fun JsonObject.stringOrNull(key: String): String? =
        this[key]?.let { runCatching { it.jsonPrimitive.contentOrNull }.getOrNull() }

    private fun kotlinx.serialization.json.JsonElement.asJsonObjectOrNull(): JsonObject? =
        runCatching { jsonObject }.getOrNull()

    private companion object {
        const val EVENT_JOIN = "join_conversation"
        const val EVENT_LEAVE = "leave_conversation"
        const val EVENT_TYPING_START = "typing.started"
        const val EVENT_TYPING_STOP = "typing.stopped"
        const val EVENT_MESSAGE_NEW = "message.new"
        const val EVENT_MESSAGE_STATUS = "message.status"
        const val EVENT_CONVERSATION_UPDATED = "conversation.updated"
        const val EVENT_CONVERSATION_READ = "conversation.read"
    }
}
