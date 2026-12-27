# Pigeon Screen Recorder — starter project

Open this folder in Android Studio and allow Gradle sync.

## Current starter milestone
- Java Android project scaffold.
- Main dashboard.
- MediaProjection screen capture using MediaRecorder.
- Microphone audio recording.
- Floating overlay with FLAG_SECURE as a best-effort capture exclusion.
- Quick Settings tile that opens the app so the user can grant capture consent.

## Important limitations before release
1. This starter records microphone audio, not mixed internal audio + microphone. Internal audio requires AudioPlaybackCapture/AudioRecord plus a MediaCodec audio pipeline and synchronized MP4 muxing.
2. FLAG_SECURE is used on the floating overlay to request exclusion from screenshots and screen capture. OEM behaviour must be tested on real devices; do not assume universal exclusion.
3. The Quick Settings tile currently launches the app. Android requires a fresh MediaProjection user-consent flow for each recording session; a tile cannot silently bypass that consent.
4. This is a development starter, not a release-ready APK. Test service lifecycle, notification permission, Android 14+ projection callbacks, and device-specific behaviour before distribution.
5. For production, add a MediaProjection.Callback and stop the service when projection ends. Add runtime permission handling and error reporting.

Output files currently go to the app-specific external files directory under Recordings.
