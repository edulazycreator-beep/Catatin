package com.catatin.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Warna aplikasi. Tersedia versi terang dan gelap, dibaca lewat [C]. */
@Immutable
data class Palette(
    val ground: Color,
    val surface: Color,
    val ink: Color,
    val muted: Color,
    val line: Color,
    val brand: Color,
    val brandSoft: Color,
    /** Warna teks/aksen hijau di atas permukaan (lebih terang di mode gelap). */
    val brandInk: Color,
    val debt: Color,
    val debtSoft: Color,
    val debtInk: Color,
    /** Tombol utama gelap (Catat, Simpan). Di mode gelap menjadi terang. */
    val strong: Color,
    val onStrong: Color,
    val isDark: Boolean,
)

val LightPalette = Palette(
    ground = Color(0xFFF5F6F2),
    surface = Color(0xFFFFFFFF),
    ink = Color(0xFF15201B),
    muted = Color(0xFF5B6660),
    line = Color(0xFFE3E6E0),
    brand = Color(0xFF0F6E5A),
    brandSoft = Color(0xFFE6F1EE),
    brandInk = Color(0xFF0F6E5A),
    debt = Color(0xFFB4410F),
    debtSoft = Color(0xFFFDEEE6),
    debtInk = Color(0xFF9A3A0E),
    strong = Color(0xFF15201B),
    onStrong = Color(0xFFFFFFFF),
    isDark = false,
)

val DarkPalette = Palette(
    ground = Color(0xFF0F1513),
    surface = Color(0xFF1A2320),
    ink = Color(0xFFE8EEEA),
    muted = Color(0xFF9AA8A1),
    line = Color(0xFF2A3531),
    brand = Color(0xFF155E4F),
    brandSoft = Color(0xFF1F3A33),
    brandInk = Color(0xFF7FD8BE),
    debt = Color(0xFFC2541F),
    debtSoft = Color(0xFF3A2219),
    debtInk = Color(0xFFFFA57A),
    strong = Color(0xFF7FD8BE),
    onStrong = Color(0xFF0F1513),
    isDark = true,
)

val LocalPalette = staticCompositionLocalOf { LightPalette }

/** Akses singkat ke warna tema yang sedang aktif, misalnya `C.Ink`. */
object C {
    val Ground: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.ground
    val Surface: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.surface
    val Ink: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.ink
    val Muted: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.muted
    val Line: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.line
    val Brand: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.brand
    val BrandSoft: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.brandSoft
    val BrandInk: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.brandInk
    val Debt: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.debt
    val DebtSoft: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.debtSoft
    val DebtInk: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.debtInk
    val Strong: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.strong
    val OnStrong: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.onStrong
}

private fun schemeFor(p: Palette) = if (p.isDark) {
    darkColorScheme(
        primary = p.brandInk, onPrimary = p.onStrong,
        primaryContainer = p.brandSoft, onPrimaryContainer = p.brandInk,
        secondary = p.ink, onSecondary = p.ground,
        secondaryContainer = p.brandSoft, onSecondaryContainer = p.ink,
        error = p.debtInk,
        background = p.ground, onBackground = p.ink,
        surface = p.surface, onSurface = p.ink,
        surfaceVariant = p.ground, onSurfaceVariant = p.muted,
        surfaceContainerHigh = p.surface, surfaceContainer = p.surface,
        outline = p.line, outlineVariant = p.line,
        inverseSurface = p.ink, inverseOnSurface = p.ground, inversePrimary = p.brand,
    )
} else {
    lightColorScheme(
        primary = p.brand, onPrimary = Color.White,
        primaryContainer = p.brandSoft, onPrimaryContainer = p.brand,
        secondary = p.ink, onSecondary = Color.White,
        secondaryContainer = p.brandSoft, onSecondaryContainer = p.ink,
        error = p.debt,
        background = p.ground, onBackground = p.ink,
        surface = p.surface, onSurface = p.ink,
        surfaceVariant = p.ground, onSurfaceVariant = p.muted,
        outline = p.line, outlineVariant = p.line,
        inverseSurface = p.ink, inverseOnSurface = Color.White, inversePrimary = Color(0xFF7FD8BE),
    )
}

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
fun CatatinTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val palette = if (dark) DarkPalette else LightPalette
    CompositionLocalProvider(LocalPalette provides palette) {
        MaterialTheme(colorScheme = schemeFor(palette), typography = typography, shapes = shapes, content = content)
    }
}
