#!/usr/bin/env bash
# Standard public hosted runners only. No product keys, uploads or credentials.
set -euo pipefail
api=$1
case "$api" in
  29|30|31|32|33|34) target=default ;;
  35|36) target=google_apis ;;
  *) exit 2 ;;
esac
export PATH="$ANDROID_HOME/emulator:$ANDROID_HOME/platform-tools:$ANDROID_HOME/cmdline-tools/latest/bin:$PATH"
image="system-images;android-$api;$target;x86_64"
test -e /dev/kvm
if ! test -w /dev/kvm; then
  sudo setfacl -m "u:$(id -un):rw" /dev/kvm
fi
sdkmanager --install "platform-tools" "emulator" "$image"
export ANDROID_USER_HOME="$RUNNER_TEMP/android"
export ANDROID_EMULATOR_HOME="$ANDROID_USER_HOME"
export ANDROID_AVD_HOME="$ANDROID_USER_HOME/avd"
mkdir -p "$ANDROID_AVD_HOME"
echo no | avdmanager create avd -d pixel_4 -n lab -k "$image" --force
test -f "$ANDROID_AVD_HOME/lab.ini"
emulator -list-avds | grep -Fx lab
adb start-server
emulator -avd lab -accel on -no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader_indirect >"$RUNNER_TEMP/emulator.log" 2>&1 &
trap 'adb emu kill || tail -40 "$RUNNER_TEMP/emulator.log"' EXIT
build() { ./gradlew --no-daemon assembleInternalDebug assembleInternalDebugAndroidTest; }
build || { sleep 10; build; }
timeout 300 adb wait-for-device
timeout 300 bash -c 'until adb shell getprop sys.boot_completed | grep -q 1; do sleep 3; done'
adb shell 'input keyevent KEYCODE_WAKEUP; wm dismiss-keyguard; settings put global window_animation_scale 0; settings put global transition_animation_scale 0; settings put global animator_duration_scale 0'
adb shell wm size 720x1440
adb shell wm density 320
adb shell wm size
sleep 3
test "$(adb shell getprop ro.build.version.sdk | tr -d '\r')" = "$api"
adb install -r app/build/outputs/apk/internal/debug/*.apk
adb install -r app/build/outputs/apk/androidTest/internal/debug/*.apk
pkg=com.nexvary.smartcleaner.internal
base=com.nexvary.smartcleaner
classes="$base.DeviceTest,$base.Integrity157Test"
if [[ $api =~ ^(29|31|35|36)$ ]];then
  classes+=",$base.Large157Test,$base.AcceptanceTest,$base.Control157Test,$base.JourneyTest,$base.MatrixTest#measure,$base.ScreenTest#routes,$base.Inventory157Test,$base.StorageGrantTest"
fi
adb shell am instrument -w -r -e class "$classes" "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tee "$RUNNER_TEMP/test-log"
grep -Fq 'OK (' "$RUNNER_TEMP/test-log"
adb exec-out run-as "$pkg" cat files/operations.tsv
if [[ $api =~ ^(29|31|35|36)$ ]];then
  adb exec-out run-as "$pkg" cat files/inventory157.tsv
  adb exec-out run-as "$pkg" cat files/controls157.tsv
  adb shell am instrument -w -r -e class "$base.AcceptanceTest#settingsFileRoundTrip" "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tee "$RUNNER_TEMP/repeat"
  grep -Fq "OK (1 test)" "$RUNNER_TEMP/repeat"
  adb shell am instrument -w -r -e class "$base.Dynamic157Test,$base.Outputs157Test" "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tee "$RUNNER_TEMP/outputs"
  grep -Fq "OK (8 tests)" "$RUNNER_TEMP/outputs"
  adb shell am instrument -w -r -e class "$base.GuardTest,$base.MatrixTest#deleteConfirmation,$base.ExtendedTest,$base.RotationTest,$base.ScreenTest#imageDestination,$base.ScreenTest#screens" "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tee "$RUNNER_TEMP/guards"
  grep -Fq 'OK (13 tests)' "$RUNNER_TEMP/guards"
  adb shell settings put system font_scale 2.0
  sleep 4
  adb shell am instrument -w -r -e class "$base.ZoomTest" "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tee "$RUNNER_TEMP/zoom"
  grep -Fq 'INSTRUMENTATION_STATUS_CODE: 0' "$RUNNER_TEMP/zoom"
  adb shell settings put system font_scale 1.0
  adb shell am force-stop "$pkg"
  adb shell am start -W -n "$pkg/$base.LockActivity"
  adb shell input keyevent HOME
  sleep 2
  adb shell am start -W -n "$pkg/$base.LockActivity"
  adb shell dumpsys meminfo "$pkg" | grep TOTAL
  adb shell dumpsys gfxinfo "$pkg" | grep -Ei 'frames rendered|janky frames'
fi
