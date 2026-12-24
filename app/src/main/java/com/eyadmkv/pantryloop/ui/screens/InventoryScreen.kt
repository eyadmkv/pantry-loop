package com.eyadmkv.pantryloop.ui.screens

import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.eyadmkv.pantryloop.R
import com.eyadmkv.pantryloop.data.CategoryEntity
import com.eyadmkv.pantryloop.data.UserPrefs
import com.eyadmkv.pantryloop.domain.InventoryEntry
import com.eyadmkv.pantryloop.domain.Urgency
import com.eyadmkv.pantryloop.domain.UrgencyTier
import com.eyadmkv.pantryloop.ui.components.CapsuleSegmented
import com.eyadmkv.pantryloop.ui.components.CardInset
import com.eyadmkv.pantryloop.ui.components.EmptyState
import com.eyadmkv.pantryloop.ui.components.IosChevron
import com.eyadmkv.pantryloop.ui.components.IosLargeTitle
import com.eyadmkv.pantryloop.ui.components.IosSectionHeader
import com.eyadmkv.pantryloop.ui.components.IosSeparator
import com.eyadmkv.pantryloop.ui.components.RowTransitionScope
import com.eyadmkv.pantryloop.ui.components.SectionCard
import com.eyadmkv.pantryloop.ui.components.SeparatorInset
import com.eyadmkv.pantryloop.ui.components.StockLedgerRow
import com.eyadmkv.pantryloop.ui.components.categoryLabel
import com.eyadmkv.pantryloop.ui.components.iosPressable
import com.eyadmkv.pantryloop.ui.components.iosTint
import com.eyadmkv.pantryloop.ui.components.locationLabel
import com.eyadmkv.pantryloop.ui.theme.Motion
import com.eyadmkv.pantryloop.ui.theme.Spacing
import com.eyadmkv.pantryloop.ui.theme.currentLocale
import java.time.LocalDate
import androidx.compose.foundation.layout.height
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.positionInRoot

