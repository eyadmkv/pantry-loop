package com.eyadmkv.pantryloop.ui.screens

import com.eyadmkv.pantryloop.ui.components.touchTarget
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DriveFileMove
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eyadmkv.pantryloop.R
import com.eyadmkv.pantryloop.data.StorageLocationEntity
import com.eyadmkv.pantryloop.data.UserPrefs
import com.eyadmkv.pantryloop.domain.InventoryEntry
import com.eyadmkv.pantryloop.domain.MovementKind
import com.eyadmkv.pantryloop.domain.MovementRecord
import com.eyadmkv.pantryloop.domain.StockState
import com.eyadmkv.pantryloop.domain.TrackingMode
import com.eyadmkv.pantryloop.ui.components.AmountSheet
import com.eyadmkv.pantryloop.ui.components.AmountSheetState
import com.eyadmkv.pantryloop.ui.components.CardInset
import com.eyadmkv.pantryloop.ui.components.IosActionSheet
import com.eyadmkv.pantryloop.ui.components.IosAlert
import com.eyadmkv.pantryloop.ui.components.IosChevron
import com.eyadmkv.pantryloop.ui.components.IosSectionHeader
import com.eyadmkv.pantryloop.ui.components.IosSeparator
import com.eyadmkv.pantryloop.ui.components.ItemQuantityStepper
import com.eyadmkv.pantryloop.ui.components.stepForUnit
import com.eyadmkv.pantryloop.ui.components.RowTransitionScope
import com.eyadmkv.pantryloop.ui.components.SectionCard
import com.eyadmkv.pantryloop.ui.components.SeparatorInset
import com.eyadmkv.pantryloop.ui.components.formatDate
import com.eyadmkv.pantryloop.ui.components.ExpirySheet
import com.eyadmkv.pantryloop.ui.components.iosPressable
import com.eyadmkv.pantryloop.ui.components.iosTint
import com.eyadmkv.pantryloop.ui.components.locationLabel
import com.eyadmkv.pantryloop.ui.components.stockStateLabel
import com.eyadmkv.pantryloop.ui.components.unitLabel
import com.eyadmkv.pantryloop.ui.theme.LocalPantryColors
import com.eyadmkv.pantryloop.ui.theme.Spacing
import com.eyadmkv.pantryloop.ui.theme.currentLocale
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DecimalStyle
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.layout.offset
import kotlin.math.roundToInt
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.text.style.TextAlign

/**
 * Item details in the iOS detail-screen pattern: a bar with back and edit, the
 * name as the large title with its quantity under it, then one grouped card per
 * concern (facts, state, actions, history) and the destructive action alone in
 * the last card.
 */
@OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)
@Composable
fun ItemDetailsScreen(
    entry: InventoryEntry,
    movements: List<MovementRecord>,
    prefs: UserPrefs,
    today: LocalDate,
    locations: List<StorageLocationEntity>,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onUsedUp: () -> Unit,
    onConsumeOne: () -> Unit,
    onConsumeAmount: (Double) -> Unit = {},
    onAdjustTo: (Double) -> Unit = {},
    onRecordWaste: (Double) -> Unit = {},
    /**
     * False when this screen is a pane rather than a route. A pane has nowhere to
     * go back to, because the list it came from is beside it, so it loses the back
     * arrow and keeps everything that acts on the item.
     */
    showBack: Boolean = true,
    onDelete: () -> Unit,
    onAddToShopping: () -> Unit,
    onSetState: (StockState) -> Unit,
    onMove: (String?) -> Unit,
    onSetExpiry: (LocalDate?) -> Unit = {},
    transition: RowTransitionScope? = null,
    modifier: Modifier = Modifier,
) {
    var confirmDelete by remember { mutableStateOf(false) }
    var moveOpen by remember { mutableStateOf(false) }
    var consumeOpen by remember { mutableStateOf(false) }
    var expiryOpen by remember { mutableStateOf(false) }
    var adjustOpen by remember { mutableStateOf(false) }
    var wasteOpen by remember { mutableStateOf(false) }
    val colors = LocalPantryColors.current
    val locale = currentLocale()
    val tint = iosTint()
    val place = locationLabel(entry.locationKey, entry.locationName)
    val status = entry.expiryStatus(today, entry.effectiveWindow(prefs.windowDays))

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .heightIn(min = 48.dp)
                .padding(horizontal = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showBack) {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                    Icon(
                        Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                        tint = tint,
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = stringResource(R.string.action_edit),
                style = MaterialTheme.typography.bodyLarge,
                color = tint,
                modifier = Modifier
                    .touchTarget()
                    .iosPressable(onEdit)
                    .padding(horizontal = Spacing.md, vertical = Spacing.md),
            )
        }

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            item {
                Column(
                    modifier = Modifier
                        .padding(horizontal = CardInset, vertical = Spacing.xs)
                        .let { base ->
                            if (transition != null) {
                                with(transition.shared) {
                                    base.sharedElement(
                                        state = rememberSharedContentState(key = "lot-${entry.lotId}"),
                                        animatedVisibilityScope = transition.animated,
                                    )
                                }
                            } else {
                                base
                            }
                        },
                ) {
                    Text(
                        text = entry.name,
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.size(2.dp))
                    if (entry.trackingMode == TrackingMode.QUANTITY) {
                        // The value lives between the buttons: one control, not a
                        // number with a pair of buttons parked beside it.
                        ItemQuantityStepper(
                            entry = entry,
                            onMinus = onConsumeOne,
                            onPlus = {
                                onAdjustTo((entry.quantity ?: 0.0) + stepForUnit(entry.unit))
                            },
                        )
                    } else {
                        Text(
                            text = stockStateLabel(entry.stockState ?: StockState.PLENTY),
                            style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            item {
                Spacer(Modifier.height(Spacing.md))
                SectionCard {
                    DetailRow(
                        label = stringResource(R.string.details_place),
                        value = place ?: stringResource(R.string.location_other),
                    )
                    // A leftover carries the day it was cooked as well as the date it
                    // should be used by, and both are named rather than one standing in
                    // for the other (DEC-035).
                    entry.madeOn?.let { made ->
                        IosSeparator()
                        DetailRow(
                            label = stringResource(R.string.details_made_on),
                            value = formatDate(made, locale),
                        )
                    }
                    IosSeparator()
                    DetailRow(
                        label = stringResource(
                            if (entry.madeOn != null) R.string.details_use_by else R.string.details_expiry,
                        ),
                        onClick = { expiryOpen = true },
                        value = entry.expiryDate?.let { formatDate(it, locale) } ?: stringResource(R.string.expiry_none),
                        valueColor = when (status) {
                            com.eyadmkv.pantryloop.domain.ExpiryStatus.EXPIRED -> MaterialTheme.colorScheme.error
                            com.eyadmkv.pantryloop.domain.ExpiryStatus.EXPIRING_SOON -> colors.warning
                            else -> MaterialTheme.colorScheme.onSurface
                        },
                        statusGlyph = when (status) {
                            com.eyadmkv.pantryloop.domain.ExpiryStatus.EXPIRED -> Icons.Outlined.Warning
                            com.eyadmkv.pantryloop.domain.ExpiryStatus.EXPIRING_SOON -> Icons.Outlined.Schedule
                            else -> null
                        },
                    )
                    entry.categoryName?.let { category ->
                        IosSeparator()
                        DetailRow(label = stringResource(R.string.details_category), value = category)
                    }
                    entry.notes?.takeIf { it.isNotBlank() }?.let { notes ->
                        IosSeparator()
                        DetailRow(label = stringResource(R.string.details_notes), value = notes)
                    }
                }
            }

            if (entry.trackingMode == TrackingMode.STOCK_STATE) {
                item {
                    IosSectionHeader(text = stringResource(R.string.details_stock_state))
                    SectionCard {
                        StockState.entries.forEachIndexed { index, state ->
                            val selected = entry.stockState == state
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .iosPressable { onSetState(state) }
                                    .heightIn(min = 48.dp)
                                    .padding(start = SeparatorInset, end = CardInset),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stockStateLabel(state),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                                if (selected) {
                                    Text(
                                        text = "✓",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = tint,
                                    )
                                }
                            }
                            if (index < StockState.entries.lastIndex) IosSeparator()
                        }
                    }
                }
            }

            item {
                IosSectionHeader(text = stringResource(R.string.details_actions))
                SectionCard {
                    ActionRow(
                        label = stringResource(R.string.details_used_up),
                        onClick = onUsedUp,
                    )
                    IosSeparator()
                    ActionRow(
                        label = stringResource(R.string.consume_title),
                        onClick = { consumeOpen = true },
                    )
                    IosSeparator()
                    ActionRow(
                        label = stringResource(R.string.adjust_title),
                        onClick = { adjustOpen = true },
                    )
                    IosSeparator()
                    ActionRow(
                        label = stringResource(R.string.waste_title),
                        onClick = { wasteOpen = true },
                    )
                    IosSeparator()
                    ActionRow(
                        label = stringResource(R.string.details_add_to_list),
                        icon = Icons.Outlined.ShoppingCart,
                        onClick = onAddToShopping,
                    )
                    IosSeparator()
                    ActionRow(
                        label = stringResource(R.string.details_move),
                        icon = Icons.Outlined.DriveFileMove,
                        onClick = { moveOpen = true },
                        trailingChevron = true,
                    )
                }
            }

            item {
                IosSectionHeader(text = stringResource(R.string.details_history))
                if (movements.isEmpty()) {
                    SectionCard {
                        Text(
                            text = stringResource(R.string.details_no_history),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = SeparatorInset, vertical = Spacing.md),
                        )
                    }
                } else {
                    SectionCard {
                        movements.forEachIndexed { index, movement ->
                            MovementRow(movement)
                            if (index < movements.lastIndex) IosSeparator()
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(Spacing.xl))
                SectionCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .iosPressable { confirmDelete = true }
                            .heightIn(min = 48.dp)
                            .padding(horizontal = SeparatorInset),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            Icons.Outlined.Delete,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(Spacing.sm))
                        Text(
                            text = stringResource(R.string.action_delete),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.details_delete_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = CardInset + Spacing.xs, vertical = Spacing.sm),
                )
                Spacer(Modifier.height(Spacing.xxl))
            }
        }
    }

    if (wasteOpen) {
        WasteAmountCard(
            entry = entry,
            onDismiss = { wasteOpen = false },
            onConfirm = { amount ->
                wasteOpen = false
                onRecordWaste(amount)
            },
        )
    }
    if (adjustOpen) {
        AdjustCountCard(
            entry = entry,
            onDismiss = { adjustOpen = false },
            onConfirm = { amount ->
                adjustOpen = false
                onAdjustTo(amount)
            },
        )
    }
    if (consumeOpen) {
        ConsumeAmountCard(
            entry = entry,
            onDismiss = { consumeOpen = false },
            onConfirm = { amount ->
                consumeOpen = false
                onConsumeAmount(amount)
            },
        )
    }
    if (moveOpen) {
        IosActionSheet(
            title = stringResource(R.string.details_move),
            options = locations.map { loc ->
                (locationLabel(loc.key, loc.name) ?: "") to {
                    moveOpen = false
                    onMove(loc.id)
                }
            },
            cancelLabel = stringResource(R.string.action_cancel),
            onCancel = { moveOpen = false },
        )
    }

    if (confirmDelete) {
        IosAlert(
            title = stringResource(R.string.details_delete_confirm),
            message = stringResource(R.string.details_delete_confirm_body, entry.name),
            confirmLabel = stringResource(R.string.action_delete),
            onConfirm = {
                confirmDelete = false
                onDelete()
            },
            dismissLabel = stringResource(R.string.action_cancel),
            onDismiss = { confirmDelete = false },
            destructive = true,
        )
    }

    if (expiryOpen) {
        ExpirySheet(
            selected = entry.expiryDate,
            today = today,
            onPick = { picked ->
                expiryOpen = false
                onSetExpiry(picked)
            },
            onDismiss = { expiryOpen = false },
        )
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
    statusGlyph: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.iosPressable(onClick) else Modifier)
            .heightIn(min = 48.dp)
            .padding(start = SeparatorInset, end = CardInset, top = Spacing.md, bottom = Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        if (statusGlyph != null) {
            Icon(
                imageVector = statusGlyph,
                contentDescription = null,
                tint = valueColor,
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(Spacing.xs))
        }
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
            fontWeight = if (statusGlyph != null) FontWeight.Medium else null,
            color = valueColor,
        )
    }
}

