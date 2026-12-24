package com.eyadmkv.pantryloop.ui.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.eyadmkv.pantryloop.R
import com.eyadmkv.pantryloop.data.CategoryEntity
import com.eyadmkv.pantryloop.data.StorageLocationEntity
import com.eyadmkv.pantryloop.domain.InventoryEntry
import com.eyadmkv.pantryloop.domain.MeasureUnit
import com.eyadmkv.pantryloop.domain.StockState
import com.eyadmkv.pantryloop.domain.TrackingMode
import com.eyadmkv.pantryloop.ui.components.CapsuleSegmented
import com.eyadmkv.pantryloop.ui.components.CardInset
import com.eyadmkv.pantryloop.ui.components.IosChevron
import com.eyadmkv.pantryloop.ui.components.IosSectionHeader
import com.eyadmkv.pantryloop.ui.components.IosSeparator
import com.eyadmkv.pantryloop.ui.components.IosSwitch
import com.eyadmkv.pantryloop.ui.components.SectionCard
import com.eyadmkv.pantryloop.ui.components.SeparatorInset
import com.eyadmkv.pantryloop.ui.components.iosPressable
import com.eyadmkv.pantryloop.ui.components.iosTint
import com.eyadmkv.pantryloop.ui.components.formatDate
import com.eyadmkv.pantryloop.ui.components.categoryLabel
import com.eyadmkv.pantryloop.ui.components.locationLabel
import com.eyadmkv.pantryloop.ui.components.stockStateLabel
import com.eyadmkv.pantryloop.ui.components.unitLabel
import com.eyadmkv.pantryloop.ui.theme.Spacing
import com.eyadmkv.pantryloop.ui.theme.currentLocale
import java.time.LocalDate

