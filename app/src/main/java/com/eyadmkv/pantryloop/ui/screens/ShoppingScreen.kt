package com.eyadmkv.pantryloop.ui.screens

import com.eyadmkv.pantryloop.ui.components.touchTarget
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import com.eyadmkv.pantryloop.domain.MeasureUnit
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.PlaylistAdd
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eyadmkv.pantryloop.R
import com.eyadmkv.pantryloop.domain.InventoryEntry
import com.eyadmkv.pantryloop.domain.NeedReason
import com.eyadmkv.pantryloop.domain.ShoppingItem
import com.eyadmkv.pantryloop.domain.ShoppingNeed
import com.eyadmkv.pantryloop.domain.shoppingListText
import com.eyadmkv.pantryloop.ui.components.EmptyState
import com.eyadmkv.pantryloop.ui.components.CardInset
import com.eyadmkv.pantryloop.ui.components.IosCheck
import com.eyadmkv.pantryloop.ui.components.IosActionSheet
import com.eyadmkv.pantryloop.ui.components.IosChevron
import com.eyadmkv.pantryloop.ui.components.IosLargeTitle
import com.eyadmkv.pantryloop.ui.components.IosSeparator
import com.eyadmkv.pantryloop.ui.components.SectionCard
import com.eyadmkv.pantryloop.ui.components.SkeletonRow
import com.eyadmkv.pantryloop.ui.components.SeparatorInset
import com.eyadmkv.pantryloop.ui.components.iosPressable
import com.eyadmkv.pantryloop.ui.components.iosTint
import com.eyadmkv.pantryloop.ui.components.SectionHeader
import com.eyadmkv.pantryloop.ui.components.unitLabel
import com.eyadmkv.pantryloop.ui.components.iosPressableRow
import com.eyadmkv.pantryloop.ui.theme.LocalPantryColors
import com.eyadmkv.pantryloop.ui.theme.Radius
import com.eyadmkv.pantryloop.ui.theme.Spacing

/**
 * Shopping. Unchecked first, purchased in a separate lower section. The generated
 * suggestions come from current stock and are offered, never added silently.
 */
