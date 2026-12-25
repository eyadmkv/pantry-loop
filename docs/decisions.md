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
- **Categories and locations** ship with a seeded set and the owner can add, rename
  and archive their own. The documents leave user-defined ones to P1 and beyond; this
  build has them, so that line is history rather than a gap. Archiving a place leaves
  its lots where they are, unfiled, and the undo brings the place back without
  guessing where they were.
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

## DEC-039: Touch targets are 48dp on the hit area, 44 only as a drawing

Date: 2026-12-25. Status: accepted.

The visual layer is iOS's (DEV-002), and iOS asks for 44pt. Android asks for 48dp,
and until now this build carried the 44 straight across: `ui/theme/Theme.kt` said
"Every touch target is at least 48" while declaring `TouchTarget = 48.dp` that
nothing used, so the rule was a comment and every control was 30 to 44.

The rule is now the platform's, applied to the box a control answers taps in, not
to the box it draws in: `Modifier.touchTarget()` in `ui/components/Ios.kt` puts a
48dp floor on the hit area and leaves the glyph, pill and circle at their size.

**Measured before the change**, by walking the semantics trees of the real
composables and taking `boundsInRoot` in dp (xxhdpi, density 3):

| Screen | Under 48dp |
|---|---|
| Inventory | search glyph 36x36, segments 130x30, Filter 105.3x36, Add 59.7x44 |
| Settings | three segmented controls 30dp tall, both switches 51x31, New place / New category 379x44 |
| Item details | back 40x40, Edit 54.3x40.3, eight action rows 379x44 |
| Shopping | Add 44x44, Add several 411x44 |
| Scan | back 40x40, Look up 64x40.3 |
| Sheets | round Done/Cancel 44x44, action-sheet Cancel 74x46.3, grabber 36x5 |
| Expiry sheet | 31 day cells 38x38, month arrows 42x42, quick rows 44dp, Clear date 44dp |

**After**, measured the same way, with the heights chosen by the owner rather than
by the platform's single number:

| Surface | Was | Now | Target |
|---|---|---|---|
| Sheet round Done / Cancel | 44x44 | 48x48 | 48 |
| Action-sheet Cancel | 74x46.3 | 48 high | 48 |
| Shopping tick | 24x24 | 48x48 (circle stays 22) | 48 |
| Segmented control track | 36dp, segments 30dp | 40dp, segments 40dp | 40 |
| Item details action rows | 44dp | 48dp | 48 |
| Item details and scan back button | 40x40 | 48x48 | 48 |
| Sheet text buttons (Cancel, Done) | 46.3 high | 48 high | 48 |
| Sheet quick rows, Clear date | 44dp | 48dp | 48 |
| Shopping footer rows | 44dp | 48dp | 48 |
| Search row and its glyph | 36dp | 48dp | 48 |
| Switch | 51x31 | 51x31 drawn, 48x48 target | 48 hit area |
| Calendar day cell | 38x38 | 44x44 | 44 |
| Calendar month arrows | 42x42 | 48x48 | 48 |
| "Show Hijri dates" | 141x38.3 | 48 high | 48 |
| "Add", "Edit", "Look up", New place, New category | 44dp | 48dp | 48 |
| Filter pill | 105.3x36 | 105.3x40 | 40, to match the segment beside it |
| Sheet grabber | 36x5 | 36x5 | not a target: the scrim, back and close all dismiss |

Where the two numbers in a row differ, the drawing kept its size and only the box
that answers taps grew: the switch, the shopping tick, the search glyph, the month
arrows and the Hijri toggle.

**The last measurement**, taken the same way after the second pass: item details,
home and scan report no control under 48; settings reports eight, all of them the
40dp segments; inventory reports four, the two segments, the pill and the search
field's own text node, which is text inside a 48dp row rather than a target of its
own; the expiry sheet reports its 31 day cells at 44. Nothing else in the app is
under the platform's number, and the two exceptions are the heights the owner chose.

The segmented control stops at 40 because that is the height the owner chose for
the track; a segment is 40dp square and cannot be wider or taller than the track
that clips it. Forty is under the 48 the platform asks for, and that is a decision
recorded here rather than an oversight.

