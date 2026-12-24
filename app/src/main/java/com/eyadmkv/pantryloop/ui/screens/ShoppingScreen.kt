package com.eyadmkv.pantryloop.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eyadmkv.pantryloop.R
import com.eyadmkv.pantryloop.domain.NeedReason
import com.eyadmkv.pantryloop.domain.ShoppingItem
import com.eyadmkv.pantryloop.domain.ShoppingNeed
import com.eyadmkv.pantryloop.ui.components.EmptyState
import com.eyadmkv.pantryloop.ui.components.CardInset
import com.eyadmkv.pantryloop.ui.components.IosCheck
import com.eyadmkv.pantryloop.ui.components.IosLargeTitle
import com.eyadmkv.pantryloop.ui.components.IosSeparator
import com.eyadmkv.pantryloop.ui.components.SectionCard
import com.eyadmkv.pantryloop.ui.components.SeparatorInset
import com.eyadmkv.pantryloop.ui.components.iosPressable
import com.eyadmkv.pantryloop.ui.components.iosTint
import com.eyadmkv.pantryloop.ui.components.SectionHeader
import com.eyadmkv.pantryloop.ui.components.unitLabel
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
    modifier: Modifier = Modifier,
) {
    var draft by rememberSaveable { mutableStateOf("") }
    var purchasedOpen by rememberSaveable { mutableStateOf(true) }
    val colors = LocalPantryColors.current

    val unchecked = items.filter { !it.isChecked }
    val checked = items.filter { it.isChecked }

    Column(modifier = modifier.fillMaxSize()) {
        IosLargeTitle(
            title = stringResource(R.string.shopping_title),
            collapsedFraction = 0f,
            modifier = Modifier.statusBarsPadding(),
        ) {
            if (checked.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.shopping_clear_checked),
                    style = MaterialTheme.typography.labelLarge,
                    color = iosTint(),
                    modifier = Modifier
                        .iosPressable(onClearChecked)
                        .heightIn(min = 44.dp)
                        .padding(horizontal = 8.dp, vertical = 12.dp),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        SectionCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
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
        // The field is a control, the list is its own thing: a full 16dp between them.
        Spacer(Modifier.height(16.dp))

        LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (needs.isNotEmpty()) {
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

            if (unchecked.isEmpty() && checked.isEmpty() && needs.isEmpty()) {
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
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(start = Spacing.sm, end = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IosCheck(checked = item.isChecked, onToggle = onToggle)
        Column(modifier = Modifier.weight(1f)) {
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
            Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.action_delete))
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
