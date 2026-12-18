package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.FontOption
import com.example.data.model.TextSizeOption

val InterFontFamily = FontFamily(
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold),
    Font(R.font.inter, FontWeight.Bold)
)

fun resolveFontFamily(option: FontOption): FontFamily = when (option) {
    FontOption.SYSTEM -> FontFamily.SansSerif
    FontOption.INTER -> InterFontFamily
    FontOption.SERIF -> FontFamily.Serif
}

fun resolveTextScale(option: TextSizeOption): Float = when (option) {
    TextSizeOption.COMPACT -> 0.92f
    TextSizeOption.STANDARD -> 1.0f
    TextSizeOption.LARGE -> 1.12f
}

fun buildAppTypography(fontOption: FontOption, sizeOption: TextSizeOption): Typography {
    val family = resolveFontFamily(fontOption)
    val scale = resolveTextScale(sizeOption)
    fun spScaled(base: Float) = (base * scale).sp

    return Typography(
        headlineMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            fontSize = spScaled(24f),
            lineHeight = spScaled(30f),
            letterSpacing = (-0.2).sp
        ),
        titleLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            fontSize = spScaled(20f),
            lineHeight = spScaled(26f)
        ),
        titleMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            fontSize = spScaled(16f),
            lineHeight = spScaled(22f)
        ),
        titleSmall = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Medium,
            fontSize = spScaled(14f),
            lineHeight = spScaled(20f)
        ),
        bodyLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Normal,
            fontSize = spScaled(15f),
            lineHeight = spScaled(22f)
        ),
        bodyMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Normal,
            fontSize = spScaled(13.5f),
            lineHeight = spScaled(19f)
        ),
        bodySmall = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Normal,
            fontSize = spScaled(12f),
            lineHeight = spScaled(16f)
        ),
        labelLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            fontSize = spScaled(13f),
            lineHeight = spScaled(18f),
            fontFeatureSettings = "tnum"
        ),
        labelMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Medium,
            fontSize = spScaled(11.5f),
            lineHeight = spScaled(16f),
            fontFeatureSettings = "tnum"
        ),
        labelSmall = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Medium,
            fontSize = spScaled(10.5f),
            lineHeight = spScaled(14f),
            fontFeatureSettings = "tnum"
        )
    )
}

fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")
