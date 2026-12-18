package com.example.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.AccentPreset
import com.example.data.model.FontOption
import com.example.data.model.TextSizeOption

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp)
)

fun accentPrimaryColor(preset: AccentPreset): Color = when (preset) {
    AccentPreset.CALM_TEAL -> CalmTeal
    AccentPreset.FOCUS_INDIGO -> FocusIndigo
    AccentPreset.WARM_AMBER -> WarmAmber
    AccentPreset.MINT -> MintAccent
}

fun accentContainerColor(preset: AccentPreset): Color = when (preset) {
    AccentPreset.CALM_TEAL -> Color(0xFF123030)
    AccentPreset.FOCUS_INDIGO -> Color(0xFF1F2242)
    AccentPreset.WARM_AMBER -> Color(0xFF33240E)
    AccentPreset.MINT -> Color(0xFF102E24)
}

@Composable
fun Revise147Theme(
    amoledBlack: Boolean = false,
    accentPreset: AccentPreset = AccentPreset.CALM_TEAL,
    fontOption: FontOption = FontOption.INTER,
    textSizeOption: TextSizeOption = TextSizeOption.STANDARD,
    warmNightTint: Boolean = false,
    content: @Composable () -> Unit
) {
    val bg = if (amoledBlack) AmoledBg else CharcoalBg
    val surface = if (amoledBlack) Color(0xFF0A0B0E) else SurfaceLevel1
    val surfaceVariant = if (amoledBlack) Color(0xFF12141A) else SurfaceLevel2
    val primary = accentPrimaryColor(accentPreset)
    val primaryContainer = accentContainerColor(accentPreset)

    val scheme = darkColorScheme(
        primary = primary,
        onPrimary = CharcoalBg,
        primaryContainer = primaryContainer,
        onPrimaryContainer = primary,
        secondary = StatusReading,
        onSecondary = CharcoalBg,
        secondaryContainer = Color(0xFF13293A),
        onSecondaryContainer = StatusReading,
        tertiary = WarmAmber,
        onTertiary = CharcoalBg,
        background = bg,
        onBackground = TextPrimary,
        surface = surface,
        onSurface = TextPrimary,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = TextSecondary,
        outline = BorderSubtle,
        outlineVariant = Color(0xFF1E232E),
        error = StatusWeak,
        onError = CharcoalBg
    )

    val typography = buildAppTypography(fontOption, textSizeOption)

    MaterialTheme(
        colorScheme = scheme,
        typography = typography,
        shapes = AppShapes
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            content()
            if (warmNightTint) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(WarmNightTint)
                )
            }
        }
    }
}
