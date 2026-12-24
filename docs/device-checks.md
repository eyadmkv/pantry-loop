# Checks that need a device

Everything below needs a real phone or emulator. Nothing here is proven by the JVM
renders in `screenshots/`.

1. The tab capsule over a scrolling list. Scroll Inventory until a row sits behind
   the capsule. The row must be visibly blurred and unreadable while the same row
   outside the capsule stays sharp. On Android 12 and above the capsule is
   translucent; on Android 11 and below it is a near-solid pill and nothing behind
   it should be readable.
2. Large title collapse. Scroll Inventory: the large title should shrink to a
   centred 17pt title with a hairline under the bar, and the search and add buttons
   should stay put.
3. TalkBack. Read Inventory top to bottom. Each row should be one sentence: name,
   place, quantity, status, date. Check that the status marker is not announced
   twice.
4. Camera scan. Open Scan, grant the camera, and scan any barcode. Manual entry
   must still work with the camera denied.
5. Reminder timing. Set an expiry inside the reminder window, enable reminders, and
   confirm a notification arrives at the time the app says it will.
