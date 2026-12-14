package com.countrylink.app.core.logging

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class ClientLogRedactorTest {

    @Test
    fun `masks bearer tokens`() {
        val out = ClientLogRedactor.redact("call failed, header Authorization: Bearer abc.def.ghi")
        assertFalse(out.contains("abc.def.ghi"))
        assertFalse(out.contains("Bearer abc"))
    }

    @Test
    fun `masks a raw jwt`() {
        val out = ClientLogRedactor.redact("token eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIxIn0.signature123 sent")
        assertFalse(out.contains("eyJhbGciOiJIUzI1NiJ9"))
        assertEquals("token [redacted] sent", out)
    }

    @Test
    fun `masks passwords and otps`() {
        val out = ClientLogRedactor.redact("login password=hunter2 otp=123456 done")
        assertFalse(out.contains("hunter2"))
        assertFalse(out.contains("123456"))
        assertEquals("login password=[redacted] otp=[redacted] done", out)
    }

    @Test
    fun `keeps ordinary text unchanged`() {
        val text = "request failed: 500 from messages, conversation 42"
        assertEquals(text, ClientLogRedactor.redact(text))
    }

    @Test
    fun `does not blow up on empty text`() {
        assertEquals("", ClientLogRedactor.redact(""))
    }
}
