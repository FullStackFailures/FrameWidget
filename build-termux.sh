#!/data/data/com.termux/files/usr/bin/bash
set -euo pipefail

if [ -z "${ANDROID_HOME:-}" ]; then export ANDROID_HOME="$HOME/android-sdk"; fi
export ANDROID_SDK_ROOT="$ANDROID_HOME"

command -v gradle >/dev/null 2>&1 || { echo "Gradle is missing. Run: pkg install gradle -y" >&2; exit 1; }
[ -d "$ANDROID_HOME/platforms/android-34" ] || { echo "Android SDK platform 34 is missing in $ANDROID_HOME." >&2; exit 1; }

OUT="$HOME/storage/shared/Download"
if gradle --no-daemon --stacktrace assembleRelease; then
  APK="$PWD/app/build/outputs/apk/release/app-release.apk"
else
  echo "Release build failed (often low memory while shrinking). Building the standard APK instead..." >&2
  gradle --no-daemon --stacktrace assembleDebug
  APK="$PWD/app/build/outputs/apk/debug/app-debug.apk"
fi
printf '\nAPK created at: %s\n' "$APK"
if [ -d "$OUT" ]; then cp "$APK" "$OUT/FrameWidget_v6.0.0.apk" && echo "Copied to Downloads: FrameWidget_v6.0.0.apk"; fi
