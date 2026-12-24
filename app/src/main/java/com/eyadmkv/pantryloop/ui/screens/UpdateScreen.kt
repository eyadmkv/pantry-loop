package com.eyadmkv.pantryloop.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.eyadmkv.pantryloop.R
import com.eyadmkv.pantryloop.domain.UpdateState
import com.eyadmkv.pantryloop.ui.components.CardInset
import com.eyadmkv.pantryloop.ui.components.iosPressable
import com.eyadmkv.pantryloop.ui.theme.LocalPantryColors
import com.eyadmkv.pantryloop.ui.theme.Radius
import com.eyadmkv.pantryloop.ui.theme.Spacing

/**
 * The update notice, as a whole screen with one action.
 *
 * It is a notice, not a gate: the app runs whether or not this was ever shown, and
 * a check that fails never reaches it (see evaluateUpdate). It says the version in
 * force first, then the version that is needed, and gives one way forward. There is
 * no second action, because a screen with two ways out asks the person to choose
 * something the app should have decided.
 */
@Composable
fun UpdateScreen(
    state: UpdateState,
    currentVersion: String,
    requiredVersion: String?,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    /**
     * A second way off the screen, and the honest one: a blocking gate makes
     * Settings unreachable exactly when someone would want the switch, so the
     * switch is here too. It is quiet - text weight, no fill - because it is not
     * the way forward, it is the way out.
     */
    onDisableUpdates: (() -> Unit)? = null,
) {
    val colors = LocalPantryColors.current
    val behind = state == UpdateState.BEHIND
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .padding(horizontal = CardInset + Spacing.sm),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_refresh_cw),
                contentDescription = null,
                tint = colors.tint,
                modifier = Modifier.size(32.dp),
            )
            Spacer(Modifier.height(Spacing.lg))
            Text(
                text = stringResource(
                    if (behind) R.string.update_title_behind else R.string.update_title_current,
                ),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(Spacing.sm))
            Text(
                text = if (behind) {
                    // Current first, then required: what you have, then what is
                    // needed. The other order reads as a demand before a fact.
                    stringResource(
                        R.string.update_body_behind,
                        currentVersion,
                        requiredVersion ?: "",
                    )
                } else {
                    stringResource(R.string.update_body_current, currentVersion)
                },
                style = MaterialTheme.typography.bodyLarge,
                color = colors.label2,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(Spacing.xxl))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .clip(RoundedCornerShape(Radius.medium))
                    .background(colors.tint)
                    .iosPressable(onAction),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(
                        if (behind) R.string.update_action_get else R.string.update_action_continue,
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onBrand,
                )
            }
            if (behind && onDisableUpdates != null) {
                Spacer(Modifier.height(Spacing.sm))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(Radius.medium))
                        .iosPressable(onDisableUpdates),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.update_action_disable),
                        // Neutral, the same grey as the version line above it: the
                        // accent on this screen belongs to the button, and two
                        // accent-coloured actions make two primaries.
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.label2,
                    )
                }
            }
        }
    }
}
