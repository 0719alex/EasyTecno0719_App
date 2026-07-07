package com.easytecno0719.app.presentation.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Paleta oscura tipo "punto de venta" (fondo casi negro con tinte azulado, tarjetas
 * ligeramente elevadas y azul vibrante como color de marca), inspirada en apps de
 * inventario/POS modernas. Es el tema por defecto de la app.
 */
private val BrandBlue = Color(0xFF4C6FFF)
private val BrandBlueLight = Color(0xFF3559E0)
private val AccentTeal = Color(0xFF2FD9B8)
private val DangerRed = Color(0xFFFF6B6B)
private val WarningAmber = Color(0xFFFFB443)

private val DarkColors = darkColorScheme(
    primary = BrandBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF223066),
    onPrimaryContainer = Color(0xFFDCE3FF),
    secondary = AccentTeal,
    onSecondary = Color(0xFF00382F),
    secondaryContainer = Color(0xFF163B34),
    onSecondaryContainer = Color(0xFFC6F3EC),
    tertiary = WarningAmber,
    onTertiary = Color(0xFF3A2500),
    background = Color(0xFF0E1016),
    onBackground = Color(0xFFE7E8ED),
    surface = Color(0xFF171922),
    onSurface = Color(0xFFE7E8ED),
    surfaceVariant = Color(0xFF20222D),
    onSurfaceVariant = Color(0xFF9AA0B4),
    surfaceContainer = Color(0xFF1B1E29),
    surfaceContainerHigh = Color(0xFF20232F),
    surfaceContainerLow = Color(0xFF14161E),
    error = DangerRed,
    onError = Color(0xFF3A0000),
    outline = Color(0xFF3A3D4A),
    outlineVariant = Color(0xFF2A2C36),
)

private val LightColors = lightColorScheme(
    primary = BrandBlueLight,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE3FF),
    onPrimaryContainer = Color(0xFF00174D),
    secondary = Color(0xFF00A896),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFC6F3EC),
    onSecondaryContainer = Color(0xFF00201C),
    tertiary = Color(0xFFB7791F),
    background = Color(0xFFF7F8FC),
    onBackground = Color(0xFF1B1C1F),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1B1C1F),
    surfaceVariant = Color(0xFFE5E7F0),
    onSurfaceVariant = Color(0xFF45464F),
    error = Color(0xFFD03A3A),
    onError = Color.White,
    outline = Color(0xFFC6C7D0),
)

private val AppTypography = Typography(
    headlineSmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 28.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 19.sp, lineHeight = 25.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 21.sp),
    bodyLarge = TextStyle(fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 21.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp),
    bodySmall = TextStyle(fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 16.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp),
)

private val AppShapes = Shapes(
    extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
    small = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
    medium = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
    large = androidx.compose.foundation.shape.RoundedCornerShape(22.dp),
    extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(30.dp),
)

/** Colores semánticos adicionales que Material3 no expone por defecto. */
object AppStatusColors {
    val success: Color = Color(0xFF3DDC97)
    val warning: Color = WarningAmber
    val danger: Color = DangerRed
    val info: Color = BrandBlue
}

@Composable
fun EasyTecnoTheme(
    useDarkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (useDarkTheme) DarkColors else LightColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
