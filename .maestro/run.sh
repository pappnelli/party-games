#!/usr/bin/env bash
# Installs an APK on the device that adb sees and runs the end to end flows on it: bash .maestro/run.sh <apk>
set -euo pipefail

apk=${1:?the APK to test}
adb install -r "$apk"

# A slow build server's emulator often says that its own system UI is not responding, right over the app.
# Only there: somebody's own device keeps its settings.
if [ -n "${CI:-}" ]; then
  adb shell settings put global hide_error_dialogs 1
  # Without a graphics card the endless lights of the app can stall it. With animations off it draws still.
  adb shell settings put global animator_duration_scale 0
fi

# One line for GitHub, which shows it on the run's page.
report() {
  printf '::error title=%s::%s\n' "$1" "$(sed 's/%/%25/g' | awk '{printf "%s%%0A", $0}')"
}

run() {
  adb logcat -c
  maestro test ".maestro/$1.yaml" 2>&1 | tee "maestro-$1.log"
}

for flow in full-game host; do
  # On a build server a freshly started app is now and then not seen for a whole minute, so one more try.
  # It is still said aloud: a flow that often needs it has something wrong with it.
  if ! run "$flow" && { echo "::warning title=Maestro::$flow failed once and was run again"; ! run "$flow"; }; then
    tail -n 30 "maestro-$flow.log" | report "Maestro $flow"
    # What is on the screen, which window has it, and whether anything crashed or hung.
    {
      adb shell dumpsys window | grep -E "mCurrentFocus|mFocusedApp" || true
      adb shell uiautomator dump /sdcard/ui.xml > /dev/null || true
      adb shell cat /sdcard/ui.xml | grep -oE '(text|content-desc)="[^"]+"' | head -n 40 || true
    } | report "Screen after $flow"
    adb logcat -d | grep -E -A25 "FATAL EXCEPTION|ANR in |Fatal signal" | head -n 60 | report "Crash in $flow"
    exit 1
  fi
done

# The phone is still hosting: somebody without the app opens its page in a browser.
adb forward tcp:18080 tcp:8080
for page in "/" "/tv?room=ABCD"; do
  if ! curl -fsS --retry 5 --retry-delay 2 "http://localhost:18080$page" | grep -i "<html" > /dev/null; then
    echo "The hosting phone does not serve $page" | report "Browser client"
    exit 1
  fi
done

# Every game the phone can host has to start in this build.
if ! node .maestro/all-games.js ws://localhost:18080/ws > all-games.log 2>&1; then
  report "All games" < all-games.log
  exit 1
fi
cat all-games.log
