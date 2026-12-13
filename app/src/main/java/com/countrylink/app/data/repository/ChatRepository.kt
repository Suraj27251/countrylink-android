package com.countrylink.app.data.repository

import com.countrylink.app.core.common.ApiResult
import com.countrylink.app.core.network.CountryLinkApi
import com.countrylink.app.core.network.SendMessageRequest
import com.countrylink.app.core.network.SendMessageResponse
import com.countrylink.app.core.network.ToggleAiRequest
import com.countrylink.app.core.network.asBooleanLenient
import com.countrylink.app.core.realtime.RealtimeClient
import com.countrylink.app.core.realtime.RealtimeEvent
import com.countrylink.app.core.repository.BaseRepository
import com.countrylink.app.data.local.ConversationDao
import com.countrylink.app.data.local.MessageDao
import com.countrylink.app.data.mapper.toDomain
import com.countrylink.app.data.mapper.toEntity
import com.countrylink.app.data.model.Conversation
import com.countrylink.app.data.model.ConversationPage
import com.countrylink.app.data.model.Message
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChatRepository @Inject constructor(
    private val api: CountryLinkApi,
    private val conversationDao: ConversationDao,
    private val messageDao: MessageDao,
    private val realtime: RealtimeClient,
    json: Json
) : BaseRepository(json) {

    val realtimeEvents: SharedFlow<RealtimeEvent> = realtime.events

    fun observeCachedConversations(): Flow<List<Conversation>> =
        conversationDao.observeAll().map { rows -> rows.map { it.toDomain() } }

    fun observeCachedConversation(id: Long): Flow<Conversation?> =
        conversationDao.observeById(id).map { it?.toDomain() }

    fun observeCachedMessages(conversationId: Long): Flow<List<Message>> =
        messageDao.observeForConversation(conversationId).map { rows -> rows.map { it.toDomain() } }

    suspend fun loadConversations(
        page: Int,
        limit: Int = 30,
        search: String? = null,
        filter: String = "all"
    ): ApiResult<ConversationPage> = apiCall {
        api.conversations(page = page, limit = limit, search = search?.takeIf { it.isNotBlank() }, filter = filter)
    }.also { result ->
        if (result is ApiResult.Success) {
            val pageData = result.data
            conversationDao.upsertAll(pageData.items.map { it.toDomain().toEntity() })
        }
    }.map { pageData ->
        ConversationPage(
            items = pageData.items.map { it.toDomain() },
            page = pageData.pagination.page,
            pages = pageData.pagination.pages,
            total = pageData.pagination.total
        )
    }

    suspend fun loadConversation(id: Long): ApiResult<Conversation> =
        apiCall { api.conversation(id) }
            .also { result ->
                if (result is ApiResult.Success) conversationDao.upsert(result.data.toDomain().toEntity())
            }
            .map { it.toDomain() }

    suspend fun loadMessages(conversationId: Long, page: Int = 1, limit: Int = 50): ApiResult<List<Message>> =
        apiCall { api.messages(conversationId = conversationId, page = page, limit = limit) }
            .also { result ->
                if (result is ApiResult.Success) {
                    messageDao.upsertAll(result.data.items.map { it.toDomain(conversationId).toEntity() })
                }
            }
            .map { response -> response.items.map { it.toDomain(conversationId) }.sortedBy { it.createdAt } }

    suspend fun markRead(conversationId: Long): ApiResult<Unit> = try {
        action { api.markConversationRead(conversationId) }
        conversationDao.clearUnread(conversationId)
        ApiResult.Success(Unit)
    } catch (throwable: Throwable) {
        ApiResult.Error(throwable)
    }

    suspend fun toggleAi(conversationId: Long, humanTakeover: Boolean): ApiResult<Boolean> =
        apiCall { api.toggleAi(conversationId, ToggleAiRequest(humanTakeover)) }
            .map { response ->
                response.humanTakeover.asBooleanLenient() ?: humanTakeover
            }

    suspend fun sendText(conversationId: Long, text: String): ApiResult<SendMessageResponse> =
        apiCall { api.sendMessage(SendMessageRequest(conversationId = conversationId, type = "text", text = text)) }

    suspend fun sendMedia(
        conversationId: Long,
        whatsappMediaId: String,
        mediaUrl: String,
        type: String,
        caption: String? = null
    ): ApiResult<SendMessageResponse> = apiCall {
        api.sendMessage(
            SendMessageRequest(
                conversationId = conversationId,
                type = type,
                text = caption,
                mediaUrl = mediaUrl,
                mediaId = whatsappMediaId
            )
        )
    }

    fun joinConversation(conversationId: Long) = realtime.joinConversation(conversationId)

    fun leaveConversation(conversationId: Long) = realtime.leaveConversation(conversationId)

    fun sendTyping(conversationId: Long, started: Boolean) = realtime.sendTyping(conversationId, started)

    val connected: kotlinx.coroutines.flow.StateFlow<Boolean> = realtime.connected

    private fun <T, R> ApiResult<T>.map(transform: (T) -> R): ApiResult<R> = when (this) {
        is ApiResult.Success -> ApiResult.Success(transform(data))
        is ApiResult.Error -> this
    }
}
