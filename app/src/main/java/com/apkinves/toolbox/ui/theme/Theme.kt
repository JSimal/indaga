package com.apkinves.toolbox.ui.theme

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
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apkinves.toolbox.R

/*
 * Tema «Radar» (v0.4): sale del icono — escudo con lupa-radar sobre azul
 * marino. Reglas:
 *  - Fondo azul marino (no negro): es el color de la marca, no un «modo
 *    hacker».
 *  - Un único color de señal (el cian del radar) para lo activo: acción
 *    principal, dato detectado, enlace. Nada de un color por categoría.
 *  - Verde/ámbar/rojo SOLO para estados (válido / aviso / error), nunca
 *    como decoración.
 *  - Barlow (de la familia de rótulos tipo DIN de la señalética) para todo
 *    el texto; IBM Plex Mono únicamente para valores que se copian o
 *    comparan carácter a carácter (hashes, IBAN, IP, wallets).
 *  - Las fuentes van dentro del APK: funciona sin red.
 */

private val Barlow = FontFamily(
    Font(R.font.barlow_regular, FontWeight.Normal),
    Font(R.font.barlow_medium, FontWeight.Medium),
    Font(R.font.barlow_semibold, FontWeight.SemiBold),
    Font(R.font.barlow_semibold, FontWeight.Bold),
)

private val BarlowRotulo = FontFamily(
    Font(R.font.barlow_semicondensed_semibold, FontWeight.SemiBold),
    Font(R.font.barlow_semicondensed_bold, FontWeight.Bold),
)

/** Monoespaciada para datos (hashes, IBAN, IPs, wallets, resultados en bruto). */
val FuenteDatos = FontFamily(
    Font(R.font.plex_mono_regular, FontWeight.Normal),
    Font(R.font.plex_mono_medium, FontWeight.Medium),
)

/** Colores de estado y señal, distintos en claro y oscuro (ver [LocalRadar]). */
@Immutable
data class RadarColors(
    val senal: Color,
    val ok: Color,
    val aviso: Color,
    val peligro: Color,
    val tintaSuave: Color,
    val linea: Color,
    val superficieAlta: Color,
)

private val RadarOscuro = RadarColors(
    senal = Color(0xFF45C8EE),
    ok = Color(0xFF5ED39B),
    aviso = Color(0xFFF2B544),
    peligro = Color(0xFFF27272),
    tintaSuave = Color(0xFF9DB3C9),
    linea = Color(0xFF26405C),
    superficieAlta = Color(0xFF1B3149),
)

private val RadarClaro = RadarColors(
    senal = Color(0xFF066C91), // ≥4.5:1 también sobre superficies altas (WCAG 1.4.3)
    ok = Color(0xFF186E44),
    aviso = Color(0xFF8A5200),
    peligro = Color(0xFFC0322F),
    tintaSuave = Color(0xFF4A627A),
    linea = Color(0xFFC6D4E2),
    superficieAlta = Color(0xFFE3ECF4),
)

val LocalRadar = staticCompositionLocalOf { RadarOscuro }

/** Acceso corto: `Radar.senal`, `Radar.ok`… dentro de un @Composable. */
object Radar {
    val senal: Color @Composable @ReadOnlyComposable get() = LocalRadar.current.senal
    val ok: Color @Composable @ReadOnlyComposable get() = LocalRadar.current.ok
    val aviso: Color @Composable @ReadOnlyComposable get() = LocalRadar.current.aviso
    val peligro: Color @Composable @ReadOnlyComposable get() = LocalRadar.current.peligro
    val tintaSuave: Color @Composable @ReadOnlyComposable get() = LocalRadar.current.tintaSuave
    val linea: Color @Composable @ReadOnlyComposable get() = LocalRadar.current.linea
    val superficieAlta: Color @Composable @ReadOnlyComposable get() = LocalRadar.current.superficieAlta
}

/**
 * Nombres antiguos que usan muchas pantallas. Se conservan para no tocar
 * 50 ficheros, pero ya no son «neones»: cada uno apunta a su papel en el
 * tema Radar (los que eran solo decorativos caen en la señal o en el tono
 * suave), y cambian con el modo claro/oscuro.
 */
object CyberColors {
    val NeonCyan: Color @Composable @ReadOnlyComposable get() = Radar.senal
    val NeonTeal: Color @Composable @ReadOnlyComposable get() = Radar.senal
    val NeonGreen: Color @Composable @ReadOnlyComposable get() = Radar.ok
    val NeonAmber: Color @Composable @ReadOnlyComposable get() = Radar.aviso
    val NeonOrange: Color @Composable @ReadOnlyComposable get() = Radar.aviso
    val NeonRed: Color @Composable @ReadOnlyComposable get() = Radar.peligro
    val NeonPink: Color @Composable @ReadOnlyComposable get() = Radar.peligro
    val NeonPurple: Color @Composable @ReadOnlyComposable get() = Radar.tintaSuave
}

