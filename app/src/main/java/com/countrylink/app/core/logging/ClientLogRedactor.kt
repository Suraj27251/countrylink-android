package com.countrylink.app.core.logging

/**
 * Removes secrets from log text before it leaves the device.
 *
 * Rule: passwords, tokens and OTPs never go to the server log file. Log text is
 * still useful, so only the secret value is replaced.
 */
object ClientLogRedactor {
    private const val MASK = "[redacted]"

    private val jwt = Regex("eyJ[A-Za-z0-9_-]{5,}\\.[A-Za-z0-9_-]{5,}\\.[A-Za-z0-9_-]{5,}")

    private val rules = listOf(
        Regex("(?i)(bearer)\\s+\\S+") to "$1 $MASK",
        Regex("(?i)((?:access_token|refresh_token|id_token|api_key|authorization)\\s*[=:]\\s*)[^\\s,;&]+") to "$1$MASK",
        Regex("(?i)(password\\s*[=:]\\s*)[^\\s,;&]+") to "$1$MASK",
        Regex("(?i)(otp\\s*[=:]\\s*)\\d{3,8}") to "$1$MASK"
    )

    fun redact(text: String): String {
        if (text.isEmpty()) return text
        var output = jwt.replace(text, MASK)
        rules.forEach { (pattern, replacement) -> output = pattern.replace(output, replacement) }
        return output
    }
}
