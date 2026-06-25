package com.example.aicontactassistant.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary           = PurplePrimary,
    onPrimary         = TextPrimary,
    primaryContainer  = PurpleDark,
    onPrimaryContainer= TextPrimary,
    secondary         = CyanAccent,
    onSecondary       = NavyDeep,
    secondaryContainer= Color(0xFF0E4F5E),
    onSecondaryContainer = CyanLight,
    tertiary          = PurpleLight,
    onTertiary        = NavyDeep,
    background        = NavyDeep,
    onBackground      = TextPrimary,
    surface           = NavySurface,
    onSurface         = TextPrimary,
    surfaceVariant    = NavyElevated,
    onSurfaceVariant  = TextSecondary,
    surfaceContainer  = NavyCard,
    outline           = TextMuted,
    outlineVariant    = Divider,
    error             = ErrorRed,
    onError           = TextPrimary,
    scrim             = Color(0xCC000000),
)

@Composable
fun AIContactAssistantTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography  = AITypography,
        content     = content
    )
}
