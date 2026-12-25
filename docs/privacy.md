# Privacy

Pantry Loop keeps your pantry on your phone. There is no account, no sign-in, and
no Pantry Loop server: nothing you enter is sent to us, because there is no us to
send it to.

This page describes what the app actually does, in this build, not what it intends
to do later.

## What leaves the phone

**A barcode, when you scan one.** If you scan a barcode and tap Look up, the number
is sent to Open Food Facts (`world.openfoodfacts.org`) over HTTPS to fetch a product
name. Nothing about your pantry is sent with it, and Open Food Facts sees the request
like any website sees a visit, including your IP address. If you type the number by
hand, the same request is made. If you never tap Look up, nothing is sent.

**A question to GitHub, while "Check for updates" is on.** That switch is on by
default. While it is on, the app asks GitHub (`api.github.com`) for the newest release
tag of the Pantry Loop repository, so the version row in Settings can tell you a
newer build exists. The request carries no information about you or your pantry. Turn
the switch off and the request is never made.

**Your Android backup, if your phone is set up for it.** Android's own backup is
enabled for this app, so the database is included in your device backup — the one
that goes to your Google account if you have that switched on. That is Android's
backup, not ours, and it is controlled in your phone's settings, not in this app.
The only thing excluded from it is the database journal file.

**A crash report, only if you send it.** If the app closes unexpectedly it writes a
plain text file describing what happened, with the app version, the build, your
Android version and the phone model. On Android 10 and later that file is also left
in your Downloads folder so you can find it without opening the app. It is never sent
anywhere automatically.

**A backup file, only if you make one.** Settings > Data writes your whole database to
a JSON file: items, places, categories, quantities, dates, notes and the shopping
list. It goes wherever you choose, through the system file picker or the share sheet.
Nobody else gets a copy.

## What is never collected

No account, no email address, no analytics, no advertising, no crash-reporting
service, no location, no contacts, no photos. The camera is used only to read a
barcode on the device; the frames are not stored and not uploaded.

## Permissions, and why

- **Camera** — optional, only for scanning a barcode. The app works with it denied.
- **Notifications** — optional, only for expiry reminders.
- **Internet** — the barcode lookup and the update check above.

## The short version

Two things can leave the phone by themselves: a barcode you asked to look up, and a
question to GitHub while the update check is on. Everything else leaves only when you
export it, share it, or send it yourself.
