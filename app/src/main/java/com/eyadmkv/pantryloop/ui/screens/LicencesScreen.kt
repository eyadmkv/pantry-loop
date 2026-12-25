package com.eyadmkv.pantryloop.ui.screens

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eyadmkv.pantryloop.R
import com.eyadmkv.pantryloop.ui.components.IosSectionHeader
import com.eyadmkv.pantryloop.ui.components.SectionCard
import com.eyadmkv.pantryloop.ui.components.SeparatorInset
import com.eyadmkv.pantryloop.ui.components.iosTint
import com.eyadmkv.pantryloop.ui.theme.Spacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The licence texts the app owes the people who use it: Apache 2.0 for the app and
 * every library in it, SIL OFL 1.1 for the two typefaces, and the two icon notices.
 *
 * The texts are files in `assets/licences`, not string resources, because a licence
 * has to ship exactly as published: strings.xml escapes apostrophes, normalises
 * whitespace and duplicates every entry into the resource table per configuration.
 * An asset is copied verbatim, so what this screen shows is the file that was
 * audited.
 */
private data class LicenceTexts(
    val apache: String = "",
    val ofl: String = "",
    val isc: String = "",
    val mit: String = "",
)

private fun readLicence(context: Context, name: String): String =
    runCatching {
        context.assets.open("licences/$name").bufferedReader().use { it.readText() }
    }.getOrDefault("")

@Composable
fun LicencesScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    // Four files, about 18KB in total, read off the main thread once. A missing or
    // unreadable file reads as empty and the section simply does not draw its body,
    // so a broken asset can never blank the screen or crash it.
    val texts by produceState(initialValue = LicenceTexts(), context) {
        value = withContext(Dispatchers.IO) {
            LicenceTexts(
                apache = readLicence(context, "apache-2.0.txt"),
                ofl = readLicence(context, "ofl-1.1.txt"),
                isc = readLicence(context, "isc-lucide.txt"),
                mit = readLicence(context, "mit-feather.txt"),
            )
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // The same bar every pushed screen draws: a back arrow and a title, nothing
        // else, so the only way out is the way in.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .heightIn(min = 44.dp)
                .padding(horizontal = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(
                    Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                    tint = iosTint(),
                )
            }
            Text(
                text = stringResource(R.string.licences_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = stringResource(R.string.licences_note),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = SeparatorInset, vertical = Spacing.sm),
            )

            LicenceSection(
                title = stringResource(R.string.licences_apache),
                subtitle = stringResource(R.string.licences_apache_desc),
                body = texts.apache,
            )
            LicenceSection(
                title = stringResource(R.string.licences_ofl),
                subtitle = stringResource(R.string.licences_ofl_desc),
                body = texts.ofl,
            )
            LicenceSection(
                title = stringResource(R.string.licences_icons),
                subtitle = stringResource(R.string.licences_isc),
                body = texts.isc,
            )
            LicenceSection(
                title = "",
                subtitle = stringResource(R.string.licences_mit),
                body = texts.mit,
            )

            Spacer(Modifier.height(Spacing.xxxl))
        }
    }
}

@Composable
private fun LicenceSection(title: String, subtitle: String, body: String) {
    if (title.isNotEmpty()) IosSectionHeader(text = title)
    SectionCard {
        if (subtitle.isNotEmpty()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(
                    start = SeparatorInset,
                    end = SeparatorInset,
                    top = Spacing.md,
                ),
            )
        }
        // A licence is English and published left to right. Pinning the direction
        // keeps each line's trailing punctuation where it was written when the app
        // is running in Arabic; without it, a wrapped line starts on the wrong side.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            SelectionContainer {
                Text(
                    text = body,
                    // Monospace because these texts are hard-wrapped at a column:
                    // a proportional face turns the ragged right edge into noise.
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(
                        start = SeparatorInset,
                        end = SeparatorInset,
                        top = Spacing.sm,
                        bottom = Spacing.lg,
                    ),
                )
            }
        }
    }
}
