package com.eyadmkv.pantryloop.ui.components

import androidx.compose.foundation.background
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import java.util.Locale
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.material3.Icon
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.eyadmkv.pantryloop.R
import com.eyadmkv.pantryloop.ui.theme.LocalPantryColors
import com.eyadmkv.pantryloop.domain.CalendarGrid
import com.eyadmkv.pantryloop.domain.CalendarSystem
import com.eyadmkv.pantryloop.ui.theme.currentLocale
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * What a date means, in words. A calendar cell says nothing about whether a date
 * is soon, so the sheet says it: today, tomorrow, in four days, nine days ago.
 */
@Composable
fun expiryMeaning(date: LocalDate, today: LocalDate): String {
    val days = ChronoUnit.DAYS.between(today, date).toInt()
    return when {
        days == 0 -> stringResource(R.string.expiry_meaning_today)
        days == 1 -> stringResource(R.string.expiry_meaning_tomorrow)
        days == -1 -> stringResource(R.string.expiry_meaning_yesterday)
        days > 1 -> pluralStringResource(R.plurals.expiry_meaning_in, days, days)
        else -> pluralStringResource(R.plurals.expiry_meaning_ago, -days, -days)
    }
}

/**
 * The expiry chooser. The quick options are the dates people actually pick, one
 * tap each; the platform calendar stays behind its own row for everything else,
 * so locale and calendar-system correctness is not something we re-earn here.
 */
@Composable
fun ExpirySheet(
    selected: LocalDate?,
    today: LocalDate,
    onPick: (LocalDate?) -> Unit,
    onDismiss: () -> Unit,
) {
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            ExpirySheetContent(
                selected = selected,
                today = today,
                onPick = onPick,
                onDismiss = onDismiss,
            )
        }
    }
}

