package com.countrylink.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "messages",
    indices = [Index("conversationId")]
)
data class MessageEntity(
    @PrimaryKey val id: Long,
    val conversationId: Long,
    val whatsappMessageId: String?,
    val senderType: String,
    val phone: String?,
    val text: String,
    val messageType: String,
    val mediaUrl: String?,
    val status: String?,
    val createdAt: Long,
    val pending: Boolean = false
)
