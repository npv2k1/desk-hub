#!/usr/bin/env bash
set -euo pipefail

# Dedicated, ephemeral GitHub-hosted Linux VM.
test -c /dev/kvm
sudo chown "$(id -u)" /dev/kvm
export ANDROID_SERIAL=emulator-5554
export ANDROID_AVD_HOME="$RUNNER_TEMP/avd"
mkdir -p "$ANDROID_AVD_HOME"
image='system-images;android-35;default;x86_64'
mkdir -p build/evidence
echo no | avdmanager create avd --name desk --package "$image" --device pixel_2
sed -i -e 's/^hw.lcd.width=.*/hw.lcd.width=800/' \
       -e 's/^hw.lcd.height=.*/hw.lcd.height=1280/' \
       -e 's/^hw.lcd.density=.*/hw.lcd.density=160/' "$ANDROID_AVD_HOME/desk.avd/config.ini"
adb start-server
"$ANDROID_HOME/emulator/emulator" -avd desk -port 5554 -no-window -no-boot-anim \
  -no-audio -no-snapshot -no-metrics -gpu software -accel on -cores 2 -memory 2560 \
  >build/evidence/emulator.log 2>&1 &
pid=$!
cleanup() {
  if [[ $? -ne 0 ]]; then
    timeout 10 adb exec-out screencap -p > build/evidence/failure.png || true
    timeout 10 adb shell dumpsys activity activities > build/evidence/activities.txt || true
    timeout 10 adb logcat -d -s AndroidRuntime ActivityTaskManager > build/evidence/runtime.log || true
  fi
  adb emu kill || true
}
trap cleanup EXIT
for _ in {1..100}; do
  kill -0 "$pid" || { tail -80 build/evidence/emulator.log; exit 1; }
  if [[ $(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r') == 1 ]]; then
    adb shell wm dismiss-keyguard
    adb shell wm size 800x1280
    adb shell wm density 160
    adb shell input keyevent KEYCODE_HOME
    sleep 3
    bash ci/smoke.sh 2>&1 | tee build/evidence/smoke.log
    exit 0
  fi
  sleep 3
done
echo 'Emulator boot timed out' >&2
exit 1
