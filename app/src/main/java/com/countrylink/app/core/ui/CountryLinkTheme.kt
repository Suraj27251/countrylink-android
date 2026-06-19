package com.countrylink.app.core.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val CountryLinkColors = lightColorScheme(
    primary = Color(0xFF1D4ED8),
    secondary = Color(0xFF0F766E),
    error = Color(0xFFB91C1C)
)

@Composable
fun CountryLinkTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = CountryLinkColors, content = content)
}
