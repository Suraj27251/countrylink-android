package com.countrylink.app.core.di

import android.content.Context
import androidx.room.Room
import androidx.work.WorkManager
import com.countrylink.app.data.local.ConversationDao
import com.countrylink.app.data.local.CountryLinkDatabase
import com.countrylink.app.data.local.MessageDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): CountryLinkDatabase = Room.databaseBuilder(
        context,
        CountryLinkDatabase::class.java,
        "countrylink.db"
    ).fallbackToDestructiveMigration().build()

    @Provides
    fun provideConversationDao(database: CountryLinkDatabase): ConversationDao = database.conversationDao()

    @Provides
    fun provideMessageDao(database: CountryLinkDatabase): MessageDao = database.messageDao()

    @Provides
    @Singleton
    fun provideWorkManager(@ApplicationContext context: Context): WorkManager = WorkManager.getInstance(context)
}
