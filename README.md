# Prince Anas Keyboard — كيبورد البرنس أنس

Editable native Android keyboard project for **Prince Anas Keyboard**.

- Application ID: `com.anasgdxj.princekeyboard`
- Display name: `كيبورد البرنس أنس`
- Native source: `app/src/main/`
- Google AI Studio import: [AI_STUDIO_IMPORT.md](AI_STUDIO_IMPORT.md)
- Migration status: [AI_STUDIO_NATIVE_PROJECT.md](AI_STUDIO_NATIVE_PROJECT.md)
- Official updates: https://t.me/PrinceAnasApp_Official

## Native functionality

The root project is Kotlin + Jetpack Compose and registers a real Android `InputMethodService`. It includes Arabic/English input, symbols, optional number row, shift, deletion and editor actions. The original LatinIME C++ engine is built through CMake; both original English dictionaries are verified by size, signature and SHA-256, installed into app-private storage and opened through JNI. English proximity candidates are requested while typing using actual key-surface tap coordinates. Bigrams are queried after a space but remain supplementary because the packaged bigram tables are sparse.

The dashboard provides legacy-aware first-run setup, keyboard activation, a live typing test field, an Arabic/English start-language selector, input settings, six local keyboard appearances with five legacy skin-index mappings, shortcut CRUD/expansion against the historic `autotext.db` schema, JSON/CSV import/export and an About page. Sound, haptics, key height, number-row visibility, theme selection and suggestion enablement are connected to the keyboard UI. The update centre checks latest public GitHub release metadata over HTTPS, compares version tags, validates official APK asset URLs and offers a user-controlled download.

## Validation and release boundary

- Native source CI: [workflow](.github/workflows/native-android-source.yml)
- Signed device-test candidate: [workflow](.github/workflows/native-android-release-candidate.yml)
- Legacy APK reconstruction fallback: [workflow](.github/workflows/decompile-legacy-apk.yml)

Earlier native source and dictionary-engine CI passed. The latest source changes also add Kotlin unit tests; check the current Actions run before treating them as passed. Host tests do not replace physical-device testing. The signed candidate workflow requires the persistent signing secrets and checks the expected certificate SHA-256 before uploading an artifact; it does not publish a release.

**Not yet full parity:** Arabic prediction/user dictionary, swipe typing and complete composing/selection/cursor behavior, the complete remote theme catalogue and downloadable skin APKs, all nine opaque legacy home actions and auxiliary settings screens, full legacy preference migration and real-device verification remain. Do not install an unsigned debug APK over an existing release or publish the native candidate until those gaps and device behavior are reviewed.
