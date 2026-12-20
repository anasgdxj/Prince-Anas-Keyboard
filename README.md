# Prince Anas Keyboard — كيبورد البرنس أنس

Native Android keyboard project for **Prince Anas Keyboard**.

## Native Android source project

The repository now includes an editable root-level Kotlin/Jetpack Compose Android project in `app/`. It registers a real Android input method service and provides a basic Arabic/English keyboard path.

- Application ID: `com.anasgdxj.princekeyboard`
- Display name: `كيبورد البرنس أنس`
- Native source: `app/src/main/`
- Google AI Studio instructions: [AI_STUDIO_IMPORT.md](AI_STUDIO_IMPORT.md)
- Native migration status: [AI_STUDIO_NATIVE_PROJECT.md](AI_STUDIO_NATIVE_PROJECT.md)

## Important migration boundary

The native source project is an initial functional slice, not yet a full source-level port of all features in the legacy APK. The original C++ LatinIME dictionary engine is configured in the Android CMake build with Kotlin JNI compatibility classes. Both original dictionary payloads are committed and verified at runtime before installation; the IME currently displays English next-word bigram candidates from both dictionaries. Full keystroke prediction/correction, user dictionary, legacy theme catalogue/settings, autotext database/editor, auxiliary activities and remote services remain pending. Do not treat the debug build as a release update.

The original APK reconstruction pipeline remains available in `.github/workflows/decompile-legacy-apk.yml` and `modern_app/` until native feature parity and release-signature compatibility are verified.

## Google AI Studio

1. Select Android mode in Google AI Studio Build.
2. Import this GitHub repository and branch `feat/official-update-center`.
3. Confirm that Code view opens the root `settings.gradle.kts` and `app/` module.
4. Do not convert the app to a web project.

## CI

- `.github/workflows/native-android-source.yml`: compiles the editable native source project and validates the IME manifest. No emulator is used.
- `.github/workflows/decompile-legacy-apk.yml`: preserves the legacy APK reconstruction/release pipeline.

Official updates: https://t.me/PrinceAnasApp_Official
