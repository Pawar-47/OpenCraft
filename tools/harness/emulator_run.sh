#!/usr/bin/env bash
# Launches the debug APK on the emulator that android-emulator-runner booted and collects the
# evidence a crash leaves behind. Everything that explains a crash is printed at the end: the
# report tails are the last thing in the log, because the runner truncates a long log from the
# top and the beginning used to be what got cut.
set +e

APK=app/build/outputs/apk/debug/app-debug.apk
PACKAGE=dev.opencraft

echo "installing $APK"
adb install -r "$APK"
adb logcat -c
adb shell am start -n "$PACKAGE/.GameActivity"

echo "playing for 45 s"
sleep 45

echo "=== collecting ==="
adb shell ps -A | grep "$PACKAGE" > process.txt
adb shell run-as "$PACKAGE" cat files/state.txt > state.txt
adb shell run-as "$PACKAGE" cat files/crash.txt > crash.txt
adb shell dumpsys meminfo "$PACKAGE" > meminfo.txt
adb logcat -d -v brief > logcat.txt
adb shell screencap -p /sdcard/shot.png
adb pull /sdcard/shot.png screenshot.png

echo "=== summary (read this first) ==="
if [ -s process.txt ]; then
  echo "the app process is alive after 45 s"
else
  echo "THE APP PROCESS IS GONE: it was killed or crashed"
fi
echo "--- frame heartbeat, files/state.txt ---"
cat state.txt 2>/dev/null || echo "no heartbeat file"
echo "--- crash report, files/crash.txt ---"
if [ -s crash.txt ]; then cat crash.txt; else echo "no java exception was recorded"; fi
echo "--- memory, in kilobytes ---"
grep -E "TOTAL|Native Heap|Dalvik Heap" meminfo.txt
echo "--- java exceptions and native aborts in logcat ---"
grep -n -E "FATAL EXCEPTION|Fatal signal|OutOfMemoryError|Process $PACKAGE .*died|ANR in" logcat.txt | head -n 20
echo "--- the exception block, if there is one ---"
grep -A30 -E "FATAL EXCEPTION|Fatal signal|OutOfMemoryError" logcat.txt | head -n 60
echo "--- low memory kills ---"
grep -n -E "lowmemorykiller|am_kill|Killing .*$PACKAGE" logcat.txt | head -n 10
echo "--- the app's own log lines ---"
grep -n "$PACKAGE" logcat.txt | tail -n 40
echo "=== end of summary ==="
