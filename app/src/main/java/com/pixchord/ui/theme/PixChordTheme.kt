package com.pixchord.ui.theme

/*
 * PixChord theme: Material 3 Expressive, cloned from PixelPlayerOSS's
 * theme approach (PixelPlayerOSS/app/src/main/java/com/lostf1sh/
 * pixelplayeross/ui/theme/Type.kt — Google Sans Flex variable font at
 * ROND 100, expressive shapes, dynamic colour).
 *
 * - One font everywhere: Google Sans Flex, rounded (ROND 100). No picker.
 * - Colour: wallpaper dynamic colour (Material You) as the base scheme;
 *   the fixed navy/cyan Pix palettes below are the pre-API31 fallback.
 * - The player additionally tints itself from the playing artwork's own
 *   palette (Metrolist style) — that lives in the player screen (Step C).
 */

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pixchord.R

/** Google Sans Flex (PixelPlayerOSS's bundled variable font), ROND 100. */
@OptIn(ExperimentalTextApi::class)
val PixChordSans = FontFamily(
    Font(
        resId = R.font.pixchord_sans_flex,
        weight = FontWeight.Light,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(FontWeight.Light.weight),
            FontVariation.Setting("ROND", 100f),
        ),
    ),
    Font(
        resId = R.font.pixchord_sans_flex,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(FontWeight.Normal.weight),
            FontVariation.Setting("ROND", 100f),
        ),
    ),
    Font(
        resId = R.font.pixchord_sans_flex,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(FontWeight.Medium.weight),
            FontVariation.Setting("ROND", 100f),
        ),
    ),
    Font(
        resId = R.font.pixchord_sans_flex,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(FontWeight.SemiBold.weight),
            FontVariation.Setting("ROND", 100f),
        ),
    ),
    Font(
        resId = R.font.pixchord_sans_flex,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(FontWeight.Bold.weight),
            FontVariation.Setting("ROND", 100f),
        ),
    ),
)

/** Fixed navy/cyan fallbacks (PixelPlayer screenshot palette), pre-API31. */
private val PixDarkColors = darkColorScheme(
    primary = Color(0xFF35B6F2),
    onPrimary = Color(0xFF002A3D),
    primaryContainer = Color(0xFF0E4A63),
    onPrimaryContainer = Color(0xFFD6F0FF),
    secondary = Color(0xFF7FB2CC),
    onSecondary = Color(0xFF00344D),
    secondaryContainer = Color(0xFF123B4F),
    onSecondaryContainer = Color(0xFFCDEBFF),
    tertiary = Color(0xFFB79CFF),
    onTertiary = Color(0xFF2A1650),
    tertiaryContainer = Color(0xFF3E2A6B),
    onTertiaryContainer = Color(0xFFEAD9FF),
    background = Color(0xFF06202E),
    onBackground = Color(0xFFEAF6FF),
    surface = Color(0xFF06202E),
    onSurface = Color(0xFFEAF6FF),
    surfaceVariant = Color(0xFF12384C),
    onSurfaceVariant = Color(0xFF9FC3D9),
    surfaceContainerLowest = Color(0xFF04161F),
    surfaceContainerLow = Color(0xFF082A3C),
    surfaceContainer = Color(0xFF0B3347),
    surfaceContainerHigh = Color(0xFF103A52),
    surfaceContainerHighest = Color(0xFF16455F),
    outline = Color(0xFF2E5F7A),
    outlineVariant = Color(0xFF1E4A63),
)

private val PixLightColors = lightColorScheme(
    primary = Color(0xFF00619E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCDEBFF),
    onPrimaryContainer = Color(0xFF00344D),
    secondary = Color(0xFF47687C),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD9E8F2),
    onSecondaryContainer = Color(0xFF06202E),
    tertiary = Color(0xFF6750A4),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFEADDFF),
    onTertiaryContainer = Color(0xFF2A1650),
    background = Color(0xFFF3F9FC),
    onBackground = Color(0xFF06202E),
    surface = Color(0xFFF3F9FC),
    onSurface = Color(0xFF06202E),
    surfaceVariant = Color(0xFFD9E8F2),
    onSurfaceVariant = Color(0xFF47687C),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFEAF4FA),
    surfaceContainer = Color(0xFFE1EFF7),
    surfaceContainerHigh = Color(0xFFD9E8F2),
    surfaceContainerHighest = Color(0xFFCFE2EE),
    outline = Color(0xFFB9D2E2),
    outlineVariant = Color(0xFFCFE2EE),
)

/** Expressive corner scale (PixelPlayer/Material 3 Expressive). */
val PixChordShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(32.dp),
    extraLarge = RoundedCornerShape(40.dp),
)

private fun Typography.withFamily(family: FontFamily) = Typography(
    displayLarge = displayLarge.copy(fontFamily = family),
    displayMedium = displayMedium.copy(fontFamily = family),
    displaySmall = displaySmall.copy(fontFamily = family),
    headlineLarge = headlineLarge.copy(fontFamily = family),
    headlineMedium = headlineMedium.copy(fontFamily = family),
    headlineSmall = headlineSmall.copy(fontFamily = family),
    titleLarge = titleLarge.copy(fontFamily = family),
    titleMedium = titleMedium.copy(fontFamily = family),
    titleSmall = titleSmall.copy(fontFamily = family),
    bodyLarge = bodyLarge.copy(fontFamily = family),
    bodyMedium = bodyMedium.copy(fontFamily = family),
    bodySmall = bodySmall.copy(fontFamily = family),
    labelLarge = labelLarge.copy(fontFamily = family),
    labelMedium = labelMedium.copy(fontFamily = family),
    labelSmall = labelSmall.copy(fontFamily = family),
)

@Composable
fun PixChordTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    // Settings → Appearance → Dynamic colour (default on).
    val dynamicEnabled = androidx.compose.runtime.remember(context) {
        context.getSharedPreferences("pixchord_setup", android.content.Context.MODE_PRIVATE)
            .getBoolean("dynamic_color", true)
    }
    val scheme = when {
        dynamicEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && darkTheme ->
            dynamicDarkColorScheme(context)
        dynamicEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            dynamicLightColorScheme(context)
        darkTheme -> PixDarkColors
        else -> PixLightColors
    }
    MaterialTheme(
        colorScheme = scheme,
        shapes = PixChordShapes,
        typography = Typography().withFamily(PixChordSans),
        content = content,
    )
}
