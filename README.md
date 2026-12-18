# <img src="docs/icon.svg" width="40" height="40" align="absmiddle" alt=""> Joyride

Joyride Workspace is an independent build of [Joyride](https://github.com/fundotinc/joyride), an experimental Android client for OpenAI’s Skydive. It installs alongside the original app and has its own login and Android permissions.

Sign in to a ChatGPT account or workspace where OpenAI has enabled Skydive. [OpenAI’s eligibility guide](https://help.openai.com/en/articles/20001745) covers Pro and Business Premium, including regional restrictions. Eligible Plus and Business Standard users may have a [limited promotional offer](https://help.openai.com/en/articles/20001753). OpenAI documents desktop support only. Access through this Android client is experimental.

You’ll also need an ARM64 phone running **Android 13 or later**.

[![Discord](https://img.shields.io/discord/1544483755685585028?label=Discord&logo=discord&logoColor=white&color=5865F2)](https://discord.gg/qYBbGmwBhr)

https://github.com/user-attachments/assets/b813320c-8d24-4f45-96f4-c1636f3f0c61

## How to use

1. Unpack the Joyride package.
2. Sign in with ChatGPT. When prompted, select the Business workspace or personal account with Skydive access.
3. Tap **Enable app access**, then turn on **Joyride Workspace Controls** in Android’s Accessibility settings.
4. Tap **Start**.

To change workspaces, tap **••• → Switch account or workspace** and complete sign-in in the browser. If a session is declined, **Back to home** lets you retry with the same account. A denied session never triggers an automatic switch to another workspace.

Joyride sends the workspace ID from the login tokens as `ChatGPT-Account-Id` when opening a session. It keeps that ID in the encrypted login record and falls back to bearer-only requests when the ID is unavailable. OpenAI decides whether to accept each session.

To launch from Quick Settings, open the **•••** menu, choose **Add to Quick Settings**, and confirm. Tap the Joyride tile to start a session. When it shows **Active**, tap it again to stop sharing.

To add a home screen widget, open the **•••** menu and choose [**Add Widget to Home**](docs/widget.png). Tap Joy in the widget to start a session. The widget stays empty until the session ends and Joy returns.

During a session, Joyride shares your screen and microphone audio with OpenAI. Return to Joyride and tap **Stop** to end sharing. Sessions end automatically after 10 minutes.

## Develop

Use JDK 21, Android SDK 37, Build Tools 37.0.0 or 36.0.0, and Node 24+. Set `JAVA_HOME` and `ANDROID_HOME`.

For a debug build, run `./gradlew assembleDebug` and install `app/build/outputs/apk/debug/app-debug.apk`.

For the standalone build, run `./gradlew assembleWorkspace`. The package ID is `inc.fun.joyride.workspace`. Sign the unsigned APK in `app/build/outputs/apk/workspace/` with your own Android signing key before installing it. Updates require the same signing key.

```sh
./gradlew testDebugUnitTest lintRelease
node --test tests/*.test.mjs
./gradlew connectedDebugAndroidTest  # Set ANDROID_SERIAL first
```

The [device benchmark](docs/benchmark.md) runs locally without a ChatGPT account.

## Release

Bump `versionCode` and `versionName` in `app/build.gradle.kts`. Point `SKYDROID_KEY_DIR` (default `~/.local/share/skydroid`) at the original `release.p12` (alias `skydroid`) and its one-line `password` file.

Run `./scripts/release.sh` to test, sign, and verify. Attach `joyride.apk` and `joyride.apk.sha256` from `app/build/outputs/apk/release/` to a private GitHub Release.

---

[MIT License](LICENSE). Made by [fun.inc](https://fun.inc/). Not affiliated with OpenAI.
