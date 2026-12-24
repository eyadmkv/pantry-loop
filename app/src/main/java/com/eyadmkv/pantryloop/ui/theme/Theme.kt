package com.eyadmkv.pantryloop.ui.theme

import android.content.res.Configuration
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eyadmkv.pantryloop.data.AppLanguage
import com.eyadmkv.pantryloop.data.AppTheme
import java.util.Locale

/**
 * Tokens from design/design-system.md. Feature code uses these, never raw hex.
 */

// Light
val LightBackground = Color(0xFFFDFDFC)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceSubtle = Color(0xFFF4F5F3)
val LightTextPrimary = Color(0xFF15181A)
val LightTextSecondary = Color(0xFF6C7176)
val LightBrand = Color(0xFF276749)
val LightBrandStrong = Color(0xFF174A35)
val LightAccent = Color(0xFF8A5A00)
val LightDanger = Color(0xFFB3261E)
val LightSuccess = Color(0xFF276749)
val LightBorder = Color(0xFFE7E8E5)
val LightFocus = Color(0xFF174A35)
val LightWarning = Color(0xFF8A5A00)
val LightBorderControl = Color(0xFF9AA0A6)
val LightOnBrand = Color(0xFFFFFFFF)

// iOS-style surfaces: a grouped canvas, white cards, hairline separators.
val LightCanvas = Color(0xFFF2F2F7)
val LightCard = Color(0xFFFFFFFF)
val LightSeparator = Color(0xFFD9D9DE)

/** The one tint token. iOS uses a single accent for interactive elements. */
val LightTint = Color(0xFF276749)

// Dark
val DarkBackground = Color(0xFF0F1112)
val DarkSurface = Color(0xFF16191A)
val DarkSurfaceSubtle = Color(0xFF1E2223)
val DarkTextPrimary = Color(0xFFF3F4F2)
val DarkTextSecondary = Color(0xFFA8AEAB)
val DarkBrand = Color(0xFF86C7A2)
val DarkBrandStrong = Color(0xFFB2DDBF)
val DarkAccent = Color(0xFFE0B055)
val DarkDanger = Color(0xFFF09186)
val DarkSuccess = Color(0xFF86C7A2)
val DarkBorder = Color(0xFF2A2E30)
val DarkFocus = Color(0xFFB2DDBF)
val DarkWarning = Color(0xFFE0B055)
val DarkBorderControl = Color(0xFF6E7573)
val DarkOnBrand = Color(0xFF0F1112)

val DarkCanvas = Color(0xFF000000)
val DarkCard = Color(0xFF1C1C1E)
val DarkSeparator = Color(0xFF38383A)
val DarkTint = Color(0xFF86C7A2)

/** Tokens that Material's ColorScheme has no slot for. */
data class PantryColors(
    val canvas: Color,
    val card: Color,
    val separator: Color,
    val tint: Color,
    val surfaceSubtle: Color,
    val warning: Color,
    val onBrand: Color,
    val border: Color,
    val borderControl: Color,
    val focus: Color,
    val success: Color,
    val isDark: Boolean,
)

val LocalAppLocale = staticCompositionLocalOf<Locale> { Locale.getDefault() }

val LocalPantryColors = staticCompositionLocalOf {
    PantryColors(
        canvas = LightCanvas,
        card = LightCard,
        separator = LightSeparator,
        tint = LightTint,
        surfaceSubtle = LightSurfaceSubtle,
        warning = LightWarning,
        onBrand = LightOnBrand,
        border = LightBorder,
        borderControl = LightBorderControl,
        focus = LightFocus,
        success = LightSuccess,
        isDark = false,
    )
}

/** Spacing scale, 4-unit base. */
object Spacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
    val xxxl = 32.dp
    val huge = 40.dp
}

/** Radius scale. */
object Radius {
    val small = 6.dp
    val medium = 10.dp
    val large = 16.dp
    val full = 999.dp
}

/** Motion durations from design-system.md section 6 (120 to 200 ms). */
object Motion {
    const val fast = 120
    const val standard = 160
    const val slow = 200
}

/** Height of the stock ledger row; it grows with font scale. */
val RowMinHeight = 64.dp

