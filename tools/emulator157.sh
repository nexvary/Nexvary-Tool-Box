#!/usr/bin/env bash
# Standard public hosted runners only. No product keys, uploads or credentials.
set -euo pipefail
api=$1
python3 tools/qualify159.py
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
echo no | avdmanager create avd -n lab -k "$image" --force
test -f "$ANDROID_AVD_HOME/lab.ini"
emulator -list-avds | grep -Fx lab
adb start-server
emulator -avd lab -accel on -no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader_indirect >"$RUNNER_TEMP/emulator.log" 2>&1 &
trap 'adb emu kill || tail -40 "$RUNNER_TEMP/emulator.log"' EXIT
bash tools/ci-build157.sh assembleInternalDebug assembleInternalDebugAndroidTest
timeout 300 adb wait-for-device
timeout 300 bash -c 'until adb shell getprop sys.boot_completed | grep -q 1; do sleep 3; done'
adb shell 'input keyevent KEYCODE_WAKEUP; wm dismiss-keyguard; settings put global window_animation_scale 0; settings put global transition_animation_scale 0; settings put global animator_duration_scale 0'
adb shell settings put system screen_off_timeout 2147483647
adb shell wm size 720x1440
adb shell wm density 320
adb shell wm size
sleep 3
test "$(adb shell getprop ro.build.version.sdk | tr -d '\r')" = "$api"
adb install -r app/build/outputs/apk/internal/debug/*.apk
adb install -r app/build/outputs/apk/androidTest/internal/debug/*.apk
pkg=com.nexvary.smartcleaner.internal
base=com.nexvary.smartcleaner
if [[ ${2:-} == 2h ]];then
  timeout 7800 adb shell am instrument -w -r -e soak158 2h -e class "$base.Duration158Test" "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tee "$RUNNER_TEMP/soak"
  grep -Eq '^OK \(1 test\)' "$RUNNER_TEMP/soak"
  grep -q '^INSTRUMENTATION_STATUS_CODE: 0' "$RUNNER_TEMP/soak"
  adb exec-out run-as "$pkg" cat files/duration158.tsv
  exit 0
fi
failures=0
: > "$RUNNER_TEMP/verified159"
# Exercise each independent group even if an earlier one failed. The job fails on
# any assertion, crash, timeout, skipped test or missing result.
exercise() {
  local key=$1 count=$2 classes=$3 result="$RUNNER_TEMP/$1"
  echo "Group $key API $api"
  adb shell input keyevent KEYCODE_WAKEUP
  adb shell wm dismiss-keyguard
  if ! timeout 270 adb shell am instrument -w -r -e labGroup "$key" -e class "$classes" "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tee "$result" ||
      ! grep -Eq "^OK \($count tests?\)" "$result" ||
      [[ $(grep -c '^INSTRUMENTATION_STATUS_CODE: 0' "$result") -ne $count ]]; then
    echo "::error::Failed $key on API $api"
    failures=$((failures+1))
    adb shell dumpsys window | grep mCurrentFocus || echo 'No window focus'
    adb shell am force-stop "$pkg"
  else
    echo "$key" >> "$RUNNER_TEMP/verified159"
  fi
}
if [[ $api == 30 ]];then
  exercise guide160 2 "$base.Guide160Test"
  mkdir -p "$RUNNER_TEMP/visual160"
  for locale in ar en; do
    for mode in 0 1 2 3; do
      screens=(top links files)
      if [[ $mode == 1 || $mode == 2 ]]; then screens+=(dashboard); fi
      for screen in "${screens[@]}"; do
        name="contacts160-$locale$mode$screen.png"
        adb exec-out run-as "$pkg" cat "files/$name" > "$RUNNER_TEMP/visual160/$name"
        test -s "$RUNNER_TEMP/visual160/$name"
      done
    done
  done
fi
exercise outside159 2 "$base.External159Test"
exercise engines 15 "$base.DeviceTest,$base.Integrity157Test"
exercise scan160 3 "$base.ScanIdentity160Test"
exercise index161 4 "$base.MediaIndex161Test"
exercise cleanup161 3 "$base.CleanupFlow161Test"
exercise similar161 2 "$base.SimilarImages161DeviceTest"
exercise folder163 1 "$base.Folder163Test"
exercise batch164 1 "$base.Batch164Test"
exercise pages165 2 "$base.Pages165Test"
exercise reminder168 1 "$base.BankReminder168Test"
exercise portable168 1 "$base.Portable168Test"
adb exec-out run-as "$pkg" cat files/operations.tsv
if [[ $api =~ ^(29|31|35|36)$ ]];then
  exercise storage159 1 "$base.StorageFault159Test#publishRetry"
  # Separate instrumentation and a fresh CI AVD. No physical device can enter this branch.
  if [[ $api == 35 || $api == 36 ]];then
    test "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" = 1
    test "$(adb emu avd name | head -1 | tr -d '\r')" = lab
    interrupted="$RUNNER_TEMP/interrupt159"
    timeout 105 adb shell am instrument -w -r -e interrupt159 yes -e class "$base.StorageFault159Test#stageInterruption" "$pkg.test/androidx.test.runner.AndroidJUnitRunner" >"$interrupted" &
    writer=$!
    for n in {1..60}; do
      if grep -q 'phase159=interruption_ready' "$interrupted";then break;fi
      if ! kill -0 "$writer" 2>/dev/null;then break;fi
      sleep 1
    done
    if grep -q 'phase159=interruption_ready' "$interrupted" && adb shell run-as "$pkg" ls files/vault | grep -E '^vault-.*[.]part';then
      adb shell am force-stop "$pkg"
      wait "$writer" || true
      sleep 3
      exercise restart159 1 "$base.StorageFault159Test#afterInterruption"
    else
      cat "$interrupted"
      echo "::error::Missing in-flight staging file"
      failures=$((failures+1))
      wait "$writer" || true
    fi
  fi
  exercise actions159 9 "$base.Actions159Test"
  exercise evidence159 15 "$base.Evidence159Test"
  exercise analyzer 1 "$base.Analyzer157Test"
  exercise pdf158 4 "$base.Pdf158Test"
  exercise integrated159 6 "$base.Flow159Test"
  exercise pixels159 4 "$base.Pixels159Test"
  exercise folders159 3 "$base.Folders159Test"
  exercise read159 2 "$base.Read159Test"
  exercise audio159 3 "$base.Audio159Test"
  exercise cards158 4 "$base.Journeys158Test"
  exercise metadata158 1 "$base.Exif158Test"
  exercise editors158 9 "$base.Editor158Test"
  if [[ $api == 35 || $api == 36 ]]; then exercise batch158 1 "$base.Batch158Test"; fi
  exercise rotation 1 "$base.RotationTest"
  exercise journeys 14 "$base.AcceptanceTest,$base.Control157Test,$base.JourneyTest"
  exercise inventory 8 "$base.Large157Test,$base.MatrixTest#measure,$base.ScreenTest#routes,$base.Inventory157Test,$base.StorageGrantTest"
  adb exec-out run-as "$pkg" cat files/inventory157.tsv
  adb exec-out run-as "$pkg" cat files/controls157.tsv
  exercise repeat 1 "$base.AcceptanceTest#settingsFileRoundTrip"
  exercise outputs 9 "$base.Dynamic157Test,$base.Outputs157Test,$base.Menu157Test"
  exercise guards 6 "$base.GuardTest,$base.MatrixTest#deleteConfirmation"
  exercise screens 2 "$base.ScreenTest#imageDestination,$base.ScreenTest#screens"
  # Session timeout leaves the process locked. Keep that state out of other test groups.
  exercise extended 4 "$base.ExtendedTest"
  adb shell settings put system font_scale 2.0
  sleep 4
  exercise zoom 1 "$base.ZoomTest"
  adb shell settings put system font_scale 1.0
  adb shell am force-stop "$pkg"
  adb shell am start -W -n "$pkg/$base.LockActivity"
  adb shell input keyevent HOME
  sleep 2
  adb shell am start -W -n "$pkg/$base.LockActivity"
  # Wait for the foreground activity to resume before querying its process.
  for attempt in {1..15}; do
    if adb shell dumpsys window | grep mCurrentFocus | grep -F "$pkg"; then break; fi
    sleep 1
  done
  adb shell dumpsys window | grep mCurrentFocus | grep -F "$pkg"
  adb shell dumpsys meminfo "$pkg" | grep TOTAL
  adb shell dumpsys gfxinfo "$pkg" | grep -Ei 'frames rendered|janky frames'
fi
if [[ $api == 35 || $api == 36 ]];then
  for permission in READ_MEDIA_IMAGES READ_MEDIA_VIDEO READ_MEDIA_AUDIO; do adb shell pm grant "$pkg" "android.permission.$permission"; done
  exercise allcards158 2 "$base.Card158Test"
  # Count paths only in successful groups. A missing tool or unrelated route fails the job.
  python3 - "$RUNNER_TEMP" <<'PY' || failures=$((failures+1))
import re, sys
from pathlib import Path
root = Path(sys.argv[1])
expected = set(re.findall(r'new Tool\("([^"]+)"',Path("app/src/main/java/com/nexvary/smartcleaner/ToolRegistry.java").read_text()))
seen = set()
for group in "actions159 evidence159 analyzer integrated159 pixels159 folders159 read159 audio159 cards158 editors158 journeys guards allcards158".split():
    log = (root/group).read_text()
    if re.search(r"^OK \(\d+ tests?\)",log,re.M):
        seen.update(re.findall(r"^INSTRUMENTATION_STATUS: card_path159=(\w+)",log,re.M))
print("Functional paths",len(seen),"missing",sorted(expected-seen),"extra",sorted(seen-expected))
if len(expected)!=71 or seen!=expected: sys.exit(1)
PY
  exercise interaction159 1 "$base.Interaction159Test"
  exercise rotations158 1 "$base.RepeatRotation158Test"
  adb push tools/profile158.sh /data/local/tmp/profile158.sh
  timeout 600 adb shell sh /data/local/tmp/profile158.sh |tee "$RUNNER_TEMP/launch158"
  test "$(grep -c '^LAUNCH158 ' "$RUNNER_TEMP/launch158")" -eq 160
  grep -q '^APP_EVENTS158 0' "$RUNNER_TEMP/launch158"
  # Separate instrumentation process, on this disposable emulator before PIN enrollment.
  timeout 720 adb shell am instrument -w -r -e soak158 ui159 -e class "$base.Duration158Test" "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tee "$RUNNER_TEMP/ui159"
  grep -q '^OK (1 test)' "$RUNNER_TEMP/ui159"
  awk '/^INSTRUMENTATION_STATUS: sample158=/{sub(/^.*sample158=/,""); elapsed=$1; returns=$2; vaults=$3}
       END {print "ENDURANCE159",elapsed,returns,vaults; if(elapsed<600000 || returns<5 || vaults<1)exit 1}' "$RUNNER_TEMP/ui159"
fi
# The recovery group enrolls a synthetic PIN. Always run it last on the disposable VM.
if [[ $api =~ ^(29|31|35|36)$ ]];then
  exercise recovery159 1 "$base.Recovery159Test"
fi
if [[ $api == 35 || $api == 36 ]]; then
  python3 tools/action_gate159.py "$RUNNER_TEMP" "$api" || failures=$((failures+1))
fi
exit "$failures"
