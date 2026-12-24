package com.eyadmkv.pantryloop.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eyadmkv.pantryloop.ui.theme.LocalPantryColors

/**
 * iOS building blocks: an inset grouped list on a grey canvas, with the section
 * header outside the card and separators inset to the text. Material's own list,
 * app-bar and tab components are not used here on purpose (see docs/decisions.md,
 * DEV-002: the visual layer follows Apple's language, not Material's).
 */

/** Horizontal inset of a grouped card from the screen edge. */
val CardInset: Dp = 16.dp

/** Leading inset of a separator, so it starts where the text starts. */
val SeparatorInset: Dp = 16.dp

@Composable
fun IosCanvas(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val colors = LocalPantryColors.current
    Box(modifier = modifier.background(colors.canvas)) { content() }
}

/** The section header above a card: small, uppercase, grey, outside the card. */
@Composable
fun IosSectionHeader(text: String, modifier: Modifier = Modifier, trailing: String? = null) {
    val colors = LocalPantryColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = CardInset + SeparatorInset, end = CardInset + SeparatorInset, top = 20.dp, bottom = 7.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        Text(
            text = text.uppercase(java.util.Locale.getDefault()),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (trailing != null) {
            Text(
                text = trailing,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** A white rounded section holding rows. No elevation, no ripple. */
@Composable
fun SectionCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = LocalPantryColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = CardInset)
            .clip(RoundedCornerShape(12.dp))
            .background(colors.card),
        content = content,
    )
}

/** Hairline between rows: starts at the text's leading edge, stops at the card edge. */
@Composable
fun IosSeparator(modifier: Modifier = Modifier, leadingInset: Dp = SeparatorInset) {
    val colors = LocalPantryColors.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = leadingInset)
            .height(0.5.dp)
            .background(colors.separator),
    )
}

/** The disclosure chevron that marks a row which opens something. */
@Composable
fun IosChevron(tint: Color = MaterialTheme.colorScheme.onSurfaceVariant, modifier: Modifier = Modifier) {
    Icon(
        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
        contentDescription = null,
        tint = tint,
        modifier = modifier.size(15.dp),
    )
}

/** The single tint token for interactive elements. */
@Composable
fun iosTint(): Color = LocalPantryColors.current.tint

/**
 * Press feedback is an opacity change, never a ripple: iOS has no ripple.
 */
@Composable
fun Modifier.iosPressable(onClick: () -> Unit): Modifier {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val alpha by animateFloatAsState(if (pressed) 0.45f else 1f, tween(90), label = "press")
    return this
        .alpha(alpha)
        .clickable(interactionSource = interaction, indication = null, onClick = onClick)
}

/**
 * A capsule segmented control: a grey track with a white thumb behind the
 * selected option.
 */
