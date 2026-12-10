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

echo "=== details (the last lines of this log are the summary) ==="
grep -E "TOTAL|Native Heap|Dalvik Heap" meminfo.txt
grep -A30 -E "FATAL EXCEPTION|Fatal signal|OutOfMemoryError" logcat.txt | head -n 60
grep -n -E "lowmemorykiller|am_kill|Killing .*$PACKAGE" logcat.txt | head -n 10

if [ -s process.txt ]; then
  ALIVE="yes"
else
  ALIVE="no: the process was killed or crashed"
fi
FATALS=$(grep -c -E "FATAL EXCEPTION|Fatal signal|OutOfMemoryError" logcat.txt)
HEARTBEAT=$(head -c 400 state.txt 2>/dev/null)
CRASH=$(head -c 400 crash.txt 2>/dev/null)

# Everything below is short on purpose: the runner keeps only the tail of a long log, so the
# one-line evidence has to be the last thing printed.
echo "SUMMARY alive=$ALIVE fatals=$FATALS"
echo "SUMMARY heartbeat=${HEARTBEAT:-<no heartbeat file>}"
echo "SUMMARY crash=${CRASH:-<no java exception>}"
echo "SUMMARY memory=$(grep TOTAL meminfo.txt | tr -s ' ' | head -n 1)"
echo "=== end of summary ==="
