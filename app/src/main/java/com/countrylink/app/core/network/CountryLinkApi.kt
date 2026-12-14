package com.countrylink.app.core.network

import kotlinx.serialization.json.JsonObject
import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

/** Retrofit contract for the CountryLink API v1 (see docs/API_CONTRACT.md). */
interface CountryLinkApi {
    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): ApiEnvelope<LoginResponse>

    @GET("auth/me")
    suspend fun me(): ApiEnvelope<UserDto>

    @POST("auth/logout")
    suspend fun logout(@Body request: LogoutRequest): ApiEnvelope<JsonObject>

    @POST("auth/refresh")
    suspend fun refresh(@Body request: RefreshTokenRequest): ApiEnvelope<TokenPair>

    @GET("chat/conversations")
    suspend fun conversations(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 30,
        @Query("search") search: String? = null,
        @Query("sort") sort: String = "updated_at",
        @Query("filter") filter: String = "all"
    ): ApiEnvelope<ConversationListResponse>

    @GET("chat/conversations/{id}")
    suspend fun conversation(@Path("id") id: Long): ApiEnvelope<ConversationDto>

    @POST("chat/conversations/{id}/read")
    suspend fun markConversationRead(@Path("id") id: Long): ApiEnvelope<JsonObject>

    @POST("chat/conversations/{id}/toggle-ai")
    suspend fun toggleAi(
        @Path("id") id: Long,
        @Body request: ToggleAiRequest
    ): ApiEnvelope<ToggleAiResponse>

    @GET("chat/unread")
    suspend fun unreadCount(): ApiEnvelope<UnreadResponse>

    @GET("messages")
    suspend fun messages(
        @Query("conversation_id") conversationId: Long,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 50
    ): ApiEnvelope<MessageListResponse>

    @POST("messages")
    suspend fun sendMessage(@Body request: SendMessageRequest): ApiEnvelope<SendMessageResponse>

    @GET("messages/status/{messageId}")
    suspend fun messageStatus(@Path("messageId") messageId: String): ApiEnvelope<MessageStatusResponse>

    @Multipart
    @POST("media/upload")
    suspend fun uploadMedia(@Part file: MultipartBody.Part): ApiEnvelope<MediaUploadResponse>

    @POST("devices/register")
    suspend fun registerDevice(@Body request: DeviceRegisterRequest): ApiEnvelope<DeviceRegisterResponse>

    /**
     * Client log ingest. Returns the raw response so a missing endpoint (404) or a
     * server error is a plain value instead of an exception; the body is ignored.
     */
    @POST("logs/client")
    suspend fun uploadClientLog(@Body request: ClientLogRequest): Response<Unit>
}
