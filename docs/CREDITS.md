# Credits

- Icon set: [Lucide](https://lucide.dev), ISC licence. Vendored as Android vector
  drawables in `app/src/main/res/drawable` and redrawn at the app's 1.75 stroke.
  Twelve of them (`alert-triangle`, `arrow-left`, `check`, `chevron-down`,
  `chevron-left`, `chevron-right`, `clock`, `minus`, `plus`, `search`, `trash-2`,
  `x`) are among the icons Lucide derives from
  [Feather](https://feathericons.com), which is MIT, Copyright (c) 2013-present
  Cole Bemis. Both notices ship in the app, under Settings > About > Licences.
- Icons also come from AndroidX Material Icons
  (`androidx.compose.material:material-icons-extended`, Apache 2.0): the expiry
  sheet, the shopping screen, item details, the scan screen and one row in
  `Ios.kt`. Everything else is a Lucide drawable. The whole extended set ships in
  the APK because the release build does not minify, so treat it as a bundled
  icon set, not a handful of glyphs.
- Launcher mark (`ic_launcher_foreground`), its monochrome variant and
  `widget_background` are drawn in this repository as vector drawables. They are
  not taken from any icon set.
- Typeface, Arabic: **Almarai** 1.10, by the Almarai Project Authors, SIL Open
  Font Licence 1.1, no Reserved Font Name. The two files in
  `app/src/main/res/font` are byte-identical to the copies in Google Fonts
  (`ofl/almarai`), so their provenance is settled.
- Typeface, Latin: **Inter** 4.001, by the Inter Project Authors, SIL Open Font
  Licence 1.1, no Reserved Font Name. Provenance is **not** settled: the three
  files in `app/src/main/res/font` are not the official rsms/inter v4.1 statics.
  They carry 2,933 glyphs each against the release's 2,937, and are about 70KB
  smaller, so they are a subset or a rebuild whose source nobody recorded. The
  licence permits modifying them and Inter declares no Reserved Font Name, so the
  name may stay. If they are ever regenerated, record the command here.
- The full licence texts ship with the app in `app/src/main/assets/licences`
  and are shown in Settings > About > Licences.
- The "unslop" review method (spacing, colour, icons, copy, type, layout, details,
  visuals, motion) is by Damir Sokolovsky, https://x.com/heydamir,
  https://heydamir.design/unslop, CC BY 4.0. The passes in this repo are an
  adaptation of it.
