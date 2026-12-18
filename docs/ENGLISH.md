# Joyride Workspace

[Download and checksums](https://github.com/wtfjax/joyride/releases/tag/v0.1.24-workspace.1) · [Source changes](https://github.com/wtfjax/joyride/compare/866734f6b32d6aefb258a7bd912795cda7bc5e1e...main) · [Português](../README.md)

This independent [Joyride](https://github.com/fundotinc/joyride) fork is an experimental Android client for Skydive. It requires Android 13+ on ARM64. It installs alongside upstream Joyride as `inc.fun.joyride.workspace`. It is unaffiliated with OpenAI.

**Read before installing.** During a session the app can send screen content and microphone audio to OpenAI over WebRTC. Its accessibility service can read the active window, tap, swipe and type across apps. Do not expose sensitive material. Check your organization's rules before using a work account. The inherited prototype uses the macOS session platform value and a Joyride Android HTTP user agent. Official Skydive support covers desktop. Android access may fail or change.

## Account and workspace selection

OpenAI determines [eligibility](https://help.openai.com/en/articles/20001745) for Pro and Business Premium and any [temporary offers](https://help.openai.com/en/articles/20001753) for Plus or Business Standard. The original Pro wording was part of a refusal message. This fork adds workspace routing without changing plan entitlements or usage limits.

1. Sign in with ChatGPT in your browser. Choose the eligible personal account or Business workspace if prompted.
2. Enable **Joyride Workspace Controls** in Android accessibility settings only if you trust the application. Tap **Start** and check the permissions requested by Android.
3. Supervise the session. Tap **Stop** to end sharing. The client sets a ten-minute session limit. Disable the accessibility service in Settings to withdraw that permission.
4. Use **••• → Switch account or workspace** to sign in again or **Back to home** to retry after a refusal. **Sign out** erases the local login record and key.

The OAuth flow uses PKCE and a temporary loopback callback. When available, the workspace ID from the login tokens accompanies the access token as `ChatGPT-Account-Id`. The ID stays with the encrypted login in local storage. A fresh sign-in does not inherit the previous workspace. The fork adds no Android permissions, runtime dependencies, analytics or intermediary server.

## Check the release

Verify the SHA-256 file and certificate with Android SDK Build Tools. The public [verification guide](VERIFICACAO.md) lists both fingerprints and commands. To build, use JDK 21, Android SDK 37, Build Tools 36.0.0 and 37.0.0, Node 24 and Python 3. Set `JAVA_HOME` and `ANDROID_HOME`. From the release tag, with the published APK in the parent directory, run

```sh
unset SKYDROID_STORE SKYDROID_PASSWORD
./gradlew assembleWorkspace testDebugUnitTest assembleDebugAndroidTest lintWorkspace
node --test --test-isolation=none tests/*.test.mjs
python3 scripts/compare_apk.py ../Joyride-Workspace-0.1.24.apk app/build/outputs/apk/workspace/app-workspace-unsigned.apk
```

The published APK was built before the edits were committed, so its Git metadata names the upstream revision. A clean build of commit `66e9cad` matched all 65 application entries when excluding signing and Git metadata. The 39 JVM tests and 118 JavaScript tests passed. Device tests were compiled only. No live login or Skydive session was tested. This is not a security audit.

Original work by Thomas Dimson and contributors. [MIT license](../LICENSE) and [component notices](../app/src/main/assets/licenses/).
