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
    val glyph = when {
        isOut -> Icons.Outlined.DoNotDisturbOn
        status == ExpiryStatus.EXPIRED -> Icons.Outlined.Warning
        status == ExpiryStatus.EXPIRING_SOON -> Icons.Outlined.Schedule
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
                imageVector = glyph,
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
) {
    val colors = LocalPantryColors.current
    val rtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
    val fontScale = LocalDensity.current.fontScale
    val largeFont = fontScale >= 1.5f
    // Arabic month names are long, so the columns take a wider share in Arabic
    // instead of squeezing the date into a clipped two-line stack.
    val columnWidth = 78.dp * fontScale.coerceAtMost(1.6f)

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
    val status = entry.expiryStatus(today, windowDays)
    val expiryParts = entry.expiryDate?.let { formatDateParts(it, locale) }
    val expiryText = expiryParts?.let { "${it.first} ${it.second}" } ?: stringResource(R.string.expiry_none)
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
    val quantityColor = when {
        entry.isOut -> MaterialTheme.colorScheme.error
        entry.isLow -> colors.warning
        else -> MaterialTheme.colorScheme.onSurface
    }

    // One spoken sentence per row, in reading order: name, place, quantity, status, date.
    val spoken = rowSpokenText(
        name = entry.name,
        place = place,
        quantity = listOfNotNull(quantityNumber, quantityUnit).joinToString(" "),
        statusDetail = expiryDetail,
        expiry = expiryText,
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
            .iosPressable(onClick)
            .semantics(mergeDescendants = true) { contentDescription = spoken }
            .heightIn(min = 44.dp)
            .padding(start = SeparatorInset, end = CardInset, top = 10.dp, bottom = 10.dp),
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
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                }
                if (place != null) {
                    Text(
                        text = place,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 18.dp * fontScale.coerceIn(1f, 2f)),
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
                    PartLine(
                        first = expiryParts?.first,
                        second = expiryParts?.second ?: expiryText.takeIf { expiryParts == null },
                        style = MaterialTheme.typography.bodyLarge,
                        color = expiryColor,
                        weight = if (emphasised) FontWeight.Medium else null,
                    )
                    if (expiryDetail != null) {
                        Text(
                            text = expiryDetail,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (emphasised) FontWeight.Medium else null,
                            color = expiryColor,
                            maxLines = 1,
                        )
                    }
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
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (place != null) {
                        Text(
                            text = place,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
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
                Spacer(Modifier.width(Spacing.sm))
                Column(
                    modifier = Modifier.width(columnWidth),
                    horizontalAlignment = Alignment.End,
                ) {
                    PartLine(
                        first = expiryParts?.first,
                        second = expiryParts?.second ?: expiryText.takeIf { expiryParts == null },
                        style = MaterialTheme.typography.bodyLarge,
                        color = expiryColor,
                        weight = if (emphasised) FontWeight.Medium else null,
                    )
                    if (expiryDetail != null) {
                        Text(
                            text = expiryDetail,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (emphasised) FontWeight.Medium else null,
                            color = expiryColor,
                            maxLines = 1,
                            textAlign = TextAlign.End,
                        )
                    }
                }
                if (showChevron) {
                    Spacer(Modifier.width(8.dp))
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
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        if (first != null) {
            Text(
                text = first,
                style = style.copy(fontFeatureSettings = "tnum"),
                fontWeight = weight,
                color = color,
                maxLines = 1,
            )
        }
        if (second != null) {
            if (first != null) Spacer(Modifier.width(4.dp))
            Text(text = second, style = style, color = color, maxLines = 1)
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
