#!/usr/bin/env bash
# Opens the scenes of the installed sample app one by one and saves a picture of each.
# Usage: scripts/screenshots.sh <output directory>
set -euo pipefail

out=$1
app=dev.supergooey.materialglass
mkdir -p "$out"

settle() { sleep "${SETTLE:-8}"; }

shoot() { adb exec-out screencap -p > "$out/$1.png"; }

open_scene() {
  adb shell am force-stop $app
  adb shell am start -W -n $app/.MainActivity --es scene "$1" > /dev/null
  settle
}

# Taps the middle of what has this text or description.
tap() {
  adb shell uiautomator dump /sdcard/ui.xml > /dev/null
  local at
  at=$(adb shell cat /sdcard/ui.xml | python3 -c '
import re, sys
name = re.escape(sys.argv[1])
node = re.search(r"<node[^>]*(?:text|content-desc)=\"" + name + r"\"[^>]*>", sys.stdin.read())
if not node: sys.exit("not on screen: " + sys.argv[1])
l, t, r, b = map(int, re.search(r"bounds=\"\[(\d+),(\d+)\]\[(\d+),(\d+)\]\"", node[0]).groups())
print((l + r) // 2, (t + b) // 2)' "$1")
  # shellcheck disable=SC2086
  adb shell input tap $at
  settle
}

# A slow emulator says that its launcher stopped, over the pictures.
adb shell settings put global hide_error_dialogs 1
adb logcat -c
for scene in Pinboard Photos MediaPlayer Camera Lineup SplitButton ButtonGroup IconButton FabMenu FloatingToolbar MediaControls RadialMenu; do
  open_scene $scene
  shoot "$scene"
done

open_scene Chat
shoot Chat
tap "More options"
shoot Chat-menu
tap "Dark theme"
shoot Chat-dark
tap "More options"
shoot Chat-dark-menu
tap "Light theme"
tap "Add"
shoot Chat-sheet

if adb logcat -d -s AndroidRuntime:E | grep -A 20 "Process: $app"; then
  echo "the sample app crashed" >&2
  exit 1
fi
