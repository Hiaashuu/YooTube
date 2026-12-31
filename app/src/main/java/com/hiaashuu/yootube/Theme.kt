package com.hiaashuu.yootube

import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import android.graphics.drawable.ColorDrawable
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.DeviceFontFamilyName
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import kotlin.math.abs

// Semantic & Brand Constants (Part 3.3)
val StatusRunningGreen = Color(0xFF2E7D32)
val StatusRunningGreenDark = Color(0xFF81C784)
val StatusWarningOrange = Color(0xFFED6C02)
val GoogleBlue = Color(0xFF4285F4)
val GoogleRed = Color(0xFFEA4335)
val GoogleYellow = Color(0xFFFBBC04)
val GoogleGreen = Color(0xFF34A853)

// Theme Enums (Parts 2, 3, 4, 5)
enum class ThemeMode(val key: String, val label: String) {
    AUTO("system", "Follow system"),
    LIGHT("light", "Light mode"),
    DARK("dark", "Dark mode");

    companion object {
        fun fromKey(key: String?): ThemeMode = entries.firstOrNull { it.key == key } ?: AUTO
    }
}

enum class DynamicPaletteStyle(val label: String, val swatch: Color) {
    DEFAULT("Default", Color(0xFF6BA8A2)),
    VIBRANT("Vibrant", Color(0xFF24B59A)),
    EXPRESSIVE("Expressive", Color(0xFF00BFA5)),
    MUTED("Muted", Color(0xFF7D9297)),
    DEEP("Deep", Color(0xFF1565C0)),
    SUNSET("Sunset", Color(0xFFFF6D3A)),
    EMERALD("Emerald", Color(0xFF2E7D32)),
    OCEAN("Ocean", Color(0xFF0288D1)),
    LAVENDER("Lavender", Color(0xFF5C6BC0)),
    AMBER("Amber", Color(0xFFFFA000)),
}

enum class PaletteStyle(
    val label: String,
    val primarySeed: Color,
    val secondarySeed: Color,
    val tertiarySeed: Color,
) {
    DEFAULT_TEAL("Default", Color(0xFF6BA8A2), Color(0xFF849CA8), Color(0xFFA08DBA)),
    CRIMSON("Crimson", Color(0xFFD32F2F), Color(0xFFE57373), Color(0xFFF48FB1)),
    RUBY_FLAME("Ruby Flame", Color(0xFFE53935), Color(0xFFFB8C00), Color(0xFFAB47BC)),
    ROSEWOOD("Rosewood", Color(0xFFC25975), Color(0xFFB87368), Color(0xFF7E5782)),
    OCEAN_BLUE("Ocean Blue", Color(0xFF1E88E5), Color(0xFF4FC3F7), Color(0xFF5C6BC0)),
    AMETHYST("Amethyst", Color(0xFF7E57C2), Color(0xFFBA68C8), Color(0xFF5C6BC0)),
    EMERALD("Emerald", Color(0xFF2E7D32), Color(0xFF66BB6A), Color(0xFF26A69A)),
    SUNSET_GOLD("Sunset Gold", Color(0xFFF9A825), Color(0xFFD87A38), Color(0xFF8D9E4F)),
    CYBER_NEON("Cyber Neon", Color(0xFF00BCD4), Color(0xFFFF4081), Color(0xFF7C4DFF)),
    MONOCHROME("Monochrome", Color(0xFF8E9099), Color(0xFFB0B3BC), Color(0xFF61646B)),
    TONAL_SPOT("Tonal Spot", Color(0xFF659B95), Color(0xFF7D9297), Color(0xFF8E9AA3)),
    VIBRANT("Vibrant", Color(0xFF24B59A), Color(0xFF538B93), Color(0xFF7695A3)),
    EXPRESSIVE("Expressive", Color(0xFFC29058), Color(0xFF669492), Color(0xFF7D949E)),
    CONTENT("Content", Color(0xFF5BA398), Color(0xFF7F9196), Color(0xFF9B87BA)),
    RAINBOW("Rainbow", Color(0xFF4CA59C), Color(0xFF7398B5), Color(0xFF938CB2)),
    FRUIT_SALAD("Fruit Salad", Color(0xFF8FA658), Color(0xFF769D7E), Color(0xFF5F8D86)),
    CLASSIC("Classic", Color(0xFF3FA398), Color(0xFF6B939D), Color(0xFF8896A3)),
    CUSTOM("Custom", Color(0xFF6BA8A2), Color(0xFF849CA8), Color(0xFFA08DBA)),
}

