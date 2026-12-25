@file:OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)

package com.eyadmkv.pantryloop.ui.components

import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eyadmkv.pantryloop.R
import com.eyadmkv.pantryloop.domain.ExpiryStatus
import com.eyadmkv.pantryloop.domain.InventoryEntry
import com.eyadmkv.pantryloop.domain.MeasureUnit
import com.eyadmkv.pantryloop.domain.StockState
import com.eyadmkv.pantryloop.domain.TrackingMode
import com.eyadmkv.pantryloop.ui.theme.LocalPantryColors
import com.eyadmkv.pantryloop.ui.theme.Radius
import com.eyadmkv.pantryloop.ui.theme.RowMinHeight
import com.eyadmkv.pantryloop.ui.theme.Spacing
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DecimalStyle
import java.util.Locale
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.remember

private const val RLI = "\u2067"
private const val PDI = "\u2069"

/**
 * Wraps a mixed-script run in a right-to-left isolate so the digits stay on the
 * reading side of the word in Arabic, as design-system.md asks for mixed scripts.
 */
fun isolateRtl(text: String, rtl: Boolean): String = if (rtl) "$RLI$text$PDI" else text

/**
 * The two scopes a row needs to become the detail screen. Null when a row is rendered
 * outside a shared transition (previews, the screenshot harness), which is why the row
 * still draws without one.
 */
class RowTransitionScope(
    val shared: SharedTransitionScope,
    val animated: AnimatedContentScope,
)

/** Dates follow the app language, always with Western digits (DEC-030). */
fun formatDate(date: LocalDate, locale: Locale): String =
    date.format(DateTimeFormatter.ofPattern("d MMM", locale).withDecimalStyle(DecimalStyle.STANDARD))

/** Day and month as separate runs, so the number keeps its place in RTL. */
fun formatDateParts(date: LocalDate, locale: Locale): Pair<String, String> {
    val day = date.format(DateTimeFormatter.ofPattern("d", locale).withDecimalStyle(DecimalStyle.STANDARD))
    val month = date.format(DateTimeFormatter.ofPattern("MMM", locale).withDecimalStyle(DecimalStyle.STANDARD))
    return day to month
}

/** Units are stored as stable codes and shown in the reading language. */
@Composable
fun unitLabel(unit: MeasureUnit): String = when (unit) {
    MeasureUnit.GRAM -> stringResource(R.string.unit_gram)
    MeasureUnit.KILOGRAM -> stringResource(R.string.unit_kilogram)
    MeasureUnit.MILLILITER -> stringResource(R.string.unit_milliliter)
    MeasureUnit.LITER -> stringResource(R.string.unit_liter)
    MeasureUnit.PIECE -> stringResource(R.string.unit_piece)
    MeasureUnit.PACK -> stringResource(R.string.unit_pack)
}

@Composable
fun stockStateLabel(state: StockState): String = when (state) {
    StockState.PLENTY -> stringResource(R.string.stock_plenty)
    StockState.LOW -> stringResource(R.string.stock_low)
    StockState.OUT -> stringResource(R.string.stock_out)
}

@Composable
fun categoryLabel(key: String?, name: String?): String? = when {
    key == "produce" -> stringResource(R.string.category_produce)
    key == "dairy" -> stringResource(R.string.category_dairy)
    key == "grains" -> stringResource(R.string.category_grains)
    key == "protein" -> stringResource(R.string.category_protein)
    key == "frozen" -> stringResource(R.string.category_frozen)
    key == "other" -> stringResource(R.string.category_other)
    !name.isNullOrBlank() -> name
    else -> null
}

@Composable
fun locationLabel(key: String?, name: String?): String? = when {
    key == "pantry" -> stringResource(R.string.location_pantry)
    key == "fridge" -> stringResource(R.string.location_fridge)
    key == "freezer" -> stringResource(R.string.location_freezer)
    !name.isNullOrBlank() -> name
    else -> null
}

/**
 * The row's status marker: one leading column that carries expired, expiring or
 * out as a glyph, so status never depends on colour and never reads as part of a
 * number. The word itself is in the row's spoken sentence.
 */
