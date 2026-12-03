---
name: device-check
description: Use for every ShowScout PR before offering it for merge, and for releases: check the app on the owner's connected phone.
---

# Check on the phone (every PR)
`ADB=~/Android/Sdk/platform-tools/adb` · package `com.alvarorevilla.showscout`
1. `$ADB devices`: if "unauthorized", ask the owner to accept the USB debugging dialog.
2. Keep the screen on for the whole check, then stop it:
   `( while true; do $ADB shell input keyevent KEYCODE_WAKEUP; sleep 300; done ) & KEEP=$!` … `kill $KEEP`
3. Save before changing anything, restore these exact values at the end:
   `cmd uimode night` · `settings get system font_scale` · `settings get system accelerometer_rotation` ·
   `settings get system user_rotation` · `settings get global airplane_mode_on` · `settings get global always_finish_activities`
4. `./gradlew installDebug`; if the PR has E2E tests, `./gradlew connectedDebugAndroidTest`.
5. Open as the launcher does: `$ADB shell am start -W --splashscreen-show-icon -n com.alvarorevilla.showscout/.MainActivity`
6. Screenshot each case to the scratchpad and look at it (`$ADB exec-out screencap -p > <file>.png`):
   - Always: light · dark (`cmd uimode night yes`) · font 200 % (`settings put system font_scale 2.0`) ·
     landscape (`settings put system accelerometer_rotation 0` + `user_rotation 1`)
   - What the PR touches: offline (`cmd connectivity airplane-mode enable`),
     process death (`settings put global always_finish_activities 1`), the screens and flows it changes
7. Crashes: `$ADB logcat -d | grep -E "FATAL|AndroidRuntime"` must be empty.
8. Restore the saved settings (step 3) and stop the loop; write the result in the PR.
9. Releases: also the full checklist in `docs/conventions/testing.md` ("Verification on a physical device").
