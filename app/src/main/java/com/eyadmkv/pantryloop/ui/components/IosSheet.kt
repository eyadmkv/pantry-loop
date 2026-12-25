package com.eyadmkv.pantryloop.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.eyadmkv.pantryloop.R
import com.eyadmkv.pantryloop.ui.theme.LocalPantryColors
import com.eyadmkv.pantryloop.ui.theme.Spacing
import com.eyadmkv.pantryloop.ui.theme.Radius
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * How tall a sheet is. Two detents, no more: the height of what is in it, and
 * the whole window. A sheet that can stop anywhere is a sheet that stops in the
 * wrong place.
 */
enum class SheetDetent {
    /** As tall as its content needs, up to the window. */
    Content,

    /** The whole window, minus a strip of the screen it came from. */
    Full,
}

/**
 * The rule for the confirm, in one place so no screen has to invent it: the
 * button applies a change, so it is off while the selection is the value already
 * in force. A button that does nothing when pressed is worse than one that is
 * plainly off.
 */
fun sheetConfirmEnabled(selectedIndex: Int?, currentIndex: Int?): Boolean =
    selectedIndex != null && selectedIndex != currentIndex

/**
 * The one sheet in the app.
 *
 * Rule three of the brief: never two surfaces stacked. This container is the only
 * one that exists, so a second decision is made inline in the same sheet, or the
 * sheet closes and the next one replaces it. Nothing in here opens another sheet.
 *
 * The bar is a round close button on the leading edge, the headline in the middle
 * and a round confirm on the trailing edge, which is disabled at 35% until there
 * is something to confirm. The grabber and the scrim both dismiss, as does back.
 */
@Composable
fun IosSheet(
    title: String,
    onDismiss: () -> Unit,
    confirmEnabled: Boolean = true,
    onConfirm: () -> Unit = onDismiss,
    detent: SheetDetent = SheetDetent.Content,
    /**
     * False when the sheet has nothing to commit: taps apply as they happen, so a
     * tick would promise a change that does not exist. The close is then the whole
     * of the header, and the headline stays centred by holding its place.
     */
    showConfirm: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = LocalPantryColors.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        // Back closes the sheet rather than the screen behind it.
        BackHandler(onBack = onDismiss)
        Box(modifier = Modifier.fillMaxSize()) {
            // The scrim is a dim, not a curtain: a quarter black in light, half in
            // dark, where the surface behind is already dark.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Color.Black.copy(alpha = if (colors.isDark) 0.5f else 0.25f),
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    ),
            )
            // The keyboard pushes the sheet up instead of covering it.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding(),
                contentAlignment = Alignment.BottomCenter,
            ) {
                IosSheetSurface(
                    title = title,
                    onDismiss = onDismiss,
                    confirmEnabled = confirmEnabled,
                    onConfirm = onConfirm,
                    detent = detent,
                    showConfirm = showConfirm,
                    content = content,
                )
            }
        }
    }
}

/**
 * The sheet itself, outside the dialog window, so the render harness can capture
 * it and so a screen can show one without a window of its own.
 */
@Composable
fun IosSheetSurface(
    title: String,
    onDismiss: () -> Unit,
    confirmEnabled: Boolean = true,
    onConfirm: () -> Unit = onDismiss,
    detent: SheetDetent = SheetDetent.Content,
    showConfirm: Boolean = true,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = LocalPantryColors.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val dragOffset = remember { Animatable(0f) }
    val dismissThreshold = with(density) { 96.dp.toPx() }
    // A flick dismisses even when it never travelled far: the finger said where it
    // was going, and making it drag the whole way ignores that.
    val dismissVelocity = with(density) { 900.dp.toPx() }
    var dragVelocity by remember { mutableFloatStateOf(0f) }
    var lastDragTime by remember { mutableLongStateOf(0L) }
    // The sheet rises into place instead of appearing at full height. It is the
    // only thing that moves, and it says where the sheet came from.
    val enter = remember { Animatable(1f) }
    LaunchedEffect(Unit) {
        enter.animateTo(0f, spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMediumLow))
    }
    val rise = with(density) { 140.dp.toPx() }

    Column(
        modifier = modifier
            .fillMaxWidth()
            // Content is as tall as what is in it; Full is the whole window
            // minus the strip of screen the sheet came from.
            .then(
                if (detent == SheetDetent.Full) {
                    Modifier.fillMaxHeight(0.94f)
                } else {
                    Modifier
                },
            )
            .offset { IntOffset(0, (dragOffset.value + enter.value * rise).roundToInt()) }
            .clip(RoundedCornerShape(topStart = Radius.sheet, topEnd = Radius.sheet))
            .background(colors.surfaceRaised)
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = {
                        dragVelocity = 0f
                        lastDragTime = 0L
                    },
                    onDragEnd = {
                        if (dragOffset.value > dismissThreshold || dragVelocity > dismissVelocity) {
                            onDismiss()
                        } else {
                            // Back to rest on a spring, so a short pull returns with a
                            // little weight instead of easing like a value change.
                            scope.launch {
                                dragOffset.animateTo(
                                    0f,
                                    spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
                                )
                            }
                        }
                    },
                    onDragCancel = {
                        scope.launch {
                            dragOffset.animateTo(
                                0f,
                                spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
                            )
                        }
                    },
                    onVerticalDrag = { change, dragAmount ->
                        // Downward speed from the finger itself, sampled per event, so a
                        // fast flick reads as intent and a slow pull does not.
                        val now = change.uptimeMillis
                        if (lastDragTime != 0L && now > lastDragTime) {
                            val seconds = (now - lastDragTime) / 1000f
                            if (seconds > 0f) {
                                dragVelocity = dragVelocity * 0.6f + (dragAmount / seconds) * 0.4f
                            }
                        }
                        lastDragTime = now
                        val next = (dragOffset.value + dragAmount).coerceAtLeast(0f)
                        scope.launch { dragOffset.snapTo(next) }
                    },
                )
            },
    ) {
        // Grabber: the affordance for the drag above, and a dismiss target of its
        // own for anyone who taps it.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = Spacing.sm, bottom = Spacing.xs),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .width(36.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(colors.separator)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    ),
            )
        }
        SheetBar(
            title = title,
            onDismiss = onDismiss,
            confirmEnabled = confirmEnabled,
            onConfirm = onConfirm,
            showConfirm = showConfirm,
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (detent == SheetDetent.Full) Modifier.weight(1f) else Modifier)
                .navigationBarsPadding()
                .padding(bottom = Spacing.lg),
            content = content,
        )
    }
}

