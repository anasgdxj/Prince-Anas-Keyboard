# Google AI Studio import — native Android project

## Project status

The repository contains an editable root-level Android Gradle project using Kotlin and Jetpack Compose:

- Root Gradle files: `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`
- Android module: `app/build.gradle.kts`
- Manifest: `app/src/main/AndroidManifest.xml`
- Kotlin app, IME service and UI: `app/src/main/java`
- IME metadata: `app/src/main/res/xml/method.xml`
- Original JNI/C++ engine: `modern_app/native/latinime_legacy`
- Original dictionaries: `app/src/main/assets/dictionaries`

The native project includes a real Android `InputMethodService`, Arabic/English input, English proximity suggestions using actual tap coordinates, a dashboard with a direct typing test field and language-start selector, first-run activation, local settings, six built-in appearances mapped to legacy skin indices, shortcut CRUD and expansion, JSON/CSV shortcut import/export, an About page and an HTTPS GitHub-release update centre. Both original English dictionaries are opened through separate native handles.

This is a substantial editable Android migration, **not full legacy feature parity**. Remaining work is listed in `AI_STUDIO_NATIVE_PROJECT.md`: Arabic predictive dictionaries/user dictionary, complete composing/selection/cursor and swipe behavior, the entire legacy remote theme catalogue/download/install flow, every legacy home action and auxiliary settings screen, complete preference migration and physical-device validation.

## Import into Google AI Studio

1. Open Google AI Studio Build.
2. Select **Android** as the platform, not Web.
3. Choose **Add files (+) → Import from GitHub**.
4. Select `anasgdxj/Prince-Anas-Keyboard` and branch `feat/official-update-center`.
5. Confirm that Code view opens root `settings.gradle.kts` and the `app/` module.
6. Keep the project in Android mode. Do not replace it with React, Vite, HTML, PWA or WebView.
7. Make edits in Kotlin/Compose and native Android layers; retain the application ID and IME registration contracts below.

## Native app contract

- App: Prince Anas Keyboard / كيبورد البرنس أنس
- Application ID: `com.anasgdxj.princekeyboard`
- Language/UI: Kotlin + Jetpack Compose
- IME: `com.anasgdxj.princekeyboard.ime.PrinceKeyboardService`
- Permission: `android.permission.BIND_INPUT_METHOD`
- Official update channel: https://t.me/PrinceAnasApp_Official

## Build and validation

The source CI workflow `.github/workflows/native-android-source.yml` uses JDK 17, Android SDK 36, NDK 27.2 and Gradle 8.13. It builds the debug APK, runs Kotlin unit tests, checks four native ABIs and 16 KB ELF alignment, verifies dictionary hashes/JNI descriptors/IME manifest and runs host dictionary tests. It does not launch an emulator.

The debug APK is not signed with the release identity and must not overwrite an installed release. The signed candidate workflow `.github/workflows/native-android-release-candidate.yml` requires the existing release secrets and checks certificate SHA-256, application ID and version before uploading a test artifact. It does not publish a GitHub release.

## Migration and safety rules

1. Preserve `com.anasgdxj.princekeyboard` and the `BIND_INPUT_METHOD` service contract.
2. Do not commit keystores, signing passwords, API tokens or personal data.
3. Keep the legacy APK reconstruction workflow until source parity, signing continuity and physical-device behavior are verified.
4. Never describe a successful CI build as proof of real-device input behavior.
5. Keep migration gaps documented; do not substitute UI-only mockups for keyboard/database behavior.