/** The sheet itself, without the dialog, so the render harness can capture it. */
@Composable
fun ExpirySheetContent(
    selected: LocalDate?,
    today: LocalDate,
    onPick: (LocalDate?) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    /** The calendar the sheet opens in. Null follows the locale; the switch overrides it. */
    initialSystem: CalendarSystem? = null,
) {
    val colors = LocalPantryColors.current
    val locale = currentLocale()
    // What the sheet will apply. A quick option applies itself in one tap; a date
    // from the platform calendar lands here and waits for Done, because that path
    // is the deliberate one.
    var pending by remember(selected) { mutableStateOf(selected) }
    // One calendar per screen: the date at the top is written in whichever calendar
    // the grid below is showing, so the sheet never names the same day twice.
    var system by remember { mutableStateOf(initialSystem ?: CalendarGrid.systemFor(locale)) }

    Column(
        modifier = modifier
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
                text = stringResource(R.string.expiry_sheet_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.action_done),
                style = MaterialTheme.typography.labelLarge,
                color = iosTint(),
                modifier = Modifier
                    .iosPressable { onPick(pending) }
                    .touchTarget().padding(horizontal = 12.dp, vertical = 14.dp),
            )
        }

        // What is chosen now, and what it means.
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
            val chosen = pending
            Text(
                text = chosen?.let {
                    if (system == CalendarSystem.GREGORIAN) {
                        formatDate(it, locale)
                    } else {
                        CalendarGrid.label(it, system, locale)
                    }
                } ?: stringResource(R.string.expiry_none_short),
                style = MaterialTheme.typography.headlineSmall,
                color = if (chosen == null) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            )
            if (chosen != null) {
                Text(
                    text = expiryMeaning(chosen, today),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        val quick = listOf(
            stringResource(R.string.expiry_quick_today) to 0,
            stringResource(R.string.expiry_quick_tomorrow) to 1,
            stringResource(R.string.expiry_quick_in3) to 3,
            stringResource(R.string.expiry_quick_in7) to 7,
        )
        quick.forEachIndexed { index, (label, days) ->
            if (index > 0) IosSeparator()
            val date = today.plusDays(days.toLong())
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .iosPressable { onPick(date) }
                    .heightIn(min = 48.dp)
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
                    text = if (system == CalendarSystem.GREGORIAN) {
                        formatDate(date, locale)
                    } else {
                        CalendarGrid.label(date, system, locale)
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        IosSeparator()
        ExpiryCalendar(
            selected = pending,
            today = today,
            locale = locale,
            system = system,
            onSystemChange = { system = it },
            onPick = { pending = it },
        )

        if (pending != null) {
            IosSeparator()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .iosPressable { onPick(null) }
                    .heightIn(min = 48.dp)
                    .padding(start = SeparatorInset, end = CardInset),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.expiry_clear),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

/**
 * The month grid, inside the sheet rather than in a second dialog. The month
 * maths lives in CalendarGrid and is tested there; this only draws it, which is
 * what a render is good at: direction, language, and where the marks sit.
 */
@Composable
private fun ExpiryCalendar(
    selected: LocalDate?,
    today: LocalDate,
    locale: Locale,
    system: CalendarSystem,
    onSystemChange: (CalendarSystem) -> Unit,
    onPick: (LocalDate) -> Unit,
) {
    val colors = LocalPantryColors.current
    val rtl = androidx.compose.ui.platform.LocalLayoutDirection.current ==
        androidx.compose.ui.unit.LayoutDirection.Rtl
    val anchor = selected ?: today
    val anchorMonth = remember(system, anchor) { CalendarGrid.monthOf(anchor, system) }
    var shownYear by remember(system) { mutableStateOf(anchorMonth.first) }
    var shownMonth by remember(system) { mutableStateOf(anchorMonth.second) }

    val grid = remember(locale, system, shownYear, shownMonth) {
        CalendarGrid.month(locale, system, shownYear, shownMonth)
    }
    val chosenWord = stringResource(R.string.calendar_selected)

    // The swipe and the arrows have to agree. In a left-to-right week, dragging
    // left brings the next month in; in a right-to-left week the same gesture runs
    // the other way, so the direction is read from the layout, not assumed.
    var dragged by remember { mutableStateOf(0f) }
    val swipeThreshold = with(androidx.compose.ui.platform.LocalDensity.current) { 48.dp.toPx() }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .pointerInput(system, rtl, shownYear, shownMonth) {
                detectHorizontalDragGestures(
                    onDragStart = { dragged = 0f },
                    onDragEnd = {
                        if (kotlin.math.abs(dragged) > swipeThreshold) {
                            val forward = if (rtl) dragged > 0f else dragged < 0f
                            val moved = CalendarGrid.step(
                                system,
                                shownYear,
                                shownMonth,
                                if (forward) 1 else -1,
                            )
                            shownYear = moved.first
                            shownMonth = moved.second
                        }
                        dragged = 0f
                    },
                    onHorizontalDrag = { _, amount -> dragged += amount },
                )
            },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CalendarArrow(
                icon = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                label = stringResource(R.string.calendar_previous_month),
                onClick = {
                    val moved = CalendarGrid.step(system, shownYear, shownMonth, -1)
                    shownYear = moved.first
                    shownMonth = moved.second
                },
            )
            Text(
                text = grid.monthLabel + " " + grid.yearLabel +
                    if (system == CalendarSystem.HIJRI) {
                        if (locale.language == "ar") " هـ" else " AH"
                    } else {
                        ""
                    },
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            CalendarArrow(
                icon = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                label = stringResource(R.string.calendar_next_month),
                onClick = {
                    val moved = CalendarGrid.step(system, shownYear, shownMonth, 1)
                    shownYear = moved.first
                    shownMonth = moved.second
                },
            )
        }

        Row(modifier = Modifier.fillMaxWidth()) {
            grid.weekdayLabels.forEach { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Spacer(Modifier.height(2.dp))

        grid.rows.forEach { row ->
            Row(modifier = Modifier.fillMaxWidth()) {
                row.forEach { cell ->
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        if (cell != null) {
                            val isSelected = cell.date == selected
                            val isToday = cell.date == today
                            Box(
                                modifier = Modifier
                                    .padding(2.dp)
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(50))
                                    .then(
                                        if (isSelected) {
                                            Modifier.background(iosTint())
                                        } else if (isToday) {
                                            Modifier.border(1.dp, iosTint(), RoundedCornerShape(50))
                                        } else {
                                            Modifier
                                        },
                                    )
                                    .iosPressable { onPick(cell.date) }
                                    .semantics {
                                        contentDescription = cell.date.format(
                                            java.time.format.DateTimeFormatter.ofPattern(
                                                "d MMMM yyyy",
                                                locale,
                                            ),
                                        ) + if (isSelected) {
                                            ", " + chosenWord
                                        } else {
                                            ""
                                        }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = CalendarGrid.dayLabel(cell.dayOfMonth),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isSelected) {
                                        colors.card
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }

        // One explicit switch, because a locale alone cannot answer for everyone.
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (system == CalendarSystem.GREGORIAN) {
                    stringResource(R.string.calendar_show_hijri)
                } else {
                    stringResource(R.string.calendar_show_gregorian)
                },
                style = MaterialTheme.typography.labelLarge,
                color = iosTint(),
                modifier = Modifier
                    .iosPressable {
                        val next = if (system == CalendarSystem.GREGORIAN) {
                            CalendarSystem.HIJRI
                        } else {
                            CalendarSystem.GREGORIAN
                        }
                        onSystemChange(next)
                        val moved = CalendarGrid.monthOf(selected ?: today, next)
                        shownYear = moved.first
                        shownMonth = moved.second
                    }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            )
        }
    }
}

@Composable
private fun CalendarArrow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Icon(
        imageVector = icon,
        contentDescription = label,
        tint = iosTint(),
        modifier = Modifier
            .iosPressable(onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp)
            .size(22.dp),
    )
}
