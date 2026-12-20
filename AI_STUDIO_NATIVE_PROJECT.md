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
- Both original English dictionaries are bundled under `app/src/main/assets/dictionaries/`. The installer checks each asset's exact size, LatinIME signature and SHA-256 before copying it to app-private storage.
- The live English keyboard builds a proximity grid from its key layout, requests dictionary candidates as letters are typed and allows a candidate to replace the typed word.
- The live service opens both original dictionaries through separate JNI handles and requests next-word bigram candidates after an English word and a space. These bigram results are sparse in the bundled dictionaries.
- Separate source-build CI workflow; no emulator is used.
- CI verifies the APK build, exact Kotlin/JNI method descriptors, IME manifest registration, both dictionary payloads and hashes, four packaged ABIs, 16 KB ELF LOAD alignment and host C++ dictionary tests under ASan/UBSan.

## Verification results (CI run 50655904152)
- Android Gradle build: **passed**.
- Host LatinIME tests under AddressSanitizer/UndefinedBehaviorSanitizer: **2/2 passed**.
- Original dictionary A: 70,509 words enumerated; all 70,509 accepted by `isValidWord`; 330/400 sampled exact typings produced candidates; 383/387 neighbour-key typo samples corrected to the intended word.
- Original dictionary B: 75,405 words enumerated; all 75,405 accepted by `isValidWord`; 351/400 sampled exact typings produced candidates; 376/378 neighbour-key typo samples corrected to the intended word.
- Bigram sampling: 0 results for 500 sampled words from dictionary A and 1 result for dictionary B. Do not depend on next-word suggestions as the primary prediction experience.
- JNI descriptors, IME manifest, packaged native libraries and 16 KB ELF LOAD alignment: **passed**.

## Not yet migrated from the legacy runtime
- Full legacy keyboard rendering, gestures, composing behavior, cursor movement and selection handling.
- True touch-coordinate capture. Current proximity positions are derived from the center of the clicked key; this is not a full touch-tracking implementation.
- Arabic predictive dictionaries and a user dictionary.
- Full legacy theme catalogue, skin selection, keyboard height/size settings and complete preference persistence.
- Autotext database and editor integration.
- Legacy home/setup/about/shortcuts screens and dialogs.
- Remote theme catalogue, comments, rating and related server contracts.
- Physical-device validation of typing, suggestions, key geometry, service lifecycle and startup performance.
- Complete feature parity with the legacy APK.

## Release safety
The original JNI engine is compiled as part of the editable Android module. CI has verified all four ABI libraries, their 16 KB ELF LOAD alignment, Kotlin/JNI descriptors, both dictionary payloads and the IME manifest. This project still builds a debug APK for source validation. It must not replace an installed release until feature parity, release signing certificate match, ABI checks and physical-device tests are complete. The legacy reconstruction pipeline remains the production fallback during migration.

## Legacy dictionary asset inventory (verified 2026-12-20)

The original APK contains two LatinIME binary dictionary payloads. Despite their historical `.mp3` resource names, both begin with the LatinIME binary dictionary signature `78 B1 01 00`; they are not audio assets.

| Legacy APK resource | Size (bytes) | SHA-256 |
|---|---:|---|
| `res/raw/en_binary.mp3` | 469,463 | `125b9695260f5c48ea6554ee5a2292ee0c3ff36bf8edc55882a3e5a7903dce6c` |
| `res/raw-en/en_binary.mp3` | 777,747 | `45d8dba3ef4a08ed417b378ae1f0facb6452a2778c697aa006161fec0221b1d0` |

Both payloads are committed as `raw_en_binary.dict` and `raw-en_en_binary.dict`. Their byte content is preserved exactly and CI rechecks their size, signature and SHA-256 both inside the APK and against the host C++ engine.
