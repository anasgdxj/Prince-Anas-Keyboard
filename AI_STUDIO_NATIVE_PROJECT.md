# Native Android source migration status

## Implemented in this source milestone
- Root Android Gradle project using Kotlin and Jetpack Compose.
- Native launcher/setup screen.
- Android IME service registration with `BIND_INPUT_METHOD`.
- Arabic and English key rows.
- Text insertion through `InputConnection.commitText`.
- Backspace through `deleteSurroundingTextInCodePoints`.
- Enter key dispatches the active editor action when supported, with newline fallback.
- Space, language switching and basic shift behavior.
- Arabic/English layout preference persists across keyboard view recreation.
- Original LatinIME C++ dictionary engine is included through the existing CMake target and is configured for armeabi-v7a, arm64-v8a, x86 and x86_64.
- Kotlin JNI compatibility classes expose the original BinaryDictionary and ProximityInfo native registration contracts.
- Separate source-build CI workflow; no emulator is used.
- CI verifies the exact Kotlin/JNI method descriptors, IME manifest registration, both original dictionary payloads and hashes, four packaged ABIs and 16 KB ELF LOAD alignment.

## Not yet migrated from the legacy runtime
- Original keyboard rendering/gestures, composing, cursor movement and selection handling.
- Full legacy theme catalogue, skin selection, height/size settings and preference persistence.
- Autotext database and editor integration.
- Legacy home/setup/about/shortcuts screens and dialogs.
- Remote theme catalogue, comments, rating and related server contracts.
- The two original binary dictionaries are committed in `app/src/main/assets/dictionaries/`; the installer checks their exact size, LatinIME signature and SHA-256 before copying them to private storage.
- The Kotlin `LegacyLatinImeEngine` facade manages dictionary/proximity handles, suggestions, bigrams and word validation.
- The live IME service verifies and installs both dictionary assets, currently opens the primary English dictionary, and requests bigram candidates after an English word and a space; the candidate strip replaces the separator before inserting the selected next word. The secondary dictionary is staged but is not yet opened by the JNI facade.
- Full keystroke proximity-based corrections, secondary dictionary integration, user dictionary and physical-device validation remain pending.

## Release safety
The original JNI engine is compiled as part of the editable Android module. CI has verified all four ABI libraries, their 16 KB ELF LOAD alignment, Kotlin/JNI descriptors and the IME manifest. This project still builds a debug APK for source validation. It must not replace an installed release until feature parity, release signing certificate match, ABI checks and physical-device tests are complete. The legacy reconstruction pipeline remains the production fallback during migration.


## Legacy dictionary asset inventory (verified 2026-12-20)

The latest legacy reconstruction artifact contains two actual LatinIME binary dictionary payloads. Despite their historical `.mp3` resource names, both begin with the LatinIME binary dictionary signature `78 B1 01 00`; they are not audio assets.

| Legacy APK resource | Size (bytes) | SHA-256 |
|---|---:|---|
| `res/raw/en_binary.mp3` | 469,463 | `125b9695260f5c48ea6554ee5a2292ee0c3ff36bf8edc55882a3e5a7903dce6c` |
| `res/raw-en/en_binary.mp3` | 777,747 | `45d8dba3ef4a08ed417b378ae1f0facb6452a2778c697aa006161fec0221b1d0` |

The legacy pipeline's AddressSanitizer/UndefinedBehaviorSanitizer engine report records successful tests for both extracted dictionaries: 70,509 and 75,405 enumerated words respectively, with the exact-typing and neighbour-key correction thresholds passing.

Both payloads are now committed under `app/src/main/assets/dictionaries/` as `raw_en_binary.dict` and `raw-en_en_binary.dict`, preserving the exact bytes and the SHA-256 values above. `LegacyLatinImeDictionaryAssets` installs them into app-private storage and rechecks size, LatinIME signature and SHA-256 before returning file handles. The service has not yet been connected to live dictionary suggestions.
