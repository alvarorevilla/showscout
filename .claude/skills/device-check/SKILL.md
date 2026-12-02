---
name: device-check
description: Use to install and test ShowScout on the owner's connected phone.
---

# Check on the phone
`ADB=~/Android/Sdk/platform-tools/adb` · package `com.alvarorevilla.showscout`
1. `$ADB devices`: if "unauthorized", ask the owner to accept the USB debugging dialog.
2. Install: `./gradlew installDebug`. E2E: `./gradlew connectedDebugAndroidTest`.
3. Open as the launcher does: `$ADB shell am start -W --splashscreen-show-icon -n com.alvarorevilla.showscout/.MainActivity`
4. Screenshot to the scratchpad and look at it: `$ADB exec-out screencap -p > <scratchpad>/<name>.png`
5. Variations (always restore afterwards):
   - Dark: `$ADB shell cmd uimode night yes` / `no`
   - Font 200 %: `$ADB shell settings put system font_scale 2.0` / `1.0`
   - Offline: `$ADB shell cmd connectivity airplane-mode enable` / `disable`
   - Process death: `$ADB shell settings put global always_finish_activities 1` / `0`
6. Crashes: `$ADB logcat -d | grep -E "FATAL|AndroidRuntime"` must be empty.
7. Before a release, run the full checklist in `docs/conventions/testing.md` ("Verification on a physical device").
