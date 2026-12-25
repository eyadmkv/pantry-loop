package com.eyadmkv.pantryloop.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.eyadmkv.pantryloop.R
import com.eyadmkv.pantryloop.ui.theme.LocalPantryColors
import com.eyadmkv.pantryloop.ui.theme.Radius
import com.eyadmkv.pantryloop.ui.theme.Spacing

/** The most facets the sheet can set: category, place, tracking, status. */
private const val MAX_FACETS = 4

/**
 * The Inventory header, as screens.md §12 draws it: the title with its Add
 * action, the search field, then the All / Use soon segment and Filter.
 *
 * It is fixed, not part of the list. Search and filters are the two things a
 * person reaches for while scanning, and a header that scrolls away takes both
 * with it. Nothing in here changes height while the list moves, so nothing
 * shifts under a finger (rule seven).
 */
@Composable
fun InventoryHeader(
    title: String,
    onAdd: () -> Unit,
    /**
     * False when the list is empty and the empty state carries the filled button:
     * one action, not two, and a stranger needs the button rather than a corner link.
     */
    showAdd: Boolean = true,
    query: String,
    onQuery: (String) -> Unit,
    segmentIndex: Int,
    onSegment: (Int) -> Unit,
    filterCount: Int,
    onFilter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalPantryColors.current
    val tint = colors.tint
    val largeFont = LocalDensity.current.fontScale >= 1.5f
    val focus = androidx.compose.runtime.remember { FocusRequester() }

    Column(modifier = modifier.fillMaxWidth()) {
        // The same row Home uses: one name, one worded action.
        ScreenTitleRow(
            title = title,
            actionLabel = if (showAdd) stringResource(R.string.action_add) else null,
            onAction = onAdd,
        )

        // The search field is always here, not behind a glyph: a search you have
        // to open first is a search most people never use.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CardInset, vertical = Spacing.xs)
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(Radius.medium))
                .background(colors.fill),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .touchTarget()
                    .iosPressable { focus.requestFocus() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_search),
                    // The box around it is tappable, so it needs a name: a silent
                    // click target reads as "button" and nothing else.
                    contentDescription = stringResource(R.string.inventory_search_hint),
                    tint = colors.label2,
                    modifier = Modifier.size(16.dp),
                )
            }
            Box(modifier = Modifier.weight(1f)) {
                BasicTextField(
                    value = query,
                    onValueChange = onQuery,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                    cursorBrush = SolidColor(tint),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = Spacing.sm)
                        .focusRequester(focus),
                    decorationBox = { inner ->
                        Box {
                            if (query.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.inventory_search_hint),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.label2,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            inner()
                        }
                    },
                )
            }
            if (query.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .touchTarget()
                        .iosPressable { onQuery("") },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_x),
                        contentDescription = stringResource(R.string.action_clear),
                        tint = colors.label2,
                        modifier = Modifier.size(14.dp),
                    )
                }
            } else {
                Spacer(Modifier.width(Spacing.md))
            }
        }

        // The segment is the view, Filter is the narrowing. Two different jobs,
        // so two different controls, and only Filter changes shape when it is on.
        if (largeFont) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CardInset, vertical = Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                CapsuleSegmented(
                    options = listOf(
                        stringResource(R.string.filter_all),
                        stringResource(R.string.filter_use_soon),
                    ),
                    selectedIndex = segmentIndex,
                    onSelect = onSegment,
                    modifier = Modifier.fillMaxWidth(),
                )
                FilterControl(filterCount = filterCount, onFilter = onFilter)
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CardInset, vertical = Spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CapsuleSegmented(
                    options = listOf(
                        stringResource(R.string.filter_all),
                        stringResource(R.string.filter_use_soon),
                    ),
                    selectedIndex = segmentIndex,
                    onSelect = onSegment,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(Spacing.sm))
                FilterControl(filterCount = filterCount, onFilter = onFilter)
            }
        }
    }
}

/**
 * Filter, with how many facets are on when any are. The count is words, not a
 * badge: a badge is for an exception, and a filter you set on purpose is not one.
 */
@Composable
private fun FilterControl(filterCount: Int, onFilter: () -> Unit) {
    val colors = LocalPantryColors.current
    val active = filterCount > 0
    val content = if (active) colors.tint else MaterialTheme.colorScheme.onSurfaceVariant
    // One width for every state: the label changes when the count appears, and a
    // button that grows on the tap that filters shifts the segment beside it and
    // slides its own word. So the width is measured from the widest label this
    // button can ever carry - "Filter · 4", the four facets - and it does not
    // move when the count goes from none to one (rule seven).
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    val density = LocalDensity.current
    val style = MaterialTheme.typography.labelLarge
    val labels = buildList {
        add(stringResource(R.string.filter_title))
        (1..MAX_FACETS).forEach { add(stringResource(R.string.filter_count, it)) }
    }
    val controlWidth = remember(labels, style) {
        val widest = labels.maxOf { measurer.measure(it, style).size.width }
        with(density) {
            (widest + 16.dp.roundToPx() + 6.dp.roundToPx() + 2 * Spacing.md.roundToPx()).toDp()
        }
    }
    Row(
        modifier = Modifier
            .width(controlWidth)
            // 40 to match the segment beside it: the row is already that tall, so
            // this costs no layout and stops the two controls reading as different
            // sizes for no reason.
            .height(40.dp)
            .clip(RoundedCornerShape(50))
            .background(if (active) colors.tint.copy(alpha = 0.12f) else colors.fill)
            .iosPressable(onFilter)
            .padding(horizontal = Spacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_list_filter),
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(Spacing.sm))
        Text(
            text = if (active) {
                stringResource(R.string.filter_count, filterCount)
            } else {
                stringResource(R.string.filter_title)
            },
            style = MaterialTheme.typography.labelLarge,
            color = content,
            maxLines = 1,
        )
    }
}
