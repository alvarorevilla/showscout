#!/usr/bin/env sh
# Keeps the phone screen on during a device check: a wake key event every 5 minutes.
# KEYCODE_WAKEUP only turns the screen on; it never taps inside the app.
# Usage: keep-awake.sh start|stop   (the pid survives across separate shell calls)
set -e
ADB="${ADB:-$HOME/Android/Sdk/platform-tools/adb}"
PID_FILE="${TMPDIR:-/tmp}/showscout-keep-awake.pid"
INTERVAL_SECONDS=300

case "$1" in
  start)
    # A second start would leave the first loop running with no pid file to stop it.
    if [ -f "$PID_FILE" ] && kill -0 "$(cat "$PID_FILE")" 2>/dev/null; then
      echo "keep-awake already running (pid $(cat "$PID_FILE"))"; exit 0
    fi
    nohup sh -c "while true; do '$ADB' shell input keyevent KEYCODE_WAKEUP; sleep $INTERVAL_SECONDS; done" \
      >/dev/null 2>&1 &
    echo $! > "$PID_FILE"
    echo "keep-awake started (pid $(cat "$PID_FILE"))" ;;
  stop)
    [ -f "$PID_FILE" ] && kill "$(cat "$PID_FILE")" 2>/dev/null || true
    rm -f "$PID_FILE"
    echo "keep-awake stopped" ;;
  *) echo "usage: $0 start|stop"; exit 1 ;;
esac