/** Add or edit one item. Only the name and a stock value are required. */
@Composable
fun AddEditScreen(
    editing: InventoryEntry?,
    initialName: String,
    barcode: String?,
    locations: List<StorageLocationEntity>,
    categories: List<CategoryEntity>,
    onBack: () -> Unit,
    onSave: (
        name: String,
        mode: TrackingMode,
        quantity: Double?,
        unit: MeasureUnit?,
        state: StockState?,
        expiry: LocalDate?,
        locationId: String?,
        notes: String?,
        lowThreshold: Double?,
        categoryId: String?,
        isLeftover: Boolean,
    ) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = currentLocale()
    val context = LocalContext.current

    var name by remember(editing, initialName) { mutableStateOf(editing?.name ?: initialName) }
    var mode by remember(editing) { mutableStateOf(editing?.trackingMode ?: TrackingMode.QUANTITY) }
    var quantityText by remember(editing) {
        mutableStateOf(editing?.quantity?.let { InventoryEntry.formatQuantity(it) } ?: "1")
    }
    var unit by remember(editing) { mutableStateOf(editing?.unit ?: MeasureUnit.PIECE) }
    var state by remember(editing) { mutableStateOf(editing?.stockState ?: StockState.PLENTY) }
    var expiry by remember(editing) { mutableStateOf(editing?.expiryDate) }
    var locationId by remember(editing) { mutableStateOf(editing?.let { _ -> null } ?: locations.firstOrNull()?.id) }
    var notes by remember(editing) { mutableStateOf(editing?.notes ?: "") }
    var lowThresholdText by remember(editing) {
        mutableStateOf(editing?.lowThreshold?.let { InventoryEntry.formatQuantity(it) } ?: "")
    }
    var categoryId by remember(editing) { mutableStateOf(editing?.categoryId) }
    var isLeftover by remember(editing) {
        mutableStateOf(editing?.source == com.eyadmkv.pantryloop.domain.LotSource.LEFTOVER)
    }
    var categoryMenuOpen by remember { mutableStateOf(false) }
    var unitMenuOpen by remember { mutableStateOf(false) }
    var locationMenuOpen by remember { mutableStateOf(false) }
    var showErrors by remember { mutableStateOf(false) }

    val quantityValue = quantityText.replace(',', '.').toDoubleOrNull()
    val nameError = showErrors && name.isBlank()
    val quantityError = showErrors && mode == TrackingMode.QUANTITY && (quantityValue == null || quantityValue < 0)

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .heightIn(min = 44.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.action_cancel),
                style = MaterialTheme.typography.bodyLarge,
                color = iosTint(),
                modifier = Modifier
                    .iosPressable(onBack)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = stringResource(R.string.action_save),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = iosTint(),
                modifier = Modifier
                    .iosPressable {
                        showErrors = true
                        if (name.isBlank()) return@iosPressable
                        if (mode == TrackingMode.QUANTITY && (quantityValue == null || quantityValue < 0)) return@iosPressable
                        onSave(
                            name.trim(),
                            mode,
                            if (mode == TrackingMode.QUANTITY) quantityValue else null,
                            if (mode == TrackingMode.QUANTITY) unit else null,
                            if (mode == TrackingMode.STOCK_STATE) state else null,
                            expiry,
                            locationId,
                            notes.takeIf { it.isNotBlank() },
                            lowThresholdText.replace(',', '.').toDoubleOrNull(),
                            categoryId,
                            isLeftover,
                        )
                    }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            )
        }
        Text(
            text = stringResource(if (editing == null) R.string.add_title else R.string.edit_title),
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = CardInset, vertical = 4.dp),
        )
        Spacer(Modifier.height(8.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            if (barcode != null) {
                Text(
                    text = stringResource(R.string.add_from_barcode, barcode),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = CardInset, vertical = 4.dp),
                )
            }

            SectionCard {
                FormTextField(
                    label = stringResource(R.string.field_name),
                    value = name,
                    onValueChange = { name = it },
                    error = if (nameError) stringResource(R.string.validation_name_required) else null,
                )
            }

            IosSectionHeader(text = stringResource(R.string.field_tracking))
            SectionCard {
                CapsuleSegmented(
                    options = listOf(
                        stringResource(R.string.tracking_quantity),
                        stringResource(R.string.tracking_stock),
                    ),
                    selectedIndex = if (mode == TrackingMode.QUANTITY) 0 else 1,
                    onSelect = { mode = if (it == 0) TrackingMode.QUANTITY else TrackingMode.STOCK_STATE },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                )
            }

            if (mode == TrackingMode.QUANTITY) {
                IosSectionHeader(text = stringResource(R.string.field_quantity))
                SectionCard {
                    FormTextField(
                        label = stringResource(R.string.field_quantity),
                        value = quantityText,
                        onValueChange = { quantityText = it },
                        numeric = true,
                        error = if (quantityError) stringResource(R.string.validation_quantity_required) else null,
                    )
                    IosSeparator()
                    MenuRow(
                        label = stringResource(R.string.field_unit),
                        value = unit?.let { unitLabel(it) } ?: stringResource(R.string.field_unit),
                        onClick = { unitMenuOpen = true },
                    )
                    DropdownMenu(expanded = unitMenuOpen, onDismissRequest = { unitMenuOpen = false }) {
                        MeasureUnit.entries.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(unitLabel(option)) },
                                onClick = {
                                    unit = option
                                    unitMenuOpen = false
                                },
                            )
                        }
                    }
                    IosSeparator()
                    FormTextField(
                        label = stringResource(R.string.field_low_threshold),
                        value = lowThresholdText,
                        onValueChange = { lowThresholdText = it },
                        numeric = true,
                        hint = stringResource(R.string.field_low_threshold_hint),
                    )
                }
            } else {
                IosSectionHeader(text = stringResource(R.string.details_stock_state))
                SectionCard {
                    StockState.entries.forEachIndexed { index, option ->
                        val selected = state == option
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .iosPressable { state = option }
                                .heightIn(min = 44.dp)
                                .padding(start = SeparatorInset, end = CardInset),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stockStateLabel(option),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            if (selected) {
                                Text("✓", style = MaterialTheme.typography.bodyLarge, color = iosTint())
                            }
                        }
                        if (index < StockState.entries.lastIndex) IosSeparator()
                    }
                }
            }

            IosSectionHeader(text = stringResource(R.string.field_expiry))
            SectionCard {
                MenuRow(
                    label = stringResource(R.string.field_expiry),
                    value = expiry?.let { formatDate(it, locale) } ?: stringResource(R.string.field_expiry_pick),
                    onClick = {
                        val initial = expiry ?: LocalDate.now()
                        DatePickerDialog(
                            context,
                            { _, year, month, day -> expiry = LocalDate.of(year, month + 1, day) },
                            initial.year,
                            initial.monthValue - 1,
                            initial.dayOfMonth,
                        ).show()
                    },
                )
                if (expiry != null) {
                    IosSeparator()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .iosPressable { expiry = null }
                            .heightIn(min = 44.dp)
                            .padding(horizontal = SeparatorInset),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.field_expiry_clear),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }

            IosSectionHeader(text = stringResource(R.string.field_location))
            SectionCard {
                MenuRow(
                    label = stringResource(R.string.field_location),
                    value = locations.firstOrNull { it.id == locationId }
                        ?.let { locationLabel(it.key, it.name) }
                        ?: stringResource(R.string.field_location),
                    onClick = { locationMenuOpen = true },
                )
                DropdownMenu(expanded = locationMenuOpen, onDismissRequest = { locationMenuOpen = false }) {
                    locations.forEach { loc ->
                        DropdownMenuItem(
                            text = { Text(locationLabel(loc.key, loc.name) ?: "") },
                            onClick = {
                                locationId = loc.id
                                locationMenuOpen = false
                            },
                        )
                    }
                }
            }

            IosSectionHeader(text = stringResource(R.string.field_category))
            SectionCard {
                MenuRow(
                    label = stringResource(R.string.field_category),
                    value = categories.firstOrNull { it.id == categoryId }
                        ?.let { categoryLabel(it.key, it.name) }
                        ?: stringResource(R.string.category_none),
                    onClick = { categoryMenuOpen = true },
                )
                DropdownMenu(expanded = categoryMenuOpen, onDismissRequest = { categoryMenuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.category_none)) },
                        onClick = {
                            categoryId = null
                            categoryMenuOpen = false
                        },
                    )
                    categories.forEach { category ->
                        DropdownMenuItem(
                            text = { Text(categoryLabel(category.key, category.name) ?: "") },
                            onClick = {
                                categoryId = category.id
                                categoryMenuOpen = false
                            },
                        )
                    }
                }
            }

            IosSectionHeader(text = stringResource(R.string.field_leftover))
            SectionCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp)
                        .padding(start = SeparatorInset, end = CardInset, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.field_leftover),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.field_leftover_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IosSwitch(checked = isLeftover, onCheckedChange = { isLeftover = it })
                }
            }

            IosSectionHeader(text = stringResource(R.string.field_notes))
            SectionCard {
                FormTextField(
                    label = stringResource(R.string.field_notes),
                    value = notes,
                    onValueChange = { notes = it },
                )
            }
            Spacer(Modifier.height(Spacing.xxl))
        }
    }
}

/** An iOS form row: a small grey label above an editable value. */
@Composable
private fun FormTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    numeric: Boolean = false,
    hint: String? = null,
    error: String? = null,
) {
    val tint = iosTint()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = SeparatorInset, end = CardInset, top = 8.dp, bottom = 8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
            cursorBrush = SolidColor(tint),
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                keyboardType = if (numeric) KeyboardType.Decimal else KeyboardType.Text,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp),
        )
        if (error != null) {
            Text(
                text = error,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        } else if (hint != null) {
            Text(
                text = hint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** An iOS menu row: label on the leading edge, current value and chevron trailing. */
@Composable
private fun MenuRow(label: String, value: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .iosPressable(onClick)
            .heightIn(min = 44.dp)
            .padding(start = SeparatorInset, end = CardInset),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(6.dp))
        IosChevron()
    }
}

@Composable
private fun LedgerDividerLine() {
    val colors = com.eyadmkv.pantryloop.ui.theme.LocalPantryColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .padding(horizontal = 0.dp),
    ) {
        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(color = colors.border)
        }
    }
}