**The calendar.** Day cells are 44dp, not 48. Seven cells at 44dp is 308dp of the
371dp a 411dp window leaves after the sheet's 20dp side padding, so the grid fits
with 63dp spare. At 48dp the grid would be 336dp and would still fit that window
with 35dp to spare, but not the 320dp small-phone bucket, where 280dp is available
and the grid would have to scroll sideways. Forty-four is the largest cell that
holds at every width the app supports, which is why it is the number here.

## Records cited but missing

`DEC-038` cites `DEC-032` and `DEC-033` for "a leftover's source, the day it was
cooked and its shelf life", and `DEC-040` cites `DEC-037` for the destructive red.
`DEC-030` (Western digits in both languages) is cited in `domain/CalendarGrid.kt` and
in DEC-043 below, and is unrecorded for the same reason.
None of the three appears in the table above, and the table jumps from DEC-022 to
DEC-038, so DEC-023 to DEC-037 were never recorded here.
What the build actually does is in `domain/Leftovers.kt` and `data/Entities.kt`,
and DEC-022 is the record for the concept. The two missing rows need their author's
words, not a reconstruction: they are left named and empty rather than filled in.
## DEC-040: One accent in a dialog, and where it goes

Date: 2026-12-25. Status: accepted.

A dialog carries exactly one element in the accent, and it marks the action the
dialog exists for. When that action is destructive it is drawn in #C4291C instead
(DEC-037), and the accent moves to the way out. Nothing else in a dialog is
accent-coloured.

**Why the exception runs that way.** On a destructive dialog the action is already
red, so leaving the way out in plain ink gives the dialog two equally quiet options
and no visible exit; the accent on Cancel says "this is how you leave without
breaking anything". On a non-destructive dialog the action keeps the accent and the
way out is plain ink, which is what the quick-add sheet already does (Add in the
accent, Cancel in grey).

**Consequence.** `IosAlertCard` now decides both colours from `destructive` rather
than colouring the dismiss button with the tint unconditionally, so a dialog added
later is right by construction instead of by remembering. Both dialogs in this build
are destructive, deleting an item and restoring a backup, and both show the red
action with the accent on Cancel.

**The screenshots told the truth about nothing else.** The About card read "Pantry
Loop 0.2.0" on a 0.4.0 build because the render harness typed the version in as a
literal. The app itself reads the version name from the package, so this was a lie
produced by the harness, which is worse than a bug: a render is the evidence the
build is judged on. The harness now passes `BuildConfig.VERSION_NAME`, and renders
that need a newer release to compare against derive it from that same value, so the
version on a screenshot cannot drift from the version in the APK again.

## DEC-041: One debug key, kept in the repository

Date: 2026-12-25. Status: accepted.

Every build of this app is a debug build handed to the owner as a file. Android
will not install an update over an installed app unless both are signed with the
same key. Until now each machine that cut a build let Gradle create its own key in
`~/.android/debug.keystore`, so the chain broke: the 0.1.0 build, the two 0.4.0
builds from the night of the 24th, and the build from the 25th carry three
different certificates. The only way to install over a mismatch is to uninstall
first, and that takes the pantry with it - this app keeps everything in one local
database (DEC-006, DEC-009), so there is no server copy to come back to.

`signing/debug.keystore` is that key, committed, and `app/build.gradle.kts` points
the debug signing config at it. The alias, the password and the certificate
digest are in `signing/README.md`. A build from a fresh machine now signs with the
same certificate as every build before it and installs over the top.

**What this costs.** Anyone with this repository can sign an update that installs
over the app on the owner's phone. For a sideloaded, local-only app that is the
right trade: the alternative is a build that cannot be updated in place from a
new machine, which is the failure that produced this decision. It is a debug key
and it is not a secret.

**What it does not license.** This is not the key a published build would use. If
the app ever goes to a store or a release channel, that build gets its own key,
held outside the repository, and it must not be this one. Nothing here authorises
using it for anything but debug builds.

