#!/usr/bin/env sh
# Saves the device settings a check may change, and restores them exactly afterwards.
# Usage: device-settings.sh save|restore|show
set -e
ADB="${ADB:-$HOME/Android/Sdk/platform-tools/adb}"
STATE_FILE="${TMPDIR:-/tmp}/showscout-device-settings"

value() { "$ADB" shell "$@" | tr -d '\r'; }

show() {
  echo "night=$(value cmd uimode night | awk '{print $3}')"
  echo "font_scale=$(value settings get system font_scale)"
  echo "accelerometer_rotation=$(value settings get system accelerometer_rotation)"
  echo "user_rotation=$(value settings get system user_rotation)"
  echo "airplane=$(value settings get global airplane_mode_on)"
  echo "always_finish_activities=$(value settings get global always_finish_activities)"
}

# Writes a setting back; an unset key ("null") is deleted instead of being set to "null".
put() {
  if [ "$3" = "null" ]; then "$ADB" shell settings delete "$1" "$2" >/dev/null
  else "$ADB" shell settings put "$1" "$2" "$3"; fi
}

# No device means empty values: saving them would make a later restore write blanks to the phone.
require_device() {
  if [ "$("$ADB" get-state 2>/dev/null)" != "device" ]; then
    echo "no device connected (check: $ADB devices)"; exit 1
  fi
}

case "$1" in
  save) require_device; show > "$STATE_FILE"; echo "saved:"; cat "$STATE_FILE" ;;
  show) show ;;
  restore)
    # Without a saved file there is nothing to restore to: never write empty values to the phone.
    if [ ! -f "$STATE_FILE" ]; then echo "nothing saved: run save first"; exit 1; fi
    require_device
    . "$STATE_FILE"
    "$ADB" shell cmd uimode night "$night" >/dev/null
    put system font_scale "$font_scale"
    put system user_rotation "$user_rotation"
    put system accelerometer_rotation "$accelerometer_rotation"
    # A rotation still animating can write its own user_rotation over ours: let it settle, re-apply.
    sleep 2
    put system user_rotation "$user_rotation"
    put global always_finish_activities "$always_finish_activities"
    # Airplane mode must switch the radios, not just the setting.
    if [ "$airplane" = "1" ]; then "$ADB" shell cmd connectivity airplane-mode enable
    else "$ADB" shell cmd connectivity airplane-mode disable; fi
    show > "$STATE_FILE.after"
    if diff -q "$STATE_FILE" "$STATE_FILE.after" >/dev/null; then echo "restored: identical to saved"
    else echo "RESTORE MISMATCH:"; diff "$STATE_FILE" "$STATE_FILE.after"; exit 1; fi ;;
  *) echo "usage: $0 save|restore|show"; exit 1 ;;
esac