@Composable
private fun StatusMarker(
    isOut: Boolean,
    status: ExpiryStatus,
    color: androidx.compose.ui.graphics.Color,
) {
    // One icon set across the app: our own Lucide drawables, never Material's.
    val glyph = when {
        isOut -> R.drawable.ic_ban
        status == ExpiryStatus.EXPIRED -> R.drawable.ic_alert_triangle
        status == ExpiryStatus.EXPIRING_SOON -> R.drawable.ic_clock
        else -> null
    }
    val description = when {
        isOut -> stringResource(R.string.stock_out)
        status == ExpiryStatus.EXPIRED -> stringResource(R.string.expiry_expired)
        status == ExpiryStatus.EXPIRING_SOON -> stringResource(R.string.expiry_soon)
        else -> null
    }
    // The marker scales with the text, or at 2.0 it becomes a speck beside 34sp type.
    val scale = androidx.compose.ui.platform.LocalDensity.current.fontScale.coerceIn(1f, 2f)
    Box(
        modifier = Modifier
            .width(18.dp * scale)
            .padding(top = (2 * scale).dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (glyph != null) {
            Icon(
                painter = androidx.compose.ui.res.painterResource(glyph),
                contentDescription = description,
                tint = color,
                modifier = Modifier.size(14.dp * scale),
            )
        }
    }
}

/**
 * The stock ledger row. Signature element of the product (design-direction.md):
 * name and place first, quantity and expiry in two fixed columns at the end with
 * tabular numerals. The columns mirror in RTL because the layout is logical
 * start/end, never absolute left/right.
 *
 * At large font scale the two columns wrap under the name and share the width
 * evenly, so they still line up down the list without squeezing the name.
 */
/**
 * The row stepper: minus, the number, plus. Steps follow the unit so a press is
 * meaningful for litres and for pieces alike. The minus is disabled at zero, and
 * tapping the number opens the item rather than editing in place.
 */
@Composable
private fun QuantityStepper(
    entry: InventoryEntry,
    onStep: (Double) -> Unit,
    valueWidth: Dp,
) {
    val quantity = entry.quantity ?: 0.0
    val step = stepFor(entry.unit)
    // One fixed-width block, so the minus, the value and the plus land in the same
    // columns on every row whatever the number or unit is.
    Row(
        modifier = Modifier.width(48.dp + 48.dp + valueWidth),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StepButton(
            icon = R.drawable.ic_minus,
            label = stringResource(R.string.details_consume_one),
            enabled = quantity > 0.0,
            onClick = { onStep(-minOf(step, quantity)) },
        )
        // Value and unit on one baseline: "2 pack". A stacked unit makes every row
        // two lines tall and the stepper rows stop lining up with the stock rows.
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = entry.quantityLabel() ?: "0",
                style = MaterialTheme.typography.bodyLarge.copy(
                    // Tabular figures: 1 and 8 take the same width, so the column lines up.
                    fontFeatureSettings = "tnum",
                ),
                color = if (entry.isOut) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            entry.unit?.let { unit ->
                Spacer(Modifier.width(Spacing.xs))
                // One size for the whole quantity, unit included, and quieter by
                // colour alone: the unit qualifies the number, it does not weigh
                // the same as the name, and size is not what separates them.
                Text(
                    text = unitLabel(unit),
                    style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
                    color = LocalPantryColors.current.label2,
                    maxLines = 1,
                )
            }
        }
        StepButton(
            icon = R.drawable.ic_plus,
            label = stringResource(R.string.step_add),
            enabled = true,
            onClick = { onStep(step) },
        )
    }
}

/**
 * The stepper's value cell, measured once from the widest unit the product can
 * show and the widest digits, never from the rows currently on screen. Measuring
 * the data would make the column a function of the data: one item with a longer
 * unit and every row's name column would narrow and the list would shift under
 * the person reading it. Add a unit to the enum and this follows it.
 */
@Composable
fun rememberStepperValueWidth(): Dp {
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    val density = LocalDensity.current
    val locale = com.eyadmkv.pantryloop.ui.theme.currentLocale()
    val valueStyle = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum")
    val unitStyle = MaterialTheme.typography.bodyMedium
    val units = MeasureUnit.values().map { unitLabel(it) }
    return remember(locale, valueStyle, unitStyle) {
        val digits = measurer.measure("888", valueStyle).size.width
        val unit = units.maxOf { measurer.measure(it, unitStyle).size.width }
        with(density) { (digits + 4.dp.roundToPx() + unit).toDp() } + 4.dp
    }
}

