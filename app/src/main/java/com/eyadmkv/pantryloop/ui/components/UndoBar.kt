package com.eyadmkv.pantryloop.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.animation.core.tween
import com.eyadmkv.pantryloop.ui.theme.LocalPantryColors
import com.eyadmkv.pantryloop.ui.theme.Spacing
import com.eyadmkv.pantryloop.ui.theme.Motion

/**
 * The app's one undo bar. It exists because Material's snackbar draws itself at
 * the very bottom edge, which is exactly where the floating navigation capsule
 * lives, and because every undo in the app should be the same object with the
 * same window rather than six arrangements of the same idea.
 *
 * The newest message wins: if something is already showing and another thing is
 * deleted, the new bar replaces it and the earlier undo closes with it. That is
 * deliberate. Two undos stacked would mean the person has to read which is which
 * while the thing they just did scrolls away.
 */
@Composable
fun UndoBar(
    text: String?,
    actionLabel: String?,
    onAction: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    /** Space kept clear below the bar, so it clears the navigation capsule. */
    bottomInset: androidx.compose.ui.unit.Dp = 0.dp,
) {
    val colors = LocalPantryColors.current
    AnimatedVisibility(
        visible = text != null,
        // The bar arrives on the same beat the deleted row leaves on, so the two read
        // as one action instead of a disappearance and an unrelated notification.
        enter = slideInVertically(tween(Motion.standard)) { it / 2 } + fadeIn(tween(Motion.fast)),
        exit = slideOutVertically(tween(Motion.fast)) { it / 2 } + fadeOut(tween(Motion.fast)),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = Spacing.lg)
                .padding(bottom = bottomInset)
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(colors.card)
                .border(0.5.dp, colors.separator, RoundedCornerShape(16.dp))
                .heightIn(min = 52.dp)
                .padding(start = Spacing.lg, end = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = text.orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            if (actionLabel != null) {
                Box(
                    modifier = Modifier
                        .iosPressable {
                            onAction()
                            onDismiss()
                        }
                        .touchTarget().padding(horizontal = Spacing.md, vertical = Spacing.lg),
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = iosTint(),
                    )
                }
            }
        }
    }
}
