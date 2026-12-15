# Frame Widget 6.0.0

Photo widgets for your home screen: pick albums, choose a frame, set how often the photo changes.

## Build the APK

**Termux:** `bash build-termux.sh` (needs `pkg install gradle openjdk-17 aapt2` and Android SDK platform 34).
The APK is copied to your Downloads folder as `FrameWidget_v6.0.0.apk`.

**GitHub:** upload this folder to a repo, open Actions > Build APK > Run workflow, download the APK.

## Using the app
1. Install the APK, long-press the home screen, Widgets > Frame Widget.
2. Choose albums on the device and/or add photos from Google Photos, pick a frame and a shuffle speed.
3. Tap a widget any time to jump to the next photo. Open the app to edit any widget.

## Notes
- Set the app's battery usage to Unrestricted so Android doesn't pause shuffling.
- Release and debug builds use the same key (`app/frame.keystore`), so updates install over older versions.
  For Google Play, create your own private key and update `signingConfigs` in `app/build.gradle.kts`.
- Branding files (SVG/PNG logo, 512px Play Store icon) are in `branding/`.