**The one-time cost that remains.** Builds already on the phone - everything up to
and including the 66a8a18 debug build of 25 December - were signed with the key
that is now in the repository, so the next build installs over them without an
uninstall. A phone carrying a build signed by a *different* key still needs one
uninstall, once.

## DEC-042: A place may carry its own reminder window

Date: 2026-12-25. Status: accepted. Extends the reminder divergence above rather
than reversing it.

The window was one number in settings: "expiring soon" was whatever that number
said, for everything. That is wrong at both ends of a kitchen. Five days is late
for milk and absurd for a freezer: either the freezer shouts for a fortnight about
everything in it, or the fridge says nothing until the day. The place is what tells
these apart, and the app has known each lot's place since the first build.

**A place may now have a window of its own.** Null means it inherits the one in
settings, and null is what every place has after the upgrade, so nothing changes
underneath the owner until they set something on purpose. One job per lot is
unchanged; what changes is the day that job fires for a lot in a place with a
window.

**The three places with an opinion, and the ones without.** When a place is given a
window, the sheet offers 3 days for the fridge, 7 for the pantry and 14 for the
freezer first, because those are the numbers those places mean. It offers them; it
does not apply them. A place nobody has thought about - a garage shelf, a spice
drawer, a name the owner invented this morning - inherits the settings window and
the screen says so in those words. Guessing a number for a place with no history is
worse than leaving it alone.

**Where the window applies.** Everywhere the old one did, because a window that
governs the reminder but not the amber marker would make the app contradict itself:
the row's status and its colour, the urgency order in the list and on Home, the
counts on Home, the item screen, the reminder that fires, and the widget. The list
now sorts a freezer lot above a pantry lot with the same date, which is the point.

**What it costs.** A column on `locations`, nullable, added by migration 7 to 8 with
no default, so the upgrade is an ALTER and every existing row reads as inherit. The
backup file goes to schema 3 with the same field; a schema 1 or 2 file restores with
no window on any place, which is what those builds did. Changing a window
reschedules every reminder, because the window is what decides when they fire.

**What it does not do.** It does not give a lot its own window: the window is a
property of where something is kept, not of the thing. Per-item windows would need
a column on the lot and a control on the item screen, and nobody has asked for that.

## DEC-043: The month's discards, as one line on Home

Date: 2026-12-25. Status: accepted.

The app has recorded every discard since the first build, and the history on an item
shows them one at a time. Nothing ever put them together, so the only way to know that
four things went in the bin this month was to remember it. This adds that fact to Home
and nothing else.

**A count, not a sum.** A pantry discards litres, pieces and packs. Adding them gives a
number that means nothing, and a percentage or a chart needs a denominator nobody keeps
(what the household "should" have eaten). "4 discarded" is true without any of that. No
chart, no bar, no trend, no target.

**The name only when one thing clearly leads.** When one food accounts for at least two
discards and more than any other, the line under the count says "most often milk". Two
is the floor because a single discard is a fact about a day, not a pattern; strictly more
than any other because a tie has no leader and picking one of them would be arbitrary.
Everything thrown out once, or two things level at the top, gives the count alone with no
name. The leading name is worked out from the food, not the lot: two cartons of the same
milk count as one food.

**Nothing at all on a clean month.** A zero would turn a screen that is meant to say what
needs attention into a scoreboard, and "0 discarded" reads as praise for a month the app
knows nothing about. The section is simply absent, the same way the shopping preview is
absent when the list is empty.

**Where it sits.** On Home, below the shopping preview, under a "This month" header, in
the same card as everything else on that screen. Not a new screen and not a tab: one line
does not deserve a destination. The wording is the app's existing word for the event
(`movement_waste`, "Discarded"), not a new one, and the digits are passed as text so an
Arabic locale keeps Western digits (DEC-030).

**What it costs.** One query: every `WASTE` movement since the first of the month, joined
to its lot and food. The month is worked out when the app opens, which is when Home is
looked at; an app left open across midnight on the 1st keeps the old month until it is
reopened. That is the same staleness every date-derived count on Home already has, and
fixing it properly means a clock ticker on the screen, which is not worth a line of text.

**What it does not do.** It does not say what was wasted *how much*, does not compare this
month to last, does not estimate money, and does not encourage. It is a fact, stated once.

