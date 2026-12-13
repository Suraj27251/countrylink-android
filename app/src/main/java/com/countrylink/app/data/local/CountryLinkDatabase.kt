package com.countrylink.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.countrylink.app.data.local.entity.ConversationEntity
import com.countrylink.app.data.local.entity.MessageEntity

@Database(
    entities = [ConversationEntity::class, MessageEntity::class],
    version = 1,
    exportSchema = false
)
abstract class CountryLinkDatabase : RoomDatabase() {
    abstract fun conversationDao(): ConversationDao
    abstract fun messageDao(): MessageDao
}
