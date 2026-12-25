# Pantry Loop 0.9.0

The build that can be handed to someone else.

## What is new

**Backup and restore that keeps everything.** The export carried the old tables and
dropped what arrived after it: a restored leftover came back as a plain purchase with
no made-on day and no shelf life, and archived places and categories came back live.
It now carries all of it, plus the place names recorded on a movement. Restoring shows
what is on the device and what is in the file before anything is replaced, can be
undone straight afterwards, and the file can leave through the share sheet as well as
the system file picker.

**A crash leaves a file.** The last uncaught exception is written as plain text with
the version, the commit, the phone and the stack, and on Android 10 and later it also
lands in Downloads, so it can be found and sent even if the app will not open. It is
never sent anywhere by itself.

**A privacy page.** Settings > About links to what actually leaves the phone: a
barcode to Open Food Facts when you ask for a lookup, a request to GitHub while Check
for updates is on, and Android's own backup. Everything else stays.

**Settings, rebuilt around the setting that changes what the app does.** The default
expiry window is first, with the reminder switch inside the same card. Language and
Theme are rows that open a sheet instead of two controls sitting open on the screen.
A place can carry its own reminder window. Restore has its own card and its own red.

**A build you can identify.** Version 0.9.0, versionCode 900, and About prints the
version code and the commit under the version name, so a bug report names a build
rather than a mood.

**Smaller, and felt on a phone.** 48dp floors on the things that answer taps, haptics
on the taps that commit, names that wrap to two lines instead of being sliced in
Arabic, custom places that keep their own name in the Inventory header, an empty state
that says what to do, and links, reminders and the widget opening the thing they name.

## Upgrading

Two things to know before installing over an older build.

**This is signed with a new key.** The builds before 2026-12-25 used a debug key that
was in the repository, which anyone could have used to sign an update to the app.
Switching keys means the first install needs an uninstall, and uninstalling takes the
database: export a backup with the old build first, and restore it after. This is the
last key change; see DEC-042.

**A missing migration now stops the app instead of emptying it.** The database
migrates 7 to 8 in place for the place-window column, and every existing row keeps its
data. What changed is the failure mode: if a future schema change ever ships without
its migration, the app will refuse to open rather than silently start empty.

## What this version still does not do

No sync, no server, no account, no household sharing, no Wear app and no separate
tablet app. Nothing in this build has been checked on a physical phone yet; that is
what the checklist in `docs/smoke-test-release.md` is for.

# Pantry Loop 0.4.0

Leftovers stop being a label and start being a rule.

## What is new

A leftover knows the day it was cooked and how long it keeps. Turn on "This is a
leftover" on the add or edit screen and the expiry row becomes three: the day it was
made, a stepper for the number of days it keeps (one to fourteen, three by default),
and the use-by date those two produce, said in words as well as printed. Turn the
switch off again and the app hands the date back: it removes a date it worked out
itself and keeps one you typed, and it says which of the two it just did.

A leftover that is already past says so plainly: "Already past", in the warning
colour, with the date still shown. Nothing to work out and nothing blank.

Everything downstream treats a leftover like any other lot, because underneath it is
one: it sorts by the same urgency, appears in the shopping suggestions, shows in the
widget, and its reminders use the same channel. The item screen names both dates,
made on and use by, instead of calling a leftover's date simply Expiry.

Arabic follows the same structure, written rather than translated. Every number in
the app, in both languages, is now printed in Western digits, which also fixes counts
on the shopping, home and settings screens that had been showing Arabic-Indic digits.

## Upgrading

The database gains two nullable columns and migrates in place. Existing lots keep
their ids, quantities, stock states and dates, and read as purchases: nothing turns
into a leftover because a column arrived. This was tested against a populated 0.3.0
database, not an empty one.

## What this version still does not do

Unchanged from 0.3.0: no sync, no server, no account, export and restore by hand, no
Wear app and no separate tablet app, and nothing here has been checked on a physical
phone.

