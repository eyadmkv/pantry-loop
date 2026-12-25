# Smoke test for the release build

Seven checks, about five minutes on the phone. They are ordered by what would break
first if the release build is wrong, so stopping early is fine: a failure at step 1
makes the rest meaningless.

**If the phone has a build from before 2026-12-25**, it is signed with the old debug
key and this one will not install over it: uninstall first, and export a backup with
the old build before you do, because uninstalling takes the database with it. From
this build onward the key does not change again (DEC-042), so later builds install as
normal updates.

**Which build is installed** is answered by About, not guessed from the file name:
the version line reads `Pantry Loop 0.9.0`, and under it a build line reads
`Build 900 · <commit>` (DEC-050). The commit is the one to quote in a bug report.

## 1. Cold start

Tap the icon, and wait.

**Right:** Home opens with the summary line ("0 expired · 1 expiring soon · 0 out"
or similar) and the "Needs attention" card. Under two seconds.

**Wrong:** the app closes before drawing anything; a white screen that stays; or
Android's "Pantry Loop keeps stopping" dialog. Any of those means the release build
is not usable and nothing below matters.

## 2. The database opens with the data already there

Look at Home, then open Inventory.

**Right:** the same items you had before installing, in the same places, with the
same counts. Settings > About reads Pantry Loop 0.9.0 with a build line under it.

**Wrong:** an empty Inventory, fewer items than before, or a crash when Inventory
opens. That is the database failing to open, which is the thing a release build is
most likely to get wrong.

## 3. Add an item

Inventory > Add > type "Test milk" > quantity 1 > Save.

**Right:** the item appears in the list straight away, with no toast and no dialog.
Force-close the app, open it again: the item is still there.

**Wrong:** Save does nothing, the screen stays open, or the item is gone after the
restart. The last one means the write is not reaching the database.

## 4. A reminder

Settings > Expiry reminders on, allow notifications when Android asks. Then add an
item with an expiry date of today.

**Right:** the item's row says it expires today, and the reminder arrives as a
notification. It is scheduled through WorkManager, so it can lag by minutes; it is
not instant.

**Wrong:** Settings > Expiry reminders is on but the row underneath says reminders
are blocked (that is the notification permission, not the build). A crash while
turning the switch on is the build.

If no notification arrives within about ten minutes, check Android's notification
settings for the app before calling it a failure: this check proves the scheduling
path ran, not that Android delivered it on time.

## 5. The scan path

Inventory > Add > the scan glyph.

**Right:** the camera permission prompt appears, then a live preview. Point it at a
barcode and the product name fills in. With the camera denied, the screen says the
camera is off and the number field still works.

**Wrong:** a black preview, or the app closing when the camera opens. The camera
stack is the most hardware-dependent thing in the build.

## 6. Backup export

Settings > Data > Save a backup. Save it as `pantry-loop-backup.json` somewhere you
can find again.

**Right:** the system file picker opens, and after saving, "Backup written." appears
under the licence text in the About section.

Then Settings > Data > Send a backup.

**Right:** the share sheet opens with the apps that accept a file. Pick one you can
see the result in (Files, Drive, a message to yourself) and the file arrives.

**Wrong:** nothing happens on either row, or "Backup written." never appears. Do not
go on to step 7 without a file you can point at.

## 7. Restore

Settings > Data > Restore from a backup. Pick the file from step 6.

**Right:** a confirmation appears with two lines, "On this device: … items …" and
"In the file: … items …", and both lines hold the same numbers. Restore is red,
Cancel is the accent. After tapping Restore, a bar appears at the bottom with the
counts and an Undo; tapping Undo puts everything back.

**Wrong:** the picker accepts the file and nothing appears (the file was not read),
the counts read zero on both lines (the file was read as empty), or the app closes
(the old crash). The confirmation is the last point where a wrong file costs
nothing.

## What this does not test

- Anything about how it feels: the layout, the Arabic screen, large text. Those were
  checked in renders, not on a phone.
- The widget on the home screen, and TalkBack. Both are on `docs/device-checks.md`.
- Whether the reminder arrives on time. WorkManager decides that, not this build.
