# VolumeX – Volume Controller

> **Your Volume, Your Control.**

VolumeX is a lightweight, 100% offline native Android volume controller built with **Kotlin**, **Jetpack Compose**, and **Material Design 3** for devices with broken, stuck, or hard-to-reach physical volume buttons.

---

## Key Features

- **Real AudioManager Controls**: Live sliders, steppers (`−`/`+`), and mute/unmute toggles for **Media**, **Ringtone**, **Notification**, **Alarm**, **System**, and **Call** streams. Syncs automatically when physical buttons or headsets change volume.
- **Premium White Theme (Default)**: Clean white cards (`#FFFFFF`), soft indigo primary (`#5B5FEF`), soft canvas (`#F7F8FC`), plus **Dark** and **System Default** theme options.
- **Floating Volume Controller**: Draggable overlay button (`WindowManager`) that opens a compact white volume panel over other apps, with adjustable size (`48–72 dp`), opacity (`35–100%`), and remembered position.
- **Persistent Notification Controls**: Optional ongoing notification displaying live media volume percentage with quick `Down`, `Mute/Unmute`, and `Up` action buttons.
- **Quick Settings Tile**: Native Android `TileService` showing live media percentage and launching a compact translucent volume panel straight from the notification shade.
- **Volume Presets**: Built-in **Silent**, **Normal**, **Maximum**, and **Night** profiles plus full custom preset creation, editing, deletion, and "Save Current" support persisted locally with DataStore.
- **Zero Bloat & 100% Offline**: No internet permission, no login, no ads, no trackers, no Accessibility Service.

---

## Building the APK Without Android Studio (GitHub Actions)

1. Push this repository to GitHub.
2. Open your repository in your mobile browser → tap **Actions**.
3. Select **Build VolumeX APK**.
4. Tap **Run workflow** (`workflow_dispatch`).
5. Once finished, download **VolumeX-debug-apk** (ready to install) or **VolumeX-release-apk-unsigned** from the **Artifacts** section.

---

## Permissions Explained

| Permission | Purpose |
|---|---|
| `SYSTEM_ALERT_WINDOW` | Optional — required only to display the draggable floating volume button over other apps. |
| `POST_NOTIFICATIONS` | Optional (Android 13+) — required only for the persistent volume control notification and foreground service status. |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_SPECIAL_USE` | Keeps the user-enabled floating controller or persistent notification running reliably on Android 8–15+. |
| `VIBRATE` | Optional subtle haptic pulse when tapping volume buttons. |

**Not requested:** Internet, Contacts, Location, Camera, Microphone, Storage, or Accessibility Services.

---

## Supported Android Versions & Known Limitations

- **Supported**: Android 8.0 (API 26) through latest Android releases (with compile/target SDK configured by the project template).
- **Do Not Disturb (DND)**: Android restricts modifying Ringtone, Notification, and System volumes while DND is active unless you explicitly grant DND policy access in Android Settings. VolumeX never alters DND silently.
- **Call Volume**: Some OEMs only permit changing `STREAM_VOICE_CALL` volume during an active voice call.
- **Linked Streams**: On certain Android builds/devices, Notification volume is linked to Ringtone volume by the OS.
- **Fixed Volume Devices**: HDMI / certain Bluetooth / TV outputs report fixed volume (`AudioManager.isVolumeFixed`) where software sliders are disabled honestly.
- **Release Signing**: GitHub Actions builds a ready-to-install Debug APK automatically. Release builds are unsigned unless you configure your own keystore secrets.
