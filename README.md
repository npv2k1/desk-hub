# Desk Hub

A local-first, open-source Android home launcher for tablets, inspired by desktop
workflows. Start with HONOR Pad 10 / MagicOS, where PC Mode may be absent.

## Preview 0.1.0

- A responsive landscape/portrait app grid, search by name/package, pinned
  shortcuts, a bottom dock and clock.
- Default Home registration with switching through Android settings.
- Long-press any app to request a floating window, pin/unpin, open normally or
  view app info.
- Freeform capability probe using the public Android feature flag, with
  launch bounds supplied through ActivityOptions. The OS may ignore these bounds.
- No analytics, network permission, accessibility services, overlay, root or
  hidden API calls. Preferences are local.

The dock is visible only on the Home screen. Android and the device ROM control
floating windows, resizing, snapping, external displays and task management.
Desk Hub provides no system-wide taskbar or full DeX equivalent.

## Try the debug preview

Open [Android checks](https://github.com/npv2k1/desk-hub/actions) and select a successful
run. Download the `desk-hub-<version>-debug-<commit>` artifact while signed into
GitHub. Extract it and run `sha256sum -c SHA256SUMS` in the extracted folder.
This is a debug APK. A different build may have a different debug certificate,
so Android can reject an in-place update. Uninstalling clears local favorites.

Open **Desk Hub** from the app drawer. It works before you change Home.
Search by name or package, then tap an app or press Enter on one match.
Long-press a tile or press Shift+F10 on a selected grid item to open its menu.
Pinned apps stay in the Home dock across restarts. Rotate to keep the current
query and Favorites view.

Choose **Desk settings → Choose Home app** to open Android's chooser. Select
Desk Hub and press Home. To switch back, use the same screen or Android
**Settings → Apps → Default apps → Home app** and select the previous launcher.
Menu names vary by ROM.

### AOSP tablet preview

[Portrait](docs/screenshots/launcher.png) · [Landscape with Settings pinned](docs/screenshots/landscape.png)

![Desk Hub on an Android 15 emulator](docs/screenshots/landscape.png)

These [AOSP 35 captures](https://github.com/npv2k1/desk-hub/actions/runs/52793950902)
show the launcher on a disposable emulator. The dark dock belongs to Desk Hub.
The light taskbar underneath is part of Android.

### HONOR Pad 10 and MagicOS

Desk Hub uses standard Android launcher APIs and requires no PC Mode. It cannot enable a missing
desktop mode. This preview still needs testing on a physical HONOR Pad 10.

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

[Android checks](.github/workflows/android.yml) runs on pull requests, pushes to
`main` and manual dispatch. Standard Ubuntu jobs use read-only repository
permissions. Only pushes to `main` populate the Gradle cache. The build checks
the packaged manifest, both entry points, version, permissions and debug
signature. The filename identifies the checked-out commit, which is the test
merge commit on a PR. Logs and test reports are uploaded even on build failure.

The smoke job installs that same APK and its matching test APK on a disposable
English AOSP 35 tablet. It exercises search, rotation, pinning, process restart,
normal launch, unpinning, the window option and the system Home chooser. ADB
selects Desk Hub as Home **only on that AVD**, checks the Home key, then restores
the original launcher. Inspect the `tablet-evidence` artifact for screenshots,
feature flags, actual task state and test logs. The instrumentation APK expires
after one day. All other artifacts expire after three days.

## Release policy

Only the owner should create a `v<versionName>` tag after approving a candidate.
The [draft workflow](.github/workflows/release.yml) checks a new owner-created tag
against the packaged version, reruns the build and tablet tests, then verifies
the checksum again. Only the final job can write a draft prerelease. It attaches
the tested debug APK and checksum. Publication needs separate owner approval.
There is no Play upload or stable signing key in CI.

For a future stable release, obtain approval for an owner-controlled signing
key, keep an encrypted backup offline, and keep private key material out of Git
and PR jobs. Sign the reviewed release build in a restricted environment. Verify
the certificate fingerprint against an independently recorded value and test
an upgrade from the prior stable version before publishing.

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
