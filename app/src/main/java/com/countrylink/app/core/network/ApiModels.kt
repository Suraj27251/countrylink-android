package com.countrylink.app.core.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class LoginRequest(
    val username: String,
    val password: String,
    @SerialName("device_id") val deviceId: String,
    val platform: String = "android",
    val remember: Boolean = false
)

@Serializable
data class UserDto(
    val id: Long,
    @SerialName("user_id") val userId: Long? = null,
    val mobile: String? = null,
    val name: String? = null,
    val email: String? = null,
    val role: String? = null
)

@Serializable
data class LoginResponse(
    @SerialName("access_token") val accessToken: String,
    @SerialName("refresh_token") val refreshToken: String,
    @SerialName("token_type") val tokenType: String = "Bearer",
    @SerialName("expires_in") val expiresIn: Long? = null,
    val user: UserDto
)

@Serializable
data class LogoutRequest(@SerialName("refresh_token") val refreshToken: String? = null)

@Serializable
data class PaginationDto(
    val page: Int = 1,
    val limit: Int = 20,
    val total: Int = 0,
    val pages: Int = 1
)

@Serializable
data class ConversationListResponse(
    val items: List<ConversationDto> = emptyList(),
    val pagination: PaginationDto = PaginationDto()
)

@Serializable
data class ConversationDto(
    val id: Long,
    val phone: String,
    @SerialName("customer_name") val customerName: String? = null,
    @SerialName("last_message") val lastMessage: String? = null,
    @SerialName("last_message_at") val lastMessageAt: String? = null,
    @SerialName("unread_count") val unreadCount: Int = 0,
    @SerialName("ai_enabled") val aiEnabled: JsonElement? = null,
    @SerialName("human_takeover") val humanTakeover: JsonElement? = null,
    @SerialName("updated_at") val updatedAt: String? = null
)

@Serializable
data class MessageListResponse(
    val items: List<MessageDto> = emptyList(),
    @SerialName("conversation_id") val conversationId: Long
)

@Serializable
data class MessageDto(
    // Some backend branches omit the row id or expose it as message_id, so it is optional.
    val id: Long? = null,
    @SerialName("message_id") val messageIdAlt: String? = null,
    @SerialName("whatsapp_message_id") val whatsappMessageId: String? = null,
    @SerialName("sender_type") val senderType: String = "customer",
    val phone: String? = null,
    @SerialName("message_text") val messageText: String? = null,
    @SerialName("text") val textAlt: String? = null,
    @SerialName("message_type") val messageType: String = "text",
    @SerialName("media_url") val mediaUrl: String? = null,
    @SerialName("contact_payload") val contactPayload: JsonElement? = null,
    val latitude: JsonElement? = null,
    val longitude: JsonElement? = null,
    val status: String? = null,
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class SendMessageRequest(
    @SerialName("conversation_id") val conversationId: Long,
    val type: String = "text",
    val text: String? = null,
    @SerialName("media_url") val mediaUrl: String? = null,
    @SerialName("media_id") val mediaId: String? = null
)

@Serializable
data class SendMessageResponse(
    @SerialName("message_id") val messageId: String? = null,
    @SerialName("conversation_id") val conversationId: Long,
    val type: String = "text",
    val text: String? = null,
    val status: String? = null
)

@Serializable
data class MessageStatusResponse(
    @SerialName("message_id") val messageId: String,
    val status: String? = null,
    @SerialName("delivery_status") val deliveryStatus: String? = null,
    @SerialName("error_reason") val errorReason: String? = null
)

@Serializable
data class ToggleAiRequest(@SerialName("human_takeover") val humanTakeover: Boolean)

@Serializable
data class ToggleAiResponse(
    @SerialName("conversation_id") val conversationId: Long,
    @SerialName("human_takeover") val humanTakeover: JsonElement? = null,
    @SerialName("ai_enabled") val aiEnabled: JsonElement? = null
)

@Serializable
data class UnreadResponse(@SerialName("unread_count") val unreadCount: Int = 0)

@Serializable
data class MediaUploadResponse(
    @SerialName("media_id") val mediaId: String,
    @SerialName("media_url") val mediaUrl: String,
    @SerialName("whatsapp_media_id") val whatsappMediaId: String? = null,
    @SerialName("mime_type") val mimeType: String? = null,
    val size: Long? = null,
    val filename: String? = null,
    val type: String? = null
)

@Serializable
data class DeviceRegisterRequest(
    @SerialName("device_id") val deviceId: String,
    val platform: String = "android",
    @SerialName("push_token") val pushToken: String,
    @SerialName("app_version") val appVersion: String? = null,
    @SerialName("device_model") val deviceModel: String? = null,
    @SerialName("os_version") val osVersion: String? = null,
    @SerialName("remember_device") val rememberDevice: Boolean = false
)

@Serializable
data class DeviceRegisterResponse(
    @SerialName("device_id") val deviceId: String,
    val platform: String,
    @SerialName("registered_at") val registeredAt: String? = null
)

@Serializable
data class ClientLogRequest(
    val level: String,
    val tag: String,
    val message: String,
    val device: String? = null
)

@Serializable
data class TokenPair(
    @SerialName("access_token") val accessToken: String,
    @SerialName("refresh_token") val refreshToken: String,
    @SerialName("token_type") val tokenType: String? = null,
    @SerialName("expires_in") val expiresIn: Long? = null
)