# Pantry Loop 0.3.0

First public release. Android 8.0 and up. Free, with no account, no ads and no
analytics libraries in the build.

Pantry Loop keeps a ledger of what is in the kitchen, puts what needs attention
first, and turns what is out or running low into a shopping list.

## The list sorts itself

Every item knows where it lives (pantry, fridge, freezer, or a place you add) and
what state it is in: expired, expiring soon, out, low, or fine. Inventory lists them
in that order, so the milk that went off sits above the rice that will outlive the
phone. Each state carries a small glyph as well as a colour, so the list still reads
when colour is not available or the text is very large.

Filter by place, by how an item is tracked, or by state. Search by name. Sort by
urgency, name, recently added, or expiry. An item can be tracked as a quantity with
a low threshold, or as simple stock (plenty, low, out) for the things nobody counts.

## Expiry that does not need watching

An item can carry an expiry date, picked from a calendar that shows Gregorian or
Hijri months, or set with one tap to today or tomorrow. Anything inside the window
you set (3 days by default) counts as expiring soon. Reminders arrive as
notifications, scheduled through the system so they survive a restart. If Android is
not showing this app's notifications, the reminder section says so and points at the
system settings instead of leaving a switch that quietly does nothing.

## Shopping

Keep a list by hand, or let the app suggest what to buy from stock that is out or
low. Suggestions are offered, never added on their own. A purchased item can go
straight into inventory, and clearing the purchased items can be undone. Lists can
be renamed and kept side by side.

## The item itself

Details show quantity, place, category, expiry and notes, plus a history of what
happened to it: bought, used, wasted, adjusted, moved. From there you can use one up,
mark the whole thing used up, or send it to the shopping list.

## On the home screen

The widget is 4x2, lists what needs attention with its date, and says when the pantry
is clear. It refreshes on its own.

## Scanning, if you want it

The add screen can read an EAN or UPC barcode with the camera and look the product up
on Open Food Facts to fill in the name. It is a shortcut, not the way in: typing the
name works with the camera denied and the network off, and the app says which of the
two failed rather than failing silently.

## English and Arabic

The app is translated throughout, mirrors properly in Arabic, and uses an Arabic
typeface chosen so row heights match the English ones at the same size. Light, dark,
or follow the system. Text follows the system size up to the largest setting without
a row clipping or a control losing its label.

## What this version does not do

Said plainly, so nobody downloads it expecting something else.

- **It touches the network in exactly two places.** One is the barcode lookup, when
  you choose to scan something. The other is a release check you have to switch on in
  Settings: one plain request to GitHub for this project's latest release tag. That
  request carries nothing about you or your pantry, and with the switch off it is
  never made at all, not made and then ignored. Both fail into silence: no dialog, no
  error row, nothing to dismiss.

- **No sync, no server, no account.** Everything lives in a Room database on the
  phone and works with the network off. Moving the data to another phone means
  exporting a JSON file in Settings and restoring it there yourself. Sync and
  household sharing need a server, so they are deferred to a later version instead of
  shipping half built: there is no sharing screen, and no disabled switch suggesting
  one is coming.
- **Nothing here has been checked on a real phone.** The screens are rendered and
  measured by tests at a fixed phone size, and the control labels and reading order
  are asserted there. TalkBack reading order, camera scanning and reminder timing
  still need a physical device; `docs/device-checks.md` lists exactly what to try.
- **No Wear app and no separate tablet app.** The phone layout widens on large
  screens rather than stretching one column across them.
- The blur behind the floating tab bar is a real blur only on Android 12 and up.
  Below that it is a near-solid surface.

## Limits worth knowing

- The barcode lookup needs the network. Without it the app offers manual entry.
- The release check has not been run against a published release, because this is the
  first one. Reading the tag and comparing versions are covered by unit tests; the
  live request is not tested at all.
- The export file is plain JSON, readable and editable by hand. It is a backup, not
  an encrypted one.
