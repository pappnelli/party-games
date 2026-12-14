#!/usr/bin/env bash
# Installs an APK on the device that adb sees and runs the end to end flows on it: bash .maestro/run.sh <apk>
set -euo pipefail

apk=${1:?the APK to test}
adb install -r "$apk"

# One line for GitHub, which shows it on the run's page.
report() {
  printf '::error title=%s::%s\n' "$1" "$(sed 's/%/%25/g' | awk '{printf "%s%%0A", $0}')"
}

for flow in full-game host; do
  adb logcat -c
  if ! maestro test ".maestro/$flow.yaml" 2>&1 | tee "maestro-$flow.log"; then
    tail -n 30 "maestro-$flow.log" | report "Maestro $flow"
    adb logcat -d | grep -E -A12 "FATAL EXCEPTION|AndroidRuntime" | head -n 40 | report "Crash in $flow"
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