@Composable
private fun ActionRow(
    label: String,
    onClick: () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    trailingChevron: Boolean = false,
) {
    val tint = iosTint()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .iosPressable(onClick)
            .heightIn(min = 48.dp)
            .padding(start = SeparatorInset, end = CardInset),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(Spacing.md))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = tint,
            modifier = Modifier.weight(1f),
        )
        if (trailingChevron) IosChevron()
    }
}

private fun locationNameOf(id: String?): String = when (id) {
    null -> "—"
    "loc-pantry" -> "Pantry"
    "loc-fridge" -> "Fridge"
    "loc-freezer" -> "Freezer"
    else -> id
}

@Composable
private fun MovementRow(movement: MovementRecord) {
    val locale = currentLocale()
    val formatter = DateTimeFormatter.ofPattern("d MMM yyyy", locale).withDecimalStyle(DecimalStyle.STANDARD)
    val whenText = Instant.ofEpochMilli(movement.occurredAt)
        .atZone(ZoneId.systemDefault())
        .toLocalDate()
        .format(formatter)
    val label = when (movement.kind) {
        MovementKind.PURCHASE -> stringResource(R.string.movement_purchase)
        MovementKind.CONSUME -> stringResource(R.string.movement_consume)
        MovementKind.WASTE -> stringResource(R.string.movement_waste)
        MovementKind.ADJUSTMENT -> stringResource(R.string.movement_adjustment)
        MovementKind.TRANSFER -> stringResource(R.string.movement_transfer)
    }
    val detail = when {
        movement.kind == MovementKind.TRANSFER ->
            "${locationNameOf(movement.fromLocationId)} → ${locationNameOf(movement.toLocationId)}"
        movement.fromState != null || movement.toState != null ->
            "${movement.fromState?.name ?: "-"} → ${movement.toState?.name ?: "-"}"
        movement.quantityDelta != 0.0 -> {
            val sign = if (movement.quantityDelta > 0) "+" else ""
            val unit = movement.unit?.let { unitLabel(it) } ?: ""
            "$sign${InventoryEntry.formatQuantity(movement.quantityDelta)} $unit".trim()
        }
        else -> ""
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(start = SeparatorInset, end = CardInset, top = Spacing.sm, bottom = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(
                text = whenText,
                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (detail.isNotEmpty()) {
            Text(
                text = detail,
                style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

/**
 * Consume a typed amount. The amount is validated here before anything is written:
 * too much is refused with the available number in the message, never clamped, so
 * a mistyped 10 does not silently empty the shelf. The resulting quantity is shown
 * while typing, which is the "review the result" step user-flows §4 asks for.
 */
@Composable
fun ConsumeAmountCard(
    entry: InventoryEntry,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            ConsumeAmountSheetContent(entry = entry, onDismiss = onDismiss, onConfirm = onConfirm)
        }
    }
}

/**
 * The consume sheet: it rises from the bottom, sizes to its content, and swipes
 * down to dismiss with a visible grabber. The bar carries Cancel on the leading
 * side and Consume on the trailing side, the way a sheet does, not a card with
 * text buttons in its corner.
 */
@Composable
fun ConsumeAmountSheetContent(
    entry: InventoryEntry,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit,
) {
    val unit = entry.unit?.let { unitLabel(it) } ?: ""
    val available = entry.quantity ?: 0.0
    AmountSheet(
        title = stringResource(R.string.consume_title),
        confirmLabel = stringResource(R.string.consume_confirm),
        fieldLabel = stringResource(R.string.consume_amount_label),
        unit = unit,
        rule = { amount ->
            when {
                amount == null || amount <= 0.0 -> AmountSheetState(false, false, stringResource(R.string.consume_result, "${InventoryEntry.formatQuantity(available)} $unit"))
                amount > available -> AmountSheetState(
                    valid = false,
                    error = true,
                    helper = stringResource(R.string.consume_over, "${InventoryEntry.formatQuantity(available)} $unit"),
                )
                else -> AmountSheetState(
                    valid = true,
                    error = false,
                    helper = stringResource(R.string.consume_result, "${InventoryEntry.formatQuantity(available - amount)} $unit"),
                )
            }
        },
        onDismiss = onDismiss,
        onConfirm = onConfirm,
    )
}

/** Adjust to a counted amount: the sheet says what the stock will become. */
@Composable
fun AdjustCountCard(
    entry: InventoryEntry,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            AdjustCountSheetContent(entry = entry, onDismiss = onDismiss, onConfirm = onConfirm)
        }
    }
}

@Composable
fun AdjustCountSheetContent(
    entry: InventoryEntry,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit,
) {
    val unit = entry.unit?.let { unitLabel(it) } ?: ""
    val current = entry.quantity ?: 0.0
    AmountSheet(
        title = stringResource(R.string.adjust_title),
        confirmLabel = stringResource(R.string.adjust_save),
        fieldLabel = stringResource(R.string.adjust_label),
        unit = unit,
        rule = { amount ->
            when {
                amount == null -> AmountSheetState(false, false, stringResource(R.string.adjust_invalid, "-"))
                amount < 0.0 -> AmountSheetState(
                    valid = false,
                    error = true,
                    helper = stringResource(R.string.adjust_invalid, InventoryEntry.formatQuantity(amount)),
                )
                else -> {
                    val delta = amount - current
                    val word = when {
                        delta > 0.0 -> "+"
                        delta < 0.0 -> "-"
                        else -> ""
                    }
                    AmountSheetState(
                        valid = true,
                        error = false,
                        helper = stringResource(
                            R.string.adjust_result,
                            word + InventoryEntry.formatQuantity(kotlin.math.abs(delta)) + " " + unit,
                        ),
                    )
                }
            }
        },
        onDismiss = onDismiss,
        onConfirm = onConfirm,
    )
}

/** Record stock as thrown away. Its own movement kind, never a consume in disguise. */
@Composable
fun WasteAmountCard(
    entry: InventoryEntry,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            WasteAmountSheetContent(entry = entry, onDismiss = onDismiss, onConfirm = onConfirm)
        }
    }
}

@Composable
fun WasteAmountSheetContent(
    entry: InventoryEntry,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit,
) {
    val unit = entry.unit?.let { unitLabel(it) } ?: ""
    val available = entry.quantity ?: 0.0
    AmountSheet(
        title = stringResource(R.string.waste_title),
        confirmLabel = stringResource(R.string.waste_confirm),
        fieldLabel = stringResource(R.string.waste_label),
        unit = unit,
        rule = { amount ->
            when {
                amount == null || amount <= 0.0 -> AmountSheetState(
                    valid = false,
                    error = true,
                    helper = stringResource(R.string.waste_invalid),
                )
                amount > available -> AmountSheetState(
                    valid = false,
                    error = true,
                    helper = stringResource(R.string.consume_over, "${InventoryEntry.formatQuantity(available)} $unit"),
                )
                else -> AmountSheetState(
                    valid = true,
                    error = false,
                    helper = stringResource(R.string.waste_result, "${InventoryEntry.formatQuantity(available - amount)} $unit"),
                )
            }
        },
        onDismiss = onDismiss,
        onConfirm = onConfirm,
    )
}
