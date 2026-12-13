package com.countrylink.app.data.model

data class User(
    val id: Long,
    val name: String,
    val mobile: String?,
    val email: String?,
    val role: String?
)

enum class SenderType {
    CUSTOMER, AI, HUMAN, UNKNOWN;

    companion object {
        fun fromRaw(raw: String?): SenderType = when (raw?.lowercase()) {
            "customer", "user" -> CUSTOMER
            "ai", "bot" -> AI
            "human", "agent", "staff" -> HUMAN
            else -> UNKNOWN
        }
    }
}

data class Conversation(
    val id: Long,
    val phone: String,
    val customerName: String?,
    val lastMessage: String?,
    val lastMessageAt: Long?,
    val unreadCount: Int,
    val aiEnabled: Boolean,
    val humanTakeover: Boolean,
    val updatedAt: Long?
) {
    val displayName: String
        get() = customerName?.takeIf { it.isNotBlank() } ?: phone
}

data class ConversationPage(
    val items: List<Conversation>,
    val page: Int,
    val pages: Int,
    val total: Int
)

data class Message(
    val id: Long,
    val conversationId: Long,
    val whatsappMessageId: String?,
    val senderType: SenderType,
    val phone: String?,
    val text: String,
    val messageType: String,
    val mediaUrl: String?,
    val status: String?,
    val createdAt: Long,
    val pending: Boolean = false
)
