package com.countrylink.app.core.network

import com.countrylink.app.core.common.AppError
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ApiEnvelopeParserTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `decodes success envelope with request id and meta`() {
        val raw = """{"success":true,"message":"ok","data":{"unread_count":3},"meta":{"page":1},"error":null,"timestamp":"Sun, 13 Dec 2026 10:00:00 GMT","request_id":"req-1"}"""
        val envelope = json.decodeFromString<ApiEnvelope<JsonObject>>(raw)
        assertTrue(envelope.success)
        assertEquals("req-1", envelope.requestId)
        assertEquals("3", envelope.data?.get("unread_count")?.let { (it as JsonPrimitive).content })
    }

    @Test
    fun `decodes failure envelope where error is a string code`() {
        val raw = """{"success":false,"message":"Invalid credentials","data":null,"error":"AUTH_INVALID","request_id":"req-2"}"""
        val envelope = json.decodeFromString<ApiEnvelope<JsonObject>>(raw)
        assertFalse(envelope.success)
        assertEquals("AUTH_INVALID", envelope.error)
    }

    @Test
    fun `parseErrorBody maps code message and request id`() {
        val raw = """{"success":false,"message":"Invalid credentials","error":"AUTH_INVALID","request_id":"req-3"}"""
        val error = ApiEnvelopeParser.parseErrorBody(raw, "FALLBACK", json) as AppError.Api
        assertEquals("AUTH_INVALID", error.code)
        assertEquals("Invalid credentials", error.message)
        assertEquals("req-3", error.requestId)
    }

    @Test
    fun `parseErrorBody falls back when body is not json`() {
        val error = ApiEnvelopeParser.parseErrorBody("<html>oops</html>", "FALLBACK", json) as AppError.Api
        assertEquals("FALLBACK", error.code)
        assertEquals("Request failed", error.message)
    }

    @Test
    fun `lenient boolean accepts tinyint and textual flags`() {
        assertEquals(true, JsonPrimitive(1).asBooleanLenient())
        assertEquals(false, JsonPrimitive(0).asBooleanLenient())
        assertEquals(true, JsonPrimitive("true").asBooleanLenient())
        assertEquals(false, JsonPrimitive("false").asBooleanLenient())
        assertEquals(true, JsonPrimitive("yes").asBooleanLenient())
        assertEquals(false, JsonPrimitive("no").asBooleanLenient())
        assertEquals(null, JsonPrimitive("maybe").asBooleanLenient())
        assertEquals(null, (null as kotlinx.serialization.json.JsonElement?).asBooleanLenient())
    }
}
