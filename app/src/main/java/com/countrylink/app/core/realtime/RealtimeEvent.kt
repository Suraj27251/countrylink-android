package com.countrylink.app.core.realtime

import com.countrylink.app.core.network.MessageDto

sealed interface RealtimeEvent {
    data class ConnectionState(val connected: Boolean, val detail: String? = null) : RealtimeEvent
    data class ConversationUpdated(val conversationId: Long?) : RealtimeEvent
    data class MessageNew(val conversationId: Long?, val message: MessageDto?) : RealtimeEvent
    data class MessageStatus(
        val conversationId: Long?,
        val messageId: String?,
        val status: String?
    ) : RealtimeEvent

    data class ConversationRead(val conversationId: Long?) : RealtimeEvent
}
