# Desk Hub

A local-first, open-source Android home launcher for tablets, inspired by desktop
workflows. Start with HONOR Pad 10 / MagicOS, where PC Mode may be absent.

## Preview 0.1.0

- A responsive landscape/portrait app grid, search by name/package, pinned
  shortcuts, a bottom dock and clock.
- Default Home app registration; choose or switch away via Android settings.
- Long-press any app to request a floating window, pin/unpin, open normally or
  view app info.
- Freeform capability probe using the public Android feature flag, with
  launch bounds supplied through ActivityOptions. The OS may ignore these bounds.
- No analytics, network permission, accessibility services, overlay, root or
  hidden API calls. Preferences are local.

The dock is part of Home, not a system-wide taskbar. Floating windows, resizing,
snap, multi-monitor and task control are **ROM-dependent**. This prototype does
not implement a window manager or guarantee DeX equivalence. If Android reports
no freeform support, the floating-window action opens normally and explains why.
Never claim the HONOR hardware/ROM is verified until tested on that device.

## Build

JDK 17, Android SDK platform 35 and Gradle 8.10.2 (wrapper included).

```sh
./gradlew --no-daemon lintDebug testDebugUnitTest assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Open Desk Hub from the app drawer, explore it, then optionally choose it as Home.
You can switch back from Settings → Apps → Default apps → Home app. No root or
ADB is required for normal use. Read-only device diagnostics:

```sh
adb shell pm list features | grep -E 'freeform|secondary_displays'
adb shell settings get global enable_freeform_support
adb shell am supports-multiwindow
```

These probes are not evidence that third-party apps can resize windows: verify
actual window mode on the target ROM. Never silently modify device settings.

## Roadmap

1. Harden landscape/portrait and keyboard accessibility; preserve state.
2. Test freeform on AOSP and HONOR Pad 10; distinguish advertised support from
   actual launch mode. Support window arrangements where public APIs permit.
3. Optional independent Shizuku bridge with explicit user consent, feature
   detection, safe fallback and no mandatory dependency.
4. Optional user-approved overlay dock, virtual workspaces, app groups and
   monitored task switching, avoiding claims of unsupported system control.
5. Public GitHub Actions debug APK releases, reproducible signing process.

See [Codex CI/CD task](docs/CODEX-CI.md) for build and release acceptance criteria.

Apache-2.0 licensed. Not affiliated with HONOR or Samsung.
