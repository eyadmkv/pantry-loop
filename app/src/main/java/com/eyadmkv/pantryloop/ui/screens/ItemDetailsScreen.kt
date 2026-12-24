package com.eyadmkv.pantryloop.ui.screens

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
import com.eyadmkv.pantryloop.ui.components.CardInset
import com.eyadmkv.pantryloop.ui.components.IosActionSheet
import com.eyadmkv.pantryloop.ui.components.IosAlert
import com.eyadmkv.pantryloop.ui.components.IosChevron
import com.eyadmkv.pantryloop.ui.components.IosSectionHeader
import com.eyadmkv.pantryloop.ui.components.IosSeparator
import com.eyadmkv.pantryloop.ui.components.RowTransitionScope
import com.eyadmkv.pantryloop.ui.components.SectionCard
import com.eyadmkv.pantryloop.ui.components.SeparatorInset
import com.eyadmkv.pantryloop.ui.components.formatDate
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
    onDelete: () -> Unit,
    onAddToShopping: () -> Unit,
    onSetState: (StockState) -> Unit,
    onMove: (String?) -> Unit,
    transition: RowTransitionScope? = null,
    modifier: Modifier = Modifier,
) {
    var confirmDelete by remember { mutableStateOf(false) }
    var moveOpen by remember { mutableStateOf(false) }
    val colors = LocalPantryColors.current
    val locale = currentLocale()
    val tint = iosTint()
    val place = locationLabel(entry.locationKey, entry.locationName)
    val status = entry.expiryStatus(today, prefs.windowDays)

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .heightIn(min = 44.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                    tint = tint,
                )
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = stringResource(R.string.action_edit),
                style = MaterialTheme.typography.bodyLarge,
                color = tint,
                modifier = Modifier
                    .iosPressable(onEdit)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            )
        }

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            item {
                Column(
                    modifier = Modifier
                        .padding(horizontal = CardInset, vertical = 4.dp)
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
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = when (entry.trackingMode) {
                                TrackingMode.QUANTITY -> entry.quantityLabel() ?: "0"
                                TrackingMode.STOCK_STATE -> stockStateLabel(entry.stockState ?: StockState.PLENTY)
                            },
                            style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                            color = if (entry.isOut) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                        )
                        if (entry.trackingMode == TrackingMode.QUANTITY) {
                            entry.unit?.let { unit ->
                                Spacer(Modifier.size(4.dp))
                                Text(
                                    text = unitLabel(unit),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(bottom = 2.dp),
                                )
                            }
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(12.dp))
                SectionCard {
                    DetailRow(
                        label = stringResource(R.string.details_place),
                        value = place ?: stringResource(R.string.location_other),
                    )
                    IosSeparator()
                    DetailRow(
                        label = stringResource(R.string.details_expiry),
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
                                    .heightIn(min = 44.dp)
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
                        label = stringResource(R.string.details_consume_one),
                        onClick = onConsumeOne,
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
                            modifier = Modifier.padding(horizontal = SeparatorInset, vertical = 12.dp),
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
                Spacer(Modifier.height(20.dp))
                SectionCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .iosPressable { confirmDelete = true }
                            .heightIn(min = 44.dp)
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
                        Spacer(Modifier.width(6.dp))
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
                    modifier = Modifier.padding(horizontal = CardInset + 4.dp, vertical = 8.dp),
                )
                Spacer(Modifier.height(Spacing.xxl))
            }
        }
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
}

@Composable
private fun DetailRow(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
    statusGlyph: androidx.compose.ui.graphics.vector.ImageVector? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .padding(start = SeparatorInset, end = CardInset, top = 10.dp, bottom = 10.dp),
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
            Spacer(Modifier.width(4.dp))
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
            .heightIn(min = 44.dp)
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
            Spacer(Modifier.width(10.dp))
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
            .heightIn(min = 44.dp)
            .padding(start = SeparatorInset, end = CardInset, top = 8.dp, bottom = 8.dp),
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
