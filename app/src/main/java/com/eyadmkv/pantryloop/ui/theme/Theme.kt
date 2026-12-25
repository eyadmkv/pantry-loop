package com.eyadmkv.pantryloop.ui.theme

import android.content.res.Configuration
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import com.eyadmkv.pantryloop.R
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
val LightAccent = Color(0xFF855800)
val LightDanger = Color(0xFFC4291C)        // red
val LightSuccess = Color(0xFF276749)
val LightBorder = Color(0xFFE7E8E5)
val LightFocus = Color(0xFF174A35)
val LightWarning = Color(0xFF855800)       // amber
val LightBorderControl = Color(0xFF9AA0A6)
val LightOnBrand = Color(0xFFFFFFFF)

// iOS-style surfaces: a grouped canvas, white cards, hairline separators.

/** surfaceRaised: sheets and thumbs. Dark mode lifts instead of tinting. */
val LightSurfaceRaised = Color(0xFFFFFFFF)
val DarkSurfaceRaised = Color(0xFF2C2C2E)

/**
 * controlSelected: the thumb inside a segmented control. In dark mode the fill is
 * translucent grey over a near-black card, so a raised surface of #2C2C2E on top of
 * it was invisible: the one thing the control says is which option is on, so the
 * thumb gets its own step above the track (DEC-044).
 */
val LightControlSelected = Color(0xFFFFFFFF)
val DarkControlSelected = Color(0xFF636366)

/** fill: the quiet control background. */
val LightFill = Color(0xFF767680).copy(alpha = 0.12f)
val DarkFill = Color(0xFF767680).copy(alpha = 0.24f)

/** label2 and label3. label3 is decorative only and never carries meaning. */
val LightLabel2 = Color(0xFF6C6C70)
val DarkLabel2 = Color(0xFFAEAEB2)
val LightLabel3 = Color(0xFFAEAEB2)
val DarkLabel3 = Color(0xFF636366)
val DarkSeparator = Color(0xFF545458).copy(alpha = 0.55f)
val DarkRed = Color(0xFFFF6961)
val DarkAmber = Color(0xFFFFB340)

val LightCanvas = Color(0xFFF2F2F7)          // bg
val LightCard = Color(0xFFFFFFFF)          // surface
// separator is 3C3C43 at 18% over the canvas
val LightSeparator = Color(0xFF3C3C43).copy(alpha = 0.18f)

/** The one tint token. iOS uses a single accent for interactive elements. */
val LightTint = Color(0xFF256548)          // accent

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
val DarkTint = Color(0xFF4FC08A)           // accent

/** Tokens that Material's ColorScheme has no slot for. */
data class PantryColors(
    val canvas: Color,
    val card: Color,
    val separator: Color,
    val tint: Color,
    val surfaceSubtle: Color,
    val warning: Color,
    val onBrand: Color,
    /** Raised surfaces: sheets, thumbs, menus. */
    val surfaceRaised: Color,
    /** Quiet control background. */
    val fill: Color,
    /** The thumb inside a segmented control. */
    val controlSelected: Color,
    /** Secondary and decorative-only labels. */
    val label2: Color,
    val label3: Color,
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
        surfaceRaised = LightSurfaceRaised,
        fill = LightFill,
        controlSelected = LightControlSelected,
        label2 = LightLabel2,
        label3 = LightLabel3,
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

/** Radius scale, from the spec: cards 24, sheets 34, alerts 32, controls round. */
object Radius {
    val small = 8.dp
    val medium = 12.dp
    val large = 16.dp
    val card = 24.dp
    val alert = 32.dp
    val sheet = 34.dp
    val full = 999.dp
}

/** Motion durations from design-system.md section 6 (120 to 200 ms). */
object Motion {
    const val fast = 120
    const val standard = 160
    const val slow = 200
}

/** Rows are 56 minimum, 72 when they carry two lines, per the spec. */
val RowMinHeight = 56.dp
val RowTwoLineHeight = 72.dp
/** Every touch target is at least 48. */
val TouchTarget = 48.dp

private val baseType = Typography()

/** Inter, with tabular figures wherever numbers sit in a column. */
val InterFamily = androidx.compose.ui.text.font.FontFamily(
    androidx.compose.ui.text.font.Font(R.font.inter_regular, androidx.compose.ui.text.font.FontWeight.Normal),
    androidx.compose.ui.text.font.Font(R.font.inter_semibold, androidx.compose.ui.text.font.FontWeight.SemiBold),
    androidx.compose.ui.text.font.Font(R.font.inter_bold, androidx.compose.ui.text.font.FontWeight.Bold),
)

/** The spec's scale: size/line height and weight. */
private fun spec(size: Int, line: Int, weight: FontWeight) = TextStyle(
    fontFamily = InterFamily,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    fontFeatureSettings = "tnum",
)

private val PantryTypography = Typography(
    // 34/41, 700. Large title.
    displayLarge = spec(34, 41, FontWeight.Bold),
    displayMedium = spec(34, 41, FontWeight.Bold),
    displaySmall = spec(34, 41, FontWeight.Bold),
    // 22/28, 700. Title 2.
    headlineLarge = spec(22, 28, FontWeight.Bold),
    headlineMedium = spec(22, 28, FontWeight.Bold),
    headlineSmall = spec(22, 28, FontWeight.Bold),
    // 17/22, 600. Headline.
    titleLarge = spec(17, 22, FontWeight.SemiBold),
    titleMedium = spec(17, 22, FontWeight.SemiBold),
    titleSmall = spec(17, 22, FontWeight.SemiBold),
    // 17/22, 400. Body.
    bodyLarge = spec(17, 22, FontWeight.Normal),
    // 15/20, 400. Subheadline.
    bodyMedium = spec(15, 20, FontWeight.Normal),
    // 13/18, 400. Footnote.
    bodySmall = spec(13, 18, FontWeight.Normal),
    // 11/13, 600. Tab label.
    labelSmall = spec(11, 13, FontWeight.SemiBold),
    labelMedium = spec(15, 20, FontWeight.Normal),
    labelLarge = spec(15, 20, FontWeight.SemiBold),
)

private val ArabicLineStyle = androidx.compose.ui.text.style.LineHeightStyle(
    alignment = androidx.compose.ui.text.style.LineHeightStyle.Alignment.Center,
    trim = androidx.compose.ui.text.style.LineHeightStyle.Trim.Both,
)

/** Arabic keeps its own leading; only the gap between lines comes down. */
private fun androidx.compose.ui.text.TextStyle.arabicTrimmed() = copy(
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
            surfaceRaised = DarkSurfaceRaised,
            fill = DarkFill,
            controlSelected = DarkControlSelected,
            label2 = DarkLabel2,
            label3 = DarkLabel3,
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
            surfaceRaised = LightSurfaceRaised,
            fill = LightFill,
            controlSelected = LightControlSelected,
            label2 = LightLabel2,
            label3 = LightLabel3,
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
