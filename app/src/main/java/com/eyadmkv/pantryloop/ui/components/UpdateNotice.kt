package com.eyadmkv.pantryloop.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.eyadmkv.pantryloop.R
import com.eyadmkv.pantryloop.domain.Version
import com.eyadmkv.pantryloop.ui.theme.LocalPantryColors
import com.eyadmkv.pantryloop.ui.theme.Spacing

/**
 * The newest version, when it is newer than the one installed.
 *
 * Pure, so the rule that decides whether the notice appears can be tested: a
 * latest version that cannot be read, or one that is not newer, means no notice.
 */
fun newerVersion(current: String, latest: String?): String? {
    val now = Version.parse(current) ?: return null
    val next = Version.parse(latest) ?: return null
    return if (next > now) latest?.trim() else null
}

/**
 * The autoupdater, as a row: it says what is installed, and when something newer
 * exists it says so and opens the releases page.
 *
 * It is a notice and not an installer. Without a stable signing key an in-app
 * update cannot be installed by the app itself, so this points at the place the
 * download lives rather than pretending to do the job. It also never blocks: the
 * app is fully usable with this row sitting there.
 */
@Composable
fun UpdateNoticeRow(
    currentVersion: String,
    latestVersion: String?,
    onOpen: () -> Unit,
    /** What the row is called on the left. Defaults to the plain word. */
    title: String = "",
) {
    val colors = LocalPantryColors.current
    val newer = newerVersion(currentVersion, latestVersion)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .then(if (newer != null) Modifier.iosPressable(onOpen) else Modifier)
            .padding(start = SeparatorInset, end = SeparatorInset),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title.ifBlank { stringResource(R.string.update_row_title) },
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(Spacing.sm))
        if (newer != null) {
            Icon(
                painter = painterResource(R.drawable.ic_refresh_cw),
                contentDescription = null,
                tint = colors.tint,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(Spacing.xs))
            Text(
                text = stringResource(R.string.update_available, newer),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.width(Spacing.xs))
            IosChevron(tint = colors.tint)
        } else if (title.isBlank()) {
            // Only when the row has no name of its own: a row already labelled
            // "Pantry Loop 0.2.0" does not need "0.2.0" beside it as well.
            Text(
                text = currentVersion,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.label2,
                maxLines = 1,
            )
        }
    }
}
