package com.catatin.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object C {
    val Ground = Color(0xFFF5F6F2)
    val Surface = Color(0xFFFFFFFF)
    val Ink = Color(0xFF15201B)
    val Muted = Color(0xFF5B6660)
    val Line = Color(0xFFE3E6E0)
    val Brand = Color(0xFF0F6E5A)
    val BrandSoft = Color(0xFFE6F1EE)
    val Debt = Color(0xFFB4410F)
    val DebtSoft = Color(0xFFFDEEE6)
}

private val colors = lightColorScheme(
    primary = C.Brand,
    onPrimary = Color.White,
    primaryContainer = C.BrandSoft,
    onPrimaryContainer = C.Brand,
    secondary = C.Ink,
    onSecondary = Color.White,
    error = C.Debt,
    background = C.Ground,
    onBackground = C.Ink,
    surface = C.Surface,
    onSurface = C.Ink,
    surfaceVariant = C.Ground,
    onSurfaceVariant = C.Muted,
    outline = C.Line,
    outlineVariant = C.Line,
)

private val typography = Typography(
    headlineLarge = TextStyle(fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.ExtraBold),
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold),
    bodyLarge = TextStyle(fontSize = 15.sp),
    bodyMedium = TextStyle(fontSize = 14.sp),
    bodySmall = TextStyle(fontSize = 12.sp),
    labelLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold),
)

private val shapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
)

@Composable
fun CatatinTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors, typography = typography, shapes = shapes, content = content)
}
