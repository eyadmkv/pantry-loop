package com.eyadmkv.pantryloop.ui.screens

import com.eyadmkv.pantryloop.ui.components.SheetTextBar
import com.eyadmkv.pantryloop.ui.theme.Radius
import com.eyadmkv.pantryloop.ui.components.touchTarget
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.eyadmkv.pantryloop.R
import com.eyadmkv.pantryloop.domain.InventoryEntry
import com.eyadmkv.pantryloop.domain.TrackingMode
import com.eyadmkv.pantryloop.ui.components.stockStateLabel
import com.eyadmkv.pantryloop.ui.components.unitLabel
import com.eyadmkv.pantryloop.ui.components.CardInset
import com.eyadmkv.pantryloop.ui.components.IosChevron
import com.eyadmkv.pantryloop.ui.components.IosSeparator
import com.eyadmkv.pantryloop.ui.components.SectionCard
import com.eyadmkv.pantryloop.ui.components.SeparatorInset
import com.eyadmkv.pantryloop.ui.components.iosPressable
import com.eyadmkv.pantryloop.ui.components.iosPressableRow
import com.eyadmkv.pantryloop.ui.components.iosTint
import com.eyadmkv.pantryloop.ui.theme.LocalPantryColors
import com.eyadmkv.pantryloop.ui.theme.Spacing

/**
 * One place or category as Settings shows it: the label, whether the app ships
 * with it, and what is filed under it. The contents are carried so the person
 * can see what an archive would touch before they touch it.
 */
data class ManageRow(
    val id: String,
    val label: String,
    val builtIn: Boolean,
    val contents: List<String>,
    /**
     * A second fact about the row, drawn after the item count on the same line.
     * A place uses it for its reminder window, so the row says what that place is
     * and when it warns in one line instead of in two lists (DEC-044).
     */
    val detail: String? = null,
)

/** What Settings can do to the rows. Two instances, one per kind. */
data class ManageActions(
    val create: (String, (Boolean) -> Unit) -> Unit,
    val rename: (String, String, (Boolean) -> Unit) -> Unit,
    val archive: (String, String, Int) -> Unit,
)

/** The list of places or categories, with a way to add one underneath. */
@Composable
internal fun ManageSection(
    rows: List<ManageRow>,
    emptyText: String,
    newLabel: String,
    onOpen: (ManageRow) -> Unit,
    onNew: () -> Unit,
) {
    val colors = LocalPantryColors.current
    SectionCard {
        rows.forEachIndexed { index, row ->
            if (index > 0) IosSeparator()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .iosPressableRow(colors.fill) { onOpen(row) }
                    .heightIn(min = 48.dp)
                    .padding(start = SeparatorInset, end = CardInset, top = Spacing.sm, bottom = Spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = row.label,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    val count = if (row.contents.isEmpty()) {
                        emptyText
                    } else {
                        pluralStringResource(R.plurals.manage_item_count, row.contents.size, row.contents.size)
                    }
                    Text(
                        text = row.detail?.let { count + " · " + it } ?: count,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IosChevron()
            }
        }
    }
    // The action sits outside the card, with a plus and the accent on it: an
    // action drawn as a row at record height inside the card reads as one more
    // place (DEC-044).
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(start = CardInset + SeparatorInset, end = CardInset + SeparatorInset)
            .iosPressable(onNew),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_plus),
            contentDescription = null,
            tint = iosTint(),
            modifier = Modifier.size(15.dp),
        )
        Spacer(Modifier.width(Spacing.sm))
        Text(
            text = newLabel,
            style = MaterialTheme.typography.bodyLarge,
            color = iosTint(),
        )
    }
}

/** The sheet that opens from a row, and the same sheet with nothing in it for a new one. */
@Composable
internal fun ManageSheet(
    row: ManageRow?,
    title: String,
    newTitle: String,
    contentsHeader: String,
    contentsEmpty: String,
    archiveLabel: String,
    archiveHint: String,
    onDismiss: () -> Unit,
    onSave: (String, (Boolean) -> Unit) -> Unit,
    onArchive: (() -> Unit)?,
    /** Places only: the window this place warns on, and the way to change it. */
    windowValue: String? = null,
    onWindow: (() -> Unit)? = null,
) {
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            ManageSheetContent(
                row = row,
                title = title,
                newTitle = newTitle,
                contentsHeader = contentsHeader,
                contentsEmpty = contentsEmpty,
                archiveLabel = archiveLabel,
                archiveHint = archiveHint,
                onDismiss = onDismiss,
                onSave = onSave,
                onArchive = onArchive,
                windowValue = windowValue,
                onWindow = onWindow,
            )
        }
    }
}

