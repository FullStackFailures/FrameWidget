# Frame Widget

<p align="center">
  <img src="branding/FrameWidget-Logo-1024.png" alt="Frame Widget logo" width="148" />
</p>

<p align="center">
  <strong>Your photos. Your frames. Your home screen.</strong><br />
  A personal photo widget for Android, with shuffle controls and a collection of decorative frame styles.
</p>

<p align="center">
  <a href="https://github.com/FullStackFailures/OurAllProducts/releases/tag/FrameWidget_v6.0.0"><img src="https://img.shields.io/badge/Version-6.0.0-5865F2" alt="Version 6.0.0" /></a>
  <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white" alt="Android 8.0 and newer" />
  <a href="https://github.com/FullStackFailures/FramesWidget/actions/workflows/build.yml"><img src="https://github.com/FullStackFailures/FramesWidget/actions/workflows/build.yml/badge.svg" alt="Build APK workflow" /></a>
</p>

Frame Widget places a rotating photo frame directly on your Android home screen. Choose the photos you want to see, pick a frame design, set the shuffle interval, and create separate widgets for different moments or people.

**[Download Frame Widget v6.0.0](https://github.com/FullStackFailures/OurAllProducts/releases/tag/FrameWidget_v6.0.0)** · [View the APK release](https://github.com/FullStackFailures/OurAllProducts/releases/tag/FrameWidget_v6.0.0)

---

## What you can do

- **Use your own photos** — choose albums from your device's photo library.
- **Add selected photos** — use the Android photo picker to import pictures from Google Photos or another available photo provider.
- **Choose a frame** — browse 85 designs across 8 groups, from simple shapes to decorative borders and ornamental styles.
- **Control the shuffle** — select a preset interval or enter a custom duration in seconds, minutes, or hours.
- **Skip whenever you like** — tap a widget to move to the next photo.
- **Create multiple widgets** — give each widget its own name, photo selection, frame, and shuffle interval.
- **Resize your widget** — adjust its size and placement to suit your home-screen layout.

## Add your first widget

1. Install the APK from the [v6.0.0 release page](https://github.com/FullStackFailures/OurAllProducts/releases/tag/FrameWidget_v6.0.0).
2. Long-press an empty area of your Android home screen.
3. Open **Widgets**, find **Frame Widget**, and drag it onto the home screen.
4. Give the widget a name and select one or more photo albums, or add pictures using the photo picker.
5. Choose a frame design and set how often the photo should change.
6. Tap **Add widget**. Your photo widget is ready.

To change an existing widget, open Frame Widget and select that widget from the list, or use the widget's available configuration action on your launcher.

## Frame styles

Frame designs are organised into eight groups:

| Group | Style direction |
|---|---|
| Basics | Clean geometric shapes and simple silhouettes |
| Cards & borders | Polaroid, postcard, gallery, film, and decorative borders |
| Fun shapes | Playful shapes such as hearts, clouds, leaves, and flowers |
| Ornamental tiles | Geometric and decorative tile-inspired designs |
| Wavy & scalloped | Soft edges, waves, and scalloped outlines |
| Vintage labels | Classic label and arch-inspired silhouettes |
| Floral medallions | Petal, flower, and quatrefoil-inspired designs |
| Bold geometry | Strong geometric and angular designs |

The selected frame is previewed using a photo from the widget's selected sources when one is available.

## Shuffle controls

Choose from these built-in intervals:

- 10 seconds
- 30 seconds
- 1 minute
- 5 minutes
- 15 minutes
- 1 hour
- 6 hours

You can also enter a custom duration and choose seconds, minutes, or hours. The interval is configured separately for every widget.

The photo order is shuffled. A complete pass through the selected photo set is used before the next shuffled pass begins. You can also tap the widget to advance immediately.

## Photos and privacy

- Device albums are accessed through Android's photo/media permission.
- Photos selected through the system photo picker are imported into the app's private storage for that widget.
- Frame Widget does not require you to create an account.
- Removing a widget also removes that widget's saved configuration and imported photo copies.

You can remove imported picker photos from an individual widget's configuration screen using **Remove added photos**.

## Compatibility

- **Android:** 8.0 (Oreo) or newer
- **Package ID:** `app.framewidget`
- **Current release:** 6.0.0

## Troubleshooting

<details>
<summary><strong>The widget does not show any photos</strong></summary>

Open the widget's configuration and allow photo access when prompted. Select at least one album, or add photos using the photo picker, then save the widget.

</details>

<details>
<summary><strong>Photos are not changing on schedule</strong></summary>

Some Android manufacturers restrict background activity to preserve battery life. Open the app's system battery settings and set Frame Widget to **Unrestricted** or the equivalent option on your device. Also check that the widget still has access to its selected photos.

Android and manufacturer power-management policies can affect the exact time at which background updates run. You can still tap the widget to advance to the next photo manually.

</details>

<details>
<summary><strong>I want to change a frame or shuffle interval</strong></summary>

Open Frame Widget, select the widget you want to edit, make your changes, and save them. Each widget keeps its own configuration.

</details>

<details>
<summary><strong>I cannot find Frame Widget in the widget picker</strong></summary>

Make sure the app is installed successfully, then reopen your launcher's widget picker. Some launchers refresh their widget list after a short delay or after restarting the launcher.

</details>

---

## Project information

Frame Widget is an Android home-screen widget project. The repository contains the Android application source, resources, branding assets, a Termux build helper, and a GitHub Actions workflow for building the APK.

The current public release is **v6.0.0**.

<details>
<summary><strong>Developer documentation — expand</strong></summary>

### Technical overview

| Component | Version / value |
|---|---|
| Application ID | `app.framewidget` |
| Version name | `6.0.0` |
| Version code | `10` |
| Minimum SDK | `26` (Android 8.0) |
| Compile / target SDK | `34` |
| Language | Kotlin |
| Android Gradle Plugin | `8.5.2` |
| Kotlin Gradle Plugin | `1.9.24` |
| Java / Kotlin JVM target | `17` |
| CI Gradle version | `8.9` |

### Source layout

```text
.
├── app/
│   ├── frame.keystore
│   └── src/main/
│       ├── java/app/framewidget/
│       │   ├── MainActivity.kt
│       │   ├── WidgetConfigActivity.kt
│       │   ├── PhotoWidgetProvider.kt
│       │   ├── Engine.kt
│       │   ├── Frames.kt
│       │   ├── Prefs.kt
│       │   ├── ShuffleService.kt
│       │   ├── BootReceiver.kt
│       │   └── UiKit.kt
│       └── res/
├── branding/
├── .github/workflows/build.yml
├── app/build.gradle.kts
├── build.gradle.kts
├── settings.gradle.kts
└── build-termux.sh
```

### Application architecture

- **MainActivity** lists the widgets currently on the home screen and opens their configuration.
- **WidgetConfigActivity** manages each widget's name, photo sources, frame selection, and shuffle interval.
- **PhotoWidgetProvider** handles Android App Widget lifecycle events and manual next-photo taps.
- **Engine** loads the selected photo set, maintains the shuffled cycle, decodes images, and updates widget views.
- **Frames** contains the frame catalogue and bitmap/path rendering routines.
- **Prefs** stores settings and shuffle-cycle state independently for each widget.
- **ShuffleService** runs the foreground scheduling loop while widgets are active.
- **BootReceiver** responds to device boot and app replacement events so widget updates can resume.

### Build requirements

For a local build, install:

- JDK 17
- Android SDK with platform 34
- Gradle 8.9

This repository currently builds with the system Gradle command; it does not include a Gradle Wrapper.

### Build on Windows, macOS, or Linux

From the repository root:

```bash
gradle --no-daemon assembleDebug
```

For a release build:

```bash
gradle --no-daemon assembleRelease
```

APK output locations:

| Variant | Output |
|---|---|
| Debug | `app/build/outputs/apk/debug/app-debug.apk` |
| Release | `app/build/outputs/apk/release/app-release.apk` |

### Build in Termux

The included `build-termux.sh` helper uses the Android SDK at `$HOME/android-sdk` by default and expects SDK platform 34.

Install the required packages:

```bash
pkg update
pkg install gradle openjdk-17 aapt2
termux-setup-storage
```

Make sure the Android SDK is installed and that this directory exists:

```text
$HOME/android-sdk/platforms/android-34
```

Then, from the repository root, run:

```bash
bash build-termux.sh
```

The helper attempts a release build first. If resource shrinking causes that build to fail, it falls back to a debug build. When shared storage is available, it copies the resulting APK to the device's **Download** folder as `FrameWidget_v6.0.0.apk`.

### Continuous integration

The GitHub Actions workflow at `.github/workflows/build.yml` runs on pushes and manual workflow dispatch:

1. Checks out the repository.
2. Sets up JDK 17.
3. Uses Gradle 8.9.
4. Runs `gradle assembleRelease --no-daemon`.
5. Uploads the generated APK as the `FrameWidget-v6.0.0-apk` workflow artifact.

The workflow uploads a build artifact; it does not publish a GitHub Release automatically.

### Release and version updates

Before preparing a new release:

1. Update `versionCode` and `versionName` in `app/build.gradle.kts`.
2. Build and test the APK on supported Android versions and launchers.
3. Verify widget creation, editing, resizing, photo permissions, manual advance, shuffle scheduling, and reboot recovery.
4. Verify the APK signature and confirm the signing plan before distributing an update.
5. Publish release notes and attach the tested APK.

Keep the application ID stable for in-place updates. Android also requires a compatible signing identity when installing an APK as an update to an existing installation.

### Signing-key security notice

The restored v6.0.0 archive includes the historical `app/frame.keystore` used by this project. Because that file is present in the public repository, it must be treated as **compromised**.

Do not reuse this historical key as a private upload key for a new application or as a security-sensitive production credential. Before preparing future releases, decide on a safe signing and migration strategy. Replacing the signing key without planning can prevent Android from installing a new APK over an existing installation.

For future projects, keep private signing keys outside source control and provide them to CI through protected secrets.

</details>

---

<p align="center">
  <sub>Frame Widget · Android photo widgets · v6.0.0</sub>
</p>
