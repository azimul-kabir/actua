# Screenshot tests

The screenshot tests draw the main screens and the shared controls with an invented budget and compare them with reference images in the repository. They run on the JVM with Robolectric and [Roborazzi](https://github.com/takahirom/roborazzi), so they need no emulator.

Each picture is taken in both designs (Classic and Expressive) and both layout styles (Card and Flat), each in light, dark and light with 200% text. Classic must not change while Expressive is being built.

- Tests: `app/src/test/java/com/azimulkabir/actua/screenshots/`
- Reference images: `app/src/test/screenshots/<design>/<screen>/<look>.png`

They are left out of the normal unit-test run and only run with `-Pscreenshots`.

## Check for changes

```sh
./gradlew verifyRoborazziPlaystoreInstrumented -Pscreenshots
```

Android CI runs this on every pull request that touches the app. When a screen looks different the **Screenshot tests** job fails, lists the changed images in its summary and uploads two artifacts:

- `screenshot-differences`: each changed image before, after and compared
- `recorded-screenshots`: the full set of images as the pull request draws them

While the Material 3 Expressive design is being built, only Classic has reference images. The job still draws every Expressive screen and uploads them as `expressive-screenshots`. Once images are committed under `app/src/test/screenshots/expressive`, it compares them too.

## Accept a change

Look at every difference first. If they are all intended, copy the `recorded-screenshots` artifact over `app/src/test/screenshots` and commit it with the change that caused it.

Use the images from CI rather than your own computer. Text and shadows are drawn slightly differently on macOS and Windows, so locally recorded images can fail on CI. To see a change locally, run:

```sh
./gradlew recordRoborazziPlaystoreInstrumented -Pscreenshots
```

## Add a screen

Don't focus a text field: its blinking cursor keeps the test waiting until it times out.

Add a test to `ScreensScreenshotTest` (whole screens) or `ComponentsScreenshotTest` (shared controls). Use the data in `SampleBudget`, never a real budget, and pass fixed dates: anything that shows today's date changes the picture every day.
