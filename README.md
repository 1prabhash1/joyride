# <img src="docs/icon.svg" width="40" height="40" align="absmiddle" alt=""> Skydroid

Ask ChatGPT to use your Android phone by voice or text. Try “Open Clock and circle the button that starts the stopwatch.”

[![Discord](https://img.shields.io/discord/1544483755685585028?label=Discord&logo=discord&logoColor=white&color=5865F2)](https://discord.gg/qYBbGmwBhr)

<img src="docs/skydroid.png" width="250" alt="Skydroid pointing out the Start button in the Pixel stopwatch">

Install the APK on an ARM64 phone running Android 14 or later. Sign in with ChatGPT and enable **Skydroid controls** in Accessibility. Type a task or leave it blank for voice. Tap **Start Skydive**, share the full screen in portrait, and wait for the bars to light up. Tap **Stop** to end the session.

Skydroid sends screen video and optional microphone audio to ChatGPT over WebRTC. Android Accessibility handles taps, swipes, typing, and drawing over apps. That permission stays on until you disable it in Settings. Use a test phone and stay present. Actions happen immediately.

This prototype requires access to the experimental Skydive endpoint and uses its `macos` evaluation profile. The APK includes WebRTC and QuickJS. No root, Shizuku, or wireless debugging required.

## Develop

Use JDK 21, Android SDK 37, Build Tools 37.0.0, and Node 24+. Set `JAVA_HOME` and `ANDROID_HOME`.

```sh
./gradlew assembleDebug testDebugUnitTest lintRelease
node --test tests/*.test.mjs
./gradlew connectedDebugAndroidTest  # Set ANDROID_SERIAL first
```

The [device benchmark](docs/benchmark.md) runs locally without a ChatGPT account.

## Release

Bump `versionCode` and `versionName` in `app/build.gradle.kts`. Point `SKYDROID_KEY_DIR` (default `~/.local/share/skydroid`) at the original `release.p12` (alias `skydroid`) and its one-line `password` file.

Run `./scripts/release.sh` to test, sign, and verify. Attach `skydroid.apk` and `skydroid.apk.sha256` from `app/build/outputs/apk/release/` to a private GitHub Release.
