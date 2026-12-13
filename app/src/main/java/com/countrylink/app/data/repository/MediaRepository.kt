package com.countrylink.app.data.repository

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.countrylink.app.core.common.ApiResult
import com.countrylink.app.core.common.AppError
import com.countrylink.app.core.network.CountryLinkApi
import com.countrylink.app.core.network.MediaUploadResponse
import com.countrylink.app.core.repository.BaseRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MediaRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val api: CountryLinkApi,
    json: Json
) : BaseRepository(json) {

    suspend fun upload(uri: Uri): ApiResult<MediaUploadResponse> {
        val resolver = context.contentResolver
        val mimeType = resolver.getType(uri) ?: "application/octet-stream"
        if (mimeType !in ALLOWED_MIME_TYPES) {
            return ApiResult.Error(AppError.Api("UNSUPPORTED_MEDIA", "This file type is not supported."))
        }
        val bytes = runCatching { resolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
            ?: return ApiResult.Error(AppError.Api("READ_FAILED", "Could not read the selected file."))
        if (bytes.size > MAX_FILE_SIZE) {
            return ApiResult.Error(AppError.Api("FILE_TOO_LARGE", "Files must be 16 MB or smaller."))
        }
        val fileName = displayName(uri) ?: "upload"
        val part = MultipartBody.Part.createFormData(
            "file",
            fileName,
            bytes.toRequestBody(mimeType.toMediaTypeOrNull())
        )
        return apiCall { api.uploadMedia(part) }
    }

    private fun displayName(uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }.getOrNull()

    private companion object {
        const val MAX_FILE_SIZE = 16L * 1024 * 1024
        val ALLOWED_MIME_TYPES = setOf(
            "image/jpeg", "image/png", "image/gif", "image/webp",
            "video/mp4", "video/3gpp",
            "audio/mpeg", "audio/mp3", "audio/wav", "audio/ogg", "audio/aac",
            "application/pdf",
            "application/msword",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "application/vnd.ms-excel",
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            "application/zip", "application/vnd.rar", "application/x-rar-compressed"
        )
    }
}