/**
 * Inventory as an iOS inset grouped list: a large title that collapses into a
 * centred bar title, a capsule segmented control, then one card per place with
 * the section header outside the card and separators inset to the text.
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
    onAddItem: () -> Unit,
    initialCategoryId: String? = null,
    transition: RowTransitionScope? = null,
    modifier: Modifier = Modifier,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var filterIndex by rememberSaveable { mutableIntStateOf(0) }
    var categoryId by rememberSaveable { mutableStateOf(initialCategoryId) }
    var categoryMenu by remember { mutableStateOf(false) }
    val locale = currentLocale()
    val fontScale = LocalDensity.current.fontScale
    val tint = iosTint()
    val listState = rememberLazyListState()
    val focus = remember { FocusRequester() }

    val filtered = remember(entries, query, filterIndex, categoryId, prefs.windowDays, today) {
        val sorted = Urgency.sorted(entries, today, prefs.windowDays)
        var result = if (query.isBlank()) {
            sorted
        } else {
            sorted.filter { it.name.contains(query.trim(), ignoreCase = true) }
        }
        if (categoryId != null) result = result.filter { it.categoryId == categoryId }
        if (filterIndex == 1) {
            result = result.filter {
                val tier = Urgency.tier(it, today, prefs.windowDays)
                tier == UrgencyTier.EXPIRED || tier == UrgencyTier.EXPIRING_SOON ||
                    tier == UrgencyTier.OUT || tier == UrgencyTier.LOW
            }
        }
        result
    }

    val groups: List<Pair<String?, List<InventoryEntry>>> = remember(filtered) {
        val keys = filtered.map { it.locationKey ?: it.locationName }.distinct()
        keys.map { key -> key to filtered.filter { (it.locationKey ?: it.locationName) == key } }
    }

    val activeCategory = categories.firstOrNull { it.id == categoryId }

    // The bar title takes over once the large title has scrolled under the bar.
    val collapse = if (listState.firstVisibleItemIndex > 0) 1f else {
        (listState.firstVisibleItemScrollOffset / 220f).coerceIn(0f, 1f)
    }

    var listTopPx by remember { mutableStateOf(0f) }
    var headerBottomPx by remember { mutableStateOf(0f) }
    val density = androidx.compose.ui.platform.LocalDensity.current

    androidx.compose.foundation.layout.BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val viewportHeight = maxHeight
    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { listTopPx = it.positionInRoot().y },
    ) {
        item(key = "bar") {
            IosLargeTitle(
                title = stringResource(R.string.inventory_title),
                collapsedFraction = collapse,
                modifier = Modifier.statusBarsPadding(),
            ) {
                if (searchOpen) {
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                        cursorBrush = SolidColor(tint),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        modifier = Modifier
                            .width(170.dp)
                            .focusRequester(focus),
                        decorationBox = { inner ->
                            Box {
                                if (query.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.inventory_search_hint),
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
                            query = ""
                            searchOpen = false
                        },
                    ) {
                        Icon(
                            Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.action_clear),
                            tint = tint,
                        )
                    }
                } else {
                    IconButton(onClick = { searchOpen = true }) {
                        Icon(
                            Icons.Outlined.Search,
                            contentDescription = stringResource(R.string.inventory_search_hint),
                            tint = tint,
                        )
                    }
                }
                IconButton(onClick = onAddItem) {
                    Icon(
                        Icons.Outlined.Add,
                        contentDescription = stringResource(R.string.action_add_item),
                        tint = tint,
                    )
                }
            }
        }

        item(key = "controls") {
            // At large font the capsule needs the full width for its own labels, so
            // the category control drops to its own line instead of squeezing it.
            val largeFont = fontScale >= 1.5f
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned {
                        headerBottomPx = it.positionInRoot().y + it.size.height
                    },
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = CardInset, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CapsuleSegmented(
                        options = listOf(
                            stringResource(R.string.filter_all),
                            stringResource(R.string.filter_use_soon),
                        ),
                        selectedIndex = filterIndex,
                        onSelect = { filterIndex = it },
                        modifier = if (largeFont) Modifier.fillMaxWidth() else Modifier.weight(1f),
                    )
                    if (!largeFont) {
                        Spacer(Modifier.width(Spacing.sm))
                        CategoryControl(
                            label = activeCategory?.let { categoryLabel(it.key, it.name) }
                                ?: stringResource(R.string.category_all),
                            expanded = categoryMenu,
                            onOpen = { categoryMenu = true },
                            onDismiss = { categoryMenu = false },
                            categories = categories,
                            onPick = {
                                categoryId = it
                                categoryMenu = false
                            },
                        )
                    }
                }
                if (largeFont) {
                    // Placed, not orphaned: the same leading edge as the section headers.
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = CardInset + SeparatorInset, end = CardInset, bottom = 6.dp),
                        horizontalArrangement = Arrangement.Start,
                    ) {
                        CategoryControl(
                            label = activeCategory?.let { categoryLabel(it.key, it.name) }
                                ?: stringResource(R.string.category_all_short),
                            expanded = categoryMenu,
                            onOpen = { categoryMenu = true },
                            onDismiss = { categoryMenu = false },
                            categories = categories,
                            onPick = {
                                categoryId = it
                                categoryMenu = false
                            },
                        )
                    }
                }
            }
        }

        when {
            entries.isEmpty() -> item(key = "empty") {
                // The whole screen says one thing here, so it is centred in the
                // space between the header controls and the floating capsule
                // rather than parked under the header.
                val headerHeight = with(density) { (headerBottomPx - listTopPx).toDp() }
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(
                            (viewportHeight - headerHeight - 132.dp)
                                .coerceAtLeast(160.dp),
                        ),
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
            }

            filtered.isEmpty() -> item(key = "none") {
                EmptyState(
                    title = stringResource(R.string.empty_search_title),
                    body = stringResource(R.string.empty_search_body),
                    actionLabel = stringResource(R.string.action_clear),
                    onAction = {
                        query = ""
                        filterIndex = 0
                        categoryId = null
                    },
                )
            }

            else -> groups.forEach { (key, rows) ->
                item(key = "label-" + (key ?: "none")) {
                    IosSectionHeader(
                        text = locationLabel(key, null) ?: stringResource(R.string.location_other),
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
                                transition = transition,
                                // The section header names the place, so the row's
                                // second line carries only what it does not
                                // (DEC-022: a leftover reads "Leftover" alone).
                                showPlace = false,
                                showChevron = true,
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

        item(key = "bottom-space") { Spacer(Modifier.height(132.dp)) }
    }
    }
}

/** The category menu, drawn as a plain tinted control with a chevron. */
@Composable
private fun CategoryControl(
    label: String,
    expanded: Boolean,
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
    categories: List<CategoryEntity>,
    onPick: (String?) -> Unit,
) {
    val tint = iosTint()
    Box {
        Row(
            modifier = Modifier
                .heightIn(min = 32.dp)
                .iosPressable(onOpen)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(
                Icons.Outlined.ArrowDropDown,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(18.dp),
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.category_all)) },
                onClick = { onPick(null) },
            )
            categories.forEach { category ->
                DropdownMenuItem(
                    text = { Text(categoryLabel(category.key, category.name) ?: "") },
                    onClick = { onPick(category.id) },
                )
            }
        }
    }
}