enum class IconVisualStyle(val label: String) {
    FILLED("Filled"),
    OUTLINED("Outlined"),
    TWO_TONE("Two-Tone"),
}

enum class TwoToneColorMode(val label: String) {
    MONOCHROME("Monochrome"),
    UNIFORM("Uniform"),
    DYNAMIC("Dynamic"),
}

enum class TitleSizePreset(val label: String, val factor: Float) {
    DEFAULT("Default", 1.0f),
    LARGE("Large", 1.14f),
    OVERSIZED("Oversized", 1.28f),
}

enum class TextScalePreset(val label: String, val factor: Float) {
    SMALL("Small", 0.88f),
    MEDIUM("Medium", 1.0f),
    LARGE("Large", 1.13f),
    EXTRA_LARGE("XL", 1.24f),
}

// Base Typography Tokens (Part 4.1)
val ExpressiveTypography = Typography(
    displaySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 34.sp, lineHeight = 40.sp, letterSpacing = (-0.5).sp),
    headlineLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 34.sp, letterSpacing = (-0.25).sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 30.sp),
    headlineSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 26.sp),
    titleLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 22.sp, letterSpacing = 0.1.sp),
    titleSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.1.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 13.5.sp, lineHeight = 19.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.1.sp),
    labelMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.4.sp),
    labelSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 10.sp, lineHeight = 12.sp, letterSpacing = 1.5.sp),
)

// Shapes Tokens (Part 4.3)
val ExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

val RoundedHeavy = FontFamily(
    Font(DeviceFontFamilyName("sans-serif-rounded"), weight = FontWeight.ExtraBold),
    Font(DeviceFontFamilyName("sans-serif-rounded"), weight = FontWeight.Bold),
    Font(DeviceFontFamilyName("sans-serif"), weight = FontWeight.ExtraBold),
    Font(DeviceFontFamilyName("sans-serif"), weight = FontWeight.Bold),
)

// Typography Modifiers (Part 4.2)
private fun Typography.withBoldHeaders(): Typography = copy(
    displaySmall = displaySmall.copy(fontWeight = FontWeight.Black),
    headlineLarge = headlineLarge.copy(fontWeight = FontWeight.Black),
    headlineMedium = headlineMedium.copy(fontWeight = FontWeight.Black),
    titleLarge = titleLarge.copy(fontWeight = FontWeight.ExtraBold),
    titleMedium = titleMedium.copy(fontWeight = FontWeight.ExtraBold),
    labelLarge = labelLarge.copy(fontWeight = FontWeight.Bold),
)

private fun Typography.withOneUiScale(): Typography = copy(
    headlineLarge = headlineLarge.copy(fontWeight = FontWeight.Black, fontSize = 31.sp, letterSpacing = (-0.01).em),
    headlineMedium = headlineMedium.copy(fontWeight = FontWeight.Black, fontSize = 27.sp),
    titleLarge = titleLarge.copy(fontWeight = FontWeight.ExtraBold, fontSize = 22.sp),
    titleMedium = titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 17.sp),
)

private fun Typography.withTitleScale(factor: Float): Typography {
    if (factor == 1f) return this
    val mediumFactor = 1f + (factor - 1f) * 0.5f
    return copy(
        displaySmall = displaySmall.copy(fontSize = displaySmall.fontSize * factor, lineHeight = displaySmall.lineHeight * factor),
        headlineLarge = headlineLarge.copy(fontSize = headlineLarge.fontSize * factor, lineHeight = headlineLarge.lineHeight * factor),
        headlineMedium = headlineMedium.copy(fontSize = headlineMedium.fontSize * factor, lineHeight = headlineMedium.lineHeight * factor),
        titleLarge = titleLarge.copy(fontSize = titleLarge.fontSize * factor, lineHeight = titleLarge.lineHeight * factor),
        titleMedium = titleMedium.copy(fontSize = titleMedium.fontSize * mediumFactor, lineHeight = titleMedium.lineHeight * mediumFactor),
    )
}

private fun TextStyle.scaleAll(factor: Float): TextStyle = copy(
    fontSize = fontSize * factor,
    lineHeight = if (lineHeight.isSp) lineHeight * factor else lineHeight,
)

