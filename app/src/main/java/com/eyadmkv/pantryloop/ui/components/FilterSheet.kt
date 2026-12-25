package com.eyadmkv.pantryloop.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.eyadmkv.pantryloop.R
import com.eyadmkv.pantryloop.data.CategoryEntity
import com.eyadmkv.pantryloop.data.StorageLocationEntity
import com.eyadmkv.pantryloop.domain.InventoryFilter
import com.eyadmkv.pantryloop.domain.InventorySort
import com.eyadmkv.pantryloop.domain.TrackingMode
import com.eyadmkv.pantryloop.domain.UrgencyTier
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import com.eyadmkv.pantryloop.ui.theme.LocalPantryColors
import com.eyadmkv.pantryloop.ui.theme.Motion
import com.eyadmkv.pantryloop.ui.theme.Spacing

/**
 * Filter, in the one sheet the app has (rule three: never two surfaces stacked).
 *
 * Every facet has the same shape: a group of options, one of them selected, and
 * the first option is what "no filter here" looks like. That is what makes a
 * filter removable on its own: you pick that facet's All and the others stay.
 * Changes apply as they are tapped, so Done only closes.
 */
@Composable
fun FilterSheet(
    filter: InventoryFilter,
    categories: List<CategoryEntity>,
    locations: List<StorageLocationEntity>,
    onChange: (InventoryFilter) -> Unit,
    onDismiss: () -> Unit,
) {
    IosSheet(
        title = stringResource(R.string.filter_title),
        onDismiss = onDismiss,
        confirmEnabled = true,
        onConfirm = onDismiss,
        detent = SheetDetent.Full,
        // Taps apply as they happen, so there is nothing to commit: the close is
        // the whole header and a tick would promise a step that does not exist.
        showConfirm = false,
    ) {
        FilterSheetContent(
            filter = filter,
            categories = categories,
            locations = locations,
            onChange = onChange,
        )
    }
}

/**
 * The sheet's body, outside the dialog, so the render harness can capture it the
 * same way it captures every other sheet.
 */
@Composable
fun ColumnScope.FilterSheetContent(
    filter: InventoryFilter,
    categories: List<CategoryEntity>,
    locations: List<StorageLocationEntity>,
    onChange: (InventoryFilter) -> Unit,
    listState: androidx.compose.foundation.lazy.LazyListState =
        androidx.compose.foundation.lazy.rememberLazyListState(),
) {
    LazyColumn(state = listState, modifier = Modifier.fillMaxWidth().weight(1f)) {
        item(key = "category") {
            FilterGroup(stringResource(R.string.settings_category)) {
                FilterOption(
                    label = stringResource(R.string.category_all),
                    // No tick on an "all" row: it means nothing is chosen here, and
                    // a tick on it makes the count read as wrong even when it is
                    // right. It stays as the way to clear the group.
                    selected = false,
                    onClick = { onChange(filter.copy(categoryId = null)) },
                )
                categories.forEach { category ->
                    IosSeparator()
                    FilterOption(
                        label = categoryLabel(category.key, category.name) ?: "",
                        selected = filter.categoryId == category.id,
                        onClick = { onChange(filter.copy(categoryId = category.id)) },
                    )
                }
            }
        }
        item(key = "place") {
            FilterGroup(stringResource(R.string.filter_group_place)) {
                FilterOption(
                    label = stringResource(R.string.location_all),
                    selected = false,
                    onClick = { onChange(filter.copy(locationId = null)) },
                )
                locations.forEach { place ->
                    IosSeparator()
                    FilterOption(
                        label = locationLabel(place.key, place.name) ?: "",
                        selected = filter.locationId == place.id,
                        onClick = { onChange(filter.copy(locationId = place.id)) },
                    )
                }
            }
        }
        item(key = "tracking") {
            FilterGroup(stringResource(R.string.filter_group_tracking)) {
                FilterOption(
                    label = stringResource(R.string.filter_all),
                    selected = filter.trackingMode == null,
                    onClick = { onChange(filter.copy(trackingMode = null)) },
                )
                listOf(
                    TrackingMode.QUANTITY to stringResource(R.string.tracking_quantity),
                    TrackingMode.STOCK_STATE to stringResource(R.string.tracking_stock),
                ).forEach { (mode, label) ->
                    IosSeparator()
                    FilterOption(
                        label = label,
                        selected = filter.trackingMode == mode,
                        onClick = { onChange(filter.copy(trackingMode = mode)) },
                    )
                }
            }
        }
        item(key = "status") {
            FilterGroup(stringResource(R.string.filter_group_status)) {
                FilterOption(
                    label = stringResource(R.string.filter_all),
                    selected = filter.status == null,
                    onClick = { onChange(filter.copy(status = null)) },
                )
                listOf(
                    UrgencyTier.EXPIRED to stringResource(R.string.expiry_expired),
                    UrgencyTier.EXPIRING_SOON to stringResource(R.string.expiry_soon),
                    UrgencyTier.LOW to stringResource(R.string.stock_low),
                    UrgencyTier.OUT to stringResource(R.string.stock_out),
                ).forEach { (tier, label) ->
                    IosSeparator()
                    FilterOption(
                        label = label,
                        selected = filter.status == tier,
                        onClick = { onChange(filter.copy(status = tier)) },
                    )
                }
            }
        }
        item(key = "sort") {
            FilterGroup(stringResource(R.string.sort_by)) {
                listOf(
                    InventorySort.URGENCY to stringResource(R.string.sort_urgency),
                    InventorySort.NAME to stringResource(R.string.sort_name),
                    InventorySort.RECENT to stringResource(R.string.sort_recent),
                    InventorySort.EXPIRY to stringResource(R.string.sort_expiry),
                ).forEachIndexed { index, (sort, label) ->
                    if (index > 0) IosSeparator()
                    FilterOption(
                        label = label,
                        selected = filter.sort == sort,
                        onClick = { onChange(filter.copy(sort = sort)) },
                    )
                }
            }
        }
        item(key = "bottom") { Spacer(Modifier.size(Spacing.sm)) }
    }
}

/** A heading, then one card of options. The heading sits outside the card, as everywhere else. */
@Composable
private fun FilterGroup(title: String, content: @Composable () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodySmall,
            color = LocalPantryColors.current.label2,
            modifier = Modifier.padding(
                start = CardInset + SeparatorInset,
                end = CardInset + SeparatorInset,
                top = Spacing.xl,
                bottom = Spacing.sm,
            ),
        )
        SectionCard {
            content()
        }
    }
}

/** One option. The check is the only mark of the selection: no fill, no colour alone. */
@Composable
private fun FilterOption(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = LocalPantryColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .iosPressable(onClick)
            .padding(start = SeparatorInset, end = SeparatorInset),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        // The tick settles rather than blinks: it arrives on the same short beat the
        // row's press uses, so choosing a filter reads as a state change and not as a
        // tap that happened to do something.
        AnimatedVisibility(
            visible = selected,
            enter = fadeIn(tween(Motion.fast)) + scaleIn(initialScale = 0.8f, animationSpec = tween(Motion.fast)),
            exit = fadeOut(tween(Motion.fast)),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.width(Spacing.sm))
                Icon(
                    painter = painterResource(R.drawable.ic_check),
                    contentDescription = stringResource(R.string.filter_selected),
                    tint = colors.tint,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