private val baseType = Typography()

/** SF's proportions: 17 body, 15 secondary, 20-22 headings, 34 large title. */
private fun sf(size: Int, weight: FontWeight = FontWeight.Normal, line: Int = size + 5) = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
)

val PantryTypography = Typography(
    displaySmall = sf(34, FontWeight.SemiBold, 41),
    titleLarge = sf(22, FontWeight.SemiBold, 28),
    titleMedium = sf(20, FontWeight.SemiBold, 25),
    titleSmall = sf(17, FontWeight.SemiBold, 22),
    bodyLarge = sf(17, FontWeight.Normal, 22),
    bodyMedium = sf(15, FontWeight.Normal, 20),
    bodySmall = sf(13, FontWeight.Normal, 18),
    labelLarge = sf(15, FontWeight.Medium, 20),
    labelMedium = sf(13, FontWeight.Normal, 18),
    labelSmall = sf(11, FontWeight.Normal, 13),
)

/**
 * The same scale in the Arabic face, so the two languages share proportions.
 *
 * Noto Sans Arabic carries taller ascent and descent metrics than the Latin face,
 * so without trimming its line boxes come out ~27% taller on one-line rows and
 * ~52% on two-line ones. includeFontPadding is off and the line box is trimmed
 * top and bottom, which brings the row rhythm back to the Latin one without
 * touching the glyph size.
 */
private val ArabicLineStyle = androidx.compose.ui.text.style.LineHeightStyle(
    alignment = androidx.compose.ui.text.style.LineHeightStyle.Alignment.Center,
    trim = androidx.compose.ui.text.style.LineHeightStyle.Trim.Both,
)

private fun androidx.compose.ui.text.TextStyle.arabicTrimmed() = copy(
    // Glyph size is untouched; only the leading between lines comes down, which is
    // where the Arabic face's taller metrics were costing a fifth of the list.
    lineHeight = (fontSize.value * 1.12f).sp,
    lineHeightStyle = ArabicLineStyle,
    platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false),
)

private fun Typography.inFamily(family: androidx.compose.ui.text.font.FontFamily) = Typography(
    displayLarge = displayLarge.copy(fontFamily = family).arabicTrimmed(),
    displayMedium = displayMedium.copy(fontFamily = family).arabicTrimmed(),
    displaySmall = displaySmall.copy(fontFamily = family).arabicTrimmed(),
    headlineLarge = headlineLarge.copy(fontFamily = family).arabicTrimmed(),
    headlineMedium = headlineMedium.copy(fontFamily = family).arabicTrimmed(),
    headlineSmall = headlineSmall.copy(fontFamily = family).arabicTrimmed(),
    titleLarge = titleLarge.copy(fontFamily = family).arabicTrimmed(),
    titleMedium = titleMedium.copy(fontFamily = family).arabicTrimmed(),
    titleSmall = titleSmall.copy(fontFamily = family).arabicTrimmed(),
    bodyLarge = bodyLarge.copy(fontFamily = family).arabicTrimmed(),
    bodyMedium = bodyMedium.copy(fontFamily = family).arabicTrimmed(),
    bodySmall = bodySmall.copy(fontFamily = family).arabicTrimmed(),
    labelLarge = labelLarge.copy(fontFamily = family).arabicTrimmed(),
    labelMedium = labelMedium.copy(fontFamily = family).arabicTrimmed(),
    labelSmall = labelSmall.copy(fontFamily = family).arabicTrimmed(),
)

private val PantryTypographyArabic = PantryTypography.inFamily(ArabicFontFamily)

private val LightScheme = lightColorScheme(
    primary = LightBrand,
    onPrimary = LightOnBrand,
    primaryContainer = LightSurfaceSubtle,
    onPrimaryContainer = LightBrandStrong,
    secondary = LightAccent,
    onSecondary = LightTextPrimary,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceSubtle,
    onSurfaceVariant = LightTextSecondary,
    outline = LightBorderControl,
    outlineVariant = LightBorder,
    error = LightDanger,
    onError = LightOnBrand,
    // Slots Material fills with its own baseline purple unless we name them.
    secondaryContainer = LightSurfaceSubtle,
    onSecondaryContainer = LightBrandStrong,
    tertiary = LightAccent,
    onTertiary = LightTextPrimary,
    tertiaryContainer = LightSurfaceSubtle,
    onTertiaryContainer = LightTextPrimary,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightSurface,
    surfaceContainer = LightSurface,
    surfaceContainerHigh = LightSurfaceSubtle,
    surfaceContainerHighest = LightSurfaceSubtle,
    inverseSurface = LightTextPrimary,
    inverseOnSurface = LightBackground,
)