private fun Typography.withTextScale(factor: Float): Typography {
    if (factor == 1f) return this
    return copy(
        displayLarge = displayLarge.scaleAll(factor),
        displayMedium = displayMedium.scaleAll(factor),
        displaySmall = displaySmall.scaleAll(factor),
        headlineLarge = headlineLarge.scaleAll(factor),
        headlineMedium = headlineMedium.scaleAll(factor),
        headlineSmall = headlineSmall.scaleAll(factor),
        titleLarge = titleLarge.scaleAll(factor),
        titleMedium = titleMedium.scaleAll(factor),
        titleSmall = titleSmall.scaleAll(factor),
        bodyLarge = bodyLarge.scaleAll(factor),
        bodyMedium = bodyMedium.scaleAll(factor),
        bodySmall = bodySmall.scaleAll(factor),
        labelLarge = labelLarge.scaleAll(factor),
        labelMedium = labelMedium.scaleAll(factor),
        labelSmall = labelSmall.scaleAll(factor),
    )
}

fun buildExpressiveTypography(
    boldHeaders: Boolean,
    oneUiScale: Boolean,
    titleScale: TitleSizePreset,
    textScale: TextScalePreset,
): Typography {
    var t = ExpressiveTypography
    if (boldHeaders) t = t.withBoldHeaders()
    if (oneUiScale) t = t.withOneUiScale()
    t = t.withTitleScale(titleScale.factor)
    t = t.withTextScale(textScale.factor)
    return t
}

// Color Conversion Helpers
private fun colorToHsv(color: Color): FloatArray {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(color.toArgb(), hsv)
    return hsv
}

private fun hsvToColor(h: Float, s: Float, v: Float): Color {
    val argb = android.graphics.Color.HSVToColor(
        floatArrayOf(
            ((h % 360f) + 360f) % 360f,
            s.coerceIn(0f, 1f),
            v.coerceIn(0f, 1f),
        ),
    )
    return Color(argb)
}

private fun guardHue(hue: Float): Float {
    val h = ((hue % 360f) + 360f) % 360f
    return if (h in 265f..315f) 205f else h
}

private fun Color.tuneHsv(
    fixedHue: Float? = null,
    hueShift: Float = 0f,
    satMul: Float = 1f,
    valMul: Float = 1f,
): Color {
    val hsv = colorToHsv(this)
    val baseHue = fixedHue ?: guardHue(hsv[0] + hueShift)
    val s = (hsv[1] * satMul).coerceIn(0f, 1f)
    val v = (hsv[2] * valMul).coerceIn(0f, 1f)
    return hsvToColor(baseHue, s, v)
}

fun customPaletteTriple(hue: Float, saturation: Float): Triple<Color, Color, Color> {
    val h = ((hue % 360f) + 360f) % 360f
    val s = saturation.coerceIn(0.2f, 1f)
    val p = Color.hsl(hue = h, saturation = s, lightness = 0.52f)
    val sec = Color.hsl(hue = (h + 28f) % 360f, saturation = (s * 0.85f).coerceIn(0.05f, 1f), lightness = 0.56f)
    val tert = Color.hsl(hue = (h + 325f) % 360f, saturation = (s * 0.9f).coerceIn(0.05f, 1f), lightness = 0.58f)
    return Triple(p, sec, tert)
}

