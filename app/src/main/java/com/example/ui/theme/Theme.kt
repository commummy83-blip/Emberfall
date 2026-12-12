package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val EmberfallColorScheme = darkColorScheme(
    primary = EmberGold,
    onPrimary = VoidDark,
    primaryContainer = EmberGoldDark,
    onPrimaryContainer = ParchmentLight,
    secondary = CrimsonLight,
    onSecondary = Color.White,
    secondaryContainer = CrimsonBlood,
    onSecondaryContainer = ParchmentLight,
    tertiary = StaminaGreen,
    onTertiary = VoidDark,
    background = VoidDark,
    onBackground = ParchmentLight,
    surface = CharcoalSurface,
    onSurface = ParchmentLight,
    surfaceVariant = SlateBorder,
    onSurfaceVariant = MistSilver,
    outline = SlateBorder
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = EmberfallColorScheme,
        typography = Typography,
        content = content
    )
}
