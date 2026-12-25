package com.eyadmkv.pantryloop.ui.screens

import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.eyadmkv.pantryloop.R
import com.eyadmkv.pantryloop.data.CategoryEntity
import com.eyadmkv.pantryloop.data.StorageLocationEntity
import com.eyadmkv.pantryloop.data.UserPrefs
import com.eyadmkv.pantryloop.domain.InventoryEntry
import com.eyadmkv.pantryloop.domain.InventoryFilter
import com.eyadmkv.pantryloop.domain.InventoryFiltering
import com.eyadmkv.pantryloop.ui.InventoryFilterHolder
import com.eyadmkv.pantryloop.ui.rememberInventoryFilterHolder
import com.eyadmkv.pantryloop.ui.components.CardInset
import com.eyadmkv.pantryloop.ui.components.EmptyState
import com.eyadmkv.pantryloop.ui.components.FilterSheet
import com.eyadmkv.pantryloop.ui.components.InventoryHeader
import com.eyadmkv.pantryloop.ui.components.IosSectionHeader
import com.eyadmkv.pantryloop.ui.components.IosSeparator
import com.eyadmkv.pantryloop.ui.components.RowTransitionScope
import com.eyadmkv.pantryloop.ui.components.SectionCard
import com.eyadmkv.pantryloop.ui.components.SeparatorInset
import com.eyadmkv.pantryloop.ui.components.SkeletonBar
import com.eyadmkv.pantryloop.ui.components.SkeletonRow
import com.eyadmkv.pantryloop.ui.components.StockLedgerRow
import com.eyadmkv.pantryloop.ui.components.locationLabel
import com.eyadmkv.pantryloop.ui.theme.Motion
import com.eyadmkv.pantryloop.ui.theme.currentLocale
import java.time.LocalDate

