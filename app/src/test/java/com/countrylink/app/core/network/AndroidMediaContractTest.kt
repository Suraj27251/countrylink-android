package com.countrylink.app.core.network

import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AndroidMediaContractTest {
    @Test
    fun sendMediaRequestKeepsMetaIdSeparateFromLocalMediaUrl() {
        val request = SendMessageRequest(
            conversationId = 45L,
            type = "image",
            mediaUrl = "uploads/whatsapp/local-image.jpg",
            mediaId = "META_MEDIA_ID_123"
        )

        val json = Json.encodeToString(SendMessageRequest.serializer(), request)

        assertTrue(json.contains("\"media_id\":\"META_MEDIA_ID_123\""))
        assertTrue(json.contains("\"media_url\":\"uploads/whatsapp/local-image.jpg\""))
        assertEquals(45L, request.conversationId)
    }

    @Test
    fun uploadResponseAcceptsSeparateWhatsappMediaId() {
        val response = Json.decodeFromString(
            MediaUploadResponse.serializer(),
            """{"media_id":"local-file.jpg","media_url":"uploads/whatsapp/local-file.jpg","whatsapp_media_id":"META_ID","mime_type":"image/jpeg"}"""
        )
        assertEquals("local-file.jpg", response.mediaId)
        assertEquals("META_ID", response.whatsappMediaId)
    }
}