@Composable
fun ShoppingScreen(
    items: List<ShoppingItem>,
    needs: List<ShoppingNeed>,
    onAdd: (String) -> Unit,
    onToggle: (ShoppingItem) -> Unit,
    onRemove: (ShoppingItem) -> Unit,
    onAddNeed: (ShoppingNeed) -> Unit,
    onAddAllNeeds: () -> Unit,
    onConvert: (ShoppingItem) -> Unit,
    onClearChecked: () -> Unit,
    onEditItem: (ShoppingItem, String, Double?, MeasureUnit?) -> Unit = { _, _, _, _ -> },
    /** The list as plain text, for sending to someone who does not have the app. */
    onShare: (String) -> Unit = {},
    /** Several items typed at once, from the quick-add sheet. */
    onAddMany: (List<com.eyadmkv.pantryloop.domain.QuickAddLine>) -> Unit = {},
    loaded: Boolean = true,
    modifier: Modifier = Modifier,
) {
    var draft by rememberSaveable { mutableStateOf("") }
    var purchasedOpen by rememberSaveable { mutableStateOf(true) }
    var editing by remember { mutableStateOf<ShoppingItem?>(null) }
    var quickAddOpen by remember { mutableStateOf(false) }
    var quickAddText by remember { mutableStateOf("") }
    val colors = LocalPantryColors.current

    val shareTitle = stringResource(R.string.shopping_title)
    // Built here, in composition, because the unit label is a string resource.
    val amountLabels = items.associate { item ->
        item.id to listOfNotNull(
            item.quantity?.let { InventoryEntry.formatQuantity(it) },
            item.unit?.let { unitLabel(it) },
        ).joinToString(" ")
    }
    val needsTitle = stringResource(R.string.shopping_share_needs)
    val unchecked = items.filter { !it.isChecked }
    val checked = items.filter { it.isChecked }

    if (quickAddOpen) {
        QuickAddSheet(
            text = quickAddText,
            onText = { quickAddText = it },
            onAdd = {
                val lines = com.eyadmkv.pantryloop.domain.parseQuickAdd(quickAddText)
                if (lines.isNotEmpty()) {
                    onAddMany(lines)
                    quickAddText = ""
                    quickAddOpen = false
                }
            },
            onDismiss = { quickAddOpen = false },
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        IosLargeTitle(
            title = stringResource(R.string.shopping_title),
            collapsedFraction = 0f,
            modifier = Modifier.statusBarsPadding(),
        ) {}
        Spacer(Modifier.height(8.dp))
        SectionCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .padding(start = SeparatorInset, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                    cursorBrush = SolidColor(iosTint()),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = ImeAction.Done),
                    modifier = Modifier.weight(1f),
                    decorationBox = { inner ->
                        Box {
                            if (draft.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.shopping_add_hint),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            inner()
                        }
                    },
                )
                IconButton(
                    onClick = {
                        if (draft.isNotBlank()) {
                            onAdd(draft.trim())
                            draft = ""
                        }
                    },
                    modifier = Modifier.size(44.dp),
                ) {
                    Icon(
                        Icons.Outlined.Add,
                        contentDescription = stringResource(R.string.shopping_add),
                        tint = iosTint(),
                    )
                }
            }
        }

        if (unchecked.isNotEmpty() || checked.isNotEmpty() || needs.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .iosPressableRow(colors.fill) {
                        val text = shoppingListText(
                            title = shareTitle,
                            toBuy = unchecked,
                            bought = checked,
                            needs = needs,
                            needsTitle = needsTitle,
                            quantityLabel = { item -> amountLabels[item.id].orEmpty() },
                        )
                        onShare(text)
                    }
                    .padding(horizontal = SeparatorInset, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Share,
                    contentDescription = null,
                    tint = colors.tint,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.shopping_share),
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.tint,
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .iosPressableRow(colors.fill) { quickAddOpen = true }
                .padding(horizontal = SeparatorInset, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.PlaylistAdd,
                contentDescription = null,
                tint = colors.tint,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.shopping_quick_add),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.tint,
            )
        }
        // The field is a control, the list is its own thing: a full 16dp between them.
        Spacer(Modifier.height(16.dp))

        LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (!loaded) {
                item(key = "skeleton") {
                    SectionCard {
                        repeat(5) { index ->
                            if (index > 0) IosSeparator()
                            SkeletonRow(height = 52.dp, leadingDot = true, trailing = false)
                        }
                    }
                }
            }
            if (loaded && needs.isNotEmpty()) {
                item(key = "needs-header") {
                    Surface(
                        color = colors.card,
                        shape = RoundedCornerShape(Radius.medium),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Spacing.lg, vertical = Spacing.sm),
                    ) {
                        Column(modifier = Modifier.padding(Spacing.md)) {
                            Text(
                                text = pluralStringResource(R.plurals.shopping_needs, needs.size, needs.size),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.size(Spacing.xs))
                            Text(
                                text = stringResource(R.string.shopping_needs_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.size(Spacing.sm))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = onAddAllNeeds) {
                                    Text(stringResource(R.string.shopping_add_all))
                                }
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
                items(needs, key = { "need-" + it.foodId }) { need ->
                    NeedRow(need = need, onAdd = { onAddNeed(need) })
                }
            }

            if (loaded && unchecked.isEmpty() && checked.isEmpty() && needs.isEmpty()) {
                item {
                    EmptyState(
                        title = stringResource(R.string.shopping_empty_title),
                        body = stringResource(R.string.shopping_empty_body),
                        actionLabel = null,
                        onAction = null,
                    )
                }
            }

            if (unchecked.isNotEmpty()) {
                item(key = "unchecked-card") {
                    SectionCard {
                        unchecked.forEachIndexed { index, item ->
                            ShoppingRow(
                                item = item,
                                onToggle = { onToggle(item) },
                                onRemove = { onRemove(item) },
                                onEdit = { editing = item },
                                onConvert = null,
                            )
                            if (index < unchecked.lastIndex) IosSeparator()
                        }
                    }
                }
            }

            if (checked.isNotEmpty()) {
                item(key = "purchased-header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { purchasedOpen = !purchasedOpen }
                            .padding(horizontal = Spacing.lg, vertical = Spacing.md),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = pluralStringResource(R.plurals.shopping_purchased, checked.size, checked.size),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = if (purchasedOpen) stringResource(R.string.action_hide) else stringResource(R.string.action_show),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        // The destructive action sits with the section it clears,
                        // not at the top of the page where nothing near it explains
                        // what it will take.
                        Spacer(Modifier.size(Spacing.md))
                        Text(
                            text = stringResource(R.string.shopping_clear_checked),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier
                                .iosPressable(onClearChecked)
                                .padding(vertical = 4.dp),
                        )
                    }
                }
                if (purchasedOpen) {
                    item(key = "checked-card") {
                        SectionCard {
                            checked.forEachIndexed { index, item ->
                                ShoppingRow(
                                    item = item,
                                    onToggle = { onToggle(item) },
                                    onRemove = { onRemove(item) },
                                    onEdit = { editing = item },
                                    onConvert = { onConvert(item) },
                                )
                                if (index < checked.lastIndex) IosSeparator()
                            }
                        }
                    }
                }
            }

            // Room for the floating capsule so the last row can scroll clear of it.
            item(key = "bottom-space") { Spacer(Modifier.height(132.dp)) }
        }
    }

}