// Tonal ColorScheme Derivation Formula (Part 3.3)
fun buildColorSchemeFromTriple(
    p: Color,
    s: Color,
    t: Color,
    dark: Boolean,
    tintIntensity: Float = 1f,
): ColorScheme {
    val tint = tintIntensity.coerceIn(0f, 1f)
    return if (dark) {
        val primary = lerp(p, Color.White, 0.36f)
        val onPrimary = lerp(p, Color.Black, 0.74f)
        val primaryContainer = lerp(p, Color.Black, 0.50f)
        val onPrimaryContainer = lerp(p, Color.White, 0.80f)
        val secondary = lerp(s, Color.White, 0.34f)
        val onSecondary = lerp(s, Color.Black, 0.72f)
        val secondaryContainer = lerp(s, Color.Black, 0.54f)
        val onSecondaryContainer = lerp(s, Color.White, 0.78f)
        val tertiary = lerp(t, Color.White, 0.34f)
        val onTertiary = lerp(t, Color.Black, 0.72f)
        val tertiaryContainer = lerp(t, Color.Black, 0.52f)
        val onTertiaryContainer = lerp(t, Color.White, 0.80f)
        val bg = lerp(Color(0xFF111318), p, 0.04f * tint)
        darkColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            inversePrimary = lerp(p, Color.Black, 0.25f),
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            tertiary = tertiary,
            onTertiary = onTertiary,
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = onTertiaryContainer,
            background = bg,
            onBackground = Color(0xFFE5E7EE),
            surface = bg,
            onSurface = Color(0xFFE5E7EE),
            surfaceVariant = lerp(Color(0xFF282C34), p, 0.06f * tint),
            onSurfaceVariant = Color(0xFFC2C6D2),
            surfaceTint = primary,
            inverseSurface = Color(0xFFE5E7EE),
            inverseOnSurface = Color(0xFF1C1F26),
            surfaceBright = lerp(Color(0xFF353942), p, 0.06f * tint),
            surfaceDim = bg,
            surfaceContainerLowest = lerp(Color(0xFF0C0E12), p, 0.03f * tint),
            surfaceContainerLow = lerp(Color(0xFF15181C), p, 0.04f * tint),
            surfaceContainer = lerp(Color(0xFF1B1E23), p, 0.05f * tint),
            surfaceContainerHigh = lerp(Color(0xFF23272D), p, 0.06f * tint),
            surfaceContainerHighest = lerp(Color(0xFF2E3238), p, 0.07f * tint),
            outline = Color(0xFF8C909C),
            outlineVariant = Color(0xFF424651),
            error = Color(0xFFFFB4AB),
            onError = Color(0xFF690005),
            errorContainer = Color(0xFF93000A),
            onErrorContainer = Color(0xFFFFDAD6),
        )
    } else {
        val primary = lerp(p, Color.Black, 0.25f)
        val onPrimary = Color.White
        val primaryContainer = lerp(p, Color.White, 0.72f)
        val onPrimaryContainer = lerp(p, Color.Black, 0.75f)
        val secondary = lerp(s, Color.Black, 0.28f)
        val onSecondary = Color.White
        val secondaryContainer = lerp(s, Color.White, 0.74f)
        val onSecondaryContainer = lerp(s, Color.Black, 0.75f)
        val tertiary = lerp(t, Color.Black, 0.25f)
        val onTertiary = Color.White
        val tertiaryContainer = lerp(t, Color.White, 0.74f)
        val onTertiaryContainer = lerp(t, Color.Black, 0.75f)
        val bg = lerp(Color(0xFFF9F9FF), p, 0.04f * tint)
        lightColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            inversePrimary = lerp(p, Color.White, 0.36f),
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            tertiary = tertiary,
            onTertiary = onTertiary,
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = onTertiaryContainer,
            background = bg,
            onBackground = Color(0xFF191B22),
            surface = bg,
            onSurface = Color(0xFF191B22),
            surfaceVariant = lerp(Color(0xFFE1E3EC), p, 0.07f * tint),
            onSurfaceVariant = Color(0xFF454854),
            surfaceTint = primary,
            inverseSurface = Color(0xFF2D3038),
            inverseOnSurface = Color(0xFFF2F3FA),
            surfaceBright = Color.White,
            surfaceDim = lerp(Color(0xFFE0E2EB), p, 0.06f * tint),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = lerp(Color(0xFFF5F6FA), p, 0.04f * tint),
            surfaceContainer = lerp(Color(0xFFEEEFF5), p, 0.05f * tint),
            surfaceContainerHigh = lerp(Color(0xFFE7E9F0), p, 0.06f * tint),
            surfaceContainerHighest = lerp(Color(0xFFDFE2EA), p, 0.08f * tint),
            outline = Color(0xFF747885),
            outlineVariant = Color(0xFFC4C7D4),
            error = Color(0xFFB3261E),
            onError = Color.White,
            errorContainer = Color(0xFFFFDAD5),
            onErrorContainer = Color(0xFF410E0B),
        )
    }
}

