# Seasonal app icons

One or two seasonal launcher icons a year for supporters. An icon can be chosen all year once it is released, Actua
never changes the launcher icon by itself, and a released icon is never removed: its alias may be the only launcher
entry someone has.

| Icon | Added in |
| --- | --- |
| Winter | The first release after 3.3.0 |

## Adding the next one

1. Draw three layers in `app/src/main/res/drawable/`, each 108 × 108 dp: `actua_launcher_<name>_background`,
   `_foreground` and `_monochrome`. Copy the Winter files for the glyph. Keep the glyph and anything that matters inside
   the middle 66 dp, a circle; the outer part can be cut off. The monochrome layer is one color, so only its shape shows.
2. Add `app/src/main/res/mipmap-anydpi/actua_launcher_<name>.xml` with those three layers.
3. Add an `activity-alias` named `.Launcher<Name>` to `app/src/playstore/AndroidManifest.xml`, a copy of
   `.LauncherWinter`: disabled, exported, and with the shortcuts `meta-data`.
4. Add the entry to `AppIcon` with `seasonal = true`, after the existing ones. The app icon page puts it in the Seasonal
   group, and locking, the lapse and the return of support need nothing more. Don't rename an entry later: its name is
   stored.
5. Add its name to `strings_supporter_extras.xml` in every language.
6. Record the `app-icons` reference images again ([SCREENSHOT_TESTS.md](SCREENSHOT_TESTS.md)). `AppIconsTest` checks the
   alias and the themed layer.
7. Update the table above, `README.md`, [FEATURES.md](FEATURES.md) and the app icon item in `RELEASE_SMOKE_TEST.md`.
8. Name the icon in the What's new text of its release, in every language folder
   (`fastlane/metadata/android/<language>/changelogs/<versionCode>.txt`).
