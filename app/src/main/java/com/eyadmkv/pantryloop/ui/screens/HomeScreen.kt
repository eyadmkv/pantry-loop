package com.eyadmkv.pantryloop.ui.screens

import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.eyadmkv.pantryloop.R
import com.eyadmkv.pantryloop.data.UserPrefs
import com.eyadmkv.pantryloop.domain.InventoryEntry
import com.eyadmkv.pantryloop.domain.ShoppingItem
import com.eyadmkv.pantryloop.domain.ShoppingNeed
import com.eyadmkv.pantryloop.domain.Urgency
import com.eyadmkv.pantryloop.domain.UrgencyTier
import com.eyadmkv.pantryloop.ui.components.CardInset
import com.eyadmkv.pantryloop.ui.components.EmptyState
import com.eyadmkv.pantryloop.ui.components.IosChevron
import com.eyadmkv.pantryloop.ui.components.ScreenTitleRow
import com.eyadmkv.pantryloop.ui.theme.LocalPantryColors
import com.eyadmkv.pantryloop.ui.components.IosSectionHeader
import com.eyadmkv.pantryloop.ui.components.IosSeparator
import com.eyadmkv.pantryloop.ui.components.SectionCard
import com.eyadmkv.pantryloop.ui.components.SeparatorInset
import com.eyadmkv.pantryloop.ui.components.iosPressable
import com.eyadmkv.pantryloop.ui.components.iosTint
import com.eyadmkv.pantryloop.ui.components.StockLedgerRow
import com.eyadmkv.pantryloop.ui.theme.Spacing
import com.eyadmkv.pantryloop.ui.theme.currentLocale
import java.time.LocalDate