/**
 * Inventory, to screens.md §12: the title with Add, the search field, then the
 * All / Use soon segment and Filter, fixed above a list grouped by place.
 *
 * The header does not scroll. Search and filter are what a person reaches for
 * while scanning, and a header that scrolls away takes both with it. It also
 * means nothing changes height above the list while the list moves, so no row
 * shifts under a finger (rule seven).
 *
 * The ledger row keeps its own rules: status is never colour alone, and the
 * quantity and date columns are tabular so they line up down the list.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun InventoryScreen(
    entries: List<InventoryEntry>,
    categories: List<CategoryEntity>,
    prefs: UserPrefs,
    today: LocalDate,
    onOpenItem: (InventoryEntry) -> Unit,
    onStep: (InventoryEntry, Double) -> Unit = { _, _ -> },
    onAddItem: () -> Unit,
    locations: List<StorageLocationEntity> = emptyList(),
    filterHolder: InventoryFilterHolder = rememberInventoryFilterHolder(),
    initialCategoryId: String? = null,
    loaded: Boolean = true,
    transition: RowTransitionScope? = null,
    modifier: Modifier = Modifier,
    // Hoisted so a test can scroll the list to its end and prove the bottom
    // inset: the last card has to come to rest above the floating bar.
    listState: androidx.compose.foundation.lazy.LazyListState =
        androidx.compose.foundation.lazy.rememberLazyListState(),
) {
    // A screen opened with a category already chosen (a link from Settings) is a
    // filter like any other, so it lands in the same place.
    LaunchedEffect(initialCategoryId) {
        if (initialCategoryId != null && filterHolder.filter.categoryId == null) {
            filterHolder.filter = filterHolder.filter.copy(categoryId = initialCategoryId)
        }
    }
    val filter = filterHolder.filter
    var sheetOpen by remember { mutableStateOf(false) }
    val locale = currentLocale()

    val ordered: List<InventoryEntry> = remember(entries, filter, prefs.windowDays, today, locale) {
        InventoryFiltering.apply(entries, filter, today, prefs.windowDays, locale)
    }

    val groups: List<Pair<String?, List<InventoryEntry>>> = remember(ordered) {
        val keys = ordered.map { it.locationKey ?: it.locationName }.distinct()
        keys.map { key -> key to ordered.filter { (it.locationKey ?: it.locationName) == key } }
    }

    Column(modifier = modifier.fillMaxSize()) {
        InventoryHeader(
            title = stringResource(R.string.inventory_title),
            onAdd = onAddItem,
            showAdd = entries.isNotEmpty(),
            query = filter.query,
            onQuery = { filterHolder.filter = filterHolder.filter.copy(query = it) },
            segmentIndex = if (filter.useSoon) 1 else 0,
            onSegment = { filterHolder.filter = filterHolder.filter.copy(useSoon = it == 1) },
            filterCount = filter.facetCount,
            onFilter = { sheetOpen = true },
            modifier = Modifier.statusBarsPadding(),
        )

        Box(modifier = Modifier.weight(1f)) {
            when {
                // Only while the first read is in flight. On a local database that
                // is usually one frame, so most people never see this. One group,
                // not three: how many groups there are is exactly what the app does
                // not know yet, so inventing three would be a lie that shifts on the
                // first frame of real data.
                !loaded -> LazyColumn(modifier = Modifier.fillMaxSize()) {
                    item(key = "skeleton") {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        start = CardInset + SeparatorInset,
                                        end = CardInset + SeparatorInset,
                                        top = 20.dp,
                                        bottom = 7.dp,
                                    ),
                                verticalAlignment = Alignment.Bottom,
                            ) {
                                SkeletonBar(width = 74.dp, height = 11.dp)
                                Spacer(Modifier.weight(1f))
                                SkeletonBar(width = 28.dp, height = 11.dp)
                            }
                            SectionCard {
                                repeat(6) { index ->
                                    if (index > 0) IosSeparator()
                                    SkeletonRow()
                                }
                            }
                        }
                    }
                }

                // Nothing in the kitchen at all: the screen says one thing, so it
                // says it in the middle of the space it has.
                entries.isEmpty() -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    EmptyState(
                        title = stringResource(R.string.empty_inventory_title),
                        body = stringResource(R.string.empty_inventory_body),
                        actionLabel = stringResource(R.string.action_add_item),
                        onAction = onAddItem,
                        centered = true,
                    )
                }

                else -> LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 132.dp),
                ) {
                    if (ordered.isEmpty()) {
                        item(key = "none") {
                            EmptyState(
                                title = stringResource(R.string.empty_search_title),
                                body = stringResource(R.string.empty_search_body),
                                actionLabel = stringResource(R.string.filter_clear_all),
                                onAction = { filterHolder.filter = filterHolder.filter.cleared() },
                            )
                        }
                    } else {
                        groups.forEach { (key, rows) ->
                            item(key = "label-" + (key ?: "none")) {
                                // A place the user named themselves is not one of the
                                // three built-ins, so its label comes from the rows
                                // that sit in it. Without this every custom place
                                // collected under "No place" while Home showed its
                                // name (DEC-053).
                                IosSectionHeader(
                                    text = locationLabel(key, rows.firstOrNull()?.locationName)
                                        ?: key?.takeIf { it.isNotBlank() }
                                        ?: stringResource(R.string.location_other),
                                    trailing = rows.size.toString(),
                                )
                            }
                            item(key = "card-" + (key ?: "none")) {
                                SectionCard {
                                    rows.forEachIndexed { index, entry ->
                                        StockLedgerRow(
                                            entry = entry,
                                            today = today,
                                            windowDays = prefs.windowDays,
                                            locale = locale,
                                            onClick = { onOpenItem(entry) },
                                            // The stepper has left the row: a fixed-width
                                            // control at the trailing edge cost the name its
                                            // width in both languages. Adjusting now happens
                                            // on the item screen, where there is room.
                                            onStep = null,
                                            transition = transition,
                                            // The section header names the place, so the row's
                                            // second line carries only what it does not
                                            // (DEC-022: a leftover reads "Leftover" alone).
                                            showPlace = false,
                                            // No chevron: the whole row opens the item, so the
                                            // glyph was decoration and the name needed its width.
                                            showChevron = false,
                                            modifier = Modifier.animateItem(
                                                fadeInSpec = tween(Motion.standard),
                                                fadeOutSpec = tween(Motion.fast),
                                                placementSpec = tween(Motion.standard),
                                            ),
                                        )
                                        if (index < rows.lastIndex) IosSeparator()
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (sheetOpen) {
        FilterSheet(
            filter = filter,
            categories = categories,
            locations = locations,
            onChange = { filterHolder.filter = it },
            onDismiss = { sheetOpen = false },
        )
    }
}