## DEC-044: Settings leads with the thing that changes what the app does

Date: 2026-12-25. Status: accepted. Builds on DEC-042 and renames nothing else.

Settings had grown four screens deep and every block weighed the same: nine section
headers, nine white cards, one type size for every row, and a screen that opened with
three segmented controls that all looked alike. Language, theme and the window sat at
the top, so the screen started with chrome; the one setting that changes what the app
does for the person was third.

**The order is the argument.** The window comes first, and the reminders switch sits in
the same card, because the number and the switch are one subject: the window says when
something is expiring soon and the switch says whether it is said out loud. Language and
theme move below, into one card with no header of their own - they change how the app
looks, not what it does - and their labels are row labels, not section headers. The
update switch leaves that card and sits beside the version it acts on, above About.

**One list of places.** The Reminder windows section is gone. Each place row's second
line carries its window beside its item count ("4 items · 3 days", or "Same as default"),
and the place sheet carries the window control next to the name and the archive. The
same five places used to appear twice, three sections apart, in identical rows where the
first opened the name and the second opened the window; now a place is edited in one
place. That also retires the caption that pointed "below" at a section that was not the
one below it.

**One word for one control.** It is the default window in the header, "Same as default"
in the place row and in the sheet, and "the default window" in the caption. Four names
for one number was the defect, not the word itself.

**Actions stop looking like records.** New place and New category moved out of the card
and below it, in the accent ink with a plus, at the same 48dp height. Inside the card at
row height they read as a sixth place and an eighth category; an action has to look like
an action.

**Restore is not Save.** Restore replaces everything on the device, so it is drawn on its
own card and in the danger ink the app already uses for the archive row and the confirm
dialog (DEC-037). The undo still carries it back.

**What the eye could not check, the tokens now do.** The segmented control's thumb was
`surfaceRaised`, which in dark mode is #2C2C2E on a track that is #767680 at 24% over a
#1C1C1E card - the one thing the control says is which option is on, and it was
invisible. The thumb gets its own token: white in light, #636366 in dark. The controls
also share the row's leading edge now, 16 inside the card instead of 8, so the margin
stops stepping in and out as the screen scrolls.

**Two smaller things the critique was right about.** The export's status line rendered
inside the About card, about 160dp below the rows that produced it, so a backup succeeded
invisibly; it now sits directly under the Data card. And Home and Shopping each applied
the status bar inset a second time on top of the one the shell already passes, so their
titles sat a status bar lower than Settings'; both now take the shell's inset only.

**What it does not do.** The Account section stays: folding its one sentence into About
is a product call about a section that describes this build's shape, not a design fix,
and nobody has asked for it. The Arabic day count is now a plural in all four places it
appears in Settings; the notification body ("your warning window is N days") still
formats its number as a plain string and still reads "14 أيام", which is a string in the
reminder feature rather than on this screen.

## DEC-045: Language and theme are rows that open a sheet, not controls left open

Date: 2026-12-25. Status: accepted.

Two segmented controls sat open on Settings, so the screen carried the current value
and every alternative at once, and after DEC-044 they were the only controls on the
screen that looked like that. They are now ordinary rows - the name on the leading
edge, the value in force on the trailing edge, a chevron - and tapping one opens the
app's own sheet: grabber, Cancel in the bar, the choices with a tick on the one in
force. It is the same sheet a place opens into and the same sheet the reminder window
opens into, so there is one way to choose something in this app.

**Choosing applies on the tap and closes the sheet in the same frame.** The language
is a composition locale, not an Activity configuration: the tree redraws in the new
language and direction with no restart, so nothing is rebuilt under the person's
finger after the sheet is gone. Theme is a value in the same prefs flow.

**The window control stays open on the screen.** It is the one setting that changes
what the app does for the person rather than how it looks, it is the reason this
screen exists, and it was the point of putting it first. Hiding it behind a tap to
match the other two would make the screen consistent and less useful.

**What it costs.** Two booleans of sheet state and two rows; the segmented control is
still used for the window and is not deleted.

## DEC-046: Links into the app, and the tap that opens the right thing

