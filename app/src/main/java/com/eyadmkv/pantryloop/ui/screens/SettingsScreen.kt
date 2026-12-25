package com.eyadmkv.pantryloop.ui.screens

import com.eyadmkv.pantryloop.domain.suggestedWindow
import com.eyadmkv.pantryloop.ui.components.IosActionSheet
import com.eyadmkv.pantryloop.ui.components.iosPressableRow
import com.eyadmkv.pantryloop.ui.components.IosChevron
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
import com.eyadmkv.pantryloop.data.CategoryEntity
import com.eyadmkv.pantryloop.data.StorageLocationEntity
import com.eyadmkv.pantryloop.data.AppTheme
import com.eyadmkv.pantryloop.data.UserPrefs
import com.eyadmkv.pantryloop.ui.components.CapsuleSegmented
import com.eyadmkv.pantryloop.ui.components.UndoBar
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
import com.eyadmkv.pantryloop.domain.InventoryEntry
import com.eyadmkv.pantryloop.domain.TrackingMode
import com.eyadmkv.pantryloop.ui.components.locationLabel
import com.eyadmkv.pantryloop.ui.components.categoryLabel
import com.eyadmkv.pantryloop.ui.components.stockStateLabel
import com.eyadmkv.pantryloop.ui.components.unitLabel
import com.eyadmkv.pantryloop.ui.theme.Spacing

/**
 * Settings. Only settings whose feature exists: language, theme, the expiry
 * warning window, reminders, export and restore, and about. No placeholder toggles.
 */