private val DarkScheme = darkColorScheme(
    primary = DarkBrand,
    onPrimary = DarkOnBrand,
    primaryContainer = DarkSurfaceSubtle,
    onPrimaryContainer = DarkBrandStrong,
    secondary = DarkAccent,
    onSecondary = DarkBackground,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceSubtle,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkBorderControl,
    outlineVariant = DarkBorder,
    error = DarkDanger,
    onError = DarkBackground,
    secondaryContainer = DarkSurfaceSubtle,
    onSecondaryContainer = DarkBrandStrong,
    tertiary = DarkAccent,
    onTertiary = DarkBackground,
    tertiaryContainer = DarkSurfaceSubtle,
    onTertiaryContainer = DarkTextPrimary,
    surfaceContainerLowest = DarkBackground,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkSurfaceSubtle,
    surfaceContainerHighest = DarkSurfaceSubtle,
    inverseSurface = DarkTextPrimary,
    inverseOnSurface = DarkBackground,
)

@Composable
fun PantryLoopTheme(
    theme: AppTheme = AppTheme.SYSTEM,
    content: @Composable () -> Unit,
) {
    val dark = when (theme) {
        AppTheme.SYSTEM -> isSystemInDarkTheme()
        AppTheme.LIGHT -> false
        AppTheme.DARK -> true
    }
    val extras = if (dark) {
        PantryColors(
            canvas = DarkCanvas,
            card = DarkCard,
            separator = DarkSeparator,
            tint = DarkTint,
            surfaceSubtle = DarkSurfaceSubtle,
            warning = DarkWarning,
            onBrand = DarkOnBrand,
            border = DarkBorder,
            borderControl = DarkBorderControl,
            focus = DarkFocus,
            success = DarkSuccess,
            isDark = true,
        )
    } else {
        PantryColors(
            canvas = LightCanvas,
            card = LightCard,
            separator = LightSeparator,
            tint = LightTint,
            surfaceSubtle = LightSurfaceSubtle,
            warning = LightWarning,
            onBrand = LightOnBrand,
            border = LightBorder,
            borderControl = LightBorderControl,
            focus = LightFocus,
            success = LightSuccess,
            isDark = false,
        )
    }
    val arabic = LocalAppLocale.current.language == "ar"
    MaterialTheme(
        colorScheme = if (dark) DarkScheme else LightScheme,
        typography = if (arabic) PantryTypographyArabic else PantryTypography,
        content = {
            CompositionLocalProvider(LocalPantryColors provides extras, content = content)
        },
    )
}

/**
 * Switches the string resources and layout direction for the chosen language.
 * Arabic gets a real RTL layout; digits stay Western (DEC-030).
 */
@Composable
fun ProvideAppLanguage(language: AppLanguage, content: @Composable () -> Unit) {
    val base = LocalContext.current
    val locale = when (language) {
        AppLanguage.ENGLISH -> Locale("en")
        AppLanguage.ARABIC -> Locale("ar")
        AppLanguage.SYSTEM -> null
    }
    if (locale == null) {
        CompositionLocalProvider(LocalAppLocale provides Locale.getDefault(), content = content)
        return
    }
    val context = remember(locale) {
        val config = Configuration(base.resources.configuration).apply {
            setLocale(locale)
            setLayoutDirection(locale)
        }
        base.createConfigurationContext(config)
    }
    CompositionLocalProvider(
        LocalContext provides context,
        LocalAppLocale provides locale,
        androidx.compose.ui.platform.LocalLayoutDirection provides
            if (locale.language == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr,
        content = content,
    )
}

@Composable
fun currentLocale(): Locale = LocalAppLocale.current
