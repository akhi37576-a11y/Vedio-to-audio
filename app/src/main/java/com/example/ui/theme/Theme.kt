package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val BentoLightColorScheme = lightColorScheme(
    primary = BentoHeaderPurple,
    onPrimary = Color.White,
    secondary = BentoContainerMedium,
    onSecondary = BentoTextPrimary,
    tertiary = BentoContainerLight,
    onTertiary = BentoTextPrimary,
    background = BentoBg,
    onBackground = BentoTextPrimary,
    surface = BentoContainerTonal,
    onSurface = BentoTextPrimary,
    error = ErrorRed,
    onError = Color.White
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = false, // Set to false to default to elegant light Bento vibe
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = BentoLightColorScheme,
        typography = Typography,
        content = content
    )
}