/**
 * Home answers "what needs my attention?" from real data only. No charts, no
 * invented statistics, no hero type above a routine task.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    entries: List<InventoryEntry>,
    needs: List<ShoppingNeed>,
    shoppingItems: List<ShoppingItem>,
    prefs: UserPrefs,
    today: LocalDate,
    onOpenItem: (InventoryEntry) -> Unit,
    onAddItem: () -> Unit,
    onOpenInventory: () -> Unit,
    onOpenShopping: () -> Unit,
    /** What was discarded this month, or an empty summary on a clean month. */
    waste: com.eyadmkv.pantryloop.domain.WasteSummary =
        com.eyadmkv.pantryloop.domain.WasteSummary(),
    modifier: Modifier = Modifier,
) {
    val locale = currentLocale()
    val sorted = Urgency.sorted(entries, today, prefs.windowDays)
    val attention = sorted.filter {
        val tier = Urgency.tier(it, today, prefs.windowDays)
        tier == UrgencyTier.EXPIRED || tier == UrgencyTier.EXPIRING_SOON ||
            tier == UrgencyTier.OUT || tier == UrgencyTier.LOW
    }
    val expired = entries.count {
        it.expiryStatus(today, it.effectiveWindow(prefs.windowDays)) ==
            com.eyadmkv.pantryloop.domain.ExpiryStatus.EXPIRED
    }
    val soon = entries.count {
        it.expiryStatus(today, it.effectiveWindow(prefs.windowDays)) ==
            com.eyadmkv.pantryloop.domain.ExpiryStatus.EXPIRING_SOON
    }
    val out = entries.count { it.isOut }
    val unchecked = shoppingItems.count { !it.isChecked }

    LazyColumn(modifier = modifier.fillMaxSize()) {
        item {
            // No workspace selector: there is one workspace and nobody chose it.
            ScreenTitleRow(
                title = stringResource(R.string.nav_home),
                // The empty state carries the filled Add; a corner link above it as
                // well would be the same action twice (DEC-047).
                actionLabel = if (entries.isEmpty()) null else stringResource(R.string.action_add),
                onAction = onAddItem,
                // The shell already pads the content by the status bar; adding it
                // again here pushed the title a bar lower than Settings' (DEC-044).
                modifier = Modifier,
            )
            // The fact the selector was sitting on, kept as a statement: this is
            // the only place on Home that says where the data lives.
            Text(
                text = stringResource(R.string.workspace_local_only),
                style = MaterialTheme.typography.bodyMedium,
                color = LocalPantryColors.current.label2,
                modifier = Modifier.padding(start = CardInset, end = CardInset, top = 2.dp),
            )
        }

        if (entries.isEmpty()) {
            // The same empty state Inventory draws, in the middle of the space Home
            // has: the illustration, one sentence, and the one button that starts
            // anything at all (DEC-047).
            item {
                Box(
                    modifier = Modifier.fillParentMaxSize(),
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
        } else {
            item {
                val segments = summarySegments(expired, soon, out)
                // Digits passed as text, not as numbers: formatted as numbers, an
                // Arabic locale renders them in Arabic-Indic digits, and this app
                // shows Western digits in every language (DEC-030).
                val parts = segments.map { (kind, count) ->
                    stringResource(
                        when (kind) {
                            SummaryKind.EXPIRED -> R.string.home_summary_expired
                            SummaryKind.SOON -> R.string.home_summary_soon
                            SummaryKind.OUT -> R.string.home_summary_out
                        },
                        count.toString(),
                    )
                }
                if (parts.isNotEmpty()) Text(
                    text = parts.joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = CardInset, vertical = Spacing.md),
                )
            }

            if (attention.isEmpty()) {
                item {
                    Column(modifier = Modifier.padding(horizontal = CardInset, vertical = Spacing.sm)) {
                        Text(
                            text = stringResource(R.string.home_nothing_attention),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.size(Spacing.xs))
                        Text(
                            text = stringResource(R.string.home_nothing_attention_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.size(Spacing.sm))
                        Text(
                            text = stringResource(R.string.nav_inventory),
                            style = MaterialTheme.typography.bodyLarge,
                            color = iosTint(),
                            modifier = Modifier.iosPressable(onOpenInventory),
                        )
                    }
                }
            } else {
                item {
                    IosSectionHeader(
                        text = stringResource(R.string.home_attention),
                        trailing = attention.size.toString(),
                    )
                }
                item(key = "attention-card") {
                    SectionCard {
                        val shown = attention.take(5)
                        shown.forEachIndexed { index, entry ->
                            StockLedgerRow(
                                entry = entry,
                                today = today,
                                windowDays = prefs.windowDays,
                                locale = locale,
                                onClick = { onOpenItem(entry) },
                                // The whole row opens the item; a chevron saying so
                                // is a second arrow pointing the same way.
                                showChevron = false,
                            )
                            if (index < shown.lastIndex) IosSeparator()
                        }
                        // The header counts everything that needs attention, and the
                        // card only has room for five. Silently dropping the rest
                        // makes the number and the list disagree with nothing on
                        // screen to say why, so the last row says how many are left
                        // and opens the full list.
                        if (attention.size > shown.size) {
                            IosSeparator()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .iosPressable(onOpenInventory)
                                    .padding(start = SeparatorInset, end = SeparatorInset),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.home_more_attention,
                                        (attention.size - shown.size).toString(),
                                    ),
                                    style = MaterialTheme.typography.bodyLarge,
                                    // Ink, not the accent: Home's one accent belongs to
                                    // Add. This is a navigation row like the Shopping row
                                    // below it, so it is drawn like one.
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                                IosChevron()
                            }
                        }
                    }
                }
            }
        }

        if (unchecked > 0 || needs.isNotEmpty()) {
            item {
                Spacer(Modifier.height(Spacing.xl))
                SectionCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .iosPressable(onOpenShopping)
                            .heightIn(min = 44.dp)
                            .padding(start = SeparatorInset, end = CardInset, top = Spacing.md, bottom = Spacing.md),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.home_shopping_preview),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.home_shopping_detail, unchecked, needs.size),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IosChevron()
                    }
                }
            }
        }

        // A fact about the month, not a score. Nothing at all when nothing was
        // thrown out: a zero on this screen would be a reproach for doing nothing
        // wrong (DEC-043).
        if (!waste.isEmpty) {
            item(key = "waste-header") {
                IosSectionHeader(text = stringResource(R.string.home_this_month))
            }
            item(key = "waste-card") {
                SectionCard {
                    // Two lines, like the Shopping preview above: the count is the
                    // fact, the name is a footnote to it. Both in ink; the accent on
                    // this screen belongs to Add.
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = SeparatorInset, end = CardInset, top = Spacing.md, bottom = Spacing.md),
                    ) {
                        Text(
                            // Digits passed as text, not as numbers: formatted as a
                            // number, an Arabic locale renders Arabic-Indic digits and
                            // this app shows Western digits in every language (DEC-030).
                            text = pluralStringResource(
                                R.plurals.home_waste_count,
                                waste.count,
                                waste.count.toString(),
                            ),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        waste.topFood?.let { name ->
                            Text(
                                text = stringResource(R.string.home_waste_top, name),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(132.dp)) }
    }
}

/** Which counts the Home summary line can talk about. */
internal enum class SummaryKind { EXPIRED, SOON, OUT }

/**
 * The parts of the summary that are true. A zero is not a fact worth a clause: it
 * makes the line longer, it wraps at large text sizes, and it tells the reader
 * nothing. An empty list means the line is not drawn at all.
 */
internal fun summarySegments(
    expired: Int,
    soon: Int,
    out: Int,
): List<Pair<SummaryKind, Int>> = listOf(
    SummaryKind.EXPIRED to expired,
    SummaryKind.SOON to soon,
    SummaryKind.OUT to out,
).filter { it.second > 0 }