private fun applyDynamicPaletteStyle(base: ColorScheme, style: DynamicPaletteStyle, dark: Boolean): ColorScheme {
    if (style == DynamicPaletteStyle.DEFAULT) return base
    val p = base.primary
    val s = base.secondary
    val t = base.tertiary
    val (np, ns, nt) = when (style) {
        DynamicPaletteStyle.DEFAULT -> Triple(p, s, t)
        DynamicPaletteStyle.VIBRANT -> Triple(
            p.tuneHsv(satMul = 1.40f),
            s.tuneHsv(satMul = 1.32f),
            t.tuneHsv(satMul = 1.32f),
        )
        DynamicPaletteStyle.EXPRESSIVE -> Triple(
            p.tuneHsv(fixedHue = 174f, satMul = 1.32f),
            s.tuneHsv(fixedHue = 198f, satMul = 1.2f),
            t.tuneHsv(fixedHue = 152f, satMul = 1.2f),
        )
        DynamicPaletteStyle.MUTED -> Triple(
            p.tuneHsv(satMul = 0.60f),
            s.tuneHsv(satMul = 0.60f),
            t.tuneHsv(satMul = 0.60f),
        )
        DynamicPaletteStyle.DEEP -> Triple(
            p.tuneHsv(fixedHue = 214f, satMul = 1.32f, valMul = 0.90f),
            s.tuneHsv(fixedHue = 224f, satMul = 1.2f, valMul = 0.92f),
            t.tuneHsv(fixedHue = 195f, satMul = 1.2f, valMul = 0.92f),
        )
        DynamicPaletteStyle.SUNSET -> Triple(
            p.tuneHsv(fixedHue = 16f, satMul = 1.40f),
            s.tuneHsv(fixedHue = 32f, satMul = 1.25f),
            t.tuneHsv(fixedHue = 350f, satMul = 1.2f),
        )
        DynamicPaletteStyle.EMERALD -> Triple(
            p.tuneHsv(fixedHue = 152f, satMul = 1.2f),
            s.tuneHsv(fixedHue = 127f, satMul = 1.1f),
            t.tuneHsv(fixedHue = 176f, satMul = 1.1f),
        )
        DynamicPaletteStyle.OCEAN -> Triple(
            p.tuneHsv(fixedHue = 198f, satMul = 1.25f),
            s.tuneHsv(fixedHue = 212f, satMul = 1.15f),
            t.tuneHsv(fixedHue = 180f, satMul = 1.15f),
        )
        DynamicPaletteStyle.LAVENDER -> Triple(
            p.tuneHsv(fixedHue = 232f, satMul = 1.18f),
            s.tuneHsv(fixedHue = 212f, satMul = 1.10f),
            t.tuneHsv(fixedHue = 250f, satMul = 1.10f),
        )
        DynamicPaletteStyle.AMBER -> Triple(
            p.tuneHsv(fixedHue = 38f, satMul = 1.40f),
            s.tuneHsv(fixedHue = 24f, satMul = 1.25f),
            t.tuneHsv(fixedHue = 52f, satMul = 1.20f),
        )
    }
    return buildColorSchemeFromTriple(np, ns, nt, dark)
}

// Legacy Brand Constants preserved for compatibility
const val SEED_YOUTUBE = "#FF0033"
const val SEED_NBTUBE = "#101010"
const val SEED_LAGOON = "#00677A"
const val SEED_CREAM_ROSE = "#833761"

data class ThemeChoice(val name: String, val hex: String, val isNew: Boolean = false)

val THEME_CHOICES = listOf(
    ThemeChoice("Default", "#6BA8A2", isNew = true),
    ThemeChoice("Crimson", "#D32F2F"),
    ThemeChoice("Ocean Blue", "#1E88E5"),
    ThemeChoice("Amethyst", "#7E57C2"),
    ThemeChoice("Emerald", "#2E7D32"),
    ThemeChoice("Sunset Gold", "#F9A825"),
)

val BRAND_THEMES = listOf(
    ThemeChoice("YouTube", SEED_YOUTUBE),
    ThemeChoice("Midnight", SEED_NBTUBE),
    ThemeChoice("Lagoon", SEED_LAGOON, isNew = true),
) + THEME_CHOICES

