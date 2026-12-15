<div align="center">
  <h1>Frames Widget</h1>
  <p><strong>Make your Android home screen feel personal.</strong></p>
  <p>Turn your favourite photos into a beautiful, rotating home-screen frame.</p>
  <p>
    <a href="https://github.com/FullStackFailures/OurAllProducts/releases/download/FramesWidget_v1.1.0/FramesWidget-v1.1.0-debug.apk">Download APK</a>
    ·
    <a href="https://github.com/FullStackFailures/FramesWidget">Source code</a>
    ·
    <a href="https://github.com/FullStackFailures/FramesWidget/issues">Report a problem</a>
  </p>
  <p>
    <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white" alt="Android 8.0 and newer">
    <img src="https://img.shields.io/badge/Kotlin-native-7F52FF?logo=kotlin&logoColor=white" alt="Built with Kotlin">
    <img src="https://img.shields.io/badge/Price-Free-16A34A" alt="Free">
    <a href="https://github.com/FullStackFailures/FramesWidget/actions/workflows/build.yml"><img src="https://github.com/FullStackFailures/FramesWidget/actions/workflows/build.yml/badge.svg" alt="Android build"></a>
  </p>
</div>

---

## What is Frames Widget?

Frames Widget is a simple Android photo-frame widget that puts your own pictures on your home screen. Choose the albums you want to see, pick a frame shape, set how often the photo changes, and add the widget to your launcher.

It can use photos already on your phone. You can also import pictures you select with Google Photos Picker. Imported pictures are copied into the app's private storage so the widget can keep displaying them.

No account is needed to use photos stored on your device.

## What you can do

- **Make it yours:** choose from eight frame styles — Rounded, Squircle, Circle, Arch, Polaroid, Flower, Heart and Star.
- **Use your own albums:** select the device photo albums you want the widget to rotate through.
- **Bring in Google Photos pictures:** select photos with Google's secure Photos Picker and import them into the app.
- **Choose the pace:** change photos every few seconds, minutes or hours. The supported interval is 3 seconds to 7 days.
- **Skip whenever you like:** tap the widget to move to another photo.
- **Resize it:** adjust the widget to fit the space on your home screen.
- **Keep it personal:** device photos and imported pictures are processed on your phone; Frames Widget does not upload your local albums to a Frames Widget server.

## Install

1. Download **FramesWidget-v1.1.0-debug.apk** from the [latest APK release](https://github.com/FullStackFailures/OurAllProducts/releases/tag/FramesWidget_v1.1.0).
2. Open the downloaded APK on your Android phone.
3. Allow installation from your browser or file manager when Android asks.
4. Finish installing and open **Frames Widget**.

**Compatibility:** Android 8.0 (API 26) or newer.

> **Installing this update over an older build:** The previous public signing key was exposed and has been retired. This v1.1.0 debug APK uses a different signing certificate, so Android may not install it as an update over the older Frame Widget app. If Android reports a signature conflict, back up anything you need from the app, uninstall the old app, then install this APK. Uninstalling removes the old app's private settings and imported photo copies; it does not delete your original Gallery or Google Photos pictures.

## Set up your home-screen frame

1. Open Frames Widget and allow access to the photos you want to use. On newer Android versions, you can grant access to selected photos instead of the entire library.
2. Under **Device albums**, select one or more albums. Only the albums you select are used.
3. To add cloud-library pictures, choose **Pick from Google Photos** and select the photos in Google's picker. This step is optional.
4. Set the **Shuffle interval** and choose a **Photo frame** style.
5. Press **APPLY / START**.
6. Open your launcher's widget picker, find **Frames Widget**, and place it on your home screen.
7. Resize the widget to suit your layout. Tap it whenever you want to skip to another picture.

The widget shows a placeholder when it cannot find an accessible image.

## Google Photos

Google Photos import is optional. It uses Google's Photos Picker so you choose which pictures to import.

- Only selected photos are copied into Frames Widget.
- Videos are skipped; the widget displays still images.
- Imported copies are kept in the app's private storage.
- Use **Remove imported Google Photos pictures** in the app to delete those imported copies.
- Removing an imported copy does not delete the original from Google Photos.

Google Photos import depends on the app's OAuth and Google Cloud configuration. If the picker reports an authorization or configuration error, device albums can still be used.

## Privacy and permissions

Frames Widget uses the following Android permissions for its features:

| Permission | Why it is needed |
|---|---|
| Photos / selected photos | To show images from the albums you choose |
| Notifications | To show the ongoing photo-update notification on Android 13+ |
| Foreground service | To keep the user-started rotation service running |
| Internet | Only for the optional Google Photos Picker import |
| Run after restart | To attempt to resume widget updates after the phone restarts |

Your selected device photos are read from Android's media library. Google Photos selections are copied to app-private storage. The app does not provide cloud backup or sync.

You can change photo permissions at any time from Android **Settings → Apps → Frames Widget → Permissions**.

## If the widget stops changing

Android and some device manufacturers limit background activity to save battery. Try these steps:

1. Open Frames Widget and check that at least one album is selected.
2. Press **APPLY / START** again.
3. Confirm that notification permission is allowed if your Android version asks for it.
4. Check your phone's battery settings. On devices that offer it, allow unrestricted battery use for Frames Widget.
5. If you removed or moved pictures, reopen the app and review the selected albums.

The exact battery-setting names vary by Android version and manufacturer.

## Version and compatibility

| Item | Details |
|---|---|
| Current version | 1.1.0 |
| Android | 8.0 (API 26) and newer |
| App name | Frames Widget |
| Application ID | `app.framewidget` |
| Technology | Kotlin and Android App Widgets |
| Price | Free |

## For developers

Frames Widget is an Android project built with Kotlin.

### Build from source

Requirements:

- JDK 17
- Android SDK Platform 36
- Android Build Tools 36.0.0
- Gradle 8.13

From the repository root, run:

```bash
gradle --no-daemon lintDebug testDebugUnitTest assembleDebug
```

The debug APK is generated at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

GitHub Actions runs lint, JVM unit tests and the debug APK build on pushes to `main`, pull requests and manual workflow dispatch. The workflow uploads the APK and its SHA-256 checksum as a build artifact.

### Project structure

| Component | Responsibility |
|---|---|
| `MainActivity` | Photo permissions, album selection and widget settings |
| `PhotoWidgetProvider` | Home-screen widget lifecycle and tap-to-skip action |
| `Engine` | Photo selection, decoding and widget rendering |
| `Frames` | The eight image masks and frame styles |
| `ShuffleService` | Scheduled photo updates |
| `GPhotos` | Google Photos Picker authorization and imports |
| `Prefs` | Saved albums, interval and frame preferences |

### Release signing

The APK linked above is a **debug build for sideloading and testing**, not a Google Play release. Release builds must be signed with a new, private, persistent keystore. Signing credentials and keystores must never be committed to this repository.

## Support and feedback

Found a bug or have an idea for another frame style?

- [Open an issue](https://github.com/FullStackFailures/FramesWidget/issues)
- [Browse the source code](https://github.com/FullStackFailures/FramesWidget)
- [View the latest build](https://github.com/FullStackFailures/FramesWidget/actions)

---

<div align="center">
  <sub>Made by <a href="https://github.com/FullStackFailures">The Fullstack Failures</a>.</sub>
</div>
