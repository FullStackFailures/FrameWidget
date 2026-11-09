# Frame Widget — build & setup

## A. Build the APK (easiest: GitHub, no Termux pain)
1. Upload this whole folder to a new GitHub repo (keep .github and app/frame.keystore).
2. Repo > Actions > "Build APK" > Run workflow. Download artifact FrameWidget-apk (app-debug.apk).

## A2. Build in Termux instead
pkg install openjdk-17 gradle aapt2 ; install Android SDK (platform 34, build-tools 34) and set ANDROID_HOME
Uncomment the aapt2 line in gradle.properties, then:  gradle assembleDebug
APK: app/build/outputs/apk/debug/app-debug.apk

## B. Google Photos cloud albums (one-time, free)
console.cloud.google.com > new project >
1. APIs & Services > Library > enable "Google Photos Picker API"
2. OAuth consent screen > External > add your Gmail as Test user
3. Credentials > Create OAuth client ID > Android
   Package name: app.framewidget
   SHA-1: 50:42:EB:93:52:93:E7:78:C2:56:BC:9E:2A:D2:1E:A4:1E:9A:63:4F
(Device albums in the app work without this step.)

## C. Use
Install APK > add "Frame Widget" to home screen > open app > tick albums / pick Google Photos > interval > frame > APPLY.
Battery: App info > Battery > Unrestricted. Photos permission: "Allow all".
