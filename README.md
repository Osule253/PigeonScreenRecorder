# Pigeon Screen Recorder

Android screen recorder starter project for Pigeon Techies.

## Build

Requires JDK 17, Android SDK platform 35, and Gradle 8.9.

```bash
gradle assembleDebug
```

The APK is created at `app/build/outputs/apk/debug/app-debug.apk`.

A GitHub Actions workflow is included at `.github/workflows/android.yml` and can build the debug APK after the project is pushed to the `main` branch.

## Recording

1. Open Pigeon Screen Recorder.
2. Tap **START RECORDING** and grant microphone permission.
3. Approve Android's screen-capture prompt.
4. Stop using the persistent notification action or the Quick Settings tile.

Recordings are saved in the app-specific external storage folder `Android/data/com.pigeontechies.screenrecorder/files/Recordings`.
