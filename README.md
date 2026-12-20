# Prince Anas Keyboard — كيبورد البرنس أنس

Editable native Android keyboard project for **Prince Anas Keyboard**.

- Application ID: `com.anasgdxj.princekeyboard`
- Display name: `كيبورد البرنس أنس`
- Native source: `app/src/main/`
- Google AI Studio import: [AI_STUDIO_IMPORT.md](AI_STUDIO_IMPORT.md)
- Verified migration status: [AI_STUDIO_NATIVE_PROJECT.md](AI_STUDIO_NATIVE_PROJECT.md)
- Official updates: https://t.me/PrinceAnasApp_Official

## Native functionality

The root project is Kotlin + Jetpack Compose and registers a real Android `InputMethodService`. It includes Arabic/English input, symbols, optional number row, shift, deletion and editor actions. The original LatinIME C++ engine is built through CMake; both original English dictionaries are verified by size, signature and SHA-256, installed into app-private storage and opened through JNI. English proximity candidates are requested while typing and next-word bigrams are queried after a space.

The dashboard provides activation, input settings, four bundled keyboard themes, basic shortcut CRUD/expansion against the historic `autotext.db` schema, and official social links. Sound, haptics, key height, number-row visibility, theme selection and suggestion enablement are connected to the keyboard UI.

## Validation and release boundary

- Native source CI: [workflow](.github/workflows/native-android-source.yml)
- Manual signed device-test candidate: [workflow](.github/workflows/native-android-release-candidate.yml)
- Legacy APK reconstruction fallback: [workflow](.github/workflows/decompile-legacy-apk.yml)

Source CI and host dictionary tests have passed. Host tests do not replace physical-device testing. The candidate workflow checks that the persistent release certificate matches the known Prince Anas identity before uploading an artifact; it does not publish a release.

**Not yet full parity:** Arabic prediction/user dictionary, raw touch-coordinate processing, swipe typing, the full remote theme catalogue and downloadable skin APKs, all legacy screens and nine home actions, advanced shortcut import/export, full legacy preference migration and real-device verification remain. Do not install the unsigned debug APK over an existing release or publish the native candidate until these gaps and device behavior are reviewed.