@Composable
fun CapsuleSegmented(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalPantryColors.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(if (colors.isDark) Color(0xFF1C1C1E) else Color(0xFFE9E9EB))
            .padding(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 32.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(if (selected) (if (colors.isDark) Color(0xFF3A3A3C) else Color.White) else Color.Transparent)
                    .iosPressable { onSelect(index) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * The large title that collapses into a centred bar title as the list scrolls.
 * The bar title fades in while the large title fades out; a hairline appears
 * under the bar once it is collapsed.
 */
@Composable
fun IosLargeTitle(
    title: String,
    collapsedFraction: Float,
    modifier: Modifier = Modifier,
    actions: @Composable () -> Unit = {},
) {
    val colors = LocalPantryColors.current
    val f = collapsedFraction.coerceIn(0f, 1f)
    Column(modifier = modifier.fillMaxWidth()) {
        Box(modifier = Modifier.fillMaxWidth().height(44.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .align(Alignment.Center)
                    .alpha(f),
                maxLines = 1,
            )
            Row(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                actions()
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .padding(start = CardInset, end = CardInset, top = 4.dp, bottom = 8.dp)
                .alpha(1f - f * 1.6f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.5.dp)
                .alpha(f)
                .background(colors.separator),
        )
    }
}

/**
 * The iOS switch: a 51x31 capsule track with a 27pt knob. Replaces Material's
 * Switch, which carries Material's own proportions, ripple and elevation.
 */
@Composable
fun IosSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val colors = LocalPantryColors.current
    val offset by animateFloatAsState(if (checked) 20f else 0f, tween(160), label = "switch")
    val track = if (checked) colors.tint else if (colors.isDark) Color(0xFF39393D) else Color(0xFFE5E5EA)
    Box(
        modifier = modifier
            .size(width = 51.dp, height = 31.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(track)
            .iosPressable { onCheckedChange(!checked) }
            .padding(2.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = offset.dp)
                .size(27.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White),
        )
    }
}

/**
 * The iOS alert: a centred card, a bold title, a short message, and a stack of
 * full-width buttons separated by hairlines. Replaces Material's AlertDialog.
 */
@Composable
fun IosAlert(
    title: String,
    message: String? = null,
    confirmLabel: String,
    onConfirm: () -> Unit,
    dismissLabel: String,
    onDismiss: () -> Unit,
    destructive: Boolean = false,
) {
    Dialog(onDismissRequest = onDismiss) {
        IosAlertCard(
            title = title,
            message = message,
            confirmLabel = confirmLabel,
            onConfirm = onConfirm,
            dismissLabel = dismissLabel,
            onDismiss = onDismiss,
            destructive = destructive,
        )
    }
}

/**
 * The alert's card on its own, outside the dialog window. Exposed so the render
 * harness can capture it: a Compose Dialog draws in a separate window that the
 * harness's decor-view capture does not include.
 */
@Composable
fun IosAlertCard(
    title: String,
    message: String?,
    confirmLabel: String,
    onConfirm: () -> Unit,
    dismissLabel: String,
    onDismiss: () -> Unit,
    destructive: Boolean = false,
) {
    val colors = LocalPantryColors.current
    run {
        Column(
            modifier = Modifier
                .width(270.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(colors.card),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
                if (message != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(0.5.dp)
                    .background(colors.separator),
            )
            Row(modifier = Modifier.fillMaxWidth()) {
                AlertButton(
                    label = dismissLabel,
                    color = colors.tint,
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .width(0.5.dp)
                        .height(44.dp)
                        .background(colors.separator),
                )
                AlertButton(
                    label = confirmLabel,
                    color = if (destructive) MaterialTheme.colorScheme.error else colors.tint,
                    onClick = onConfirm,
                    modifier = Modifier.weight(1f),
                    bold = true,
                )
            }
        }
    }
}

@Composable
private fun AlertButton(
    label: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    bold: Boolean = false,
) {
    Box(
        modifier = modifier
            .heightIn(min = 44.dp)
            .iosPressable(onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (bold) androidx.compose.ui.text.font.FontWeight.SemiBold else null,
            color = color,
        )
    }
}

/**
 * The iOS action sheet: a card of full-width options, then Cancel as its own card.
 * Used where Material would show a menu dialog.
 */
@Composable
fun IosActionSheet(
    title: String,
    options: List<Pair<String, () -> Unit>>,
    cancelLabel: String,
    onCancel: () -> Unit,
) {
    val colors = LocalPantryColors.current
    Dialog(onDismissRequest = onCancel) {
        IosActionSheetCard(
            title = title,
            options = options,
            cancelLabel = cancelLabel,
            onCancel = onCancel,
        )
    }
}

/** The action sheet's card on its own, so the render harness can capture it. */
@Composable
fun IosActionSheetCard(
    title: String,
    options: List<Pair<String, () -> Unit>>,
    cancelLabel: String,
    onCancel: () -> Unit,
) {
    val colors = LocalPantryColors.current
    run {
        Column(
            modifier = Modifier
                .width(300.dp)
                .padding(bottom = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.card),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(0.5.dp)
                        .background(colors.separator),
                )
                options.forEachIndexed { index, (label, action) ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp)
                            .iosPressable(action),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.tint,
                        )
                    }
                    if (index < options.lastIndex) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(0.5.dp)
                                .background(colors.separator),
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.card)
                    .heightIn(min = 48.dp)
                    .iosPressable(onCancel),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = cancelLabel,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                    color = colors.tint,
                )
            }
        }
    }
}

/** The iOS checkmark circle, replacing Material's square Checkbox. */
@Composable
fun IosCheck(checked: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    val colors = LocalPantryColors.current
    Box(
        modifier = modifier
            .size(24.dp)
            .iosPressable(onToggle),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(androidx.compose.foundation.shape.CircleShape)
                .background(if (checked) colors.tint else Color.Transparent)
                .border(
                    width = if (checked) 0.dp else 1.5.dp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    shape = androidx.compose.foundation.shape.CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) {
                Text(
                    text = "✓",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (colors.isDark) Color(0xFF0F1112) else Color.White,
                )
            }
        }
    }
}