@Composable
fun SettingsScreen(
    prefs: UserPrefs,
    /**
     * Settings is a top-level destination in both layouts - a bottom bar tab on a
     * phone, a rail destination on a wide window - so it never draws a back arrow:
     * the bar and the rail are the way back, and an arrow beside them is a lie.
     */
    onBack: () -> Unit = {},
    /** A place to open on arrival, from a deep link; null for a normal visit. */
    initialPlace: String? = null,
    onLanguage: (AppLanguage) -> Unit,
    onTheme: (AppTheme) -> Unit,
    onWindowDays: (Int) -> Unit,
    onReminders: (Boolean) -> Unit,
    /** A place's own window, or null to inherit the one in settings (DEC-042). */
    onPlaceWindow: (String, Int?) -> Unit = { _, _ -> },
    onCheckForUpdates: (Boolean) -> Unit = {},
    /** The version installed, and the newest one a check has found, if any. */
    currentVersion: String = "",
    latestVersion: String? = null,
    onOpenReleases: () -> Unit = {},
    workspaces: List<com.eyadmkv.pantryloop.data.WorkspaceEntity> = emptyList(),
    locations: List<StorageLocationEntity>,
    categories: List<CategoryEntity>,
    entries: List<InventoryEntry>,
    placeActions: ManageActions,
    categoryActions: ManageActions,
    exportJson: (onReady: (String) -> Unit, onError: (String) -> Unit) -> Unit,
    restoreJson: (String, (com.eyadmkv.pantryloop.data.BackupCodec.Counts) -> Unit, (String) -> Unit) -> Unit,
    undoRestore: (() -> Unit, (String) -> Unit) -> Unit = { _, _ -> },
    /** Opens the licence texts: the app and its libraries, the fonts, the icons. */
    onOpenLicences: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colors = com.eyadmkv.pantryloop.ui.theme.LocalPantryColors.current
    // The file the person picked, already parsed, waiting for a yes. Parsing happens
    // in the picker callback rather than in composition: the picker accepts any file,
    // so a photo or a stray JSON will arrive here eventually, and a parse that throws
    // inside composition takes the app down.
    var pendingRestore by remember { mutableStateOf<PendingRestore?>(null) }
    var status by remember { mutableStateOf<String?>(null) }
    var restored by remember { mutableStateOf<com.eyadmkv.pantryloop.data.BackupCodec.Counts?>(null) }
    // Checked once when the screen opens: a crash report that appears mid-session is
    // not a thing, and re-reading the disk on every recomposition is not free.
    val crashReport = remember { com.eyadmkv.pantryloop.data.CrashLog.hasReport(context) }
    var openPlace by remember { mutableStateOf<ManageRow?>(null) }
    var openCategory by remember { mutableStateOf<ManageRow?>(null) }
    var creatingPlace by remember { mutableStateOf(false) }
    var windowFor by remember { mutableStateOf<StorageLocationEntity?>(null) }
    var creatingCategory by remember { mutableStateOf(false) }
    // The two choice sheets: language and theme say what is in force on the row and
    // change inside a sheet, so the screen is not two controls sitting open.
    var languageSheet by remember { mutableStateOf(false) }
    var themeSheet by remember { mutableStateOf(false) }
    // Privacy leaves the app through the browser. On a phone with no browser the
    // intent resolves to nothing, and a row that looks alive and does nothing is
    // worse than one that is absent: the tap says so under the row.
    var privacyFailed by remember { mutableStateOf(false) }

    // Reminders cannot appear without notification permission on Android 13+, and
    // the worker simply returns when it is missing. So the switch asks, and when
    // the answer is no the row says so instead of looking on and doing nothing.
    val settingsContext = LocalContext.current
    var notificationsBlocked by remember { mutableStateOf(false) }
    val notificationLauncher = rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
    ) { granted -> notificationsBlocked = !granted }
    val notificationsGranted = remember(prefs.remindersEnabled, notificationsBlocked) {
        android.os.Build.VERSION.SDK_INT < 33 ||
            androidx.core.content.ContextCompat.checkSelfPermission(
                settingsContext,
                android.Manifest.permission.POST_NOTIFICATIONS,
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
    }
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

    /**
     * Send the same file out through the share sheet, the way the shopping list
     * leaves as text: no account, no server, and it reaches a person who will never
     * install the app. The file is written into the app's cache first and handed
     * over as a content URI, so nothing else can read it without the grant.
     */
    val shareBackup = {
        exportJson({ json ->
            runCatching {
                val dir = java.io.File(context.cacheDir, "backups").apply { mkdirs() }
                val file = java.io.File(dir, "pantry-loop-backup.json")
                file.writeText(json)
                val uri = androidx.core.content.FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file,
                )
                context.startActivity(
                    Intent.createChooser(
                        Intent(Intent.ACTION_SEND).apply {
                            type = "application/json"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.settings_share_subject))
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        },
                        context.getString(R.string.settings_share_chooser),
                    ),
                )
            }.onFailure { status = it.message }
        }, { status = it })
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            val parsed = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: throw IllegalStateException()
            }.fold(
                onSuccess = { text -> com.eyadmkv.pantryloop.data.BackupCodec.inspect(text) to text },
                onFailure = {
                    com.eyadmkv.pantryloop.data.BackupCodec.Parsed.Bad(
                        context.getString(R.string.settings_backup_unreadable),
                    ) to ""
                },
            )
            when (val result = parsed.first) {
                is com.eyadmkv.pantryloop.data.BackupCodec.Parsed.Ok ->
                    pendingRestore = PendingRestore(parsed.second, result.preview)
                is com.eyadmkv.pantryloop.data.BackupCodec.Parsed.Bad -> {
                    pendingRestore = null
                    status = result.reason
                }
            }
        }
    }

    val placeRows = locations
        .filter { it.deletedAt == null }
        .map { place ->
            val own = place.windowDays
            ManageRow(
                id = place.id,
                label = locationLabel(place.key, place.name) ?: place.name.orEmpty(),
                builtIn = place.key != null,
                contents = entries.filter { it.locationId == place.id }.map { entryLine(it) },
                // The place's window rides on its own row, so there is one list of
                // places on this screen and one place in it (DEC-044).
                detail = if (own == null) {
                    stringResource(R.string.window_inherits_short)
                } else {
                    pluralStringResource(R.plurals.window_days, own, own.toString())
                },
            )
        }
    val categoryRows = categories
        .filter { it.deletedAt == null }
        .map { category ->
            ManageRow(
                id = category.id,
                label = categoryLabel(category.key, category.name) ?: category.name.orEmpty(),
                builtIn = category.key != null,
                contents = entries.filter { it.categoryId == category.id }.map { entryLine(it) },
            )
        }

    Column(modifier = modifier.fillMaxSize()) {

        Text(
            text = stringResource(R.string.settings_title),
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = CardInset, vertical = Spacing.xs),
        )
        Spacer(Modifier.height(Spacing.sm))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            // The one setting that changes what the app does for him comes first,
            // with the switch that turns it on inside the same card, so the number
            // and the switch read as one subject (DEC-044).
            IosSectionHeader(text = stringResource(R.string.settings_expiry_window))
            SectionCard {
                CapsuleSegmented(
                    options = listOf(3, 5, 7).map {
                        pluralStringResource(R.plurals.window_days, it, it.toString())
                    },
                    selectedIndex = listOf(3, 5, 7).indexOf(prefs.windowDays).coerceAtLeast(0),
                    onSelect = { onWindowDays(listOf(3, 5, 7)[it]) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = SeparatorInset, vertical = Spacing.sm),
                )
                Text(
                    text = stringResource(R.string.settings_expiry_window_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = SeparatorInset, end = CardInset, bottom = Spacing.md),
                )
                IosSeparator()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .padding(start = SeparatorInset, end = CardInset, top = Spacing.sm, bottom = Spacing.sm),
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
                    IosSwitch(
                        label = stringResource(R.string.settings_reminders),
                        checked = prefs.remindersEnabled,
                        onCheckedChange = { enabled ->
                            onReminders(enabled)
                            if (reminderPermissionNeeded(
                                    sdk = android.os.Build.VERSION.SDK_INT,
                                    granted = notificationsGranted,
                                    enabling = enabled,
                                )
                            ) {
                                notificationLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                    )
                }
                if (prefs.remindersEnabled && !notificationsGranted) {
                    IosSeparator()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = SeparatorInset, end = CardInset, top = Spacing.md, bottom = Spacing.md),
                    ) {
                        // Ink, not the helper grey: this is the only line on the screen
                        // that says reminders will not fire, so it is a statement, not a
                        // description. Not red either - red means a food is expiring.
                        Text(
                            text = stringResource(R.string.settings_reminders_blocked),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.action_open_settings),
                            style = MaterialTheme.typography.labelLarge,
                            color = iosTint(),
                            modifier = Modifier
                                .padding(top = Spacing.sm)
                                .iosPressable {
                                    runCatching {
                                        settingsContext.startActivity(
                                            Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                                .putExtra(
                                                    android.provider.Settings.EXTRA_APP_PACKAGE,
                                                    settingsContext.packageName,
                                                ),
                                        )
                                    }
                                },
                        )
                    }
                }
            }

            // Language and theme are choices, not states that need to sit open on
            // the screen: each row says what is in force and opens the app's own
            // sheet, the same one a place opens into (DEC-045).
            Spacer(Modifier.height(Spacing.xl))
            SectionCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .iosPressableRow(colors.fill) { languageSheet = true }
                        .heightIn(min = 48.dp)
                        .padding(start = SeparatorInset, end = CardInset),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.settings_language),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = if (prefs.language == AppLanguage.ARABIC) {
                            stringResource(R.string.language_arabic)
                        } else {
                            stringResource(R.string.language_english)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(Spacing.sm))
                    IosChevron()
                }
                IosSeparator()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .iosPressableRow(colors.fill) { themeSheet = true }
                        .heightIn(min = 48.dp)
                        .padding(start = SeparatorInset, end = CardInset),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.settings_theme),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = when (prefs.theme) {
                            AppTheme.LIGHT -> stringResource(R.string.theme_light)
                            AppTheme.DARK -> stringResource(R.string.theme_dark)
                            AppTheme.SYSTEM -> stringResource(R.string.theme_system)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(Spacing.sm))
                    IosChevron()
                }
            }

            IosSectionHeader(text = stringResource(R.string.settings_places))
            ManageSection(
                rows = placeRows,
                emptyText = stringResource(R.string.manage_place_empty),
                newLabel = stringResource(R.string.manage_new_place),
                onOpen = { openPlace = it },
                onNew = { creatingPlace = true },
            )

            IosSectionHeader(text = stringResource(R.string.settings_categories))
            ManageSection(
                rows = categoryRows,
                emptyText = stringResource(R.string.manage_category_empty),
                newLabel = stringResource(R.string.manage_new_category),
                onOpen = { openCategory = it },
                onNew = { creatingCategory = true },
            )

            IosSectionHeader(text = stringResource(R.string.settings_account))
            SectionCard {
                // No sign-in row: this build has no server to sign in to. The
                // section says what an account would add and what is true now,
                // rather than offering a button that cannot do anything.
                Text(
                    text = stringResource(R.string.settings_account_local),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = SeparatorInset, vertical = Spacing.md),
                )
                workspaces.forEach { workspace ->
                    IosSeparator()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .padding(horizontal = SeparatorInset),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = workspace.name,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            // Only when it adds something: the default workspace is
                            // named "Personal" and typed personal, and printing both
                            // says the same word twice.
                            val typeLabel = if (workspace.type == "household") {
                                stringResource(R.string.workspace_household)
                            } else {
                                stringResource(R.string.workspace_personal)
                            }
                            if (!workspace.name.equals(typeLabel, ignoreCase = true)) {
                                Text(
                                    text = typeLabel,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Text(
                            text = stringResource(R.string.workspace_active),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Data is two jobs, not one list: what leaves the device, and what
            // replaces it. Restore is drawn on its own and in the danger ink because
            // it overwrites everything here, and a row drawn like Save says it is as
            // safe as Save (DEC-044).
            IosSectionHeader(text = stringResource(R.string.settings_data))
            SectionCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .iosPressable { exportLauncher.launch("pantry-loop-backup.json") }
                        .heightIn(min = 48.dp)
                        .padding(horizontal = SeparatorInset, vertical = Spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_export),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.settings_export_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IosSeparator()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .iosPressable { shareBackup() }
                        .heightIn(min = 48.dp)
                        .padding(horizontal = SeparatorInset, vertical = Spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_share),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.settings_share_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // The answer to "did that work" belongs under the rows that asked for it,
            // not 160dp below in About where it was off screen (DEC-044).
            status?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = iosTint(),
                    modifier = Modifier.padding(start = CardInset + SeparatorInset, end = CardInset, top = Spacing.sm),
                )
            }

            Spacer(Modifier.height(Spacing.xl))
            SectionCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .iosPressable { restoreLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) }
                        .heightIn(min = 48.dp)
                        .padding(horizontal = SeparatorInset, vertical = Spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_restore),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.error,
                        )
                        Text(
                            text = stringResource(R.string.settings_restore_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            IosSectionHeader(text = stringResource(R.string.settings_about))
            SectionCard {
            // The switch and the version it acts on are one card: the check decides
            // whether the line under it can ever say a newer version exists.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .padding(start = SeparatorInset, end = CardInset, top = Spacing.sm, bottom = Spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_check_updates),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.settings_check_updates_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IosSwitch(
                    checked = prefs.checkForUpdates,
                    onCheckedChange = onCheckForUpdates,
                    label = stringResource(R.string.settings_check_updates),
                )
            }
            IosSeparator(leadingInset = SeparatorInset)
            // The version line is also the notice: when a check has found something
            // newer it becomes a link to the releases page, and while updates are
            // switched off it stays a plain line of text.
            if (currentVersion.isNotBlank()) {
                com.eyadmkv.pantryloop.ui.components.UpdateNoticeRow(
                    currentVersion = currentVersion,
                    latestVersion = if (prefs.checkForUpdates) latestVersion else null,
                    onOpen = onOpenReleases,
                    title = stringResource(R.string.settings_version, currentVersion),
                )
                // What a bug report needs: the version code and the commit this APK
                // was built from, not only the human version name (DEC-050).
                Text(
                    text = stringResource(R.string.settings_build, BuildConfig.VERSION_CODE, BuildConfig.GIT_SHA),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = SeparatorInset, end = SeparatorInset, bottom = Spacing.sm),
                )
                // Only when there is something to send. A row that is always there and
                // usually does nothing is a row nobody trusts (DEC-051).
                if (crashReport) {
                    IosSeparator(leadingInset = SeparatorInset)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .iosPressable {
                                runCatching {
                                    val file = com.eyadmkv.pantryloop.data.CrashLog.file(context)
                                    val uri = androidx.core.content.FileProvider.getUriForFile(
                                        context,
                                        "${context.packageName}.fileprovider",
                                        file,
                                    )
                                    context.startActivity(
                                        Intent.createChooser(
                                            Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_STREAM, uri)
                                                putExtra(
                                                    Intent.EXTRA_SUBJECT,
                                                    context.getString(R.string.settings_crash_subject),
                                                )
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            },
                                            context.getString(R.string.settings_crash_chooser),
                                        ),
                                    )
                                }.onFailure { status = it.message }
                            }
                            .heightIn(min = 48.dp)
                            .padding(horizontal = SeparatorInset, vertical = Spacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_crash),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.settings_crash_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                IosSeparator(leadingInset = SeparatorInset)
            }
            Column(modifier = Modifier.padding(horizontal = SeparatorInset, vertical = Spacing.md)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .iosPressableRow(colors.fill) { onOpenLicences() }
                        .heightIn(min = 48.dp)
                        .padding(vertical = Spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_licences),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.settings_licence),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IosChevron()
                }
                Spacer(Modifier.size(Spacing.xs))
                Text(
                    text = stringResource(R.string.settings_about_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                // Same row shape as Licences, and deliberately not the same ending:
                // no chevron, because this one leaves the app and Licences stays in
                // it, and a subtitle that says where it goes before the tap.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .iosPressableRow(colors.fill) {
                            privacyFailed = false
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, android.net.Uri.parse(PRIVACY_URL)),
                                )
                            }.onFailure { privacyFailed = true }
                        }
                        .heightIn(min = 48.dp)
                        .padding(vertical = Spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_privacy),
                            style = MaterialTheme.typography.bodyLarge,
                            color = iosTint(),
                        )
                        Text(
                            text = stringResource(R.string.settings_privacy_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (privacyFailed) {
                    Text(
                        text = stringResource(R.string.settings_privacy_failed, PRIVACY_URL),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = Spacing.xs, bottom = Spacing.xs),
                    )
                }
                Spacer(Modifier.size(Spacing.xs))
                Text(
                    text = stringResource(R.string.off_attribution),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            }
            Spacer(Modifier.height(132.dp))
        }

        // The undo for a restore sits where every other undo in the app sits. It
        // carries what was put in, so it also answers "did that work".
        val restoredCounts = restored
        UndoBar(
            text = restoredCounts?.let { counts ->
                stringResource(
                    R.string.settings_restore_done,
                    countsLine(
                        items = counts.lots,
                        categories = counts.categories,
                        places = counts.places,
                    ),
                )
            },
            actionLabel = stringResource(R.string.undo),
            onAction = { undoRestore({ restored = null }, { status = it }) },
            onDismiss = { restored = null },
        )
    }

    // A link that names a place opens that place once, and only once: dismissing the
    // sheet must not bring it back on the next recomposition (DEC-046).
    var openedInitialPlace by remember(initialPlace) { mutableStateOf(false) }
    LaunchedEffect(initialPlace, placeRows) {
        if (!openedInitialPlace && initialPlace != null) {
            placeRows.firstOrNull { it.id == initialPlace }?.let {
                openPlace = it
                openedInitialPlace = true
            }
        }
    }

    val placeRow = openPlace
    if (placeRow != null || creatingPlace) {
        ManageSheet(
            row = placeRow,
            title = stringResource(R.string.manage_place_title),
            newTitle = stringResource(R.string.manage_new_place),
            contentsHeader = stringResource(R.string.manage_place_contents),
            contentsEmpty = stringResource(R.string.manage_place_empty_list),
            // The action names the place: "Archive Shelf", not "Archive this place".
            archiveLabel = stringResource(R.string.manage_archive_place, placeRow?.label.orEmpty()),
            archiveHint = pluralStringResource(
                R.plurals.manage_archive_place_hint,
                placeRow?.contents?.size ?: 0,
                placeRow?.contents?.size ?: 0,
            ),
            onDismiss = {
                openPlace = null
                creatingPlace = false
            },
            onSave = { name, result ->
                if (placeRow == null) {
                    placeActions.create(name) { ok ->
                        result(ok)
                        if (ok) creatingPlace = false
                    }
                } else {
                    placeActions.rename(placeRow.id, name) { ok ->
                        result(ok)
                        if (ok) openPlace = null
                    }
                }
            },
            onArchive = placeRow?.let { row ->
                {
                    openPlace = null
                    placeActions.archive(row.id, row.label, row.contents.size)
                }
            },
            windowValue = placeRow?.let { row ->
                val place = locations.firstOrNull { it.id == row.id }
                val days = place?.windowDays
                if (days == null) {
                    stringResource(R.string.window_inherits_short)
                } else {
                    pluralStringResource(R.plurals.window_days, days, days.toString())
                }
            },
            onWindow = placeRow?.let { row ->
                {
                    windowFor = locations.firstOrNull { it.id == row.id }
                }
            },
        )
    }

    // Language and theme sheets. The choice applies on the tap and the sheet closes
    // in the same frame: the language is a composition locale, so the screen redraws
    // in the new one rather than restarting the activity (DEC-045).
    if (languageSheet) {
        IosActionSheet(
            title = stringResource(R.string.settings_language),
            options = listOf(
                stringResource(R.string.language_english) to {
                    languageSheet = false
                    onLanguage(AppLanguage.ENGLISH)
                },
                stringResource(R.string.language_arabic) to {
                    languageSheet = false
                    onLanguage(AppLanguage.ARABIC)
                },
            ),
            cancelLabel = stringResource(R.string.action_cancel),
            onCancel = { languageSheet = false },
            selectedIndex = if (prefs.language == AppLanguage.ARABIC) 1 else 0,
        )
    }

    if (themeSheet) {
        IosActionSheet(
            title = stringResource(R.string.settings_theme),
            options = listOf(
                stringResource(R.string.theme_light) to {
                    themeSheet = false
                    onTheme(AppTheme.LIGHT)
                },
                stringResource(R.string.theme_dark) to {
                    themeSheet = false
                    onTheme(AppTheme.DARK)
                },
                stringResource(R.string.theme_system) to {
                    themeSheet = false
                    onTheme(AppTheme.SYSTEM)
                },
            ),
            cancelLabel = stringResource(R.string.action_cancel),
            onCancel = { themeSheet = false },
            selectedIndex = when (prefs.theme) {
                AppTheme.LIGHT -> 0
                AppTheme.DARK -> 1
                AppTheme.SYSTEM -> 2
            },
        )
    }

    // The window sheet opens from the place sheet, above it, and closing it leaves
    // the place sheet where it was. The value the place has now is marked, and the
    // value this place would sensibly take is offered first (DEC-042, DEC-044).
    val windowPlace = windowFor
    if (windowPlace != null) {
        val suggested = suggestedWindow(windowPlace.key)
        val choices: List<Pair<String, Int?>> = buildList {
            add(pluralStringResource(R.plurals.window_inherit, prefs.windowDays, prefs.windowDays.toString()) to null)
            if (suggested != null && suggested != prefs.windowDays) {
                add(pluralStringResource(R.plurals.window_days_suggested, suggested, suggested.toString()) to suggested)
            }
            listOf(3, 5, 7, 14, 30)
                .filter { it != prefs.windowDays && it != suggested }
                .forEach { add(pluralStringResource(R.plurals.window_days, it, it.toString()) to it) }
            // The value in force is always in the list, even when it happens to equal
            // the default or the suggestion, so the sheet can mark what is true now.
            val current = windowPlace.windowDays
            if (current != null && none { it.second == current }) {
                add(pluralStringResource(R.plurals.window_days, current, current.toString()) to current)
            }
        }
        IosActionSheet(
            title = stringResource(R.string.window_sheet_title),
            options = choices.map { (label, days) ->
                label to {
                    onPlaceWindow(windowPlace.id, days)
                    windowFor = null
                }
            },
            cancelLabel = stringResource(R.string.action_cancel),
            onCancel = { windowFor = null },
            selectedIndex = choices.indexOfFirst { it.second == windowPlace.windowDays }
                .takeIf { it >= 0 },
        )
    }


    val categoryRow = openCategory
    if (categoryRow != null || creatingCategory) {
        ManageSheet(
            row = categoryRow,
            title = stringResource(R.string.manage_category_title),
            newTitle = stringResource(R.string.manage_new_category),
            contentsHeader = stringResource(R.string.manage_category_contents),
            contentsEmpty = stringResource(R.string.manage_category_empty_list),
            archiveLabel = stringResource(R.string.manage_archive_category, categoryRow?.label.orEmpty()),
            archiveHint = pluralStringResource(
                R.plurals.manage_archive_category_hint,
                categoryRow?.contents?.size ?: 0,
                categoryRow?.contents?.size ?: 0,
            ),
            onDismiss = {
                openCategory = null
                creatingCategory = false
            },
            onSave = { name, result ->
                if (categoryRow == null) {
                    categoryActions.create(name) { ok ->
                        result(ok)
                        if (ok) creatingCategory = false
                    }
                } else {
                    categoryActions.rename(categoryRow.id, name) { ok ->
                        result(ok)
                        if (ok) openCategory = null
                    }
                }
            },
            onArchive = categoryRow?.let { row ->
                {
                    openCategory = null
                    categoryActions.archive(row.id, row.label, row.contents.size)
                }
            },
        )
    }

    val pending = pendingRestore
    if (pending != null) {
        val here = countsLine(
            items = entries.size,
            categories = categories.count { it.deletedAt == null },
            places = locations.count { it.deletedAt == null },
        )
        val there = countsLine(
            items = pending.preview.counts.lots,
            categories = pending.preview.counts.categories,
            places = pending.preview.counts.places,
        )
        IosAlert(
            title = stringResource(R.string.settings_restore_confirm),
            message = stringResource(R.string.settings_restore_confirm_body, here, there),
            confirmLabel = stringResource(R.string.settings_restore_action),
            onConfirm = {
                restoreJson(pending.json, { counts ->
                    status = null
                    restored = counts
                    pendingRestore = null
                }, {
                    status = it
                    pendingRestore = null
                })
            },
            dismissLabel = stringResource(R.string.action_cancel),
            onDismiss = { pendingRestore = null },
            // Replacing everything is destructive, and red on a verb means the thing
            // it acts on goes away (DEC-037).
            destructive = true,
        )
    }

}

/** Where the privacy page lives (DEC-052). */
const val PRIVACY_URL = "https://github.com/eyadmkv/pantry-loop/blob/main/docs/privacy.md"

/**
 * When turning reminders on has to ask for notification permission. Android 13 is
 * the first version that needs the runtime grant; below it, and when the grant is
 * already there, there is nothing to ask.
 */
internal fun reminderPermissionNeeded(sdk: Int, granted: Boolean, enabling: Boolean): Boolean =
    enabling && !granted && sdk >= 33

/** The file a person picked, already read and parsed, waiting for a yes. */
private data class PendingRestore(
    val json: String,
    val preview: com.eyadmkv.pantryloop.data.BackupCodec.Preview,
)

/**
 * "12 items, 4 categories, 3 places" in the reader's language. Plurals are looked
 * up per number rather than per sentence, so 1 item and 1 place each read correctly.
 */
@Composable
private fun countsLine(items: Int, categories: Int, places: Int): String {
    val separator = stringResource(R.string.counts_separator)
    return listOf(
        pluralStringResource(R.plurals.backup_items, items, items),
        pluralStringResource(R.plurals.backup_categories, categories, categories),
        pluralStringResource(R.plurals.backup_places, places, places),
    ).joinToString(separator)
}
