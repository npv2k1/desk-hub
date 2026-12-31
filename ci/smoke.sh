#!/usr/bin/env bash
# Run only on the disposable Desk Hub AVD. Never target an attached phone or tablet.
set -euo pipefail
export ANDROID_SERIAL=emulator-5554
[[ $(adb shell getprop ro.kernel.qemu | tr -d '\r') == 1 ]]
[[ $(adb emu avd name | head -1 | tr -d '\r') == desk ]]
app=app.vdaily.deskhub
out=build/evidence
mkdir -p "$out"

home() {
  adb shell cmd package resolve-activity --brief -a android.intent.action.MAIN \
    -c android.intent.category.HOME | tail -1 | tr -d '\r'
}

select_home() {
  local component=$1
  adb shell cmd package set-home-activity "$component"
  for _ in {1..20}; do
    if [[ $(home) == "$component" ]]; then
      adb shell input keyevent KEYCODE_HOME
      for _ in {1..20}; do
        if adb shell dumpsys activity activities | grep -E '(mResumedActivity|topResumedActivity)' | grep -F "${component%/*}/"; then
          echo "Home confirmed: $component"
          return
        fi
        sleep 1
      done
      break
    fi
    sleep 1
  done
  echo "Did not reach Home $component" >&2
  return 1
}

phase() {
  echo "Running $1"
  adb shell am instrument -w -e class "$app.LauncherTest#$1" \
    "$app.test/androidx.test.runner.AndroidJUnitRunner" | tee "$out/$1.txt"
  if ! grep -Eq '^OK \(1 test\)' "$out/$1.txt"; then
    # Preserve any captures from earlier in a partially completed phase.
    for name in portrait landscape library edit move afterglow customize; do
      if adb shell run-as "$app" test -s "files/$name.png"; then
        adb exec-out run-as "$app" cat "files/$name.png" > "$out/$name.png"
      fi
    done
    return 1
  fi
}

original=$(home)
echo "Original Home: $original"
[[ $original == */* && $original != android/* && $original != "$app/"* ]]
(cd build/dist && sha256sum -c SHA256SUMS)
adb install -r build/dist/*.apk
adb install -r -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell pm list features > "$out/features.txt"
adb shell wm size
adb shell wm density
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
# Like an app drawer, query LAUNCHER and start the selected component explicitly.
launcher=$(adb shell cmd package query-activities --components -a android.intent.action.MAIN \
  -c android.intent.category.LAUNCHER -p "$app" | tr -d '\r' | grep -F "$app/")
echo "Launcher entry: $launcher"
[[ $launcher == "$app/.MainActivity" || $launcher == "$app/$app.MainActivity" ]]
adb shell am start -W -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n "$launcher"
adb shell dumpsys activity activities | grep -E '(mResumedActivity|topResumedActivity)'
# A fresh Android 15 AVD shows its one-time immersive navigation tutorial.
# Its window can be absent from the app accessibility tree. Use the actual
# "Got it" button on this fixed 800 x 1280 mdpi test device only.
tutorial() {
  adb shell dumpsys window windows | grep -F 'ImmersiveModeConfirmation' >/dev/null
}
for _ in {1..8}; do
  sleep 1
  if tutorial; then
    sleep 1
    adb exec-out screencap -p > "$out/first-launch.png"
    echo "Acknowledging the AOSP navigation tutorial on the test tablet"
    adb shell input tap 640 190
    sleep 1
    if tutorial; then
      echo "Navigation tutorial still covers Home" >&2
      exit 1
    fi
    break
  fi
done
adb exec-out screencap -p > "$out/launcher.png"
adb shell am force-stop "$app"
phase pinAndRotate
for name in portrait landscape library edit move; do
  adb exec-out run-as "$app" cat "files/$name.png" > "$out/$name.png"
  file "$out/$name.png" | grep 'PNG image data'
done
adb shell am force-stop "$app"
phase relaunchFromDock
adb shell am force-stop com.android.settings
phase unpinAndRequestWindow
adb exec-out run-as "$app" cat files/afterglow.png > "$out/afterglow.png"
file "$out/afterglow.png" | grep "PNG image data"
adb shell dumpsys activity activities > "$out/window-state.txt"
grep -E 'Task\{.*com.android.settings|ResumedActivity.*com.android.settings' "$out/window-state.txt"
if grep -Fxq 'feature:android.software.freeform_window_management' "$out/features.txt"; then
  echo "Freeform advertised. Inspect Settings task mode above for actual placement."
else
  echo "Freeform not advertised. Verified normal Settings launch via fallback."
fi
adb shell am force-stop com.android.settings
phase homeChooser
adb exec-out run-as "$app" cat files/customize.png > "$out/customize.png"
file "$out/customize.png" | grep "PNG image data"
trap 'select_home "$original"' EXIT
select_home "$app/.MainActivity"
# Preserve what the Home key actually shows while Desk Hub holds the role.
sleep 2
adb exec-out screencap -p > "$out/default-home.png"
file "$out/default-home.png" | grep "PNG image data"
select_home "$original"
trap - EXIT