/**
 * The value's slot on the item screen, measured the same way: the widest unit the
 * product can show beside four digits, at the font scale in force.
 *
 * It is fixed so the two buttons cannot move. A value that grows a digit is the
 * one thing that would otherwise push the plus sideways mid-press, and a button
 * that slides under a finger is a button that gets pressed twice or missed.
 */
@Composable
fun rememberQuantitySlotWidth(): Dp {
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    val density = LocalDensity.current
    val locale = com.eyadmkv.pantryloop.ui.theme.currentLocale()
    val style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum")
    val units = MeasureUnit.values().map { unitLabel(it) }
    return remember(locale, style) {
        val digits = measurer.measure("8888", style).size.width
        val unit = units.maxOf { measurer.measure(it, style).size.width }
        with(density) { (digits + 4.dp.roundToPx() + unit).toDp() } + 8.dp
    }
}

/** Fallback for a caller that does not pass a measured cell. */
private val StepperValueWidth: Dp = 52.dp

// One fill capsule: minus, value and unit on one baseline, plus. Wide enough
// for "2 pack" without clipping, fixed so every row's columns line up.
private val StepperWidth = 44.dp + 44.dp + 52.dp

@Composable
private fun StepButton(
    icon: Int,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = LocalPantryColors.current
    // A step is a change to a number the person is watching, so the phone answers
    // the press the way a real control does. Only when the step happens: a tap on
    // the disabled minus says nothing, because nothing changed.
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    // The target is the box, 48dp square, and the glyph is centred in it: padding
    // the glyph out instead would leave two targets that meet in the middle and
    // neither would be a finger wide where it matters.
    Box(
        modifier = Modifier
            .size(48.dp)
            .then(
                if (enabled) {
                    Modifier.iosPressable {
                        haptics.performHapticFeedback(
                            androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove,
                        )
                        onClick()
                    }
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = androidx.compose.ui.res.painterResource(icon),
            contentDescription = label,
            // Enabled is the same ink for both buttons, so the pair reads as one
            // control. The accent stays off: a stepper adjusts, it is not the
            // screen's primary action. Disabled is a real step down in tone, not
            // the same grey at a lower alpha, so the state is visible without
            // pressing it.
            tint = if (enabled) {
                MaterialTheme.colorScheme.onSurface
            } else {
                colors.label3
            },
            modifier = Modifier.size(24.dp),
        )
    }
}

/**
 * The stepper where it has room: on the item screen. One control, not a value
 * with buttons beside it: minus, the value and its unit, plus, close enough to
 * read as a single object.
 */
@Composable
fun ItemQuantityStepper(
    entry: InventoryEntry,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
) {
    val quantity = entry.quantity ?: 0.0
    val slot = rememberQuantitySlotWidth()
    Row(verticalAlignment = Alignment.CenterVertically) {
        StepButton(
            icon = R.drawable.ic_minus,
            label = stringResource(R.string.details_consume_one),
            enabled = quantity > 0.0,
            onClick = onMinus,
        )
        // Both buttons are pinned by the slot between them: nine to ten adds a
        // digit and neither target moves. The text is centred in the slot and may
        // run into its own padding if a value ever outgrows four digits and the
        // longest unit, but it never pushes a button.
        Box(
            modifier = Modifier.width(slot),
            contentAlignment = Alignment.Center,
        ) {
        // Baseline, not bottom: the two runs are separate Text nodes, so their
        // boxes are aligned by whatever rule is set here. Aligning the boxes'
        // bottoms lines up their descents, not their baselines, and the digit
        // then sits low by however much the descents differ. Baseline alignment
        // is the rule that cannot drift when a style, a font or a script changes.
        Row {
            Text(
                text = entry.quantityLabel() ?: "0",
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                color = if (entry.isOut) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                modifier = Modifier.alignByBaseline(),
            )
            entry.unit?.let { unit ->
                Spacer(Modifier.width(Spacing.xs))
                // One size for the whole quantity, unit included: size is what
                // splits "3 pack" into a number and a word. The unit is quieter by
                // colour alone, which is the same relationship the list row uses.
                Text(
                    text = unitLabel(unit),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.alignByBaseline(),
                )
            }
        }
        }
        StepButton(
            icon = R.drawable.ic_plus,
            label = stringResource(R.string.step_add),
            enabled = true,
            onClick = onPlus,
        )
    }
}

/** How much one press of the stepper moves, by unit. */
fun stepForUnit(unit: MeasureUnit?): Double = stepFor(unit)

private fun stepFor(unit: MeasureUnit?): Double = when (unit) {
    MeasureUnit.GRAM, MeasureUnit.MILLILITER -> 100.0
    MeasureUnit.LITER, MeasureUnit.KILOGRAM -> 0.5
    else -> 1.0
}

@Composable
fun StockLedgerRow(
    entry: InventoryEntry,
    today: LocalDate,
    windowDays: Int,
    locale: Locale,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    transition: RowTransitionScope? = null,
    showPlace: Boolean = true,
    showChevron: Boolean = false,
    /** When set, a quantity-tracked row carries a stepper (design-system §1.3). */
    onStep: ((Double) -> Unit)? = null,
    /** The value cell, measured by the screen from the rows it is showing. */
    stepperValueWidth: Dp = StepperValueWidth,
) {
    val colors = LocalPantryColors.current
    val rtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
    val fontScale = LocalDensity.current.fontScale
    val largeFont = fontScale >= 1.5f
    // Arabic month names are long, so the columns take a wider share in Arabic
    // instead of squeezing the date into a clipped two-line stack.
    val columnWidth = 78.dp * fontScale.coerceAtMost(1.6f)
    // With a stepper the expiry column gives up width so a two-word name still fits.
    // One line, always, and never truncated: the column is measured from the widest
    // label this language can produce, so no date cell can ever end in an ellipsis.
    val expiryStyle = MaterialTheme.typography.bodyLarge
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    val density = LocalDensity.current
    // The same format in both languages, measured from real month names: the
    // column has to hold the longest one this language can produce, so it is
    // measured across the year rather than from a single sample.
    val monthSamples = remember(locale) {
        listOf(1, 5, 9, 12).map { month ->
            val parts = formatDateParts(LocalDate.of(2026, month, 24), locale)
            "${parts.first} ${parts.second}"
        }
    }
    val expiryCandidates = listOf(
        stringResource(R.string.expiry_today),
        stringResource(R.string.expiry_tomorrow),
        pluralStringResource(R.plurals.expiry_days, 2, 2),
        // No date is the normal case, so the row shows nothing at all there.
        // The words are still what a screen reader gets.
        "",
    ) + monthSamples
    val widestExpiry = remember(locale, expiryStyle, fontScale, expiryCandidates) {
        expiryCandidates.maxOf { label -> measurer.measure(label, expiryStyle).size.width }
    }
    val expiryColumnWidth = with(density) { widestExpiry.toDp() } + 2.dp

    val place = listOfNotNull(
        if (showPlace) locationLabel(entry.locationKey, entry.locationName) else null,
        if (entry.source == com.eyadmkv.pantryloop.domain.LotSource.LEFTOVER) {
            stringResource(R.string.leftover_label)
        } else {
            null
        },
    ).joinToString(" · ").ifBlank { null }
    val quantityNumber: String
    val quantityUnit: String?
    when (entry.trackingMode) {
        TrackingMode.QUANTITY -> {
            quantityNumber = entry.quantityLabel() ?: "0"
            quantityUnit = entry.unit?.let { unitLabel(it) }
        }
        TrackingMode.STOCK_STATE -> {
            quantityNumber = stockStateLabel(entry.stockState ?: StockState.PLENTY)
            quantityUnit = null
        }
    }
    val status = entry.expiryStatus(today, entry.effectiveWindow(windowDays))
    val expiryParts = entry.expiryDate?.let { formatDateParts(it, locale) }
    // One line has to hold the date in both languages. Arabic month names are long
    // enough to clip, so the row uses a numeric day/month there and keeps the
    // spelled month for the detail screen. Numerals stay Western in both (DEC-030).
    // One format in both languages: a month name, never a numeric pair that
    // reads as a fraction in Arabic ("1/2" for 1 February).
    val expiryText = entry.expiryDate?.let {
        expiryParts?.let { parts -> "${parts.first} ${parts.second}" }
    } ?: ""
    val emphasised = status == ExpiryStatus.EXPIRED || status == ExpiryStatus.EXPIRING_SOON
    val expiryColor = when (status) {
        ExpiryStatus.EXPIRED -> MaterialTheme.colorScheme.error
        ExpiryStatus.EXPIRING_SOON -> colors.warning
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val expiryDetail = when (status) {
        ExpiryStatus.EXPIRED -> stringResource(R.string.expiry_expired)
        ExpiryStatus.EXPIRING_SOON -> {
            val days = entry.daysUntil(today) ?: 0
            when {
                days <= 0 -> stringResource(R.string.expiry_today)
                days == 1L -> stringResource(R.string.expiry_tomorrow)
                else -> pluralStringResource(R.plurals.expiry_days, days.toInt(), days.toInt())
            }
        }
        ExpiryStatus.DATED, ExpiryStatus.NO_DATE -> null
    }
    // The one line the row shows. Expired items show their date: the triangle has
    // already said "expired", and the word would be the second half of that.
    val expiryLabel = when (status) {
        ExpiryStatus.EXPIRED, ExpiryStatus.DATED -> expiryText
        ExpiryStatus.EXPIRING_SOON -> expiryDetail ?: expiryText
        ExpiryStatus.NO_DATE -> ""
    }

    // Only the exception is marked. A healthy row's quantity is plain secondary text.
    val quantityColor = when {
        entry.isOut -> MaterialTheme.colorScheme.error
        entry.isLow -> colors.warning
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    // One spoken sentence per row, in reading order: name, place, quantity, status, date.
    val spoken = rowSpokenText(
        name = entry.name,
        place = place,
        quantity = listOfNotNull(quantityNumber, quantityUnit).joinToString(" "),
        statusDetail = expiryDetail,
        expiry = if (entry.expiryDate == null) stringResource(R.string.expiry_none) else expiryText,
    )

    val transitionModifier = if (transition != null) {
        with(transition.shared) {
            modifier.sharedElement(
                state = rememberSharedContentState(key = "lot-${entry.lotId}"),
                animatedVisibilityScope = transition.animated,
            )
        }
    } else {
        modifier
    }

    Column(
        modifier = transitionModifier
            .fillMaxWidth()
            .iosPressableRow(
                pressedColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) { contentDescription = spoken }
            // One height for every row, taken from the token the spec set for a
            // single-line row. The stepper is 44 tall, so 6 above and below holds it.
            .heightIn(min = RowMinHeight)
            .padding(start = SeparatorInset, end = CardInset, top = Spacing.sm, bottom = Spacing.sm),
    ) {
        if (largeFont) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.Top) {
                StatusMarker(
                    isOut = entry.isOut,
                    status = status,
                    color = if (entry.isOut) MaterialTheme.colorScheme.error else expiryColor,
                )
                Text(
                    text = entry.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    // Two lines, then an ellipsis. A row that grows is a smaller
                    // problem than a name cut after four words, and Arabic reaches
                    // that length far sooner than English does (DEC-053).
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                }
                if (place != null) {
                    Text(
                        text = place,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        // A place name can be a phrase too ("الرف العلوي في المخزن"),
                        // so it wraps to two lines rather than ending in an ellipsis.
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = Spacing.lg * fontScale.coerceIn(1f, 2f)),
                    )
                }
            }
            Spacer(Modifier.height(Spacing.sm))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    PartLine(
                        first = quantityNumber,
                        second = quantityUnit,
                        style = MaterialTheme.typography.bodyLarge,
                        color = quantityColor,
                        weight = if (entry.isOut) FontWeight.Medium else null,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = expiryLabel,
                        style = MaterialTheme.typography.bodyLarge,
                        color = expiryColor,
                        fontWeight = if (emphasised) FontWeight.Medium else null,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusMarker(
                    isOut = entry.isOut,
                    status = status,
                    color = if (entry.isOut) MaterialTheme.colorScheme.error else expiryColor,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.name,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        // Two lines, then an ellipsis: a long name wraps instead of
                        // being sliced after four words (DEC-053). Rows are a
                        // minimum height, not a fixed one, so the row grows with it.
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (place != null) {
                        Text(
                            text = place,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (onStep != null && entry.trackingMode == TrackingMode.QUANTITY) {
                    QuantityStepper(entry = entry, onStep = onStep, valueWidth = stepperValueWidth)
                } else if (onStep != null) {
                    // A stock-state row reserves the stepper block, and the word sits
                    // exactly where the number sits, so the column never moves.
                    Box(
                        modifier = Modifier.width(44.dp + 44.dp + stepperValueWidth),
                        contentAlignment = Alignment.CenterEnd,
                    ) {
                        Text(
                            text = quantityNumber,
                            style = MaterialTheme.typography.bodyLarge,
                            color = quantityColor,
                            fontWeight = if (entry.isOut) FontWeight.Medium else null,
                            maxLines = 1,
                            textAlign = TextAlign.End,
                            modifier = Modifier.padding(end = 44.dp),
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.width(columnWidth),
                        horizontalAlignment = Alignment.End,
                    ) {
                        PartLine(
                            first = quantityNumber,
                            second = quantityUnit,
                            style = MaterialTheme.typography.bodyLarge,
                            color = quantityColor,
                            weight = if (entry.isOut) FontWeight.Medium else null,
                        )
                    }
                }
                // A gap, or the quantity and the date read as one run of text
                // ("2 pack 14 Dec") now that the stepper is not there to part them.
                Spacer(Modifier.width(Spacing.md))
                Column(
                    modifier = Modifier.width(expiryColumnWidth),
                    horizontalAlignment = Alignment.End,
                ) {
                    Text(
                        text = expiryLabel,
                        style = MaterialTheme.typography.bodyLarge,
                        color = expiryColor,
                        fontWeight = if (emphasised) FontWeight.Medium else null,
                        maxLines = 1,
                        softWrap = false,
                        textAlign = TextAlign.End,
                    )
                }
                if (showChevron) {
                    Spacer(Modifier.width(2.dp))
                    IosChevron()
                }
            }
        }
    }
}

/**
 * Two runs on one line. Laid out as separate texts so the number keeps its place
 * on the reading side in Arabic instead of being reordered by the bidi algorithm.
 */
@Composable
fun PartLine(
    first: String?,
    second: String?,
    style: androidx.compose.ui.text.TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    weight: FontWeight? = null,
) {
    // Baseline again: a number and its unit are one line of text that happens to
    // be built from two runs. In Arabic the unit can come from a fallback font
    // whose descent differs from the digit's, and centring the boxes would then
    // put the two runs on two different baselines.
    Row(modifier = modifier) {
        if (first != null) {
            Text(
                text = first,
                style = style.copy(fontFeatureSettings = "tnum"),
                fontWeight = weight,
                color = color,
                maxLines = 1,
                modifier = Modifier.alignByBaseline(),
            )
        }
        if (second != null) {
            if (first != null) Spacer(Modifier.width(Spacing.xs))
            Text(
                text = second,
                style = style,
                color = color,
                maxLines = 1,
                modifier = Modifier.alignByBaseline(),
            )
        }
    }
}

@Composable
fun LedgerDivider(modifier: Modifier = Modifier) {
    val colors = LocalPantryColors.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(colors.border),
    )
}

/** A segmented control with words, never colour alone. Labels may take two lines. */
@Composable
fun SegmentedChoice(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalPantryColors.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(Radius.medium))
            .border(1.dp, colors.borderControl, RoundedCornerShape(Radius.medium)),
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                    .clickable { onSelect(index) }
                    .padding(vertical = Spacing.md, horizontal = Spacing.sm),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) colors.onBrand else MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/**
 * The sentence a screen reader gets for a row, in reading order:
 * name, place, quantity, status, date. Pure so the order can be tested.
 */
fun rowSpokenText(
    name: String,
    place: String?,
    quantity: String,
    statusDetail: String?,
    expiry: String,
): String = buildString {
    append(name)
    if (place != null) append(", ").append(place)
    append(", ").append(quantity)
    if (statusDetail != null) append(", ").append(statusDetail)
    append(", ").append(expiry)
}

/** Status line: an icon plus a word, so meaning never rests on colour alone. */
@Composable
fun StatusLine(
    text: String,
    color: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(Spacing.xs))
        Text(text = text, style = MaterialTheme.typography.bodyMedium, color = color)
    }
}

