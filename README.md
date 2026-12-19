# Equate Continued

Equate Continued is a fast, open-source calculator for Android that also converts units. Type an expression, tap the unit to convert from, then tap the unit to convert to.

For example, to convert 1/4 cup to tablespoons, type `1÷4`, press **cup**, then press **tbsp**.

## Features

- 15 unit categories with 430+ individual units, including length, weight, volume, temperature, energy, fuel economy, digital storage and currency
- 98 live currencies with rates from [FloatRates](https://www.floatrates.com/), plus cryptocurrency from [Coinpaprika](https://coinpaprika.com/)
- Historical USD inflation adjustment with CPI data (1913-2025)
- Scientific calculator with order of operations, parentheses and exponents
- Result preview as you type
- Expression history with recall
- Material You (Material 3) theme with full light and dark mode support
- Portrait and landscape layouts

## Requirements

| | Version |
|---|---|
| Minimum Android version | 13 (API 33) |
| Target and compile SDK | API 37 |
| JDK (for the build) | 21 |

To build the app, you need:

- JDK 21. Set `JAVA_HOME` to it, or put its `java` command on your `PATH`. `./gradlew` stops if it cannot find Java.
- The Android SDK, with SDK Platform 37. Android Studio installs the SDK. To tell Gradle where the SDK is, set `ANDROID_HOME`, or add `sdk.dir=/path/to/Android/Sdk` to `local.properties` in the project root. Android Studio writes `local.properties` for you when it opens the project. Git ignores this file.
- The git tags of the repository. The build reads the app version from the tags (see [Release a new version](#release-a-new-version)). A normal `git clone` gets the tags.

## Build the app

1. Clone the repository:

   ```bash
   git clone https://github.com/phillip-bruno/EquateContinued.git
   cd EquateContinued
   ```

2. Build the debug APK:

   ```bash
   ./gradlew assembleDebug
   ```

   Gradle writes the APK to `app/build/outputs/apk/debug/`.

3. Optional: install the debug APK on a connected device or emulator:

   ```bash
   ./gradlew installDebug
   ```

On Windows, use `gradlew.bat` in place of `./gradlew`. You can also open the project folder in Android Studio.

For a signed release build, see [Release signing](#release-signing). Release builds use R8 to shrink and obfuscate the code. R8 writes its mapping file to `app/build/outputs/mapping/release/mapping.txt`.

## Run the tests

All tests run on the JVM with Robolectric. You do not need an emulator or a device.

```bash
./gradlew testDebugUnitTest          # unit tests and UI behavior tests (does not compare screenshots)
./gradlew verifyRoborazziDebug       # the same tests, and fails if a screenshot differs from its golden image
./gradlew compareRoborazziDebug      # writes *_compare.png diff images to app/build/outputs/roborazzi/
./gradlew recordRoborazziDebug       # records new golden images after an intended UI change
```

CI runs `verifyRoborazziDebug`. Run it before you open a pull request.

To run one test class, add a `--tests` filter:

```bash
./gradlew testDebugUnitTest --tests '*CalcInputBehaviorTest'
```

If a test fails, open the HTML report at `app/build/reports/tests/testDebugUnitTest/index.html`.

### Update the golden images

The golden images are in `app/src/test/screenshots/`. After an intended UI change, update them:

1. Run `./gradlew recordRoborazziDebug` on Linux. WSL is fine. Linux gives the same text rendering as CI.
2. Review every PNG that changed. Make sure that each change is one you intended.
3. Commit the changed PNG files with your UI change.

If the screenshot check fails in CI, download the `screenshot-diffs` artifact from the workflow run to see the differences.

### How the UI tests work

- The UI tests use Espresso to drive the real `CalcActivity` and `SettingsActivity`.
- `CalcRobot` keeps the old string DSL, for example `clickButtons("C2E2+5%=")`. In this string, `a<n>` clicks the answer `n` results back in the history, and `q<n>` clicks the query `n` back.
- `CalcTestRule` starts each test from a clean calculator with no network. Currency updates run on a test executor, so no test sends a request to FloatRates or Coinpaprika.
- The About and What's New screens show the version name. The version name is different in branch builds and tag builds, so only behavior tests cover these screens, not screenshot tests.
- A test marked `@Ignore("known bug: …")` documents a current bug. When you fix the bug, remove the `@Ignore`.

## Release a new version

The app version comes from the git tag. You do not edit `app/build.gradle.kts`. A tag `vMAJOR.MINOR.PATCH` sets:

- `versionName` to `MAJOR.MINOR.PATCH`
- `versionCode` to `MAJOR×10000 + MINOR×100 + PATCH`

For example, the tag `v2.2.25` gives `versionName` `2.2.25` and `versionCode` `20225`. MINOR and PATCH must be less than 100. If they are not, the build fails.

Local builds use the nearest `v*` tag in the history of the current commit. CI builds that do not run for a tag get the version `0.0.0-dev`.

Before your first release, add the signing secrets to GitHub (see [GitHub secrets](#github-secrets)). The release build needs them to sign the APK and the AAB.

1. Optional: change the release notes. The "What's new" dialog shows the version number automatically. To change its text, edit `version_description` in `app/src/main/res/values/strings.xml`:

   ```xml
   <string name="version_description">Short summary of this release.</string>
   ```

   Then commit and push the change.

2. Tag the release and push the tag. Replace `X.Y.Z` with the new version:

   ```bash
   git tag vX.Y.Z
   git push origin vX.Y.Z
   ```

The tag starts the [CI/CD](#cicd) release build. CI signs the APK and the AAB, then publishes a GitHub Release with release notes that GitHub generates.

## Release signing

You configure signing one time. The release build reads its signing settings from these environment variables:

| Variable | Default | Description |
|---|---|---|
| `KEYSTORE_FILE` | `release-key.jks` in the project root | Path to the keystore |
| `KEYSTORE_PASSWORD` | *(empty)* | Password for the keystore file |
| `KEY_ALIAS` | `equate` | Key alias |
| `KEY_PASSWORD` | *(empty)* | Password for the key |

To build a signed release on your computer, set these variables. Then run:

```bash
./gradlew assembleRelease bundleRelease
```

Gradle writes the APK to `app/build/outputs/apk/release/` and the AAB to `app/build/outputs/bundle/release/`.

### Make a keystore

If you do not have a keystore, make one:

```bash
keytool -genkeypair -v -keystore release-key.jks -alias equate \
  -keyalg RSA -keysize 2048 -validity 10000
```

The `.gitignore` file excludes `*.jks` and `*.keystore` files, so git does not track the keystore.

### GitHub secrets

CI needs the keystore and its passwords as GitHub secrets.

1. Encode the keystore as Base64:

   ```bash
   base64 -w0 release-key.jks
   ```

2. In the GitHub repository, go to **Settings → Secrets and variables → Actions**. Add these secrets:

   | Secret | Description |
   |---|---|
   | `KEYSTORE_BASE64` | Base64-encoded keystore (the output of step 1) |
   | `KEYSTORE_PASSWORD` | Password for the keystore file |
   | `KEY_ALIAS` | Key alias (for example `equate`) |
   | `KEY_PASSWORD` | Password for the key |

## CI/CD

GitHub Actions runs [`.github/workflows/android.yml`](.github/workflows/android.yml) on each push and pull request to `master`, and on each `v*` tag.

| Trigger | What CI does |
|---|---|
| Push or pull request to `master` | Builds the debug APK. Runs the unit tests, the UI tests and the screenshot checks. Uploads the debug APK and the test reports. If a step fails, also uploads the screenshot diffs. |
| `v*` tag | All of the above. Then builds the signed release APK and AAB, and publishes a GitHub Release with the APK, the AAB and the R8 mapping file. |

## Project structure

```
app/src/main/
  java/com/wolfcola/equatecontinued/
    Calculator.java          Core expression engine
    unit/                    Unit definitions and conversion logic
    unit/updater/            Currency rate fetchers (FloatRates, Coinpaprika)
    view/                    Activities, custom views, button management
  res/
    layout/                  Portrait layouts
    layout-land/             Landscape layouts
    drawable/                Button drawables, icons
    values/                  Light theme colours, styles, strings, dimensions
    values-night/            Dark theme colours
app/src/test/
  java/.../                  JVM unit tests (Calculator, Expression)
  java/.../ui/behavior/      UI behavior tests (Robolectric + Espresso)
  java/.../ui/screenshot/    Screenshot tests (Roborazzi)
  java/.../ui/testutil/      CalcTestRule, CalcRobot, snap()
  screenshots/               Golden images for the screenshot tests
```

## Contributing

Contributions are welcome. Please open an issue or pull request on GitHub.

## License

This project is licensed under the [GNU General Public License v3.0](LICENSE).

Originally created by Evan Respaut (2017). Continued and maintained by [Phillip Bruno](mailto:phillip.bruno@outlook.com).