private val DarkColors = darkColorScheme(
    primary = RadarOscuro.senal,
    onPrimary = Color(0xFF032435),
    primaryContainer = Color(0xFF123E57),
    onPrimaryContainer = Color(0xFFD3F1FC),
    secondary = Color(0xFF8FB4D6),
    onSecondary = Color(0xFF0B1E31),
    secondaryContainer = Color(0xFF1E3650),
    onSecondaryContainer = Color(0xFFDCE8F4),
    tertiary = RadarOscuro.aviso,
    background = Color(0xFF0B1A2A),
    onBackground = Color(0xFFE6EEF6),
    surface = Color(0xFF0B1A2A),
    onSurface = Color(0xFFE6EEF6),
    surfaceVariant = Color(0xFF13263B),
    onSurfaceVariant = RadarOscuro.tintaSuave,
    surfaceContainerLowest = Color(0xFF081522),
    surfaceContainerLow = Color(0xFF0F2134),
    surfaceContainer = Color(0xFF13263B),
    surfaceContainerHigh = Color(0xFF182D44),
    surfaceContainerHighest = Color(0xFF1D344D),
    error = RadarOscuro.peligro,
    onError = Color(0xFF3B0B0B),
    errorContainer = Color(0xFF4A1A1C),
    onErrorContainer = Color(0xFFFFDAD7),
    // Borde de campos y controles: ≥3:1 con el fondo (WCAG 1.4.11). Las líneas
    // decorativas (separadores, tarjetas) siguen usando Radar.linea / outlineVariant.
    outline = Color(0xFF5A7896),
    outlineVariant = Color(0xFF1C3249),
)

private val LightColors = lightColorScheme(
    primary = RadarClaro.senal,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD2EDF8),
    onPrimaryContainer = Color(0xFF032D40),
    secondary = Color(0xFF3F5E7C),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDCE7F2),
    onSecondaryContainer = Color(0xFF10263C),
    tertiary = RadarClaro.aviso,
    background = Color(0xFFEFF4F9),
    onBackground = Color(0xFF0D2136),
    surface = Color(0xFFEFF4F9),
    onSurface = Color(0xFF0D2136),
    surfaceVariant = Color(0xFFFFFFFF),
    onSurfaceVariant = RadarClaro.tintaSuave,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7FAFC),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFE8EFF6),
    surfaceContainerHighest = Color(0xFFE0E9F2),
    error = RadarClaro.peligro,
    onError = Color.White,
    errorContainer = Color(0xFFFCE3E1),
    onErrorContainer = Color(0xFF5C0F0D),
    outline = Color(0xFF6F8499),
    outlineVariant = Color(0xFFDCE5EE),
)

// Jerarquía de formas: cuanto más importante el bloque, más redondeado.
// Filas y campos 8-12, tarjetas 14, el bloque principal de portada 24.
private val RadarShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

// Escala modular ~1.2 a partir de 15 sp. Rótulos grandes en Barlow Semi
// Condensed (aprovecha el ancho del móvil sin gritar); el resto en Barlow.
private val RadarTypography = Typography(
    displaySmall = TextStyle(fontFamily = BarlowRotulo, fontWeight = FontWeight.Bold, fontSize = 36.sp, lineHeight = 40.sp),
    headlineLarge = TextStyle(fontFamily = BarlowRotulo, fontWeight = FontWeight.Bold, fontSize = 31.sp, lineHeight = 36.sp),
    headlineMedium = TextStyle(fontFamily = BarlowRotulo, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 31.sp),
    headlineSmall = TextStyle(fontFamily = BarlowRotulo, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 27.sp),
    titleLarge = TextStyle(fontFamily = BarlowRotulo, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 25.sp),
    titleMedium = TextStyle(fontFamily = Barlow, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontFamily = Barlow, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontFamily = Barlow, fontWeight = FontWeight.Normal, fontSize = 17.sp, lineHeight = 25.sp),
    bodyMedium = TextStyle(fontFamily = Barlow, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
    bodySmall = TextStyle(fontFamily = Barlow, fontWeight = FontWeight.Normal, fontSize = 13.5.sp, lineHeight = 19.sp),
    labelLarge = TextStyle(fontFamily = Barlow, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontFamily = Barlow, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 17.sp),
    labelSmall = TextStyle(fontFamily = Barlow, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
)

@Composable
fun ToolboxTheme(content: @Composable () -> Unit) {
    val oscuro = when (ThemePreference.mode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    ToolboxThemeFijo(oscuro, content)
}

/** Igual que [ToolboxTheme] pero con el modo forzado (lo usan las capturas de prueba). */
@Composable
fun ToolboxThemeFijo(oscuro: Boolean, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalRadar provides if (oscuro) RadarOscuro else RadarClaro) {
        MaterialTheme(
            colorScheme = if (oscuro) DarkColors else LightColors,
            shapes = RadarShapes,
            typography = RadarTypography,
            content = content,
        )
    }
}