/**
 * The bar for a sheet that picks rather than commits: the same shape as the round
 * one above, with words instead of circles.
 *
 * Four sheets had grown their own copy of this row, which is how one surface ended
 * up with two radii and two headers. They share this now, so the only difference
 * between a sheet is whether its confirm is a tick or a word.
 */
@Composable
fun SheetTextBar(
    title: String,
    cancelLabel: String,
    confirmLabel: String? = null,
    confirmEnabled: Boolean = true,
    onCancel: () -> Unit,
    onConfirm: () -> Unit = {},
) {
    val colors = LocalPantryColors.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = cancelLabel,
            style = MaterialTheme.typography.labelLarge,
            color = colors.tint,
            modifier = Modifier
                .iosPressable(onCancel)
                .touchTarget()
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
        if (confirmLabel != null) {
            Text(
                text = confirmLabel,
                style = MaterialTheme.typography.labelLarge,
                color = if (confirmEnabled) colors.tint else colors.tint.copy(alpha = 0.4f),
                modifier = Modifier
                    .iosPressable { if (confirmEnabled) onConfirm() }
                    .touchTarget()
                    .padding(horizontal = Spacing.md, vertical = Spacing.lg),
            )
        } else {
            // The place the word would have taken, held empty so the title stays
            // in the middle of the bar instead of sliding toward the edge.
            Spacer(Modifier.width(60.dp))
        }
    }
}

@Composable
private fun SheetBar(
    title: String,
    onDismiss: () -> Unit,
    confirmEnabled: Boolean,
    onConfirm: () -> Unit,
    showConfirm: Boolean,
) {
    val colors = LocalPantryColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .padding(horizontal = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        // Dismiss is quiet: the glyph and nothing behind it. Confirm carries the
        // accent. Two identical grey circles make the primary action look like
        // the secondary one.
        SheetRoundButton(
            iconRes = R.drawable.ic_x,
            label = stringResource(R.string.action_cancel),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            filled = false,
            onClick = onDismiss,
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = Spacing.sm),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        if (showConfirm) {
            // Disabled reads as the accent at 35%, never as a grey button: it is
            // the same control, not a different one.
            SheetRoundButton(
                iconRes = R.drawable.ic_check,
                label = stringResource(R.string.action_done),
                tint = if (confirmEnabled) colors.tint else colors.tint.copy(alpha = 0.35f),
                enabled = confirmEnabled,
                filled = true,
                onClick = onConfirm,
            )
        } else {
            // The place the tick would have taken, held empty so the headline
            // stays in the middle of the bar rather than sliding toward the edge.
            Spacer(Modifier.touchTarget())
        }
    }
}

@Composable
private fun SheetRoundButton(
    iconRes: Int,
    label: String,
    tint: Color,
    enabled: Boolean = true,
    filled: Boolean = true,
    onClick: () -> Unit,
) {
    val colors = LocalPantryColors.current
    // The confirm is the tap that commits, so it is the one that answers in the
    // hand. Dismiss is a way out, not a change, and gets nothing.
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val background = when {
        !filled -> Color.Transparent
        !enabled -> colors.tint.copy(alpha = 0.06f)
        else -> colors.tint.copy(alpha = 0.12f)
    }
    Box(
        modifier = Modifier
            .touchTarget()
            .clip(CircleShape)
            .background(background)
            .then(
                if (enabled) {
                    Modifier.iosPressable {
                        if (filled) {
                            haptics.performHapticFeedback(
                                androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove,
                            )
                        }
                        onClick()
                    }
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(18.dp),
        )
    }
}
