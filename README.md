# Frames Widget

A native Android home-screen photo frame that rotates through selected device albums and photos imported with Google Photos Picker.

Frames Widget is written in Kotlin and provides a resizable home-screen widget with eight image masks, configurable rotation intervals, local album selection and an optional Google Photos import flow.

> **Build status:** Debug APK builds are automated through GitHub Actions. Debug artifacts are intended for testing and sideloading, not Google Play distribution. Production release signing requires a private, persistent keystore.

![Android CI](https://github.com/FullStackFailures/FramesWidget/actions/workflows/build.yml/badge.svg)

---

## Features

- **Eight frame styles:** Rounded, Squircle, Circle, Arch, Polaroid, Flower, Heart and Star.
- **Device albums:** Select image folders indexed by Android MediaStore.
- **Google Photos import:** Select cloud-library photos with Google's Picker API. Selected images are copied to app-private storage; the app does not modify originals in Google Photos.
- **Configurable rotation:** Choose an interval in seconds, minutes or hours, from 3 seconds to 7 days.
- **Tap to skip:** Tap the widget to advance to another photo.
- **Resizable widget:** Images are rendered to the widget's dimensions without stretching the source image.
- **Boot recovery:** If a widget remains installed, the update service attempts to resume after device restart.
- **Private local storage:** Imported images and preferences stay inside the app's private data directory.
- **Android 14+ photo access:** Supports full image access and user-selected photo access.

## Getting started

1. Install the APK from a successful GitHub Actions run.
2. Add **Frames Widget** from your launcher's widget picker.
3. Open the app and grant access to all photos or selected photos.
4. Select one or more device albums. Google Photos import is optional.
5. Choose a frame style and rotation interval, then press **APPLY / START**.
6. Tap the widget to skip to the next image.

When no accessible image is available, the widget shows a built-in placeholder instead of a blank surface.

## Requirements

| Component | Version |
|---|---|
| Android minimum | Android 8.0 (API 26) |
| Compile SDK | Android 16 / API 36 |
| Target SDK | Android 16 / API 36 |
| JDK | 17 |
| Gradle | 8.13 |
| Android Gradle Plugin | 8.11.1 |
| Kotlin Gradle Plugin | 2.2.21 |

The Android application ID remains **app.framewidget** to preserve the package identity. The repository is named **FramesWidget**, and the visible app/launcher name is **Frames Widget**.

## Build locally

Install JDK 17, Android SDK Platform 36 and Build Tools 36.0.0. Configure ANDROID_HOME or ANDROID_SDK_ROOT and accept the Android SDK licences.

Run these commands from the repository root:

~~~bash
gradle --version
gradle --no-daemon lintDebug testDebugUnitTest assembleDebug
~~~

The debug APK is written to:

~~~text
app/build/outputs/apk/debug/app-debug.apk
~~~

The project uses Android Gradle Plugin 8.11.1, Kotlin Gradle Plugin 2.2.21 and Gradle 8.13. Use these versions to reproduce the CI build. The JVM unit tests cover interval bounds, frame-name validity and safe fallback behavior.

## Continuous integration and APK artifacts

The Android CI workflow runs on pushes to main, pull requests and manual dispatch. It:

1. Installs JDK 17 and Android SDK API 36.
2. Runs Android lint.
3. Runs the unit-test task.
4. Assembles the debug APK.
5. Generates a SHA-256 checksum.
6. Uploads the APK and checksum as a 30-day Actions artifact.

To download a build:

1. Open the repository's **Actions** tab.
2. Select **Android CI and APK**.
3. Open a successful workflow run.
4. Download **FramesWidget-v1.1.0-debug**.

The artifact contains FramesWidget-v1.1.0-debug.apk and SHA256SUMS.txt. Verify the artifact before installing or sharing it.

## Signing and distribution

**Never commit signing keys, passwords or OAuth secrets.** A legacy keystore was present in the public repository and its credentials were hard-coded in the Gradle configuration. It has been removed from the current source tree and must be treated as compromised. Removing the file from the latest commit does not erase historical Git objects.

The CI debug APK uses the runner's generated Android debug certificate. Hosted runners are ephemeral, so the debug certificate is not a stable upgrade key and must not be used for production distribution.

For release distribution, generate a new private keystore and store it outside the repository:

~~~bash
keytool -genkeypair -v \
  -keystore frames-widget-release.jks \
  -alias frameswidget \
  -keyalg RSA \
  -keysize 4096 \
  -validity 10000
~~~

Configure these environment variables for the release build:

| Variable | Description |
|---|---|
| FRAMES_WIDGET_KEYSTORE | Absolute path to the private keystore |
| FRAMES_WIDGET_STORE_PASSWORD | Keystore password |
| FRAMES_WIDGET_KEY_ALIAS | Release key alias |
| FRAMES_WIDGET_KEY_PASSWORD | Private-key password |

Then run:

~~~bash
gradle --no-daemon assembleRelease
~~~

Gradle only configures release signing when all four values are supplied. Keep the keystore and passwords in a secure password manager or CI secret store.

**Important for existing installations:** The new debug APK is signed with a different certificate from the exposed legacy key. Android will not install it as an in-place update over an app signed with a different certificate. Uninstall the older installation before installing this debug build. Uninstalling removes app-private settings and imported Google Photos copies. Future user upgrades must be signed with the same newly generated, persistent release key.

## Google Photos Picker setup

Google Photos integration is optional. Device albums work without a Google Cloud project.

To enable cloud-photo import:

1. Create or select a project in Google Cloud Console.
2. Enable the **Google Photos Picker API**.
3. Configure the OAuth consent screen. Add your account as a test user while the app is in testing.
4. Create an Android OAuth client for the application ID **app.framewidget**.
5. Register the SHA-1 signing-certificate fingerprint for the exact build you install.
6. Complete Google's OAuth verification requirements before making the integration publicly available.

Inspect the signing fingerprint of a local APK with:

~~~bash
apksigner verify --print-certs app/build/outputs/apk/debug/app-debug.apk
~~~

CI debug certificates can change between runs. Use a stable release certificate for a persistent OAuth client configuration.

Frames Widget requests only the Google Photos Picker scope:

~~~text
https://www.googleapis.com/auth/photospicker.mediaitems.readonly
~~~

The app creates a Picker session, follows the polling configuration returned by Google, downloads selected image bytes, and attempts to delete the session when processing is complete or fails. Videos are skipped.

## Android permissions

| Permission | Purpose |
|---|---|
| READ_MEDIA_IMAGES | Read device images on Android 13+ |
| READ_MEDIA_VISUAL_USER_SELECTED | Support selected-photo access on Android 14+ |
| READ_EXTERNAL_STORAGE (max API 32) | Read device images on Android 8–12 |
| INTERNET | Connect to Google Photos Picker when the optional import is used |
| FOREGROUND_SERVICE and FOREGROUND_SERVICE_SPECIAL_USE | Run user-configured widget updates |
| POST_NOTIFICATIONS | Show the ongoing update notification on Android 13+ |
| RECEIVE_BOOT_COMPLETED | Attempt to resume widget updates after device restart |

Photo access is used to read device images. Imported Google Photos content is copied under the app's private files directory (files/gp) and can be removed from the app. Uninstalling the app deletes this private copy and its preferences.

## Architecture

| Component | Responsibility |
|---|---|
| MainActivity | Album selection, permissions, frame and interval configuration |
| PhotoWidgetProvider | App Widget lifecycle and tap-to-skip events |
| Engine | MediaStore lookup, image decoding and RemoteViews updates |
| Frames | Bitmap masks and frame-shape rendering |
| ShuffleService | Scheduled updates on a dedicated HandlerThread |
| BootReceiver | Attempts to resume updates after device restart |
| Prefs | Persists selected album IDs, interval and frame style |
| GPhotos | OAuth authorization, Picker sessions, polling and photo downloads |

## Repository layout

~~~text
FramesWidget/
├── .github/workflows/build.yml
├── app/
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/app/framewidget/
│       │   ├── BootReceiver.kt
│       │   ├── Engine.kt
│       │   ├── Frames.kt
│       │   ├── GPhotos.kt
│       │   ├── MainActivity.kt
│       │   ├── PhotoWidgetProvider.kt
│       │   ├── Prefs.kt
│       │   └── ShuffleService.kt
│       └── res/
├── build.gradle.kts
├── gradle.properties
└── settings.gradle.kts
~~~

## Known limitations

- The widget displays still images. Google Photos videos are not imported.
- Device albums are discovered through MediaStore; cloud-only media must be selected through Google Photos Picker.
- Background refresh reliability depends on Android and OEM battery-management settings. Some devices may require unrestricted battery usage.
- Google Photos Picker access is subject to Google's OAuth verification and API policies.
- The repository does not contain a production release signing key.
- No license file is currently present. All rights remain with their respective copyright holders until a license is added.

## Contributing

1. Create a branch from main.
2. Keep the application ID **app.framewidget** stable unless intentionally creating a separate Android application.
3. Run lint and build tasks locally.
4. Open a pull request with device and Android-version details for behavior changes.

## Security

Do not commit keystores, credentials, access tokens or private user data. Report suspected vulnerabilities privately to the repository maintainer rather than posting sensitive details in a public issue.
