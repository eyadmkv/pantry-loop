package com.eyadmkv.pantryloop.ui.screens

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
import com.eyadmkv.pantryloop.ui.components.iosTint
import com.eyadmkv.pantryloop.ui.theme.LocalPantryColors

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
)

/** What Settings can do to the rows. Two instances, one per kind. */
data class ManageActions(
    val create: (String, (Boolean) -> Unit) -> Unit,
    val rename: (String, String, (Boolean) -> Unit) -> Unit,
    val archive: (String, String, Int) -> Unit,
)

/** The list of places or categories, with a way to add one at the bottom. */
@Composable
internal fun ManageSection(
    rows: List<ManageRow>,
    emptyText: String,
    newLabel: String,
    onOpen: (ManageRow) -> Unit,
    onNew: () -> Unit,
) {
    SectionCard {
        rows.forEachIndexed { index, row ->
            if (index > 0) IosSeparator()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .iosPressable { onOpen(row) }
                    .heightIn(min = 44.dp)
                    .padding(start = SeparatorInset, end = CardInset, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = row.label,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (row.contents.isEmpty()) {
                            emptyText
                        } else {
                            pluralStringResource(R.plurals.manage_item_count, row.contents.size, row.contents.size)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IosChevron()
            }
        }
        if (rows.isNotEmpty()) IosSeparator()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .iosPressable(onNew)
                .heightIn(min = 44.dp)
                .padding(horizontal = SeparatorInset),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = newLabel,
                style = MaterialTheme.typography.bodyLarge,
                color = iosTint(),
            )
        }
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
                text = stringResource(if (editable) R.string.action_cancel else R.string.action_done),
                style = MaterialTheme.typography.labelLarge,
                color = iosTint(),
                modifier = Modifier
                    .iosPressable(onDismiss)
                    .touchTarget().padding(horizontal = 12.dp, vertical = 14.dp),
            )
            Text(
                text = if (row == null) newTitle else title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
            )
            if (editable) {
                Text(
                    text = stringResource(R.string.action_save),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (valid) iosTint() else iosTint().copy(alpha = 0.4f),
                    modifier = Modifier
                        .iosPressable {
                            if (valid) {
                                refused = false
                                onSave(name.trim()) { ok -> if (!ok) refused = true }
                            }
                        }
                        .touchTarget().padding(horizontal = 12.dp, vertical = 14.dp),
                )
            } else {
                Spacer(Modifier.width(60.dp))
            }
        }

        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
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
                        .heightIn(min = 44.dp)
                        .padding(vertical = 8.dp),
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
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
                Spacer(Modifier.height(14.dp))
            } else {
                Text(
                    text = stringResource(R.string.manage_built_in),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
                Spacer(Modifier.height(14.dp))
            }

            Text(
                text = contentsHeader,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            if (row == null || row.contents.isEmpty()) {
                Text(
                    text = contentsEmpty,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp),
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
            Spacer(Modifier.height(10.dp))
            IosSeparator(leadingInset = 20.dp)
            Spacer(Modifier.height(4.dp))
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .iosPressable(onArchive)
                        .heightIn(min = 44.dp),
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
                        modifier = Modifier.padding(bottom = 4.dp),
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
