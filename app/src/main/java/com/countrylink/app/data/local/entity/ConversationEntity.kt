package com.countrylink.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "conversations")
data class ConversationEntity(
    @PrimaryKey val id: Long,
    val phone: String,
    val customerName: String?,
    val lastMessage: String?,
    val lastMessageAt: Long?,
    val unreadCount: Int,
    val aiEnabled: Boolean,
    val humanTakeover: Boolean,
    val updatedAt: Long?
)
