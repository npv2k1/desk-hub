# Desk Hub

Desk Hub is an Android Home launcher for tablets, including devices such as
HONOR Pad 10 that may ship without PC Mode. It works entirely on the device.

## Preview 0.2.0

![Desk Hub Home in landscape on an Android 15 tablet](docs/screenshots/landscape.png)

[Portrait](docs/screenshots/launcher.png) · [App Library](docs/screenshots/library.png) ·
[Long-press menu](docs/screenshots/edit.png) · [Afterglow with recent apps](docs/screenshots/afterglow.png)

These [AOSP 35 screenshots](https://github.com/npv2k1/desk-hub/actions/runs/52807454723)
show installed apps on a disposable emulator at 1280 × 800 and 800 × 1280.
Tide and Afterglow are original gradients drawn locally with Android Canvas.
The design draws on Apple's guidance on [Home organization](https://support.apple.com/guide/ipad/customize-apps-and-widgets-on-the-home-screen-ipad1b2665da/ipados)
and [visual layers](https://developer.apple.com/design/human-interface-guidelines/materials).
Icons come from the Android apps on your device.

## Try the debug preview

Download the `desk-hub-<version>-debug-<commit>` artifact from a successful
[Android checks run](https://github.com/npv2k1/desk-hub/actions) while signed into
GitHub. Extract it and run `sha256sum -c SHA256SUMS` in the extracted folder.
Debug certificates may differ between builds. Android can reject an in-place
update with a different signer. Uninstalling clears local preferences.

Open **Desk Hub** from your current launcher to try it before changing Home.

- **Home** shows a local clock and, on larger screens, a live week calendar.
  Tap either to open a compatible clock or calendar app. Swipe horizontally
  between pages, or tap the dots to advance to the next page.
- **App Library** opens from the grid button at the right of the dock or
  after the last Home page. Swipe down on Home, tap the magnifier or use
  Ctrl+F to search by name or package. Enter opens a single match. Favorites
  and the current search survive rotation.
- **Editing** starts with a long press on an icon or Shift+F10 on a focused
  grid item. Choose **Move on Home** and tap a second icon to swap positions.
  **Remove from Home** keeps the app installed and available in App Library,
  where you can add it back. Use **Pin to dock** and **Unpin from dock** to
  change shortcuts. Positions and pins persist across restarts.
- **The floating dock** starts with shortcuts chosen from installed apps.
  Its recent section shows up to three other apps opened via Desk Hub.
  Turning off recent apps clears this local history. Android controls the
  system taskbar. Desk Hub's dock appears only on Home.
- **Desk settings** opens from the sliders in App Library or by holding empty
  Home space. Select a wallpaper, adjust recent apps or choose whether to
  hide navigation on Home on Android 11+. Swipe from the system edge to
  reveal hidden navigation. Android may show a one-time full-screen tip or
  keep its own controls visible.

Use **Desk settings → Choose Home app** to select Desk Hub and press Home.
To switch back, use the same screen or **Settings → Apps → Default apps →
Home app** and select your previous launcher. Names vary by ROM.

Desk Hub requests no permissions. There is no network access, analytics,
accessibility service, system overlay, root access or hidden API dependency.

## HONOR Pad 10 and MagicOS

Desk Hub uses standard Android launcher APIs and requires no PC Mode. It cannot
enable a missing desktop mode or provide a full DeX equivalent. Android and the
ROM control resizing, snapping, other displays and task management. This preview
still needs testing on a physical HONOR Pad 10.

- Without Android's Freeform feature flag, the window option explains the
  fallback and opens the app normally.
- With the flag, Desk Hub can [request launch bounds](https://developer.android.com/reference/android/app/ActivityOptions#setLaunchBounds(android.graphics.Rect)).
  Android can reuse a task or open it full screen. Only the resulting window
  shows whether the request worked. Check resizing and external displays separately.

For a future owner-approved device check, record the model, Android and MagicOS
versions. Open the same app normally and with the window request. Compare the
visible window, whether it resizes, and the matching task's `mode` in these
optional, read-only diagnostics. Keep the raw task list private.

```sh
adb shell pm list features | grep -E 'freeform|secondary_displays'
adb shell settings get global enable_freeform_support
adb shell am supports-multiwindow
adb shell dumpsys activity activities | grep -E 'Task\{|topResumedActivity'
```

## Build and test

Use JDK 17, SDK platform 35, Build Tools 34.0.0 and 35.0.0, Android command-line
tools on PATH, Python 3 and the included Gradle 8.10.2 wrapper. Set
`ANDROID_HOME` to the SDK. From a clean checkout on Linux run

```sh
bash ci/verify-wrapper.sh
./gradlew --no-daemon --continue lintDebug testDebugUnitTest assembleDebug assembleDebugAndroidTest
python3 ci/verify-apk.py
(cd build/dist && sha256sum -c SHA256SUMS)
```

To build and verify the R8-minified release APK locally:

```sh
./gradlew --no-daemon lintRelease assembleRelease
python3 ci/verify-apk.py --variant release --allow-unsigned --dist-dir build/dist-release
(cd build/dist-release && sha256sum -c SHA256SUMS)
```

To sign the release APK locally, set `ANDROID_KEYSTORE_PATH`,
`ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS` and `ANDROID_KEY_PASSWORD`
before running `assembleRelease`, then run
`python3 ci/verify-apk.py --variant release --dist-dir build/dist-release`.

[Android checks](.github/workflows/android.yml) runs on pull requests, pushes to
`main` and manual dispatch. Standard Ubuntu jobs use read-only repository
permissions. Only pushes to `main` populate the Gradle cache. The build checks
the packaged manifest, both entry points, version, permissions, debug signature
and the unsigned release APK build. The filename identifies the checked-out
commit, which is the test merge commit on a PR. Logs and test reports are
uploaded even on build failure.

The smoke job installs that same debug APK and its matching test APK on a
disposable English AOSP 35 tablet. It exercises search, rotation, pinning,
process restart, Home arrangement, recent apps, wallpaper selection, normal
launch, unpinning, the window option and the system Home chooser. ADB selects
Desk Hub as Home **only on that AVD**, checks the Home key, captures
`default-home.png` and restores the original launcher. Inspect the
`tablet-evidence` artifact for screenshots, feature flags, actual task state and
test logs. The instrumentation APK expires after one day. All other CI artifacts
expire after three days.

## Release policy

The [release workflow](.github/workflows/release.yml) runs on owner-created
`v<versionName>` tags or manual `workflow_dispatch` (with optional
`create_release` and `draft` inputs). It reruns Android checks and AOSP tablet
smoke tests, builds the R8-minified release APK, verifies the manifest and
checksums, and uploads the release artifact (14-day retention).

Configure these four GitHub Actions repository secrets to produce signed release
APKs automatically (all four must be set together; partial configuration fails
the build):

- `ANDROID_KEYSTORE_BASE64` (base64-encoded `.jks` / `.p12` keystore)
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_ALIAS`
- `ANDROID_KEY_PASSWORD`

When all four secrets are present, the workflow signs the release APK, verifies
it with `apksigner` against a non-debug certificate, logs the certificate
SHA-256 fingerprint, and attaches the signed APK and `SHA256SUMS` to the GitHub
Release. When none are set, it attaches the unsigned R8-minified release APK
alongside the AOSP-tested debug preview APK to a draft prerelease.

Keep an encrypted offline backup of your release keystore, keep private key
material out of Git and PR jobs, verify the certificate fingerprint against an
independently recorded value, and test an upgrade from the prior stable version
before publishing. There is no Play upload in CI.

## Roadmap

1. Test more launchers and keyboards on physical tablets, especially HONOR Pad 10.
2. Compare requested and actual window bounds on a compatible ROM.
3. Optional independent Shizuku bridge with explicit user consent, feature
   detection, safe fallback and no mandatory dependency.
4. Optional user-approved overlay dock, virtual workspaces, app groups and
   monitored task switching, avoiding claims of unsupported system control.
5. An owner-approved signing process for stable updates.

See [Codex CI/CD task](docs/CODEX-CI.md) for build and release acceptance criteria.

Apache-2.0 licensed. Not affiliated with HONOR or Samsung.
