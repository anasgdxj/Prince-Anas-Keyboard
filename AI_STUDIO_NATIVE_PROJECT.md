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
- The live English keyboard builds a proximity grid from the current Compose key layout, captures the actual press position relative to the keyboard root, requests JNI dictionary candidates while letters are typed and allows a candidate to replace the typed word.
- The live service opens both original dictionaries through separate JNI handles and requests next-word bigram candidates after an English word and a space. These bigram results are sparse in the bundled dictionaries.
- Separate source-build CI workflow; no emulator is used.
- CI verifies the APK build, exact Kotlin/JNI method descriptors, IME manifest registration, both dictionary payloads and hashes, four packaged ABIs, 16 KB ELF LOAD alignment and host C++ dictionary tests under ASan/UBSan.

## Previously verified engine results (CI run 50655904152)
- Android Gradle build: **passed**.
- Host LatinIME tests under AddressSanitizer/UndefinedBehaviorSanitizer: **2/2 passed**.
- Original dictionary A: 70,509 words enumerated; all 70,509 accepted by `isValidWord`; 330/400 sampled exact typings produced candidates; 383/387 neighbour-key typo samples corrected to the intended word.
- Original dictionary B: 75,405 words enumerated; all 75,405 accepted by `isValidWord`; 351/400 sampled exact typings produced candidates; 376/378 neighbour-key typo samples corrected to the intended word.
- Bigram sampling: 0 results for 500 sampled words from dictionary A and 1 result for dictionary B. Do not depend on next-word suggestions as the primary prediction experience.
- JNI descriptors, IME manifest, packaged native libraries and 16 KB ELF LOAD alignment: **passed**.

## Implemented in the editable Kotlin project

- Native Jetpack Compose dashboard with activation, IME picker, direct typing test field and language-start selector (Arabic/English).
- Arabic and English typing, symbols panel, optional number row, shift, space, delete and editor-action/newline handling.
- Original LatinIME JNI engine, both hash-verified English dictionaries and four ABI builds.
- English keystroke suggestions using the actual tap coordinates on the key surface and a keyboard-root proximity grid. Swipe typing and full multi-touch tracking are not implemented.
- Next-word bigram lookup after a space. The bundled bigram tables are sparse, so this remains supplementary.
- Local settings for suggestions, sound, haptic feedback, number row and key height, saved in `keyboard_settings`; settings are refreshed on each keyboard view opening.
- Six built-in appearances (midnight, carbon, ceramic, twilight, monochrome and pink), with compatibility writes to legacy `pref_keyboard_layout_20100902` / `external_skin` keys, stored in `keyboard_settings`.
- Shortcut editor (add, edit and delete) using the historic `autotext.db` filename and `autotext` table, plus runtime expansion after a shortcut and space. JSON/CSV import and export are included, with a 2 MiB import cap, 5,000-entry limit, validation and transactional merge.
- First-run setup preserves the legacy `click` preference and the About page includes the official Prince Anas Telegram, Instagram and YouTube destinations.
- Update center reads the latest public GitHub release metadata over HTTPS, compares the published tag to the installed version, validates GitHub release and APK asset URLs, and offers a user-initiated browser download. APK installation is not automated.
- Manual/automatic signed device-test workflow. It uploads a candidate only when release secrets are present and the certificate SHA-256, application ID and version match the previously verified Prince Anas signing contract.
- Kotlin unit tests cover CSV codec validation and proximity-layout geometry.

## Verified build and engine results (CI run 50655904152)

- Android Gradle debug build: **passed**.
- Host LatinIME tests under AddressSanitizer/UndefinedBehaviorSanitizer: **2/2 passed**.
- Dictionary A: 70,509 words enumerated; 383/387 sampled neighbour-key mistakes corrected to the intended word.
- Dictionary B: 75,405 words enumerated; 376/378 sampled neighbour-key mistakes corrected to the intended word.
- JNI descriptors, IME manifest, both dictionary payloads, four packaged ABIs and 16 KB ELF LOAD alignment: **passed**.

## Not yet migrated from the legacy runtime
- Full legacy keyboard rendering, gestures, composing behavior, cursor movement and selection handling.
- Full multi-touch/swipe tracking, composing/selection/cursor movement and gesture parity with the legacy keyboard.
- Arabic predictive dictionaries and a user dictionary.
- The full remote legacy theme catalogue, remote theme downloads, external skin APK installation and migration of every legacy preference key. The six local appearances map five legacy built-in skin indices; decorative fonts and additional languages are not present in the native engine.
- Original legacy AutoText editor dialogs and migration audit for every stored database variant. Basic CRUD plus JSON/CSV import/export and shortcut expansion are implemented in the new screen.
- The complete legacy home action menu, all nine original dialog actions, original setup flow, every auxiliary screen and legacy About interaction layout.
- Remote theme catalogue, comments, rating and related server contracts.
- Physical-device validation of typing, suggestions, key geometry, shortcut persistence against an installed legacy version, service lifecycle and startup performance.
- Complete feature parity with the legacy APK.

## Release safety
The original JNI engine is compiled as part of the editable Android module. CI verifies all four ABI libraries, their 16 KB ELF LOAD alignment, Kotlin/JNI descriptors, both dictionary payloads and the IME manifest. The new manual workflow `.github/workflows/native-android-release-candidate.yml` signs a device-test candidate with existing release secrets and refuses upload unless its certificate fingerprint and package/version contract match. It is not a public release; verify it on a physical device and complete the listed parity work first. The legacy reconstruction pipeline remains available as fallback.

## Legacy dictionary asset inventory (verified 2026-12-20)

The original APK contains two LatinIME binary dictionary payloads. Despite their historical `.mp3` resource names, both begin with the LatinIME binary dictionary signature `78 B1 01 00`; they are not audio assets.

| Legacy APK resource | Size (bytes) | SHA-256 |
|---|---:|---|
| `res/raw/en_binary.mp3` | 469,463 | `125b9695260f5c48ea6554ee5a2292ee0c3ff36bf8edc55882a3e5a7903dce6c` |
| `res/raw-en/en_binary.mp3` | 777,747 | `45d8dba3ef4a08ed417b378ae1f0facb6452a2778c697aa006161fec0221b1d0` |

Both payloads are committed as `raw_en_binary.dict` and `raw-en_en_binary.dict`. Their byte content is preserved exactly and CI rechecks their size, signature and SHA-256 both inside the APK and against the host C++ engine.
