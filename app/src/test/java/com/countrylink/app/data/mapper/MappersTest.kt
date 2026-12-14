package com.countrylink.app.data.mapper

import com.countrylink.app.core.network.ConversationDto
import com.countrylink.app.core.network.MessageDto
import com.countrylink.app.core.network.UserDto
import com.countrylink.app.data.model.SenderType
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class MappersTest {

    private val expected = Instant.parse("2026-12-13T10:00:00Z").toEpochMilli()

    @Test
    fun `conversation maps tinyint flags and flask datetime`() {
        val dto = ConversationDto(
            id = 7,
            phone = "+919999999999",
            customerName = "Asha",
            lastMessage = "Hi",
            lastMessageAt = "Sun, 13 Dec 2026 10:00:00 GMT",
            unreadCount = 2,
            aiEnabled = JsonPrimitive(1),
            humanTakeover = JsonPrimitive(0),
            updatedAt = "2026-12-13 10:00:00"
        )

        val domain = dto.toDomain()
        assertEquals(7L, domain.id)
        assertEquals("Asha", domain.displayName)
        assertTrue(domain.aiEnabled)
        assertFalse(domain.humanTakeover)
        assertEquals(expected, domain.lastMessageAt)
        assertEquals(expected, domain.updatedAt)
    }

    @Test
    fun `conversation display name falls back to phone`() {
        val dto = ConversationDto(id = 1, phone = "+911234567890", customerName = "   ")
        assertEquals("+911234567890", dto.toDomain().displayName)
    }

    @Test
    fun `message prefers message_text then aliased text`() {
        val primary = MessageDto(id = 1, messageText = "hello", textAlt = "ignored", createdAt = "2026-12-13 10:00:00")
        val aliased = MessageDto(id = 2, messageText = null, textAlt = "from before branch", createdAt = "2026-12-13 10:00:00")

        assertEquals("hello", primary.toDomain(conversationId = 5).text)
        assertEquals("from before branch", aliased.toDomain(conversationId = 5).text)
    }

    @Test
    fun `message without a row id still maps with a stable key`() {
        val dto = MessageDto(
            whatsappMessageId = "wamid.HBgM",
            messageText = "hi",
            createdAt = "2026-12-13 10:00:00"
        )
        val first = dto.toDomain(conversationId = 9)
        val second = dto.toDomain(conversationId = 9)

        assertTrue(first.id > 0)
        assertEquals(first.id, second.id)
        assertEquals("hi", first.text)
    }

    @Test
    fun `message sender types map to domain`() {
        assertEquals(SenderType.CUSTOMER, MessageDto(id = 1, senderType = "customer").toDomain(1).senderType)
        assertEquals(SenderType.AI, MessageDto(id = 2, senderType = "ai").toDomain(1).senderType)
        assertEquals(SenderType.HUMAN, MessageDto(id = 3, senderType = "human").toDomain(1).senderType)
        assertEquals(SenderType.UNKNOWN, MessageDto(id = 4, senderType = "system").toDomain(1).senderType)
    }

    @Test
    fun `user falls back to mobile then email`() {
        val byMobile = UserDto(id = 10, userId = 42, mobile = "+91911", name = null, email = null)
        val byEmail = UserDto(id = 11, mobile = null, name = null, email = "staff@example.com")

        assertEquals(42L, byMobile.toDomain().id)
        assertEquals("+91911", byMobile.toDomain().name)
        assertEquals("staff@example.com", byEmail.toDomain().name)
    }
}
