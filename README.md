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

The native source project is an initial functional slice, not yet a full source-level port of all features in the legacy APK. The original C++ LatinIME dictionary engine is compiled through CMake and exposed through Kotlin JNI compatibility classes. Both original English dictionaries are committed, hash-verified and opened by the IME. Live English keystroke correction candidates are wired; host ASan/UBSan tests passed with 383/387 and 376/378 neighbour-key corrections on sampled words. Next-word bigram results are sparse (0 and 1 results over 500 sampled words). Arabic prediction, the user dictionary, legacy themes/settings, autotext, auxiliary screens and remote services remain pending, and physical-device typing is not yet verified. Do not treat the debug build as a release update.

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