/** Small heading above a group of rows. */
@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier, trailing: String? = null) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.lg, vertical = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text.uppercase(java.util.Locale.getDefault()),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        if (trailing != null) {
            Text(
                text = trailing,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * The empty-state mark: three jars on a shelf, the same silhouette as the
 * launcher icon so the screen and the app icon are visibly one object. One grey,
 * three heights, no accent colour anywhere in the shape.
 */
@Composable
fun PantryIllustration(modifier: Modifier = Modifier) {
    val grey = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
    val shelfGrey = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f)
    androidx.compose.foundation.Canvas(modifier = modifier.size(width = 148.dp, height = 92.dp)) {
        val shelfY = size.height - 3.dp.toPx()
        drawLine(
            color = shelfGrey,
            start = androidx.compose.ui.geometry.Offset(0f, shelfY),
            end = androidx.compose.ui.geometry.Offset(size.width, shelfY),
            strokeWidth = 2.dp.toPx(),
            cap = androidx.compose.ui.graphics.StrokeCap.Round,
        )
        fun jar(centerX: Float, height: Float, width: Float) {
            val bottom = shelfY - 6.dp.toPx()
            val bodyH = height * 0.60f
            val bodyTop = bottom - bodyH
            val neckH = height * 0.14f
            val neckTop = bodyTop - neckH
            val lidH = height * 0.15f
            val lidTop = neckTop - lidH
            val radius = androidx.compose.ui.geometry.CornerRadius(width * 0.30f, width * 0.30f)
            // lid
            drawRoundRect(
                color = grey,
                topLeft = androidx.compose.ui.geometry.Offset(centerX - width * 0.31f, lidTop),
                size = androidx.compose.ui.geometry.Size(width * 0.62f, lidH),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(lidH * 0.35f, lidH * 0.35f),
            )
            // neck
            drawRect(
                color = grey,
                topLeft = androidx.compose.ui.geometry.Offset(centerX - width * 0.21f, neckTop),
                size = androidx.compose.ui.geometry.Size(width * 0.42f, neckH + 1f),
            )
            // body, shoulders rounded the same way as the icon
            drawRoundRect(
                color = grey,
                topLeft = androidx.compose.ui.geometry.Offset(centerX - width / 2f, bodyTop),
                size = androidx.compose.ui.geometry.Size(width, bodyH),
                cornerRadius = radius,
            )
        }
        jar(centerX = size.width * 0.5f, height = 62.dp.toPx(), width = 44.dp.toPx())
        jar(centerX = size.width * 0.5f - 48.dp.toPx(), height = 42.dp.toPx(), width = 32.dp.toPx())
        jar(centerX = size.width * 0.5f + 48.dp.toPx(), height = 32.dp.toPx(), width = 28.dp.toPx())
    }
}

/** Empty state with a next action, never an illustration on its own. */
@Composable
fun EmptyState(
    title: String,
    body: String,
    actionLabel: String?,
    onAction: (() -> Unit)?,
    modifier: Modifier = Modifier,
    centered: Boolean = false,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(Spacing.xxl),
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
    ) {
        PantryIllustration()
        Spacer(Modifier.height(Spacing.md))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = if (centered) androidx.compose.ui.text.style.TextAlign.Center else null,
        )
        Spacer(Modifier.height(Spacing.sm))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = if (centered) androidx.compose.ui.text.style.TextAlign.Center else null,
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(Spacing.lg))
            Button(onClick = onAction) {
                Text(actionLabel)
            }
        }
    }
}

/** One grey bar standing in for text that has not arrived yet. Static on purpose. */
@Composable
fun SkeletonBar(width: Dp, height: Dp = 12.dp) {
    val colors = LocalPantryColors.current
    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .clip(RoundedCornerShape(4.dp))
            .background(colors.separator),
    )
}

/**
 * One skeleton row for the whole app, at the height and column geometry of the
 * row it stands in for, so nothing moves when the data lands. A screen passes
 * what it needs; it never draws its own bars.
 */
@Composable
fun SkeletonRow(
    height: Dp = RowMinHeight,
    leadingDot: Boolean = false,
    lines: Int = 1,
    trailing: Boolean = true,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .padding(start = CardInset + SeparatorInset, end = CardInset),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingDot) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(LocalPantryColors.current.separator),
            )
            Spacer(Modifier.width(Spacing.md))
        }
        Column(modifier = Modifier.weight(1f)) {
            SkeletonBar(width = 132.dp, height = 15.dp)
            if (lines > 1) {
                Spacer(Modifier.height(Spacing.sm))
                SkeletonBar(width = 84.dp, height = 11.dp)
            }
        }
        if (trailing) {
            SkeletonBar(width = 44.dp, height = 15.dp)
        }
    }
}
