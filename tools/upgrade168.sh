#!/usr/bin/env bash
# Rebuild public source revisions with one disposable runner debug identity.
set -euo pipefail
[[ ${GITHUB_ACTIONS:-} == true && ${RUNNER_ENVIRONMENT:-} == github-hosted ]]
export PATH="$ANDROID_HOME/emulator:$ANDROID_HOME/platform-tools:$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/build-tools/35.0.0:$PATH"
work=$(mktemp -d "$RUNNER_TEMP/upgrade168.XXXXXX")
export ANDROID_USER_HOME="$work/android" ANDROID_EMULATOR_HOME="$work/android" ANDROID_AVD_HOME="$work/android/avd"
mkdir -p "$ANDROID_AVD_HOME"
test -e /dev/kvm
if ! test -w /dev/kvm; then sudo setfacl -m "u:$(id -un):rw" /dev/kvm; fi
image="system-images;android-29;default;x86_64"
sdkmanager --install platform-tools emulator "$image"
pkg=com.nexvary.smartcleaner.internal
base=com.nexvary.smartcleaner
declare -A refs=(
  [155]=4d58b3a99fe263064b58a41778559e90efaa5903
  [156]=4796b64d731222507148276fa2f866d7e56b83ea
  [157]=ad222d3adca8a7ee6ed2c2e21b0f7d7b8fc36260
  [158]=0be91282ce11b3063cf0da0b7c461b1a0f9e0512
  [159]=177883f5fd2262dbb3f8579aa1852ac6c4802658
)
bash tools/ci-build157.sh assembleInternalDebug assembleInternalDebugAndroidTest
cp app/build/outputs/apk/internal/debug/*.apk "$work/168.apk"
cp app/build/outputs/apk/androidTest/internal/debug/*.apk "$work/test168.apk"
certificate() { apksigner verify --print-certs "$1" | grep '^Signer #1 certificate SHA-256 digest:'; }
expected=$(certificate "$work/168.apk")
echo "Runner debug only $expected"
test "$(certificate "$work/test168.apk")" = "$expected"
for version in 155 156 157 158 159; do
  dir="$work/$version"
  mkdir "$dir"
  git archive "${refs[$version]}" | tar -x -C "$dir"
  # Compile the identical test against each target's own runner and classpath.
  # Never change src/main or the build configuration of a historical app.
  testroot=app/src/androidTest
  harness=java/com/nexvary/smartcleaner/Upgrade159Test.java
  mv "$dir/$testroot" "$dir/original-tests"
  mkdir -p "$dir/$testroot/java/com/nexvary/smartcleaner" "$dir/$testroot/assets"
  cp "$testroot/$harness" "$dir/$testroot/$harness"
  cp "$testroot"/assets/{1.pdf,2.pdf,test.png,sample.docx} "$dir/$testroot/assets/"
  bash tools/ci-build157.sh -p "$dir" :app:assembleInternalDebug :app:assembleInternalDebugAndroidTest
  cp "$dir"/app/build/outputs/apk/androidTest/internal/debug/*.apk "$work/test$version.apk"
  test "$(certificate "$work/test$version.apk")" = "$expected"
  cp "$dir"/app/build/outputs/apk/internal/debug/*.apk "$work/$version.apk"
  test "$(certificate "$work/$version.apk")" = "$expected"
done
cd "$work"
sha256sum ./*.apk
export ANDROID_SERIAL=emulator-5554
adb start-server
boot() {
  timeout 180 adb wait-for-device
  timeout 180 bash -c 'until adb shell getprop sys.boot_completed | grep -q 1; do sleep 2; done'
  test "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" = 1
  test "$(adb emu avd name | head -1 | tr -d '\r')" = upgrade168
  adb shell 'input keyevent KEYCODE_WAKEUP; wm dismiss-keyguard'
  sleep 3
}
check() {
  local result="$work/$route-$version-$1.log"
  timeout 180 adb shell am instrument -w -r -e upgrade yes -e labPin "$labPin" -e class "$base.Upgrade159Test#$1" "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tee "$result"
  grep -q '^OK (1 test)' "$result"
  grep -q '^INSTRUMENTATION_STATUS_CODE: 0' "$result"
  adb exec-out run-as "$pkg" cat cache/upgrade159.sha256 > "$result.hashes"
  test "$(wc -l < "$result.hashes")" = 100
  if [[ $1 == seed ]]; then cp "$result.hashes" "$work/$route.seed"; fi
  cmp "$work/$route.seed" "$result.hashes"
  echo "UPGRADE168 $route $version $1 100 $(sha256sum "$result.hashes" | cut -d' ' -f1)"
}
identity() {
  adb shell dumpsys package "$pkg" > package.txt
  grep -q "versionCode=$version " package.txt
  grep -E '^ +userId=|^ +firstInstallTime=' package.txt > current.txt
  grep -q 'userId=' current.txt
  grep -q 'firstInstallTime=' current.txt
  if [[ $1 == seed ]]; then cp current.txt before.txt; fi
  cmp before.txt current.txt
}
start_vm() {
  # Hosted runners may reset the device ACL after the last VM exits.
  sudo setfacl -m "u:$(id -un):rw" /dev/kvm
  test -w /dev/kvm
  echo "Booting $route"
  emulator -avd upgrade168 -port 5554 -accel on -no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader_indirect >"$route.log" 2>&1 &
  pid=$!
  trap 'adb emu kill || tail -25 "$route.log"; wait "$pid" || true' EXIT
  for attempt in {1..10}; do
    sleep 1
    if ! kill -0 "$pid" 2>/dev/null; then tail -30 "$route.log"; exit 1; fi
  done
  boot
}
stop_vm() {
  adb shell sync
  adb emu kill
  wait "$pid" || true
  trap - EXIT
}
route_test() (
  set -eu
  route=$(IFS=-; echo "$*")
  export ANDROID_AVD_HOME="$work/avd-$route"
  mkdir "$ANDROID_AVD_HOME"
  echo no | avdmanager create avd -n upgrade168 -k "$image"
  start_vm
  adb shell pm list packages > packages
  if grep -q "$pkg" packages; then exit 1; fi
  labPin=$(shuf -i 10000000-99999999 -n1)
  mode=seed
  for version in "$@"; do
    adb install -r "$version.apk"
    adb install -r "test$version.apk"
    identity "$mode"
    check "$mode"
    mode=verify
    if [[ $version == 159 || $version == 168 ]]; then
      before=$(adb shell cat /proc/sys/kernel/random/boot_id)
      # Cold boot from the same synced data disk. Do not restore a snapshot.
      stop_vm
      start_vm
      test "$before" != "$(adb shell cat /proc/sys/kernel/random/boot_id)"
      identity verify
      check afterReboot
    fi
  done
  # Reclaim only the disposable AVD generated in this job's unique directory.
  stop_vm
  [[ "$ANDROID_AVD_HOME" == "$work/avd-$route" && -f "$ANDROID_AVD_HOME/upgrade168.ini" ]]
  avdmanager delete avd -n upgrade168
)
route_test 159 168
route_test 155 156 157 158 159 168
for v in 155 156 157 158; do
  route_test "$v" 159 168
  route_test "$v" 168
done
