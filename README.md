# Nexo Editor

An Android-first video-editor starter project using Kotlin, Jetpack Compose, ExoPlayer, and Media3 Transformer.

## Current working features
- Import one video from device storage using Android's document picker.
- Preview and play/pause the selected video.
- Seek through the clip.
- Set precise IN/OUT trim points.
- Export the selected range to an MP4 file using Media3 Transformer.

## Important scope note
This is **not yet a complete CapCut replacement**. Multi-track editing, audio mixing, animated captions, stickers, transitions, chroma key, keyframes, full 3D rendering, and advanced effects are not implemented in this source. See [FEATURE-STATUS.md](FEATURE-STATUS.md) for the exact status. Do not treat placeholder workspace labels as working tools.

## Tech stack
- Kotlin
- Jetpack Compose + Material 3
- AndroidX Media3 ExoPlayer
- AndroidX Media3 Transformer
- Java 17

## Build an APK with GitHub Actions (phone-friendly)
1. Create a GitHub repository named `Nexo-Editor`.
2. Upload the **contents** of this folder to the repository root, including the hidden `.github` folder.
3. Open **Actions** and run **Build Nexo Editor APK** (or push to `main`/`master`).
4. When the workflow succeeds, download the `Nexo-Editor-debug-apk` artifact.
5. Extract it and install `app-debug.apk` on an Android device.

The workflow builds a debug APK. This project-generation environment has not run Android Gradle compilation or installed the app on a device, so a successful workflow run and device test are still required. No zero-error guarantee is made before those checks.