// Reactive Theme Settings (Part 10.1)
object ThemeSettings {
    private var prefs: SharedPreferences? = null
    val wallpaperAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    var themeMode by mutableStateOf(ThemeMode.AUTO)
        private set
    var amoledBlack by mutableStateOf(false)
        private set
    var amoledPlus by mutableStateOf(false)
        private set
    var dynamicColor by mutableStateOf(wallpaperAvailable)
        private set
    var dynamicPaletteStyle by mutableStateOf(DynamicPaletteStyle.DEFAULT)
        private set
    var paletteStyle by mutableStateOf(PaletteStyle.DEFAULT_TEAL)
        private set
    var customHue by mutableFloatStateOf(175f)
        private set
    var customSaturation by mutableFloatStateOf(0.68f)
        private set
    var customTint by mutableFloatStateOf(0.75f)
        private set
    var oneUiScale by mutableStateOf(false)
        private set
    var iconStyle by mutableStateOf(IconVisualStyle.TWO_TONE)
        private set
    var twoToneColorMode by mutableStateOf(TwoToneColorMode.DYNAMIC)
        private set
    var cardBorders by mutableStateOf(false)
        private set
    var boldHeaders by mutableStateOf(true)
        private set
    var titleScale by mutableStateOf(TitleSizePreset.LARGE)
        private set
    var textScale by mutableStateOf(TextScalePreset.MEDIUM)
        private set

    // Compatibility accessors
    var seed by mutableStateOf<String?>(null)
        private set
    val mode: String get() = themeMode.key
    val amoled: Boolean get() = amoledBlack

    private const val WALLPAPER_SENTINEL = "__wallpaper__"

    fun init(context: Context) {
        val p = context.getSharedPreferences("appearance", Context.MODE_PRIVATE).also { prefs = it }
        val savedMode = p.getString("mode", ThemeMode.AUTO.key)
        val wasAmoled = p.getBoolean("amoled", savedMode == "amoled")
        themeMode = if (savedMode == "amoled") ThemeMode.DARK else ThemeMode.fromKey(savedMode)
        amoledBlack = wasAmoled
        amoledPlus = p.getBoolean("amoled_plus", false)

        dynamicColor = p.getBoolean("dynamic_color", wallpaperAvailable) && wallpaperAvailable
        dynamicPaletteStyle = enumValueOrDefault(p.getString("dynamic_palette_style", null), DynamicPaletteStyle.DEFAULT)
        paletteStyle = enumValueOrDefault(p.getString("palette_style", null), PaletteStyle.DEFAULT_TEAL)
        customHue = p.getFloat("custom_hue", 175f).coerceIn(0f, 360f)
        customSaturation = p.getFloat("custom_saturation", 0.68f).coerceIn(0.2f, 1f)
        customTint = p.getFloat("custom_tint", 0.75f).coerceIn(0f, 1f)
        oneUiScale = p.getBoolean("one_ui_scale", false)
        iconStyle = enumValueOrDefault(p.getString("icon_style", null), IconVisualStyle.TWO_TONE)
        twoToneColorMode = enumValueOrDefault(p.getString("two_tone_color_mode", null), TwoToneColorMode.DYNAMIC)
        cardBorders = p.getBoolean("card_borders", false)
        boldHeaders = p.getBoolean("bold_headers", true)
        titleScale = enumValueOrDefault(p.getString("title_scale", null), TitleSizePreset.LARGE)
        textScale = enumValueOrDefault(p.getString("text_scale", null), TextScalePreset.MEDIUM)

        seed = if (dynamicColor) null else p.getString("seed", null)?.takeIf { it != WALLPAPER_SENTINEL }
    }

    private inline fun <reified T : Enum<T>> enumValueOrDefault(name: String?, fallback: T): T =
        if (name == null) fallback else runCatching { enumValueOf<T>(name) }.getOrDefault(fallback)

    fun chooseThemeMode(mode: ThemeMode) {
        themeMode = mode
        prefs?.edit()?.putString("mode", mode.key)?.apply()
    }

    fun chooseSurfaceMode(mode: ThemeMode, amoled: Boolean, plus: Boolean) {
        themeMode = mode
        amoledBlack = amoled
        amoledPlus = plus
        prefs?.edit()
            ?.putString("mode", mode.key)
            ?.putBoolean("amoled", amoled)
            ?.putBoolean("amoled_plus", plus)
            ?.apply()
    }

    fun chooseDynamicColor(on: Boolean) {
        val enabled = on && wallpaperAvailable
        dynamicColor = enabled
        if (enabled) seed = null
        prefs?.edit()?.putBoolean("dynamic_color", enabled)?.apply()
    }

    fun chooseDynamicPaletteStyle(style: DynamicPaletteStyle) {
        dynamicPaletteStyle = style
        prefs?.edit()?.putString("dynamic_palette_style", style.name)?.apply()
    }

