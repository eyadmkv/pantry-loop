# Decisions and deviations

The planning documents live outside this repository. This file records where the
Android client departs from them, why, and what the consequence is. It follows the
rule in the planning set's own decision log: a conflict is recorded and resolved,
never silently changed.

Status values: **deferred** (postponed, still intended), **changed** (deliberately
different from the document), **confirmed** (agrees with the documents).

| ID | Topic | Document position | This build | Status | Consequence |
|---|---|---|---|---|---|
| DEC-001 | Platforms | Android and web in v1 | Android only | deferred | The web client does not exist here. No shared code was written for it, so it is not a port of work already done. |
| DEC-002 | Audience | Individuals and shared households | Individual, single local workspace | deferred | No household data model beyond a workspace-less local store. Adding sharing later needs workspaces, membership and authorization added to every query. |
| DEC-006 | Synchronization | Local-first with cross-device sync (assumed) | Local only, no server | deferred | The database is the source of truth on one device. There is no change log, no outbox and no conflict handling, so sync is new work, not a switch. |
| DEC-009 | Local-only access | Usable indefinitely without an account | The only mode | confirmed | Local use is the whole product in this build. |
| DEC-011 | Authentication | Method unresolved | No accounts at all | deferred | No session, no credentials, nothing to migrate when accounts arrive. |
| DEC-012 | Household invitation | Channel unresolved | No invitations | deferred | Follows DEC-002. |
| DEC-016 | Licence | Apache-2.0 or AGPL-3.0 | Apache-2.0 | changed | The owner chose Apache-2.0 on 2026-12-24. Recorded here because the decision log still lists it as open. |
| DEC-022 | Leftovers | Core concept, proposal open | Implemented in 0.4.0 | confirmed | A leftover is a lot with a source, carrying the day it was cooked and a shelf life; its expiry date is derived from those two, so urgency, reminders, shopping and the widget need no special case. |

## Android-first scope

This repository is the Android client. The web client, sync, accounts and household
sharing are deferred, not dropped: each needs its own work (a second client, a
backend, an identity model, an authorization model) and none of it is stubbed or
faked here. Local use with no account is the whole product, and it works offline.

## Added without a planning-document counterpart

- **Sharing the shopping list as text.** The planning documents assume a household
  shares one workspace through a server, which this build does not have. Until then
  the list leaves the phone as plain text through the system share sheet: no account,
  no link, nothing of ours in the middle. Recorded here because it is a product
  decision the documents do not cover.

## Small divergences worth knowing

- **Urgency order.** The documents specify date-first ordering for dated items and do
  not order stock urgency against expiry urgency. This build orders expired, then
  expiring soon, then out, then low, then dated, then undated.
- **Categories and locations** are seeded and fixed; the documents leave user-defined
  ones to P1 and beyond.
- **Reminders** are one job per item, opt-in, not per-item configurable windows. The
  documents list Android notifications as P1.

## DEV-002: The visual layer follows Apple's language, not Material's

Date: 2026-12-24. Status: accepted, supersedes the Material component choices in
`design/design-system.md`.

`design/design-system.md` specifies Material 3 components and Material Symbols.
The owner asked for an iOS app instead: inset grouped lists on a grouped canvas,
a large title that collapses into a centred bar title, capsule segmented controls,
a translucent tab bar with icon-above-label, disclosure chevrons, sheets with a
grabber, no ripples and no elevation (press states are opacity changes).

What this changes: the list, app bar, tab bar and segmented control are drawn in
`ui/components/Ios.kt` rather than taken from Material. What it does not change:
the data model, the urgency ordering, the two hard accessibility rules (status is
never carried by colour alone; the quantity and date columns are tabular and line
up down the list), and the icon family, which stays Material Symbols because the
Android build has no SF Symbols.

Type: SF's proportions (34 large title, 22 and 20 headings, 17 body, 15 secondary,
13 footnote) are applied to the platform sans face. SF itself is not licensed for
Android, and Arabic falls back to the platform's Arabic face.

The accent is a single token, `PantryColors.tint`, so it can be swapped without
touching any screen.

## DEV-003: The screenshot harness cannot render a blur

Date: 2026-12-24. Status: accepted.

The floating tab capsule uses Haze for a real backdrop blur (DEV-004 below). The
JVM screenshot harness in `app/src/test/.../ScreenshotTest.kt` cannot show that
blur: Robolectric's native graphics mode ignores `RenderEffect`, which is what both
`Modifier.blur` and Haze use. `blurCapabilityProbe` proves it by rendering the same
label twice, blurred and not, and asserting the two halves are pixel-identical.

What this means for anyone reading a render from this harness: the content behind
the capsule will look sharp and legible there even when the blur is working on a
device. That is a limitation of the harness, not a defect in the capsule. Do not
"fix" the blur from a harness render. The alpha probe (`glassAlphaProbe`) is the
part that is real evidence: it measures the drawn tint over a known colour.

Glass surface alpha is chosen from blur availability, not from a constant
(`glassSurfaceAlpha` in `ui/components/Glass.kt`): 0.72 with a blur, 0.95 without,
so a device below API 31 gets a clean solid pill instead of legible content.

## DEC-038: The backup is a plain JSON file, and a restore can be undone

Date: 2026-12-25. Status: accepted.

This app is local only on one device (DEC-006, DEC-009), so there is no second copy
of the database anywhere. Export writes every local table to one indented JSON file
with a schema version; restore replaces the database with the contents of one.

**Why JSON and not a copy of the SQLite file.** The point of a backup is that it
outlives the app that wrote it. A database file is tied to the schema version that
produced it: a build with a different schema cannot open it, and a person cannot read
it, repair a typo in it, or diff two of them. JSON costs size and buys all three, and
its fields are additive, so a later build reads an earlier file by filling defaults.
The file stays uncompressed and indented for the same reason: a backup nobody can
open is a promise, not a backup.

**Schema 2.** Schema 1 dropped fields that arrived after it was written: a leftover's
source, the day it was cooked and its shelf life (DEC-032, DEC-033), the archive
tombstone on categories, places and shopping lists, and the place names snapshotted
on a movement. Restoring a schema 1 file gives every lot the source `PURCHASE`, which
is what a lot meant in that build. A schema 1 file is what the 0.3.0 and 0.4.0 builds
produce, so it must keep restoring.

**What the file does not carry.** `workspaceId` and the `version` counters: there is
one local workspace and no server, so they would be numbers with no meaning on the
receiving device. Preferences (language, theme, the expiry window, reminders): they
are settings about the app, not the pantry, and restoring a file should not silently
change the language someone is reading.

**Restore is destructive, so it is confirmed and undoable.** The confirmation counts
what is on the device now and what is in the file, so the two can be compared before
anything is replaced; a sentence that only says "your data will be replaced" is a
warning label, not a confirmation. What the restore displaced is kept in memory and
offered back through the app's one undo bar, and reminders are cancelled and
rescheduled from the restored database so none points at a lot that no longer exists.
The undo lasts until the app closes, which the confirmation says.

**Reading a file can fail, and that is not a crash.** The picker accepts any file, so
a photo will arrive eventually. The file is read and parsed where it is picked, and a
failure becomes a line of text in the Data section.

**Getting it off the phone.** Save writes through the system file picker; Send hands
the same file to the share sheet through a FileProvider content URI in the app's
cache, with a read grant for the share only. The shopping list already leaves as text
(see "Added without a planning-document counterpart"); this is the same idea for a
file, and it is the only way a backup reaches a person who will not install the app.
