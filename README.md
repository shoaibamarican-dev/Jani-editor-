# NEXO EDITOR — Android project

This repository is the Android WebView package for **NEXO EDITOR**. It keeps the supplied red/black/silver editor UI, adds the provided NEXO logo as the Android launcher icon and in-app animated branding, and packages the editor in an Android app shell.

## Features present in this project

- Import multiple videos and images from Android's document/gallery picker.
- Multi-clip timeline, trim handles, split, clip reorder, undo/redo, timeline zoom and seek.
- Separate audio lane and overlay lane, sound clip volume and placement controls.
- Clip speed, slow motion, crop/aspect ratio, transitions and fullscreen preview.
- Captions, shape stickers, caption/sticker timing, animation, keyframes, clip filters and chroma-key controls.
- MP4 export UI (H.264/AAC where supported by the installed Android System WebView/device encoders).
- Native Android MP4 saving to `Movies/NEXO EDITOR` using MediaStore.
- Supplied launcher icon and animated NEXO EDITOR splash/branding.
- GitHub Actions workflow to build an installable debug APK.

## MP4 export notes

The editor requests `video/mp4` from `MediaRecorder` and does **not** rename WebM output to `.mp4`. MP4 container support and available H.264/AAC encoders depend on the Android System WebView build and device. If the current WebView does not report MP4 recording support, export stops with a clear message. Update Android System WebView/Chrome from the device's normal app updates and try again. Actual MP4 rendering is performed from the live editor composition; long/high-resolution projects can require significant memory, processing time and free storage.

## Build APK with GitHub Actions

1. Create/open the repository where you want the app source.
2. Upload **all contents of this folder** to the repository root. Do not upload the ZIP as a single file; extract it so that `app/`, `build.gradle.kts`, `settings.gradle.kts` and `.github/workflows/android-build.yml` are at repository root.
3. Commit and push to `main` (or `master`).
4. Open the repository's **Actions** tab. Choose **Build NEXO EDITOR APK** and open the latest successful run.
5. Download the artifact named **NEXO-EDITOR-debug-apk**. Inside it is `app-debug.apk`.

The workflow uses Java 17, Android SDK 35, Android Gradle Plugin 8.9.2 and Gradle 8.11.1.

## App details

- Display name: `NEXO EDITOR`
- Application ID: `com.shoaib.nexoeditor`
- Debug application ID: `com.shoaib.nexoeditor.debug`
- Minimum Android version: Android 10 (API 29)
- Target SDK: 35
- Main editor: `app/src/main/assets/index.html`
- App logo asset: `app/src/main/assets/nexo-logo.png`

## Honest scope note

This project packages the supplied browser-based editor in a native Android WebView shell. It is not a full native nonlinear editor comparable to desktop/CapCut-class rendering engines. Cloud sync, AI editing, 4K hardware rendering, project database persistence and some advanced compositing remain outside this build. The GitHub Actions workflow must be run in the repository to produce the APK; no signed release APK is included in this source ZIP.
