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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.shape.CircleShape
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
import com.eyadmkv.pantryloop.ui.components.ExpirySheet
import com.eyadmkv.pantryloop.ui.components.IosActionSheet
import com.eyadmkv.pantryloop.ui.components.expiryMeaning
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

/**
 * What a new batch of a food the app already knows should start from: how it is
 * measured, where it lives, and what it is filed under. Quantity is deliberately
 * absent, because the size of a new batch is genuinely new information.
 */
data class FoodDefaults(
    val name: String,
    val unit: MeasureUnit?,
    val locationKey: String?,
    val categoryId: String?,
)

/** Add or edit one item. Only the name and a stock value are required. */
@Composable
fun AddEditScreen(
    editing: InventoryEntry?,
    initialName: String,
    barcode: String?,
    existingFoods: List<FoodDefaults> = emptyList(),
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
        madeOn: java.time.LocalDate?,
        shelfLifeDays: Int?,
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
    // A leftover knows the day it was cooked and how long it keeps, and its expiry is
    // worked out from those two (DEC-032, DEC-033). The day opens on today, because a
    // leftover is normally entered the day it is made.
    var madeOn by remember(editing) { mutableStateOf(editing?.madeOn ?: LocalDate.now()) }
    var shelfLifeDays by remember(editing) {
        mutableStateOf(
            editing?.shelfLifeDays
                ?: com.eyadmkv.pantryloop.domain.DEFAULT_LEFTOVER_SHELF_LIFE_DAYS,
        )
    }
    // Set when the switch is turned off and a date the app had worked out is removed,
    // so the form can say what happened instead of a date silently vanishing.
    var derivedDateCleared by remember { mutableStateOf(false) }
    val derivedExpiry = com.eyadmkv.pantryloop.domain.leftoverExpiry(madeOn, shelfLifeDays)
    var categoryMenuOpen by remember { mutableStateOf(false) }
    var unitMenuOpen by remember { mutableStateOf(false) }
    // Once the person picks a unit themselves, the app stops guessing for them.
    var unitChosen by remember(editing) { mutableStateOf(false) }
    var locationChosen by remember(editing) { mutableStateOf(false) }
    var categoryChosen by remember(editing) { mutableStateOf(false) }
    var locationMenuOpen by remember { mutableStateOf(false) }
    var expirySheetOpen by remember { mutableStateOf(false) }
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
                .padding(horizontal = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.action_cancel),
                style = MaterialTheme.typography.bodyLarge,
                color = iosTint(),
                modifier = Modifier
                    .iosPressable(onBack)
                    .padding(horizontal = Spacing.md, vertical = Spacing.md),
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
                            if (isLeftover) derivedExpiry else expiry,
                            locationId,
                            notes.takeIf { it.isNotBlank() },
                            lowThresholdText.replace(',', '.').toDoubleOrNull(),
                            categoryId,
                            isLeftover,
                            if (isLeftover) madeOn else null,
                            if (isLeftover) shelfLifeDays else null,
                        )
                    }
                    .padding(horizontal = Spacing.md, vertical = Spacing.md),
            )
        }
        Text(
            text = stringResource(if (editing == null) R.string.add_title else R.string.edit_title),
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = CardInset, vertical = Spacing.xs),
        )
        Spacer(Modifier.height(Spacing.sm))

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
                    modifier = Modifier.padding(horizontal = CardInset, vertical = Spacing.xs),
                )
            }

            SectionCard {
                FormTextField(
                    label = stringResource(R.string.field_name),
                    value = name,
                    onValueChange = { name = it },
                    error = if (nameError) stringResource(R.string.validation_name_required) else null,
                )
                // A second batch of something already known: say so, so nobody
                // wonders whether they just created a duplicate. It is the same
                // food with its own lot, its own date and its own place.
                val existing = if (editing == null) {
                    existingFoods.firstOrNull {
                        name.isNotBlank() && com.eyadmkv.pantryloop.domain.sameName(it.name, name)
                    }
                } else {
                    null
                }
                if (existing != null) {
                    // A second batch starts from what the food already is: how it
                    // is measured, where it lives, what it is filed under. Each
                    // one stops inheriting the moment the person picks for
                    // themselves, so the app guesses once and then gets out of
                    // the way. Quantity is not inherited on purpose.
                    androidx.compose.runtime.LaunchedEffect(existing.name) {
                        if (!unitChosen && existing.unit != null) unit = existing.unit
                        if (!locationChosen) {
                            locations.firstOrNull { it.key == existing.locationKey }
                                ?.let { locationId = it.id }
                        }
                        if (!categoryChosen && existing.categoryId != null) {
                            categoryId = existing.categoryId
                        }
                    }
                    Text(
                        text = stringResource(R.string.add_another_batch, existing.name),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = SeparatorInset, end = CardInset, bottom = Spacing.md),
                    )
                }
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
                        .padding(Spacing.sm),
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

            SectionCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp)
                        .padding(start = SeparatorInset, end = CardInset, top = Spacing.sm, bottom = Spacing.sm),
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
                    IosSwitch(
                        checked = isLeftover,
                        onCheckedChange = { on ->
                            isLeftover = on
                            if (on) {
                                // The app takes the date over: whatever was typed is set
                                // aside and the rule decides while the switch is on.
                                expiry = null
                                derivedDateCleared = false
                            } else {
                                // Turning it off hands the date back. Only a date this
                                // app worked out is removed; a typed one stays (DEC-034).
                                val derived = derivedExpiry
                                if (derived != null && expiry == derived) {
                                    expiry = null
                                    derivedDateCleared = true
                                }
                            }
                        },
                    )
                }
                // A leftover does not ask for a date: it asks when it was made and how
                // long it keeps, and shows the date those two produce. These rows live in
                // the same card as the switch that turns them on, so the concept is named
                // once rather than by a header and a row saying the same words.
                if (isLeftover) {
                    MenuRow(
                        label = stringResource(R.string.field_made_on),
                        value = formatDate(madeOn, locale),
                        onClick = { expirySheetOpen = true },
                    )
                    IosSeparator()
                    ShelfLifeRow(
                        label = stringResource(R.string.field_keeps_for),
                        days = shelfLifeDays,
                        onChange = {
                            shelfLifeDays = it
                            derivedDateCleared = false
                        },
                    )
                    IosSeparator()
                    LeftoverUseBy(
                        date = derivedExpiry,
                        today = LocalDate.now(),
                        locale = locale,
                    )
                }
            }

            if (!isLeftover) {
                IosSectionHeader(text = stringResource(R.string.field_expiry))
                SectionCard {
                    MenuRow(
                        label = stringResource(R.string.field_expiry),
                        value = expiry?.let { formatDate(it, locale) } ?: stringResource(R.string.expiry_none_short),
                        onClick = { expirySheetOpen = true },
                    )
                    // What the date means, so a date is never just a date.
                    if (expiry != null) {
                        IosSeparator()
                        Text(
                            text = expiryMeaning(expiry!!, LocalDate.now()),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(
                                start = SeparatorInset,
                                end = CardInset,
                                top = 8.dp,
                                bottom = 8.dp,
                            ),
                        )
                    }
                    if (derivedDateCleared) {
                        IosSeparator()
                        Text(
                            text = stringResource(R.string.leftover_cleared),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(
                                start = SeparatorInset,
                                end = CardInset,
                                top = 8.dp,
                                bottom = 8.dp,
                            ),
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
            }

            IosSectionHeader(text = stringResource(R.string.field_notes))
            SectionCard {
                FormTextField(
                    label = stringResource(R.string.field_notes),
                    value = notes,
                    onValueChange = { notes = it },
                )
            }
            Spacer(Modifier.height(Spacing.xxl).navigationBarsPadding())
        }
    }

    // One interaction pattern for every choice: the app's own sheet, never a popup.
    if (unitMenuOpen) {
        IosActionSheet(
            title = stringResource(R.string.field_unit),
            options = MeasureUnit.entries.map { option ->
                unitLabel(option) to {
                    unit = option
                    unitChosen = true
                    unitMenuOpen = false
                }
            },
            cancelLabel = stringResource(R.string.action_cancel),
            onCancel = { unitMenuOpen = false },
            selectedIndex = unit?.let { MeasureUnit.entries.indexOf(it) },
        )
    }
    if (locationMenuOpen) {
        IosActionSheet(
            title = stringResource(R.string.field_location),
            options = locations.map { loc ->
                (locationLabel(loc.key, loc.name) ?: "") to {
                    locationId = loc.id
                    locationChosen = true
                    locationMenuOpen = false
                }
            },
            cancelLabel = stringResource(R.string.action_cancel),
            onCancel = { locationMenuOpen = false },
            selectedIndex = locations.indexOfFirst { it.id == locationId }.takeIf { it >= 0 },
        )
    }
    if (categoryMenuOpen) {
        IosActionSheet(
            title = stringResource(R.string.field_category),
            options = buildList {
                add(stringResource(R.string.category_none) to {
                    categoryId = null
                    categoryChosen = true
                    categoryMenuOpen = false
                })
                categories.forEach { category ->
                    add((categoryLabel(category.key, category.name) ?: "") to {
                        categoryId = category.id
                        categoryChosen = true
                        categoryMenuOpen = false
                    })
                }
            },
            cancelLabel = stringResource(R.string.action_cancel),
            onCancel = { categoryMenuOpen = false },
            // "No category" is the first row, so a null category is index 0.
            selectedIndex = categoryId?.let { id -> 1 + categories.indexOfFirst { it.id == id } } ?: 0,
        )
    }
    if (expirySheetOpen) {
        ExpirySheet(
            selected = if (isLeftover) madeOn else expiry,
            today = LocalDate.now(),
            onPick = { picked ->
                if (isLeftover) madeOn = picked else expiry = picked
                derivedDateCleared = false
                expirySheetOpen = false
            },
            onDismiss = { expirySheetOpen = false },
        )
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
            .padding(start = SeparatorInset, end = CardInset, top = Spacing.sm, bottom = Spacing.sm),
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
        Spacer(Modifier.width(Spacing.sm))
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

/**
 * How long a leftover keeps, in whole days.
 *
 * A stepper rather than a text field because the range is small and bounded
 * (DEC-033), and both buttons are 48dp so it works with a thumb. The bounds are
 * enforced here and again in the rule, so a stale value cannot escape either way.
 */
@Composable
private fun ShelfLifeRow(label: String, days: Int, onChange: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(start = SeparatorInset, end = CardInset, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        val canGoDown = days > com.eyadmkv.pantryloop.domain.MIN_LEFTOVER_SHELF_LIFE_DAYS
        val canGoUp = days < com.eyadmkv.pantryloop.domain.MAX_LEFTOVER_SHELF_LIFE_DAYS
        StepperButton(
            symbol = "−",
            description = stringResource(R.string.shelf_life_less),
            enabled = canGoDown,
            onClick = { if (canGoDown) onChange(days - 1) },
        )
        Text(
            text = pluralStringResource(
                R.plurals.shelf_life_days,
                days,
                String.format(java.util.Locale.US, "%d", days),
            ),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(min = 76.dp),
        )
        StepperButton(
            symbol = "+",
            description = stringResource(R.string.shelf_life_more),
            enabled = canGoUp,
            onClick = { if (canGoUp) onChange(days + 1) },
        )
    }
}

@Composable
private fun StepperButton(symbol: String, description: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .then(if (enabled) Modifier.iosPressable(onClick) else Modifier)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = symbol,
            style = MaterialTheme.typography.titleLarge,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
        )
    }
}

/**
 * The date the leftover rule produces, said in words.
 *
 * A use-by that has already passed is the case that actually happens, so it is
 * named: "Already past" in the error colour, with the date still shown. No negative
 * day count and no blank row.
 */
@Composable
private fun LeftoverUseBy(date: LocalDate?, today: LocalDate, locale: java.util.Locale) {
    val past = date != null && date.isBefore(today)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .padding(start = SeparatorInset, end = CardInset, top = Spacing.sm, bottom = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.leftover_use_by),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = date?.let { formatDate(it, locale) } ?: stringResource(R.string.expiry_none_short),
                style = MaterialTheme.typography.bodyLarge,
                color = if (past) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = when {
                    date == null -> ""
                    past -> stringResource(R.string.leftover_already_past)
                    else -> expiryMeaning(date, today)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = if (past) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