Date: 2026-12-25. Status: accepted.

The app could only be entered one way: the launcher, landing on Home. A reminder told
you that milk was about to expire and then opened Home, where you found the milk
yourself. The widget showed two items and opened Home as well.

**A scheme of our own.** `pantryloop://` with `home`, `inventory`, `shopping`,
`settings`, `item/{lotId}` and `place/{placeId}`. No `https` App Link: that needs a
domain and a verification file hosted on it, and this build has neither, so a link that
looked official would be a link that silently failed to open the app.

**A link lands with its parent under it.** An item link lands on the item with the
inventory list underneath, a place link on the place with Settings underneath, the rest
on the screen with Home underneath. Back from a deep-linked screen therefore goes
somewhere a person would expect instead of leaving the app. A link replaces the stack
rather than pushing onto it: the person came from outside, so what sits under the
destination is the destination's parent, not whatever screen was open when the app was
last used.

**Cold start and warm start are one path.** The activity is `singleTop`, the link is
read from the intent in `onCreate` and from `onNewIntent`, and both feed the same value
the app turns into a stack. There is no second navigation path to keep in step.

**A bad link lands Home and says nothing.** Unknown destination, another scheme, a
missing id, an empty string, a null: Home, no message. A malformed link is not the
person's mistake and there is nothing useful to tell them; the two outcomes worth
avoiding are a crash and a blank screen, and the parser can produce neither.

**The tap opens the thing.** The reminder notification now carries
`pantryloop://item/{lotId}`, built by the same function the worker posts so a test can
read the uri without posting anything. The widget's two rows carry their own item link,
its "more" row opens the inventory list, and its root opens Home; each row gets its own
request code, because a single code would let the second row silently overwrite the
first.

**What it costs.** One new route (`Route.Place`) so a place link can open Settings with
that place's sheet already up, and one nullable parameter on Settings for it. Nothing on
the Settings screen changed to make this work.

## DEC-047: The empty state is the first-run experience

Date: 2026-12-25. Status: accepted.

A stranger's first ten seconds were the weakest thing in the app. Home, the tab the app
opens on, said two lines and offered a 15sp "Add" in the corner; Inventory had the
illustration, the sentence and a filled button; and neither of them said the one thing
that makes this app worth having over a note in the Notes app.

**Home now draws the same empty state Inventory does** - the pantry illustration, the
title, one sentence, one filled button - centred in the space it has. Same component,
same words, because it is the same fact on both tabs: the pantry is empty.

**One action, not two.** With a filled Add item button in the middle of the screen, the
corner Add above it is the same action a second time, so the header gives up its action
while the list is empty and keeps it once there is something to add to. That applies to
both tabs, since Home now carries the same button.

**The sentence is about place and date, not features.** "Every item remembers its place
and its date, so it can warn you before it goes." (Shortened to two lines in DEC-054.)
That is
the whole product in one line: the place is why the freezer warns later than the fridge
(DEC-042), the date is why it warns at all, and the warning is the reason to keep it up
to date. It replaced "Add what is in your kitchen.", which told someone what to do next
but not why they would want to.

**No first-run screen, no tour, no coach marks.** A single welcome screen would have to
be dismissed before the one action that matters, and it would say the same sentence the
empty state already says, in a place the person cannot act from. The empty state is the
first-run experience: it is what a new install looks at, it carries the reason and the
button, and it disappears the moment they use it.
## DEC-048: The release key lives outside the repository, and this is the last key change

Date: 2026-12-25. Status: accepted.

Every build until now was signed with the debug key in `signing/` (DEC-041). That was
the right fix for the problem it solved, which was three machines producing three
keys and updates that would not install. It is the wrong key to hand to other people:
the certificate and its password are in a public repository, so anyone can sign an
APK Android treats as an update to the real app, keep the data, and inherit the
camera and network permissions. The exposure grows with every person who installs.

