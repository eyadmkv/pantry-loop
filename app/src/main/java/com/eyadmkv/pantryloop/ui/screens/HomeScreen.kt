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
import com.eyadmkv.pantryloop.ui.components.IosChevron
import com.eyadmkv.pantryloop.ui.components.IosLargeTitle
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
    modifier: Modifier = Modifier,
) {
    val locale = currentLocale()
    val sorted = Urgency.sorted(entries, today, prefs.windowDays)
    val attention = sorted.filter {
        val tier = Urgency.tier(it, today, prefs.windowDays)
        tier == UrgencyTier.EXPIRED || tier == UrgencyTier.EXPIRING_SOON ||
            tier == UrgencyTier.OUT || tier == UrgencyTier.LOW
    }
    val expired = entries.count { it.expiryStatus(today, prefs.windowDays) == com.eyadmkv.pantryloop.domain.ExpiryStatus.EXPIRED }
    val soon = entries.count { it.expiryStatus(today, prefs.windowDays) == com.eyadmkv.pantryloop.domain.ExpiryStatus.EXPIRING_SOON }
    val out = entries.count { it.isOut }
    val unchecked = shoppingItems.count { !it.isChecked }

    LazyColumn(modifier = modifier.fillMaxSize()) {
        item {
            IosLargeTitle(
                title = stringResource(R.string.workspace_personal),
                collapsedFraction = 0f,
                modifier = Modifier.statusBarsPadding(),
            ) {
                IconButton(onClick = onAddItem) {
                    Icon(
                        Icons.Outlined.Add,
                        contentDescription = stringResource(R.string.action_add_item),
                        tint = iosTint(),
                    )
                }
            }
            Text(
                text = stringResource(R.string.workspace_local_only),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = CardInset),
            )
        }

        if (entries.isEmpty()) {
            item {
                Column(modifier = Modifier.padding(CardInset)) {
                    Text(
                        text = stringResource(R.string.empty_inventory_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.size(Spacing.sm))
                    Text(
                        text = stringResource(R.string.empty_inventory_body),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            item {
                Text(
                    text = stringResource(R.string.home_summary, expired, soon, out),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = CardInset, vertical = 10.dp),
                )
            }

            if (attention.isEmpty()) {
                item {
                    Column(modifier = Modifier.padding(horizontal = CardInset, vertical = 8.dp)) {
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
                                showChevron = true,
                            )
                            if (index < shown.lastIndex) IosSeparator()
                        }
                    }
                }
            }
        }

        if (unchecked > 0 || needs.isNotEmpty()) {
            item {
                Spacer(Modifier.height(20.dp))
                SectionCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .iosPressable(onOpenShopping)
                            .heightIn(min = 44.dp)
                            .padding(start = SeparatorInset, end = CardInset, top = 10.dp, bottom = 10.dp),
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

        item { Spacer(Modifier.height(132.dp)) }
    }
}
