package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val DisplayFontFamily = FontFamily(Font(R.font.space_grotesk, FontWeight.Normal))
val BodyFontFamily = FontFamily(Font(R.font.inter, FontWeight.Normal))
val MonoFontFamily = FontFamily(Font(R.font.jetbrains_mono, FontWeight.Normal))
val ArabicFontFamily = FontFamily(Font(R.font.cairo, FontWeight.Normal))

fun buildStudioTypography(arabicMode: Boolean = false): Typography {
    val display = if (arabicMode) ArabicFontFamily else DisplayFontFamily
    val body = if (arabicMode) ArabicFontFamily else BodyFontFamily
    return Typography(
        headlineLarge = TextStyle(
            fontFamily = display, fontWeight = FontWeight.Bold,
            fontSize = 28.sp, lineHeight = 34.sp, letterSpacing = (-0.5).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = display, fontWeight = FontWeight.Bold,
            fontSize = 22.sp, lineHeight = 28.sp, letterSpacing = (-0.3).sp
        ),
        titleLarge = TextStyle(
            fontFamily = display, fontWeight = FontWeight.SemiBold,
            fontSize = 18.sp, lineHeight = 24.sp
        ),
        titleMedium = TextStyle(
            fontFamily = body, fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp, lineHeight = 20.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = body, fontWeight = FontWeight.Normal,
            fontSize = 14.sp, lineHeight = 20.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = body, fontWeight = FontWeight.Normal,
            fontSize = 13.sp, lineHeight = 18.sp
        ),
        labelLarge = TextStyle(
            fontFamily = display, fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp, lineHeight = 16.sp, letterSpacing = 0.2.sp
        ),
        labelMedium = TextStyle(
            fontFamily = MonoFontFamily, fontWeight = FontWeight.Medium,
            fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.3.sp
        ),
        labelSmall = TextStyle(
            fontFamily = MonoFontFamily, fontWeight = FontWeight.Medium,
            fontSize = 10.sp, lineHeight = 12.sp
        )
    )
}

val Typography = buildStudioTypography(false)
