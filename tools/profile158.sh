#!/system/bin/sh
# Disposable emulator only. Collect actual ActivityManager launch state, never infer it from the command.
set -eu
pkg=com.nexvary.smartcleaner.internal
entry=$pkg/com.nexvary.smartcleaner.LockActivity
launch(){
    kind=$1
    shift
    reply=$(am start -W "$@" -n "$entry" 2>&1)
    state=$(echo "$reply"|awk '/LaunchState:/ {print $2}')
    total=$(echo "$reply"|awk '/TotalTime:/ {print $2}')
    wait=$(echo "$reply"|awk '/WaitTime:/ {print $2}')
    echo "$reply" |grep -q 'Status: ok' || { echo "START_FAILED $kind $index"; exit 1; }
    echo "LAUNCH158 $kind $index ${state:-UNKNOWN} ${total:-NA} ${wait:-NA}"
}
for index in $(seq 1 30);do
    am force-stop "$pkg"
    launch COLD
    sleep 0.2
    input keyevent KEYCODE_HOME
    sleep 0.25
    launch WARM -f 0x10008000
done
for index in $(seq 1 100);do
    input keyevent KEYCODE_HOME
    sleep 0.35
    launch HOT
    sleep 0.2
    if [ $((index%10)) -eq 0 ];then
        dumpsys meminfo "$pkg"|grep -E 'Native Heap:|Java Heap:|TOTAL PSS:' || echo "Missing memory $index"
    fi
done
dumpsys gfxinfo "$pkg"|grep -Ei 'frames rendered|janky frames|percentile|Number (Missed|High|Slow|Frame)|HISTOGRAM:' || echo 'No frame snapshot'
logcat -b events -d|grep -E 'am_anr|am_crash'|grep -c "$pkg" |sed 's/^/APP_EVENTS158 /'