@Composable
private fun ShoppingRow(
    item: ShoppingItem,
    onToggle: () -> Unit,
    onRemove: () -> Unit,
    onConvert: (() -> Unit)?,
    onEdit: () -> Unit = {},
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(start = Spacing.sm, end = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IosCheck(
            checked = item.isChecked,
            onToggle = onToggle,
            modifier = Modifier.testTag("shopping-check"),
        )
        // 16dp between the ring and the first letter, measured ink to ink. The
        // ring is 22dp inside a 24dp box, so 13dp here lands at 16.
        Spacer(Modifier.width(13.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                // Tapping the words edits them; the checkbox keeps its own tap.
                .iosPressable(onEdit)
                .padding(vertical = 8.dp),
        ) {
            Text(
                text = item.name,
                style = MaterialTheme.typography.bodyLarge,
                color = if (item.isChecked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                fontWeight = if (item.isChecked) FontWeight.Normal else FontWeight.Medium,
            )
            val amount = buildString {
                item.quantity?.let { append(com.eyadmkv.pantryloop.domain.InventoryEntry.formatQuantity(it)) }
                item.unit?.let { unit ->
                    if (isNotEmpty()) append(" ")
                    append(unitLabel(unit))
                }
            }
            if (amount.isNotEmpty()) {
                Text(
                    text = amount,
                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (onConvert != null) {
            IconButton(onClick = onConvert) {
                Icon(
                    Icons.Outlined.Inventory2,
                    contentDescription = stringResource(R.string.shopping_convert),
                )
            }
        }
        IconButton(onClick = onRemove) {
            Icon(
                Icons.Outlined.Delete,
                contentDescription = stringResource(R.string.action_delete),
                tint = MaterialTheme.colorScheme.error.copy(alpha = 0.75f),
            )
        }
    }
}

@Composable
private fun NeedRow(need: ShoppingNeed, onAdd: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(start = Spacing.lg, end = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = need.name,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = when (need.reason) {
                    NeedReason.OUT -> stringResource(R.string.need_out)
                    NeedReason.LOW -> stringResource(R.string.need_low)
                    NeedReason.MISSING -> stringResource(R.string.need_missing)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onAdd) {
            Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.shopping_add))
        }
    }
}

/** Edit one list entry: its name, and how much of it. */
@Composable
internal fun EditShoppingItemSheet(
    item: ShoppingItem,
    onDismiss: () -> Unit,
    onSave: (String, Double?, MeasureUnit?) -> Unit,
) {
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            EditShoppingItemSheetContent(item = item, onDismiss = onDismiss, onSave = onSave)
        }
    }
}

/** The sheet itself, without the dialog, so the render harness can capture it. */
@Composable
internal fun EditShoppingItemSheetContent(
    item: ShoppingItem,
    onDismiss: () -> Unit,
    onSave: (String, Double?, MeasureUnit?) -> Unit,
) {
    val colors = LocalPantryColors.current
    var name by remember(item.id) { mutableStateOf(item.name) }
    var quantity by remember(item.id) {
        mutableStateOf(item.quantity?.let { com.eyadmkv.pantryloop.domain.InventoryEntry.formatQuantity(it) } ?: "")
    }
    var unit by remember(item.id) { mutableStateOf(item.unit) }
    var unitMenuOpen by remember { mutableStateOf(false) }
    val parsed = quantity.replace(',', '.').toDoubleOrNull()
    val valid = name.isNotBlank()

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                    .background(colors.card)
                    .navigationBarsPadding()
                    .padding(bottom = 16.dp),
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 2.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .width(36.dp)
                            .height(5.dp)
                            .clip(RoundedCornerShape(50))
                            .background(colors.separator),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        style = MaterialTheme.typography.labelLarge,
                        color = iosTint(),
                        modifier = Modifier
                            .iosPressable(onDismiss)
                            .touchTarget().padding(horizontal = 12.dp, vertical = 14.dp),
                    )
                    Text(
                        text = stringResource(R.string.shopping_edit_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = stringResource(R.string.action_save),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (valid) iosTint() else iosTint().copy(alpha = 0.4f),
                        modifier = Modifier
                            .iosPressable { if (valid) onSave(name.trim(), parsed, unit) }
                            .touchTarget().padding(horizontal = 12.dp, vertical = 14.dp),
                    )
                }
                Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                    Text(
                        text = stringResource(R.string.field_name),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    BasicTextField(
                        value = name,
                        onValueChange = { name = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                        cursorBrush = SolidColor(iosTint()),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp)
                            .padding(vertical = 8.dp),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(colors.separator),
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = stringResource(R.string.field_quantity),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BasicTextField(
                            value = quantity,
                            onValueChange = { quantity = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = MaterialTheme.colorScheme.onSurface,
                                fontFeatureSettings = "tnum",
                            ),
                            cursorBrush = SolidColor(iosTint()),
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .padding(vertical = 8.dp),
                        )
                        Row(
                            modifier = Modifier
                                .iosPressable { unitMenuOpen = true }
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = unit?.let { unitLabel(it) } ?: "",
                                style = MaterialTheme.typography.bodyLarge,
                                color = iosTint(),
                            )
                            Spacer(Modifier.size(4.dp))
                            IosChevron(tint = iosTint())
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(colors.separator),
                    )
                    Spacer(Modifier.height(6.dp))
                }
            }

    if (unitMenuOpen) {
        IosActionSheet(
            title = stringResource(R.string.field_unit),
            options = MeasureUnit.entries.map { option ->
                unitLabel(option) to {
                    unit = option
                    unitMenuOpen = false
                }
            },
            cancelLabel = stringResource(R.string.action_cancel),
            onCancel = { unitMenuOpen = false },
            selectedIndex = unit?.let { MeasureUnit.entries.indexOf(it) },
        )
    }
}

