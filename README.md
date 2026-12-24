# Pantry Loop

A local-first pantry app for Android. It keeps a ledger of what is in the kitchen,
sorted by what needs attention first, and turns what is out or running low into a
shopping list.

There is no account, no sync and no server. Everything lives in a Room database on
the phone, and the app works with the network off.

## What it does

- **Inventory**, grouped by where things are kept (pantry, fridge, freezer), sorted
  by urgency: expired, expiring soon, out, low, then the rest. Each row carries a
  glyph as well as a colour, so the state survives colour blindness and large text.
- **Leftovers** that know the day they were cooked and how long they keep, so their
  use-by date is worked out rather than guessed. Turning the switch off hands the date
  back and says what it removed.
- **Item details**, with quantity, place, expiry date and notes, and a shared-element
  transition from the row.
- **Shopping**, a list you keep by hand plus suggestions generated from stock that
  is out or low. Suggestions are offered, never added silently.
- **Reminders** for expiry dates, scheduled with WorkManager and delivered through a
  notification channel.
- **Scanning**, an optional shortcut on the add screen: the camera reads EAN and UPC
  barcodes and looks the product up on Open Food Facts. Manual entry is the main path
  and works with the camera denied and the network off.
- **A home-screen widget**, 4x2, listing what needs attention and how much is in the
  pantry, with an all-clear state when nothing does.
- **Export and restore** to a JSON file you choose, so the database can leave the
  phone as a file and come back.
- English and Arabic, with full RTL mirroring, and an Arabic typeface chosen so that
  row heights match the English ones at the same font size.
- Layouts that widen on large screens instead of stretching a phone column across a
  tablet, and text that holds its shape at the largest system font size.

## Screenshots

| Inventory (light) | Inventory (Arabic) |
| --- | --- |
| ![Inventory](docs/screenshots/inventory-light.png) | ![Inventory in Arabic](docs/screenshots/inventory-arabic.png) |

| Item details | Shopping |
| --- | --- |
| ![Item details](docs/screenshots/item-details.png) | ![Shopping](docs/screenshots/shopping-light.png) |

The screenshots are produced by the unit tests, which render the real composables at
a fixed 1233x2673 viewport (411x891dp at 3x) with Robolectric. See `docs/decisions.md` for what that
harness can and cannot show.

## Build

Requires JDK 17 and the Android SDK with platform 34.

```bash
./gradlew assembleDebug
```

The debug APK lands in `app/build/outputs/apk/debug/app-debug.apk`.

Unit tests, including the screenshot renders:

```bash
./gradlew testDebugUnitTest
```

Rendered images are written to `screenshots/`.

- `minSdk` 26 (Android 8.0). Below 26 the app cannot run: it uses `java.time` and
  font resources, both of which arrive in 26.
- `compileSdk` and `targetSdk` 34.
- Package `com.eyadmkv.pantryloop`.

## Deliberately out of scope

These are not missing by accident, and no code in the repo tries to do them:

- Sync between devices, and any backend.
- User accounts and sign-in.
- Household sharing or multiple users.
- Wear, and a separate tablet app. The phone layout widens on large screens and there
  is one home-screen widget; there is no second UI built for tablets.

## Known limits

- The floating tab bar uses a real backdrop blur only where the platform has
  `RenderEffect` (API 31 and up). Below that it falls back to a near-opaque surface.
  The decision and its test live in `ui/components/Glass.kt`.
- TalkBack reading order, camera scanning and reminder timing have not been checked
  on a physical device. `docs/device-checks.md` lists what needs a phone. The scan
  lookup needs the network; with the network off it says so and offers manual entry.

## Licence

Apache 2.0. See [LICENSE](LICENSE).
