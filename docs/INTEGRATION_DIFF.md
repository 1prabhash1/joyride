# Upgrading 1prabhash1/joyride to Multi-Model

These files upgrade `inc.fun.joyride` so it can run with **OpenRouter**, **OpenAI**, **Anthropic**, **Gemini**, **Local / custom server**, or offline **Demo** mode without requiring a ChatGPT Pro Skydive account.

No additional Gradle dependencies are required — everything uses standard Android SDK APIs (`android.security.keystore`, `org.json`, `HttpURLConnection`) and the existing `kotlinx-coroutines-android` dependency in `app/build.gradle.kts`.

## 1. Copy the files into your Joyride fork

| File | Target path in `1prabhash1/joyride` |
| --- | --- |
| `ModelConfig.kt` | `app/src/main/java/inc/fun/joyride/ModelConfig.kt` |
| `KeyVault.kt` | `app/src/main/java/inc/fun/joyride/KeyVault.kt` |
| `MultiModelAgent.kt` | `app/src/main/java/inc/fun/joyride/MultiModelAgent.kt` |
| `ModelPickerCard.kt` | `app/src/main/java/inc/fun/joyride/ModelPickerCard.kt` |
| `PrivacyCard.kt` | `app/src/main/java/inc/fun/joyride/PrivacyCard.kt` |
| `multi-model-adapter.mjs` | `kernel/runtime/skydive/multi-model-adapter.mjs` |

## 2. Mount the setup cards in `MainActivity.kt`

Replace the ChatGPT-only sign-in card with the dynamic picker and privacy cards:

```kotlin
val vault = KeyVault(this)
val privacyCard = PrivacyCard(this).apply {
    update(vault.loadSelection())
}
val pickerCard = ModelPickerCard(this, vault) { selection ->
    privacyCard.update(selection)
}
container.addView(pickerCard)
container.addView(privacyCard)
```

## 3. Route `SkydivePeer.kt` through `MultiModelAgent`

In `SkydivePeer.kt#start()` (line 157 in the upstream fork), branch on `vault.loadSelection()`:

```kotlin
val vault = KeyVault(owner)
val selection = vault.loadSelection()
val agent = MultiModelAgent(vault)

// Inside your frame capture loop:
val decision = agent.nextStep(selection, observation)
// Convert decision.commands through kernel/runtime/skydive/multi-model-adapter.mjs
// into Skydive `computer.commands` batches for commands.mjs#receive().
```

## 4. Keep upstream ChatGPT Pro optional

`ChatCredentials.kt` and `SkydiveSignaling.java` remain untouched so you can still keep upstream WebRTC Skydive sessions alongside the multi-model HTTP loop.

## 5. Build & verify

```sh
./gradlew testDebugUnitTest lintRelease
node --test tests/*.test.mjs
./gradlew assembleDebug
```
