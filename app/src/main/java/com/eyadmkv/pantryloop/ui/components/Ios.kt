package com.eyadmkv.pantryloop.ui.components

import com.eyadmkv.pantryloop.ui.theme.Radius
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eyadmkv.pantryloop.ui.theme.LocalPantryColors
import com.eyadmkv.pantryloop.ui.theme.Spacing
import com.eyadmkv.pantryloop.ui.theme.TouchTarget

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
            // Closer to its own rows than to the section above it: 24 above, 8 below.
            .padding(start = CardInset + SeparatorInset, end = CardInset + SeparatorInset, top = Spacing.xxl, bottom = Spacing.sm),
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
            // The spec: starts at the text edge and stops 16 short of the trailing edge.
            .padding(start = leadingInset, end = Spacing.lg)
            .height(0.5.dp)
            .background(colors.separator),
    )
}

/** The disclosure chevron that marks a row which opens something. */
@Composable
fun IosChevron(tint: Color = MaterialTheme.colorScheme.onSurfaceVariant, modifier: Modifier = Modifier) {
    // Decoration, not a button: the whole row opens the item. Mirrored by hand
    // because the drawable is one image, not a Material auto-mirrored vector.
    val rtl = androidx.compose.ui.platform.LocalLayoutDirection.current ==
        androidx.compose.ui.unit.LayoutDirection.Rtl
    Icon(
        painter = androidx.compose.ui.res.painterResource(com.eyadmkv.pantryloop.R.drawable.ic_chevron_right),
        contentDescription = null,
        tint = tint,
        modifier = modifier
            .size(15.dp)
            .then(if (rtl) Modifier.scale(-1f, 1f) else Modifier),
    )
}

/**
 * The 48dp floor, on the hit area and not on the drawing.
 *
 * iOS asks for 44pt, Android for 48dp, and this app was built with the iOS number
 * on both. This grows the box a control answers taps in without changing the
 * glyph, the pill or the circle drawn inside it: what a person sees keeps its
 * size, and what they have to hit gets the four dp the platform wants.
 */
fun Modifier.touchTarget(): Modifier = sizeIn(minWidth = TouchTarget, minHeight = TouchTarget)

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
 * Row press feedback: a grey highlight behind the row, the way a native list row
 * answers a touch. Buttons keep the opacity press; only rows use this, because a
 * fading row reads as disabled rather than pressed.
 */
