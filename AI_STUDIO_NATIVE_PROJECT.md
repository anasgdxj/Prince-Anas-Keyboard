# Native Android source migration status

## Implemented in this source milestone
- Root Android Gradle project using Kotlin and Jetpack Compose.
- Native launcher/setup screen.
- Android IME service registration with `BIND_INPUT_METHOD`.
- Arabic and English key rows.
- Text insertion through `InputConnection.commitText`.
- Backspace through `deleteSurroundingTextInCodePoints`.
- Space, enter, language switching and basic shift behavior.
- Separate source-build CI workflow; no emulator is used.

## Not yet migrated from the legacy runtime
- Original binary dictionaries, prediction/candidate ranking and user dictionary.
- Original keyboard rendering/gestures, composing, cursor movement and selection handling.
- Full legacy theme catalogue, skin selection, height/size settings and preference persistence.
- Autotext database and editor integration.
- Legacy home/setup/about/shortcuts screens and dialogs.
- Remote theme catalogue, comments, rating and related server contracts.
- Complete JNI dictionary engine and all original ABI/runtime integration.

## Release safety
This project builds a debug APK for source validation. It must not replace an installed release until feature parity, release signing certificate match, ABI checks and physical-device tests are complete. The legacy reconstruction pipeline remains the production fallback during migration.
