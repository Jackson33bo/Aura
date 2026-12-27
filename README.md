# Aura
Android 13+ (minSdk 30). Aura uses a text-only OpenAI model to produce explicit RGB coordinate operations; it does not call image generators or visual models.

- Kotlin Android app, 128x128 pixel engine, bounded at 8192 pixel operations per response.
- OpenAI API key and model configurable in app.
- Stores the last 40 drawings and prompt memory in app-private storage.
- OpenCode setup is delegated to Termux: it checks for `opencode` before calling `pkg install -y opencode`. Termux must be installed and external RUN_COMMAND enabled. OpenCode data persists in Termux across Aura restarts.
- GitHub Actions creates `Aura-Android13-ARM64-APK`.

Build: JDK 17, Android SDK 35, Gradle 8.9; run `gradle assembleDebug`.
APK: `app/build/outputs/apk/debug/app-debug.apk`.

API keys are stored in Aura's private app preferences and sent only to api.openai.com. Never embed a personal key in a distributed APK.
CI note: GitHub-hosted Ubuntu runners provide the Android SDK; the workflow validates sdkmanager before building.