@Composable
fun Modifier.iosPressableRow(
    pressedColor: Color,
    onClick: () -> Unit,
): Modifier {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val focused by interaction.collectIsFocusedAsState()
    val colors = LocalPantryColors.current
    // Pressed is the grey wash; focused is the tint at low alpha, so a keyboard
    // user can see where they are without a ring shifting the row's geometry.
    // The wash lands the instant the finger does, which is what a native list row
    // does: waiting for a fade-in reads as lag. It leaves on a short fade, so a tap
    // that opens a screen does not flash a hard edge on its way out.
    val wash = if (pressed) 1f else 0f
    val washAlpha by animateFloatAsState(
        targetValue = wash,
        animationSpec = if (pressed) tween(0) else tween(120),
        label = "rowWash",
    )
    val background = when {
        focused -> colors.focus.copy(alpha = 0.14f)
        washAlpha > 0f -> pressedColor.copy(alpha = pressedColor.alpha * washAlpha)
        else -> Color.Transparent
    }
    return this
        .background(background)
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
            // The track grows with its text instead of holding a fixed 40: at 1.5x
            // the labels were taller than the capsule and the track clipped them.
            // 40 stays the floor, so nothing moves at normal text.
            .heightIn(min = 40.dp)
            .clip(RoundedCornerShape(50))
            .background(colors.fill)
            // A 3dp inset on every side, so the thumb sits inside the track the same
            // distance at the ends and along the edges.
            .padding(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    // A percentage radius on both track and thumb: whatever height the
                    // control grows to, the two curves stay concentric without a
                    // second number to keep in sync.
                    .clip(RoundedCornerShape(50))
                    .background(if (selected) colors.controlSelected else Color.Transparent)
                    .touchTarget()
                    .iosPressable { onSelect(index) }
                    .padding(horizontal = Spacing.sm, vertical = 8.dp),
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
                    .padding(end = Spacing.sm),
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
                .padding(start = CardInset, end = CardInset, top = Spacing.xs, bottom = Spacing.sm)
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
fun IosSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    /**
     * What this switch turns on, in the row's own words. A switch with no name is
     * announced as "switch" and the person has to guess which one they are on.
     */
    label: String? = null,
) {
    val colors = LocalPantryColors.current
    val offset by animateFloatAsState(if (checked) 20f else 0f, tween(160), label = "switch")
    val track = if (checked) colors.tint else if (colors.isDark) Color(0xFF39393D) else Color(0xFFE5E5EA)
    // The track keeps its 51x31 shape; the box around it answers taps at the 48dp
    // floor, so a thumb that lands a little high still flips the switch.
    Box(
        modifier = modifier
            .touchTarget()
            // toggleable gives the switch its role and its on/off state as well as
            // the tap, which is what a screen reader reads out.
            .then(
                if (label != null) {
                    Modifier.semantics { contentDescription = label }
                } else {
                    Modifier
                },
            )
            .toggleable(value = checked, onValueChange = { onCheckedChange(it) }, role = Role.Switch),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(width = 51.dp, height = 31.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(track)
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
                    .padding(horizontal = Spacing.lg, vertical = Spacing.lg),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
                if (message != null) {
                    Spacer(Modifier.height(Spacing.xs))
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
                // One accent per dialog, and it marks the action the dialog exists
                // for. When that action is destructive it is red and the accent
                // moves to the way out; otherwise the way out is plain ink and the
                // action keeps the accent (DEC-040).
                AlertButton(
                    label = dismissLabel,
                    color = if (destructive) colors.tint else MaterialTheme.colorScheme.onSurfaceVariant,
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
                    haptic = if (destructive) {
                        HapticFeedbackType.LongPress
                    } else {
                        HapticFeedbackType.TextHandleMove
                    },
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
    /**
     * What the phone does in the hand when this is pressed. A destructive confirm
     * is the one place in the app where a tap cannot be taken back by looking at
     * the screen afterwards, so it is the one that gets the heavier answer.
     */
    haptic: HapticFeedbackType = HapticFeedbackType.TextHandleMove,
) {
    val haptics = LocalHapticFeedback.current
    Box(
        modifier = modifier
            .heightIn(min = 44.dp)
            .iosPressable {
                haptics.performHapticFeedback(haptic)
                onClick()
            },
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
    /** The option already in force, marked so the sheet says what is chosen now. */
    selectedIndex: Int? = null,
) {
    val colors = LocalPantryColors.current
    Dialog(
        onDismissRequest = onCancel,
        properties = androidx.compose.ui.window.DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            IosActionSheetCard(
                title = title,
                options = options,
                cancelLabel = cancelLabel,
                onCancel = onCancel,
                selectedIndex = selectedIndex,
            )
        }
    }
}

/**
 * The action sheet's card on its own, so the render harness can capture it.
 *
 * It is the same shape as every other sheet in the app: grabber, Cancel in the
 * bar, the title in the middle, then the choices. The options are left-aligned
 * because a list of unequal labels reads faster down a single edge, and the mark
 * for the choice in force sits on the right, where this app puts the current
 * value everywhere else.
 */
@Composable
fun IosActionSheetCard(
    title: String,
    options: List<Pair<String, () -> Unit>>,
    cancelLabel: String,
    onCancel: () -> Unit,
    selectedIndex: Int? = null,
) {
    val colors = LocalPantryColors.current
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
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = cancelLabel,
                style = MaterialTheme.typography.labelLarge,
                color = colors.tint,
                modifier = Modifier
                    .touchTarget()
                    .iosPressable(onCancel)
                    .padding(horizontal = Spacing.md, vertical = Spacing.lg),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                modifier = Modifier.weight(1f),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            Spacer(Modifier.width(60.dp))
        }
        // The list scrolls inside the sheet rather than the sheet growing past the
        // window, and the height is a whole number of rows so it ends on a boundary.
        Column(
            modifier = Modifier
                .heightIn(max = 396.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            options.forEachIndexed { index, (label, action) ->
                val selected = selectedIndex == index
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .iosPressable(action)
                        .padding(start = SeparatorInset, end = CardInset),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (selected) {
                            androidx.compose.ui.text.font.FontWeight.Medium
                        } else {
                            null
                        },
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    if (selected) {
                        Icon(
                            Icons.Outlined.Check,
                            contentDescription = null,
                            tint = colors.tint,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                if (index < options.lastIndex) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = SeparatorInset)
                            .height(0.5.dp)
                            .background(colors.separator),
                    )
                }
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
            .touchTarget()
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

/**
 * A screen's name and its one screen-wide action on one line.
 *
 * Shared by Home and Inventory so the two cannot drift: the same size, the same
 * 44dp row, the same worded action. A glyph alone in a corner is a puzzle; "+ Add"
 * is a sentence.
 */
@Composable
fun ScreenTitleRow(
    title: String,
    /** Null when the screen carries its own action and a second one would be noise. */
    actionLabel: String?,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tint = LocalPantryColors.current.tint
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(start = CardInset, end = CardInset),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (actionLabel != null) {
            Row(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .iosPressable(onAction)
                    .padding(start = Spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = androidx.compose.ui.res.painterResource(com.eyadmkv.pantryloop.R.drawable.ic_plus),
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(Spacing.xs))
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = tint,
                    maxLines = 1,
                )
            }
        }
    }
}