A release key was generated on 2026-12-25: RSA 4096, SHA256withRSA, valid to 2054, in
`pantry-loop-release.jks`, alias `pantry-loop-release`, fingerprint
`F1:01:9E:14:75:05:9F:BE:E9:50:04:D7:15:75:E7:7E:2B:6E:8E:43:3B:86:71:79:A5:12:9C:88:FD:91:DB:45`.
The file is not in the repository. Its password is in the vault, and `docs/release.md`
says how to hold both. The build reads the key from the environment or from a
gitignored `keystore.properties`, and a release build with no key configured stops
before it does any work rather than producing something unsigned or something signed
with the debug key.

**What this costs, once.** The certificate changed, so the APK signed with the new key
cannot install over the ones signed with the old one. Anyone already running a build
uninstalls once, which takes the database with it, so they should export a backup
first if the build still runs. This is paid now, on purpose, while the number of
people holding an APK is one.

**This is the last key change.** A key rotation after other people have installed
means the same uninstall and the same data loss for all of them, and there is no
mechanism in a sideloaded app to migrate it. The key above is the app's identity from
here on. If it is lost rather than rotated, the consequence is identical: no future
update installs, and every user has to start again. Custody is therefore part of the
release, not paperwork: two copies of the file in places the owner controls, the
password in the vault, and the fingerprint in `docs/release.md` so any copy can be
checked before it is trusted.

## DEC-049: A missing migration fails the app; it does not empty it

Date: 2026-12-25. Status: accepted.

`AppDatabase.build` carried `fallbackToDestructiveMigration()`. Its effect: if a
schema change ever shipped without the migration that goes with it, Room would drop
every table, create empty ones, and open the app as though this were a new install.
No error, no warning, and nothing left to recover. It was there because it makes
early development cheap, when the only database in existence is on the developer's
own phone and can be thrown away.

That trade stops being acceptable the moment the app is in someone else's hands. The
database is the entire product here: there is no server holding a copy, and the
backup file only exists if the person made one. An empty screen after an update is
not a bug they report, it is the day they stop using the app.

The fallback is gone. A missing migration now throws when the database is opened,
which in practice means it is caught by the migration tests, or by a build run before
it is handed out, instead of by the person whose pantry disappears.

`DatabaseVersionTest` holds the three cases, all against files the app itself created:
a database from a newer build fails and keeps its rows; a database one version ahead
with no migration registered fails and keeps its rows; and the same file opened with
`fallbackToDestructiveMigration()` succeeds and loses them. The third is the control,
kept so the reason for removing the line is a failing assertion and not a comment.

## DEC-050: A version number that identifies a build, not a mood

Date: 2026-12-25. Status: accepted.

Every APK this project has produced says `0.4.0` with `versionCode 4`. That is two
different builds claiming to be the same build: Android cannot tell them apart, the
About card cannot tell them apart, and a bug report saying "0.4.0" cannot be matched
to the APK it came from. Nothing here needs a versioning ceremony; it needs a number
that only ever goes up.

**The rule.**

- `versionCode` is a monotonic integer that never resets: `major * 10000 + minor * 100
  + patch`. That leaves 99 minors and 99 patches per major, and it goes up on every
  APK that leaves the owner's hands, including a rebuild of the same source.
- `versionName` is the human name, matching a git tag. The first build handed to
  anyone else is `0.9.0` (`versionCode 900`), because `1.0.0` is a claim about
  stability that the app has not earned until it has run on someone else's phone.
  `1.0.0` is `versionCode 10000`.
- Every hand-out is tagged `v<versionName>`, so the version in a message names a
  commit.
- About shows the version name, the version code and the short commit. The commit is
  compiled in as `BuildConfig.GIT_SHA`, so it cannot be edited out of step with the
  APK.

**The builds already out.** They are `0.4.0` / `4` and cannot be renumbered
retroactively. Every build from here is above them, which is all the monotonic rule
needs.

**What this costs.** Nothing to build, and one habit: no APK leaves the machine
without the number going up. A build that reuses a versionCode is a build nobody can
identify later, and the only reason to do it is that nobody was watching.

## DEC-051: A crash leaves a file, not a silence

Date: 2026-12-25. Status: accepted.

