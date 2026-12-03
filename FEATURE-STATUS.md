# Nexo Editor — Feature status (honest build scope)

This repository is an Android starter editor, not a finished CapCut-class application.

## Implemented in this source
- Android app shell with Compose dark/neon interface
- Import one video using Android document picker
- ExoPlayer video preview and playback
- Seek through the selected source clip
- Set IN and OUT points
- Export the selected range to MP4 using Media3 Transformer

## Not implemented yet (do not advertise these as working)
- Multi-clip, multi-track timeline and compositing
- Audio track import, mixing, gain automation, fades and voice-over recording
- Animated captions/subtitle editor and text rendering into exported video
- Sticker/overlay placement and export compositing
- Transition editor and transition rendering
- Chroma key controls and GPU shader export
- Keyframe editor and animated property interpolation in exported output
- Full 3D scene authoring/rendering pipeline
- Advanced effect stack, LUTs, masks, blur, curves and color grading export

## Why this is explicit
A visible button or timeline lane is not an implementation. Each feature above needs an editing data model, UI, preview renderer, export pipeline, device testing, and performance handling. This starter does not claim those capabilities.

## Build
Use the included GitHub Actions workflow (`.github/workflows/android.yml`) to build `:app:assembleDebug`. A successful CI run is required before claiming the APK compiles. The app has not been device-tested by this package-generation environment.
