package com.countrylink.app.data.mapper

import com.countrylink.app.core.network.ConversationDto
import com.countrylink.app.core.network.MessageDto
import com.countrylink.app.core.network.UserDto
import com.countrylink.app.core.network.asBooleanLenient
import com.countrylink.app.core.time.TimeParser
import com.countrylink.app.data.local.entity.ConversationEntity
import com.countrylink.app.data.local.entity.MessageEntity
import com.countrylink.app.data.model.Conversation
import com.countrylink.app.data.model.Message
import com.countrylink.app.data.model.SenderType
import com.countrylink.app.data.model.User

fun UserDto.toDomain(): User = User(
    id = userId ?: id,
    name = name?.takeIf { it.isNotBlank() } ?: mobile ?: email ?: "Staff",
    mobile = mobile,
    email = email,
    role = role
)

fun ConversationDto.toDomain(): Conversation = Conversation(
    id = id,
    phone = phone,
    customerName = customerName,
    lastMessage = lastMessage,
    lastMessageAt = TimeParser.parseToEpochMillis(lastMessageAt),
    unreadCount = unreadCount.coerceAtLeast(0),
    aiEnabled = aiEnabled.asBooleanLenient() ?: false,
    humanTakeover = humanTakeover.asBooleanLenient() ?: false,
    updatedAt = TimeParser.parseToEpochMillis(updatedAt)
)

fun MessageDto.toDomain(conversationId: Long): Message {
    val text = messageText ?: textAlt ?: ""
    return Message(
        id = stableId(conversationId, text),
        conversationId = conversationId,
        whatsappMessageId = whatsappMessageId,
        senderType = SenderType.fromRaw(senderType),
        phone = phone,
        text = text,
        messageType = messageType,
        mediaUrl = mediaUrl,
        status = status,
        createdAt = TimeParser.parseToEpochMillis(createdAt) ?: 0L
    )
}

/**
 * Room keys messages by a Long, but a row may arrive without an id (or with a string one).
 * Fall back to a value derived from the WhatsApp id, or from the content, so one odd row
 * cannot make the whole page fail to decode or collide with other rows.
 */
private fun MessageDto.stableId(conversationId: Long, text: String): Long {
    id?.let { return it }
    val seed = whatsappMessageId ?: messageIdAlt ?: "$conversationId|$createdAt|$text"
    return seed.hashCode().toLong() and 0x7FFFFFFFL
}

fun Conversation.toEntity(): ConversationEntity = ConversationEntity(
    id = id,
    phone = phone,
    customerName = customerName,
    lastMessage = lastMessage,
    lastMessageAt = lastMessageAt,
    unreadCount = unreadCount,
    aiEnabled = aiEnabled,
    humanTakeover = humanTakeover,
    updatedAt = updatedAt
)

fun ConversationEntity.toDomain(): Conversation = Conversation(
    id = id,
    phone = phone,
    customerName = customerName,
    lastMessage = lastMessage,
    lastMessageAt = lastMessageAt,
    unreadCount = unreadCount,
    aiEnabled = aiEnabled,
    humanTakeover = humanTakeover,
    updatedAt = updatedAt
)

fun Message.toEntity(): MessageEntity = MessageEntity(
    id = id,
    conversationId = conversationId,
    whatsappMessageId = whatsappMessageId,
    senderType = senderType.name,
    phone = phone,
    text = text,
    messageType = messageType,
    mediaUrl = mediaUrl,
    status = status,
    createdAt = createdAt,
    pending = pending
)

fun MessageEntity.toDomain(): Message = Message(
    id = id,
    conversationId = conversationId,
    whatsappMessageId = whatsappMessageId,
    senderType = runCatching { SenderType.valueOf(senderType) }.getOrDefault(SenderType.UNKNOWN),
    phone = phone,
    text = text,
    messageType = messageType,
    mediaUrl = mediaUrl,
    status = status,
    createdAt = createdAt,
    pending = pending
)
