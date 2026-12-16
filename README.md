# Skydroid

Private foreground Skydive prototype for ARM64 phones running Android 14 or newer. It runs from one APK. No wireless debugging, Shizuku, separate runtime download or launcher change is required.

## Try it on a test phone

1. Install the signed APK. Open Skydroid and tap **Sign in with ChatGPT**. Complete the Codex sign-in in your browser on this phone and return to the app. The callback listens only on the phone's loopback interface for three minutes.
2. Choose **Enable app control** and review the Android warning for **Skydroid controls**. This grants broad, persistent accessibility access, including reading the screen and acting in other apps. Sideloaded apps may require a separate review in Android's App info. Only enable a build you trust.
3. Type a task such as “Open Clock and show the stopwatch” or leave the field blank to talk. In voice mode, allow the microphone. Tap **Start Skydive**, confirm full-screen sharing and stay in portrait. The phone returns to Home. Wait for **Listening** before speaking.
4. Tap the red **Stop** button to end sharing and control. Sessions also end on lock, connection loss or after two minutes. Turn off Skydroid controls in Accessibility to revoke its permission. **Sign out** removes the local session.

Use a test account and a phone without sensitive content. ChatGPT receives the task, screen video, action receipts and voice audio when enabled. Notifications and overlays can appear in the video. The model can interact with real apps, including actions with side effects. Stay present. There is no local confirmation step for individual actions.

## Scope

This build uses the experimental ChatGPT Skydive endpoint and the evaluation `macos` computer profile. An account that can sign in may still lack access. There is no fallback to a different model. Before external distribution, confirm client and service authorization, switch to an accepted Android profile, and review third-party notices.

The demo controls the visible screen. It omits background devices, tools, annotation rendering, clipboard access and spoken responses. A change of focused window invalidates old commands. The client declines input while locked, in system permission UI, Settings or detected password fields. A blank or secure window and a custom editor may prevent control. These checks do not redact everything visible during screen sharing.

## Build

Use JDK 21, Android SDK platform 37, Build Tools 37.0.0 and Node 24 or newer for protocol tests. Set `ANDROID_HOME` and `JAVA_HOME`. Gradle resolves the pinned WebRTC and QuickJS libraries at build time.

```sh
./gradlew assembleDebug testDebugUnitTest lintRelease
node --test tests/*.test.mjs
ANDROID_SERIAL=<test-phone> ./gradlew connectedDebugAndroidTest
```

The device test uses two local WebRTC peers, synthetic video, the packaged command interpreter and a fake action receiver. It needs no ChatGPT account, microphone, screen sharing or Accessibility grant. It checks H.264, the typed handshake, Unicode and multiline delivery, stale input rejection and peer shutdown. See the Skydroid log tag for timings. This test excludes the model and external network.

For a real smoke test, check both voice and typed tasks. Open an app from Home, tap into a harmless search field, insert text, select all and replace it. Navigate back, stop, and check the Android mic and screen-sharing indicators. Repeat after a lock and unlock. Confirm that Stop remains visible, old input never resumes, and a second session requires new consent.

## Screen video performance

Version 0.1.1 targets up to 30 FPS at 540 pixels wide. Static screens can produce far fewer frames. WebRTC adjusts to link capacity with a 1.5 Mbps video target ceiling and prioritizes stable screen dimensions so command coordinates remain usable.

To repeat the scrolling benchmark on a dedicated test phone, set `ANDROID_SERIAL` first. The debug app and test package are separate from the signed app.

```sh
./gradlew :app:assembleDebug :app:assembleDebugAndroidTest
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w -e class dev.skydroid.skydive.LoopbackTest -e motion 30,15,30,15,30 dev.skydroid.debug.test/androidx.test.runner.AndroidJUnitRunner
adb logcat -d -s SkyMotion:I
```

The test renders a 540 × 1212 scrolling list at 60 FPS into a local WebRTC texture. Each requested rate gets two seconds of warmup and six seconds of measurement. The receiver samples a frame number every fourth frame to measure elapsed time from drawing through decode. Video payload rates exclude protocol overhead. Results on a stock Pixel 10a with the final sender settings were as follows.

| FPS limit | Decoded FPS | 95th percentile frame gap | Median frame age | Video Mbps |
| --- | --- | --- | --- | --- |
| 15 | 15.0 | 69–78 ms | 65 ms | 0.23–0.29 |
| 30 | 29.9–30.2 | 38–45 ms | 65–68 ms | 1.10–1.19 |

This measures local video delivery. A separate live typed run reached Clock with a first encoded frame at 1.39 seconds and a peak of 24 usable frames in one second. The end-of-session log counts encoded frames eligible for commands in one-second buckets. The server's processing rate, battery cost and speech-to-action latency remain unmeasured.

## Signed APK

Keep the original signing key for updates. The local release script reads `release.p12` (alias `skydroid`) and a one-line `password` from `$SKYDROID_KEY_DIR`, defaulting to `~/.local/share/skydroid`. Use the same password for the keystore and key. Never add either file to Git. A new key will require a separate install.

```sh
./scripts/release.sh
```

The script runs protocol tests, JVM tests and lint, assembles a signed release, verifies alignment and the certificate, then writes `skydroid.apk` and `skydroid.apk.sha256` in `app/build/outputs/apk/release/`. It does not tag, upload or publish. Increment the Gradle version code for an update. When approved, attach both files to a private GitHub Release and verify the downloaded checksum and certificate.

## Porting changes

The protocol baseline is commit `228db6c97`. Compare changes under `kernel/runtime/skydive/` first. The session and command modules and their host tests are shared verbatim. The Android adapter drops the Node CLI and accepts its device call from the embedded host. Keep the QuickJS host in `peer.mjs` aligned with the module imports. The pinned timing values live in `kernel/runtime/cua/cua-timing.json`.

The foreground Android implementation lives in `kernel/service/src/dev/skydroid/skydive/`. The signaling and wire timing follow the prototype at `fed55c606`. Native WebRTC owns ICE, audio, video and the negotiated data channel. The encoder wrapper inserts STIME metadata. Only command and frame metadata cross the JS boundary. The app module owns setup and browser sign-in.

## Prototype validation

On a stock Pixel 10a running Android 17, the signed build completed ChatGPT sign-in, reached the stopwatch from a typed task, entered “Calculator” in launcher search and opened Clock from live voice. The microphone and media projection stopped when the session ended. The original spike remained installed and its separate Home button was sometimes visible. Use the Skydroid app icon to begin.

One cold typed session took 1.26 seconds to connect and 2.39 seconds to produce its first encoded picture. A warm voice session took 0.68 and 0.74 seconds respectively. These are startup samples, not speech-to-action measurements. A more complex city-search task navigated to Weather instead of Clock. It stalled at a notification permission dialog and was stopped without granting permission. General editor compatibility and long-session reliability remain unverified.

The tested prototype signing certificate has SHA-256 fingerprint
`bf5430584f54e580650952a9a5a4607088b62db7576233024f5404924798f510`.