/** The sheet itself, without the dialog, so the render harness can capture it. */
@Composable
internal fun ManageSheetContent(
    row: ManageRow?,
    title: String,
    newTitle: String,
    contentsHeader: String,
    contentsEmpty: String,
    archiveLabel: String,
    archiveHint: String,
    onDismiss: () -> Unit,
    onSave: (String, (Boolean) -> Unit) -> Unit,
    onArchive: (() -> Unit)?,
    windowValue: String? = null,
    onWindow: (() -> Unit)? = null,
) {
    val colors = LocalPantryColors.current
    val editable = row == null || !row.builtIn
    var name by remember(row?.id) { mutableStateOf(row?.label.orEmpty()) }
    // A name only ever reports a problem once the person has tried to save it.
    // An empty field on open says nothing at all.
    var refused by remember(row?.id) { mutableStateOf(false) }
    val valid = name.isNotBlank()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = Radius.sheet, topEnd = Radius.sheet))
            .background(colors.card)
            .navigationBarsPadding()
            .padding(bottom = Spacing.lg),
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().padding(top = Spacing.sm, bottom = 2.dp),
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
        SheetTextBar(
            title = if (row == null) newTitle else title,
            cancelLabel = stringResource(if (editable) R.string.action_cancel else R.string.action_done),
            confirmLabel = if (editable) stringResource(R.string.action_save) else null,
            confirmEnabled = valid,
            onCancel = onDismiss,
            onConfirm = {
                refused = false
                onSave(name.trim()) { ok -> if (!ok) refused = true }
            },
        ) 

        Column(modifier = Modifier.padding(horizontal = Spacing.xl)) {
            if (editable) {
                Text(
                    text = stringResource(R.string.field_name),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                BasicTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        refused = false
                    },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                    cursorBrush = SolidColor(iosTint()),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = androidx.compose.ui.text.input.KeyboardType.Text,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .padding(vertical = Spacing.sm),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(colors.separator),
                )
                if (refused) {
                    Text(
                        text = stringResource(R.string.manage_name_refused),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = Spacing.sm),
                    )
                }
                Spacer(Modifier.height(Spacing.lg))
            } else {
                Text(
                    text = stringResource(R.string.manage_built_in),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = Spacing.xs),
                )
                Spacer(Modifier.height(Spacing.lg))
            }

            // The place's own window, next to its name: one sheet per place, so
            // changing a name and changing when it warns are the same visit
            // (DEC-044).
            if (onWindow != null && windowValue != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .iosPressable(onWindow),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.field_window),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = windowValue,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(Spacing.sm))
                    IosChevron()
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(colors.separator),
                )
                Spacer(Modifier.height(Spacing.lg))
            }

            Text(
                text = contentsHeader,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(Spacing.sm))
            if (row == null || row.contents.isEmpty()) {
                Text(
                    text = contentsEmpty,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = Spacing.xs),
                )
            } else {
                Column(modifier = Modifier.heightIn(max = 176.dp).verticalScroll(rememberScrollState())) {
                    row.contents.forEach { line ->
                        Text(
                            text = line,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(vertical = 3.dp),
                        )
                    }
                }
            }
        }

        if (editable && onArchive != null) {
            Spacer(Modifier.height(Spacing.md))
            IosSeparator(leadingInset = 20.dp)
            Spacer(Modifier.height(Spacing.xs))
            Column(modifier = Modifier.padding(horizontal = Spacing.xl)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .iosPressable(onArchive)
                        .heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = archiveLabel,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                if (row?.contents?.isNotEmpty() == true) {
                    Text(
                        text = archiveHint,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = Spacing.xs),
                    )
                }
            }
        }
    }
}

/** One line of a place's or category's contents, as the sheet lists it. */
@Composable
internal fun entryLine(entry: InventoryEntry): String = when (entry.trackingMode) {
    TrackingMode.QUANTITY -> buildString {
        append(entry.name)
        val amount = entry.quantity?.let { InventoryEntry.formatQuantity(it) }
        val unit = entry.unit?.let { unitLabel(it) }
        if (amount != null) {
            append(" · ")
            append(amount)
            if (unit != null) {
                append(" ")
                append(unit)
            }
        }
    }
    TrackingMode.STOCK_STATE -> entry.stockState?.let { entry.name + " · " + stockStateLabel(it) }
        ?: entry.name
}
