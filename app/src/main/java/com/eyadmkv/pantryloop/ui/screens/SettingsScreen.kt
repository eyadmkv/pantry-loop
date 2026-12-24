package com.eyadmkv.pantryloop.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.eyadmkv.pantryloop.BuildConfig
import com.eyadmkv.pantryloop.R
import com.eyadmkv.pantryloop.data.AppLanguage
import com.eyadmkv.pantryloop.data.AppTheme
import com.eyadmkv.pantryloop.data.UserPrefs
import com.eyadmkv.pantryloop.ui.components.CapsuleSegmented
import com.eyadmkv.pantryloop.ui.components.CardInset
import com.eyadmkv.pantryloop.ui.components.IosAlert
import com.eyadmkv.pantryloop.ui.components.IosSectionHeader
import com.eyadmkv.pantryloop.ui.components.IosSeparator
import com.eyadmkv.pantryloop.ui.components.IosSwitch
import com.eyadmkv.pantryloop.ui.components.SectionCard
import com.eyadmkv.pantryloop.ui.components.SeparatorInset
import com.eyadmkv.pantryloop.ui.components.iosPressable
import com.eyadmkv.pantryloop.ui.components.iosTint
import com.eyadmkv.pantryloop.ui.components.SegmentedChoice
import com.eyadmkv.pantryloop.ui.components.SectionHeader
import com.eyadmkv.pantryloop.ui.theme.Spacing

/**
 * Settings. Only settings whose feature exists: language, theme, the expiry
 * warning window, reminders, export and restore, and about. No placeholder toggles.
 */
@Composable
fun SettingsScreen(
    prefs: UserPrefs,
    onBack: () -> Unit,
    onLanguage: (AppLanguage) -> Unit,
    onTheme: (AppTheme) -> Unit,
    onWindowDays: (Int) -> Unit,
    onReminders: (Boolean) -> Unit,
    exportJson: (onReady: (String) -> Unit, onError: (String) -> Unit) -> Unit,
    restoreJson: (String, (Int, Int) -> Unit, (String) -> Unit) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var pendingRestore by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf<String?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            exportJson({ json ->
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
                }.onSuccess { status = context.getString(R.string.settings_export_done) }
                    .onFailure { status = it.message }
            }, { status = it })
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.onSuccess { pendingRestore = it }
                .onFailure { status = it.message }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .heightIn(min = 44.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                    tint = iosTint(),
                )
            }
        }
        Text(
            text = stringResource(R.string.settings_title),
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = CardInset, vertical = 4.dp),
        )
        Spacer(Modifier.height(8.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            IosSectionHeader(text = stringResource(R.string.settings_language))
            SectionCard {
            CapsuleSegmented(
                options = listOf(
                    stringResource(R.string.language_english),
                    stringResource(R.string.language_arabic),
                ),
                selectedIndex = when (prefs.language) {
                    AppLanguage.ARABIC -> 1
                    else -> 0
                },
                onSelect = {
                    onLanguage(if (it == 0) AppLanguage.ENGLISH else AppLanguage.ARABIC)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
            )
            }

            IosSectionHeader(text = stringResource(R.string.settings_theme))
            SectionCard {
            CapsuleSegmented(
                options = listOf(
                    stringResource(R.string.theme_light),
                    stringResource(R.string.theme_dark),
                    stringResource(R.string.theme_system),
                ),
                selectedIndex = when (prefs.theme) {
                    AppTheme.LIGHT -> 0
                    AppTheme.DARK -> 1
                    AppTheme.SYSTEM -> 2
                },
                onSelect = {
                    onTheme(
                        when (it) {
                            0 -> AppTheme.LIGHT
                            1 -> AppTheme.DARK
                            else -> AppTheme.SYSTEM
                        },
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
            )
            }

            IosSectionHeader(text = stringResource(R.string.settings_expiry_window))
            SectionCard {
            CapsuleSegmented(
                options = listOf(3, 5, 7).map { pluralStringResource(R.plurals.window_days, it, it) },
                selectedIndex = listOf(3, 5, 7).indexOf(prefs.windowDays).coerceAtLeast(0),
                onSelect = { onWindowDays(listOf(3, 5, 7)[it]) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
            )
            }

            Spacer(Modifier.height(12.dp))
            SectionCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .padding(start = SeparatorInset, end = CardInset, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_reminders),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.settings_reminders_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IosSwitch(checked = prefs.remindersEnabled, onCheckedChange = onReminders)
            }
            }

            IosSectionHeader(text = stringResource(R.string.settings_data))
            SectionCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .iosPressable { exportLauncher.launch("pantry-loop-backup.json") }
                        .heightIn(min = 44.dp)
                        .padding(horizontal = SeparatorInset),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.settings_export),
                        style = MaterialTheme.typography.bodyLarge,
                        color = iosTint(),
                    )
                }
                IosSeparator()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .iosPressable { restoreLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) }
                        .heightIn(min = 44.dp)
                        .padding(horizontal = SeparatorInset),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.settings_restore),
                        style = MaterialTheme.typography.bodyLarge,
                        color = iosTint(),
                    )
                }
            }

            IosSectionHeader(text = stringResource(R.string.settings_about))
            SectionCard {
            Column(modifier = Modifier.padding(horizontal = SeparatorInset, vertical = 10.dp)) {
                Text(
                    text = stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.size(Spacing.xs))
                Text(
                    text = stringResource(R.string.settings_licence),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.size(Spacing.xs))
                Text(
                    text = stringResource(R.string.settings_about_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.size(Spacing.xs))
                Text(
                    text = stringResource(R.string.off_attribution),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                status?.let {
                    Spacer(Modifier.size(Spacing.sm))
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = iosTint(),
                    )
                }
            }
            }
            Spacer(Modifier.height(132.dp))
        }
    }

    val pending = pendingRestore
    if (pending != null) {
        val preview = remember(pending) { com.eyadmkv.pantryloop.data.BackupCodec.preview(pending) }
        IosAlert(
            title = stringResource(R.string.settings_restore_confirm),
            message = stringResource(
                R.string.settings_restore_confirm_body,
                preview.foods,
                preview.lots,
            ),
            confirmLabel = stringResource(R.string.settings_restore),
            onConfirm = {
                restoreJson(pending, { foods, lots ->
                    status = context.getString(R.string.settings_restore_done, foods, lots)
                    pendingRestore = null
                }, {
                    status = it
                    pendingRestore = null
                })
            },
            dismissLabel = stringResource(R.string.action_cancel),
            onDismiss = { pendingRestore = null },
        )
    }

}