/**
 * Several items at once: one per line, a quantity and a unit if there is one.
 *
 * A sheet rather than a screen because the work is pasting or typing a list, and
 * leaving the list you are building to do it would be worse than the form it saves.
 */
@Composable
private fun QuickAddSheet(
    text: String,
    onText: (String) -> Unit,
    onAdd: () -> Unit,
    onDismiss: () -> Unit,
) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        QuickAddSheetContent(text = text, onText = onText, onAdd = onAdd, onDismiss = onDismiss)
    }
}

/** The sheet's body, without the window, so it can be rendered and tested on its own. */
@Composable
internal fun QuickAddSheetContent(
    text: String,
    onText: (String) -> Unit,
    onAdd: () -> Unit,
    onDismiss: () -> Unit,
) {
    val parsed = com.eyadmkv.pantryloop.domain.parseQuickAdd(text)
    run {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(20.dp)) {
                Text(
                    text = stringResource(R.string.shopping_quick_add_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.shopping_quick_add_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                // The field is a field: the same fill and rounded edge every other
                // input in the app has, so three typed lines do not read as body text.
                val fieldColors = LocalPantryColors.current
                BasicTextField(
                    value = text,
                    onValueChange = onText,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                    cursorBrush = SolidColor(fieldColors.tint),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(fieldColors.fill)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("quick-add-field"),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = pluralStringResource(
                        R.plurals.shopping_quick_add_count,
                        parsed.size,
                        parsed.size,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    // Cancel is the way out, not the action: it does not wear the
                    // accent, so the screen has one primary.
                    TextButton(
                        onClick = onDismiss,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    ) {
                        Text(stringResource(R.string.action_cancel))
                    }
                    TextButton(onClick = onAdd, enabled = parsed.isNotEmpty()) {
                        Text(stringResource(R.string.shopping_quick_add_action))
                    }
                }
            }
        }
    }
}