    fun choosePaletteStyle(style: PaletteStyle) {
        paletteStyle = style
        dynamicColor = false
        seed = null
        prefs?.edit()
            ?.putString("palette_style", style.name)
            ?.putBoolean("dynamic_color", false)
            ?.putString("seed", "palette:${style.name}")
            ?.apply()
    }

    fun updateCustomColor(hue: Float, saturation: Float, tint: Float = customTint) {
        customHue = hue.coerceIn(0f, 360f)
        customSaturation = saturation.coerceIn(0.2f, 1f)
        customTint = tint.coerceIn(0f, 1f)
        paletteStyle = PaletteStyle.CUSTOM
        dynamicColor = false
        seed = null
        prefs?.edit()
            ?.putFloat("custom_hue", customHue)
            ?.putFloat("custom_saturation", customSaturation)
            ?.putFloat("custom_tint", customTint)
            ?.putString("palette_style", PaletteStyle.CUSTOM.name)
            ?.putBoolean("dynamic_color", false)
            ?.apply()
    }

    fun chooseOneUiScale(on: Boolean) {
        oneUiScale = on
        prefs?.edit()?.putBoolean("one_ui_scale", on)?.apply()
    }

    fun chooseIconStyle(style: IconVisualStyle) {
        iconStyle = style
        prefs?.edit()?.putString("icon_style", style.name)?.apply()
    }

    fun chooseTwoToneColorMode(mode: TwoToneColorMode) {
        twoToneColorMode = mode
        prefs?.edit()?.putString("two_tone_color_mode", mode.name)?.apply()
    }

    fun chooseCardBorders(on: Boolean) {
        cardBorders = on
        prefs?.edit()?.putBoolean("card_borders", on)?.apply()
    }

    fun chooseBoldHeaders(on: Boolean) {
        boldHeaders = on
        prefs?.edit()?.putBoolean("bold_headers", on)?.apply()
    }

    fun chooseTitleScale(preset: TitleSizePreset) {
        titleScale = preset
        prefs?.edit()?.putString("title_scale", preset.name)?.apply()
    }

    fun chooseTextScale(preset: TextScalePreset) {
        textScale = preset
        prefs?.edit()?.putString("text_scale", preset.name)?.apply()
    }

    // Legacy compatibility methods
    fun choose(seedHex: String?) {
        seed = seedHex
        if (seedHex == null && wallpaperAvailable) {
            chooseDynamicColor(true)
        } else {
            dynamicColor = false
            prefs?.edit()?.putBoolean("dynamic_color", false)?.putString("seed", seedHex ?: WALLPAPER_SENTINEL)?.apply()
        }
    }

    fun chooseMode(value: String) = chooseThemeMode(ThemeMode.fromKey(value))

    fun chooseAmoled(on: Boolean) {
        amoledBlack = on
        if (!on) amoledPlus = false
        prefs?.edit()?.putBoolean("amoled", on)?.putBoolean("amoled_plus", amoledPlus)?.apply()
    }
}

val LocalAppThemeSettings = staticCompositionLocalOf { ThemeSettings }

// Surface Mode Overrides (Part 2.2)
fun ColorScheme.amoled(): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceDim = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceBright = Color(0xFF1A1A1A),
    surfaceContainerLow = Color(0xFF0E0E10),
    surfaceContainer = Color(0xFF141416),
    surfaceContainerHigh = Color(0xFF1C1C1F),
    surfaceContainerHighest = Color(0xFF26262A),
    surfaceVariant = Color(0xFF26262A),
    outlineVariant = Color.White.copy(alpha = 0.16f),
)

fun ColorScheme.amoledPlus(): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceDim = Color.Black,
    surfaceBright = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color.Black,
    surfaceContainer = Color.Black,
    surfaceContainerHigh = Color.Black,
    surfaceContainerHighest = Color.Black,
    surfaceVariant = Color.Black,
    outlineVariant = Color.White.copy(alpha = 0.18f),
)

