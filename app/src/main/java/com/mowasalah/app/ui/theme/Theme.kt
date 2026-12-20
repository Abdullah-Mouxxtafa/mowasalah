package com.mowasalah.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.mowasalah.app.R

val Blue = Color(0xFF183FBD)
val BlueBright = Color(0xFF2F5BFF)
val BlueSoft = Color(0xFFE8EEFF)
val Ink = Color(0xFF0F172A)
val Muted = Color(0xFF64748B)
val AppSurface = Color(0xFFF5F7FB)
val CardWhite = Color.White
val Green = Color(0xFF16A34A)
val GreenSoft = Color(0xFFDCFCE7)
val Red = Color(0xFFE11D48)
val RedSoft = Color(0xFFFFE4E6)
val SeatGray = Color(0xFFE5E7EB)
val Line = Color(0xFFE2E8F0)

val Cairo = FontFamily(
    Font(R.font.cairo_regular, FontWeight.Normal),
    Font(R.font.cairo_medium, FontWeight.Medium),
    Font(R.font.cairo_semibold, FontWeight.SemiBold),
    Font(R.font.cairo_bold, FontWeight.Bold),
)

private val Colors = lightColorScheme(
    primary = Blue,
    onPrimary = Color.White,
    secondary = BlueBright,
    background = AppSurface,
    surface = CardWhite,
    onBackground = Ink,
    onSurface = Ink,
    error = Red,
)

private val Type = Typography(
    headlineLarge = TextStyle(fontFamily = Cairo, fontWeight = FontWeight.Bold, fontSize = 32.sp, color = Ink),
    headlineMedium = TextStyle(fontFamily = Cairo, fontWeight = FontWeight.Bold, fontSize = 26.sp, color = Ink),
    titleLarge = TextStyle(fontFamily = Cairo, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = Ink),
    titleMedium = TextStyle(fontFamily = Cairo, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, color = Ink),
    bodyLarge = TextStyle(fontFamily = Cairo, fontWeight = FontWeight.Medium, fontSize = 16.sp, color = Ink),
    bodyMedium = TextStyle(fontFamily = Cairo, fontWeight = FontWeight.Normal, fontSize = 14.sp, color = Muted),
    labelLarge = TextStyle(fontFamily = Cairo, fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
)

@Composable
fun MowasalahTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Colors, typography = Type, content = content)
}