There is no crash-reporting service here and there will not be one: it would mean an
account, an SDK and a stream of other people's data to a third party, in an app whose
whole argument is that nothing leaves the phone. But "no service" cannot mean "no
evidence". Without a file, a crash on someone else's phone arrives as the words "it
crashed", which cannot be matched to a build, a phone or a line of code.

The app installs an uncaught exception handler before it builds anything else, so a
crash during startup is caught too. The handler writes a plain text report: when,
version name and code, the commit the APK was built from, Android release and API
level, device, thread, the exception with its cause chain, and the stack. Then it
hands the crash to whoever was handling it before, so this changes what is kept and
nothing about what happens.

**Reachable without the UI.** The report goes to the app's cache, and on Android 10
and later also to the public Downloads folder as `pantry-loop-crash.txt` through
MediaStore, which needs no permission. That copy is the point: if the app crashes
every time it starts, the person can open Files, find the file and send it without
the app ever opening. Settings > About also offers a Send crash report row, but only
when a report exists, and it shares the same file through the share sheet the backup
uses.

**What it cannot do.** A force stop is not a crash: nothing throws, so there is
nothing to record, and the file from a previous crash simply stays where it was.
Below Android 10 there is no Downloads copy without a storage permission this app does
not ask for, so on Android 8 and 9 the report needs the app to open, or `adb`. The
file is plain text and is never sent anywhere by the app.

## DEC-052: The privacy page describes the build, not the intention

Date: 2026-12-25. Status: accepted.

`docs/privacy.md` says what this APK actually does, and it is linked from About. It
was written by reading the code, not by describing what a local-first app ought to
do, because a privacy page that is true only of the plan is worse than none: it is a
promise the build breaks silently.

What it says, and why each line is true here: a barcode goes to Open Food Facts only
when someone taps Look up; the app asks GitHub for the newest release while Check for
updates is on, which is the default, so that request happens on a fresh install and
the page says so; Android's own backup includes the database because `allowBackup` is
true, which is a copy to the user's Google account that this app does not control and
the page says that too; a crash report is written to the device and never sent by the
app; and a backup file exists only when someone makes one.

Two rules for keeping it honest. If a network call is added, the page changes in the
same commit. If a switch changes the default, the page changes with it. The page is
part of the build's contract, not documentation about it.


## DEC-053: A long name wraps, it is never sliced

Date: 2026-12-25. Status: accepted.

Arabic runs longer than English for the same sentence, so a name that looks comfortable
in English is already at the edge in Arabic. The ledger row used to hold every name to
one line with an ellipsis, on the argument that a wrapped name makes one row taller than
the next. Tested with names a person actually writes - "عصير برتقال طازج معصور في البيت",
"علبة زبادي يوناني كامل الدسم بالعسل" - that argument loses: the row read "عصير برتقال
طازج مع…" and the rest of the name existed nowhere on the screen. A row that is a little
taller than its neighbour is a smaller problem than a name cut after four words.

**The name gets two lines, then an ellipsis.** Two lines covers a real product name in
both languages, including at 1.5x text, where the row already stacks its value line under
the name. Beyond two lines the row would stop reading as a list. The row's height is a
minimum, not a fixed height, so only the rows that need the second line grow.

**A place name is a phrase too.** "الرف العلوي في المخزن" is what the user typed when
they made the place, so the row's place line gets the same two lines.

**A place the user named is not "No place".** Found while testing the above: Inventory
grouped rows by place key and labelled the group with `locationLabel(key, null)`, which
knows only the three built-in places. Every place the user created therefore collected
under "No place" in Inventory, while Home showed its real name. The header now takes the
name from the rows in that group, so a custom place heads its own section with the words
the user gave it.

**What stayed as it is.** The filter sheet's category and place rows already give a long
name the full width, and the Settings rows already wrap their labels: both were checked
with the same strings and needed nothing. Titles stay one line (DEC-030 keeps numerals
Western, and the screen titles fit at 1.5x).

## DEC-054: The empty-state sentence fits two lines, in both languages

Date: 2026-12-25. Status: accepted.

The sentence DEC-047 chose ran to three lines at 411dp in English. Same fact, fewer
words: "Every item remembers its place and its date, so it can warn you before it goes."
Two lines in English and two in Arabic.