fun themedScheme(context: Context, seedHex: String?, dark: Boolean): ColorScheme {
    val base = when {
        ThemeSettings.dynamicColor && ThemeSettings.wallpaperAvailable -> {
            val sys = if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            applyDynamicPaletteStyle(sys, ThemeSettings.dynamicPaletteStyle, dark)
        }
        seedHex != null && seedHex.startsWith("#") -> {
            val parsed = runCatching { Color(android.graphics.Color.parseColor(seedHex)) }.getOrDefault(PaletteStyle.DEFAULT_TEAL.primarySeed)
            buildColorSchemeFromTriple(parsed, parsed, parsed, dark)
        }
        ThemeSettings.paletteStyle == PaletteStyle.CUSTOM -> {
            val (p, s, t) = customPaletteTriple(ThemeSettings.customHue, ThemeSettings.customSaturation)
            buildColorSchemeFromTriple(p, s, t, dark, ThemeSettings.customTint)
        }
        else -> {
            val p = ThemeSettings.paletteStyle
            buildColorSchemeFromTriple(p.primarySeed, p.secondarySeed, p.tertiarySeed, dark)
        }
    }
    return when {
        dark && ThemeSettings.amoledBlack && ThemeSettings.amoledPlus -> base.amoledPlus()
        dark && ThemeSettings.amoledBlack -> base.amoled()
        else -> base
    }
}

fun Modifier.themedPageBackground(
    scheme: ColorScheme,
    surface: Color = scheme.surface,
    dark: Boolean = true,
): Modifier = if (dark && ThemeSettings.amoledBlack) {
    drawBehind { drawRect(surface) }
} else {
    val topGlow = scheme.primary.copy(alpha = if (dark) 0.06f else 0.04f)
    val bottomGlow = scheme.tertiary.copy(alpha = if (dark) 0.04f else 0.03f)
    drawBehind {
        drawRect(surface)
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(topGlow, Color.Transparent),
                center = Offset(size.width * 0.2f, 0f),
                radius = size.maxDimension * 0.75f,
            ),
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(bottomGlow, Color.Transparent),
                center = Offset(size.width * 0.85f, size.height),
                radius = size.maxDimension * 0.65f,
            ),
        )
    }
}

@Composable
fun isDarkTheme(): Boolean = when (ThemeSettings.themeMode) {
    ThemeMode.DARK -> true
    ThemeMode.LIGHT -> false
    ThemeMode.AUTO -> isSystemInDarkTheme()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTheme(content: @Composable () -> Unit) = MyTubeTheme(content)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyTubeTheme(content: @Composable () -> Unit) {
    val dark = isDarkTheme()
    val context = LocalContext.current
    val scheme = themedScheme(context, ThemeSettings.seed, dark)
    val typography = buildExpressiveTypography(
        boldHeaders = ThemeSettings.boldHeaders,
        oneUiScale = ThemeSettings.oneUiScale,
        titleScale = ThemeSettings.titleScale,
        textScale = ThemeSettings.textScale,
    )
    SystemBars(dark, scheme.surface)
    MaterialTheme(colorScheme = scheme, shapes = ExpressiveShapes, typography = typography) {
        CompositionLocalProvider(
            LocalAppThemeSettings provides ThemeSettings,
            LocalRippleConfiguration provides null,
            LocalContentColor provides scheme.onSurface,
            LocalTextStyle provides LocalTextStyle.current.merge(OwnDirectionText),
            content = content,
        )
    }
}

internal val OwnDirectionText = TextStyle(textDirection = TextDirection.Content, textAlign = TextAlign.Left)

@Composable
fun rememberRtlLanguage(): Boolean {
    val locale = LocalConfiguration.current.locales[0]
    return remember(locale) {
        android.text.TextUtils.getLayoutDirectionFromLocale(locale) == android.view.View.LAYOUT_DIRECTION_RTL
    }
}

object StatusBarOverVideo {
    var on by mutableStateOf(false)
    var shorts by mutableStateOf(false)
}

@Composable
private fun SystemBars(dark: Boolean, windowBg: Color) {
    val view = LocalView.current
    if (view.isInEditMode) return
    val overVideo = StatusBarOverVideo.on || StatusBarOverVideo.shorts
    val navOverVideo = StatusBarOverVideo.shorts
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        WindowCompat.setDecorFitsSystemWindows(window, false)
        @Suppress("DEPRECATION")
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        @Suppress("DEPRECATION")
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !dark && !overVideo
        controller.isAppearanceLightNavigationBars = !dark && !navOverVideo
    }
    DisposableEffect(windowBg) {
        (view.context as? Activity)?.window?.setBackgroundDrawable(ColorDrawable(windowBg.toArgb()))
        onDispose { }
    }
}
