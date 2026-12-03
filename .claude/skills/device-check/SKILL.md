---
name: device-check
description: Use for every ShowScout PR before offering it for merge, and for releases: check the app on the owner's connected phone.
---

# Check on the phone (every PR)
`ADB=~/Android/Sdk/platform-tools/adb` · package `com.alvarorevilla.showscout` · scripts in this folder
1. `$ADB devices`: if "unauthorized", ask the owner to accept the USB debugging dialog.
2. Start: `keep-awake.sh start` (wake key every 5 min; the phone sleeps after 10) and `device-settings.sh save`.
3. `./gradlew installDebug`; if the PR touches app, data or presentation code, `./gradlew connectedDebugAndroidTest`.
4. Open as the launcher does: `$ADB shell am start -W --splashscreen-show-icon -n com.alvarorevilla.showscout/.MainActivity`
5. Screenshot each case to the scratchpad and look at it (`$ADB exec-out screencap -p > <file>.png`):
   - Always: light · dark (`cmd uimode night yes`) · font 200 % (`settings put system font_scale 2.0`) ·
     landscape (`settings put system accelerometer_rotation 0` + `user_rotation 1`; capture only once
     `dumpsys window displays` shows `ROTATION_90`, and check the image is wider than tall)
   - What the PR touches: offline (`cmd connectivity airplane-mode enable`),
     process death (`settings put global always_finish_activities 1`), the screens and flows it changes
6. Crashes: clear first (`$ADB logcat -b all -c`); at the end `$ADB logcat -d -b crash` must be empty
   (the crash buffer holds only real crashes; grepping the main log matches other apps' normal exits).
7. End: `device-settings.sh restore` (must say "identical to saved") and `keep-awake.sh stop`.
8. Write the result in the PR, including the restore line.
9. Releases: also the full checklist in `docs/conventions/testing.md` ("Verification on a physical device").