**The Arabic is written in Arabic, not translated.** "كل صنف يعرف مكانه وتاريخه، وينبّهك
قبل أن ينتهي." A word-for-word rendering of the English would be longer and would read
like a translation. The Arabic keeps the two facts and the warning, uses the verb the app
already uses for a warning (ينبّه), and ends where a reader expects a sentence to end.

**The Arabic title stays as it is.** "لا يوجد شيء بعد" is the plain way to say the list
is empty; a warmer phrasing would promise more than an empty pantry can deliver.

## DEC-055: Check for updates stays on by default

Date: 2026-12-25. Status: accepted, decided by the owner.

The app asks GitHub for its newest release tag while this switch is on, and it ships
with the switch on. The owner was shown exactly what that means before deciding: a
plain GET to `api.github.com` with one `Accept` header, no body, no query parameters,
nothing about the person or the pantry, but an IP address and a timestamp visible to
GitHub, on every launch while the switch is on. He was also shown that one tap in
Settings > About turns it off and that off means the request is never made. He chose
on.

**Why, in his terms.** The app is handed to people directly, not through a store that
can tell them a newer build exists. Without the check, a build he improves never
reaches anyone who installed the last one, and the only way to learn about an update
is to be told. That is the trade he accepted: a request that reveals nothing about the
pantry in exchange for a build that can tell someone it is behind.

**What this decision covers.** This switch, on by default, making one request per
launch to that host, carrying an `Accept` header and nothing else.

**What it does not cover, and would need its own decision.** If the request ever
carries anything beyond that header — a device id, a version, an install id, an
identifier of any kind — this entry does not authorise it. If it ever happens more
often than once per launch, this entry does not authorise that either. If the host
changes, or the reply starts being used for something other than a version string,
the same applies. The owner's decision was about a plain request for a tag, and it
should not be stretched to cover a request that is no longer plain.

**Recorded where it is enforced.** `PreferencesStore` defaults the flag to true and
`UpdateFeed` is the only caller; turning the switch off means the call is never made,
not made and ignored. `docs/privacy.md` states the same thing to the person installing
the app, and it must keep matching this.

## DEC-056: System back is one screen back, and the app owns its stack

Date: 2026-12-25. Status: accepted.

The launch harness found this on its first run: from the add screen, or from an
item, pressing the system back button finished the Activity. The app keeps its own
screen stack in PantryApp and had no BackHandler, so back fell through to the
Activity default, which is to close. The only BackHandler in the build belonged to
the bottom sheet. A person who pressed back on a deep screen left the app.

One BackHandler at the top of the stack now pops one screen while there is more
than one, and does nothing at the root, so the system closes the app there as it
should. The in-app Cancel and chevrons were already correct; this makes the
hardware button and the gesture behave the same as them.

Two tests hold it: back from the add screen lands on the list and the Activity is
not finishing, and back from an item lands on the list it came from.

## DEC-057: Secondary text clears the contrast floor, and the segment grows with its text

Date: 2026-12-25. Status: accepted.

Two defects a person would see.

**Secondary text was 4.42:1 on the canvas.** #6C7176 on #F2F2F7, just under the 4.5
floor, and it is the colour of every card subtitle and every date line. It is now
#65696E, which measures 4.95 on the canvas, 5.53 on a card and 5.05 on the subtle
surface: the same quiet grey, four points darker. Nothing else moved. Every other
text colour in the theme already clears 4.5 on every surface it sits on, in both
themes: primary 15.98, tint 6.20, warning 5.55, danger 5.11, success 6.03, label2
4.69 on the canvas, and in dark mode everything is 6.0 or better. label3 stays at
1.98 because it is never text: it is the disabled stepper's icon tint, and a
disabled control has no contrast requirement.

**The segmented control clipped its labels at large text.** It held a fixed 40dp
height while the label grew to 22.5dp at 1.5x, so the track cut the text. The height
now comes from the content plus padding, with 40dp as the floor, so nothing changes
at normal text. The thumb and the track both take a percentage radius, which keeps
the two curves concentric at whatever height the control reaches instead of a
second hard-coded number that would drift the moment the first one changed.

