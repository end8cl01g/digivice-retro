#!/usr/bin/env bash
# 由 .github/workflows/ci.yml 的 e2e job 呼叫。
# 注意：android-emulator-runner 會逐行執行 script，變數不會跨行保留，
# 所以整個流程必須放在同一個 script 檔內。
set -u
set -x

APP_ID="com.digivice.retro"
OUT="maestro-out"
mkdir -p "$OUT"

adb install -r app-debug.apk || exit 1
# 冷開機時 Launcher 有時會 ANR，個 dialog 會蓋住 accessibility tree
adb shell settings put global hide_error_dialogs 1
adb shell input keyevent 4 || true
adb shell am force-stop com.android.launcher3 || true
adb shell settings put global window_animation_scale 0
adb shell settings put global transition_animation_scale 0
adb shell settings put global animator_duration_scale 0
adb shell am force-stop "$APP_ID" || true
adb shell am start -W -n "$APP_ID/.MainActivity" || true
adb exec-out screencap -p > "$OUT/boot.png" || true
~/.maestro/bin/maestro hierarchy > "$OUT/hierarchy.txt" 2>&1 || true

TAGS="--include-tags=smoke"
if [ "${EVENT_NAME:-}" = "schedule" ]; then
  TAGS="--include-tags=regression"
fi
if [ -n "${MAESTRO_TAGS:-}" ]; then
  TAGS="$MAESTRO_TAGS"
fi

set +e
~/.maestro/bin/maestro test .maestro/flows $TAGS \
  --format junit --output "$OUT/report.xml" \
  --test-output-dir "$OUT/screens"
STATUS=$?
adb logcat -d > "$OUT/logcat.txt" || true
exit $STATUS
