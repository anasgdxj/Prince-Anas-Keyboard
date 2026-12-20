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

The native source includes an actual Android `InputMethodService`, Arabic/English entry, English proximity suggestions, a local settings page, four built-in keyboard appearances and basic shortcut CRUD/expansion. Both original English dictionaries are opened through separate native handles. CI builds the project and runs host C++ dictionary tests under ASan/UBSan.

This is a working native migration milestone, **not full source-level feature parity**. See `AI_STUDIO_NATIVE_PROJECT.md` for verified results and remaining work. Arabic prediction, raw touch-coordinate tracking, swipe typing, the complete remote theme catalogue, all legacy screens/actions, advanced shortcut import/export, legacy preference migration and physical-device validation remain pending.

## Import into Google AI Studio

1. Open Google AI Studio Build.
2. Select **Android** as the platform, not Web.
3. Choose **Add files (+) → Import from GitHub**.
4. Select `anasgdxj/Prince-Anas-Keyboard` and branch `feat/official-update-center`.
5. Confirm that Code view opens the root `settings.gradle.kts` and the `app/` module.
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

The source CI workflow `.github/workflows/native-android-source.yml` uses JDK 17, Android SDK 36, NDK 27.2 and Gradle 8.13. It builds the debug APK, checks four native ABIs and 16 KB ELF alignment, verifies dictionary hashes/JNI descriptors/IME manifest and runs host dictionary tests. It does not launch an emulator.

The debug APK is not signed with the release identity and must not overwrite an installed release. The manual workflow `.github/workflows/native-android-release-candidate.yml` is for a signed physical-device upgrade test; it requires the existing release secrets and checks certificate SHA-256, application ID and version before uploading an artifact. It does not publish a GitHub release.

## Migration and safety rules

1. Preserve `com.anasgdxj.princekeyboard` and the `BIND_INPUT_METHOD` service contract.
2. Do not commit keystores, signing passwords, API tokens or personal data.
3. Keep the legacy APK reconstruction workflow until source parity, signing continuity and physical-device behavior are verified.
4. Never describe a successful CI build as proof of real-device input behavior.
5. Keep migration gaps documented; do not substitute UI-only mockups for keyboard/database behavior.
