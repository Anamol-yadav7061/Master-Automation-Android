# Build Instructions — ANAMOL AUTOMATION

## Prerequisites
- JDK 17+ and Android SDK (API 37 `compileSdk`/`targetSdk`, `minSdk 24`).
- Gradle Wrapper (`./gradlew`) included in repository.
- Do **not** create `local.properties` in the cloud build container; `ANDROID_SDK_ROOT` is configured automatically.

## Common Commands
- **Unit & Robolectric tests**:
  ```bash
  ./gradlew :app:testDebugUnitTest
  ```
- **Debug APK build**:
  ```bash
  ./gradlew :app:assembleDebug
  ```
  Output: `app/build/outputs/apk/debug/app-debug.apk` (approx. 32 MB).

## Firebase AI Logic Configuration
- AI features use Firebase AI Logic + Firebase App Check (no client-side Gemini API key required).
- `app/google-services.json` and `app/src/main/res/values/firebase_applet_config.xml` are provisioned for the project.
- Debug builds use `DebugAppCheckProviderFactory` (configured in `AppCheckHelper.kt`); release builds use `RecaptchaEnterpriseAppCheckProviderFactory` with `recaptcha_site_key`.
- Offline automation works 100% without AI or network access.
