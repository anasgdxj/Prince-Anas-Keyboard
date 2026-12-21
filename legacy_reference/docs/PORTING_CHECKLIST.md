# Legacy Feature Porting Checklist

This checklist compares the original app behavior recorded in `UI_FUNCTION_MAP.md` with the current Kotlin/Compose project. It is intentionally conservative: "present" means corresponding source exists; it does not mean physical-device behavior has been accepted.

Legend:
- [x] Source-level implementation present in current project.
- [~] Partial implementation; behavior or compatibility remains.
- [ ] Not yet ported or not yet verified.

## 1. Launcher, setup and navigation

- [x] Android launcher activity and native Compose app shell.
- [x] Setup screen opens Android input-method settings and the IME picker.
- [x] Setup screen reads live enabled/selected IME status on resume.
- [~] The verified legacy `click` preference file and `click` / `Checkbox1` keys (including `click="2"` to return to setup) are read and migrated into the native settings store without deleting the original file. Other `click1` and splash preference flows remain unported.
- [~] Preserve splash preferences `color` and keys `colour`, `colourBackgrund`, `colourText`. They are documented, but no verified migration is present.
- [ ] Port all nine legacy HomeActivity action handlers and their individual destinations. Current Compose home screen has six direct navigation items; do not treat them as equivalent without mapping each old action.
- [ ] Port legacy home custom dialogs (`dilaog`, `dialog1`, `call`, `dialog_1`) after identifying each handler's actual behavior.
- [ ] Port the explicit legacy route back to first-run setup and the original preference reset semantics.
- [ ] Verify first-run flow and navigation on a physical Android device.

## 2. Keyboard runtime and input engine

- [x] Register a system-wide `InputMethodService` with `BIND_INPUT_METHOD`, `android.view.InputMethod`, and `@xml/method`.
- [x] Arabic and English visual layouts, symbols, shift, space, delete and enter actions.
- [x] Optional Arabic quick diacritics strip (10 marks/phrases) with commits routed through the real InputConnection and hidden for sensitive editors.
- [x] Optional English sentence auto-capitalization and double-space period conversion, covered by deterministic unit tests.
- [x] Key output through Android `InputConnection`.
- [x] English binary dictionary assets and a Kotlin fallback reader.
- [x] Native LatinIME C++ source and JNI registration bridge are in the active `app/src/main/cpp/latinime_legacy/` source tree.
- [~] Native loading and dictionary calls are implemented in source; CI must verify both native ABIs and on-device runtime must confirm the JNI engine is actually active.
- [~] English proximity suggestions/correction are implemented; verify scoring and touch-coordinate behavior on device.
- [x] Suggestions are disabled for password, email, URL, numeric and app-managed completion fields; AutoText expansion is restricted to ordinary text fields and respects `IME_FLAG_NO_PERSONALIZED_LEARNING`.
- [x] Candidate selection and deletion verify the composing word against the live cursor/selection before modifying text; stale candidates are discarded after cursor movement.
- [~] Candidate selection supports Arabic prefix completions and English LatinIME suggestions; broader legacy composing and editor-action behavior still needs physical-device verification.
- [~] Arabic prefix suggestions are backed by a bundled ~10k-word MSA frequency list (CC BY 4.0, attributed in `ARABIC_DICTIONARY_LICENSE.txt`). This is not a morphological analyser, dialect lexicon, typo-correction model or contextual bigram model.
- [~] Optional English swipe typing is implemented behind a disabled-by-default setting and is persisted/restored in app backups. It is a basic proximity-path prototype, not full legacy gesture parity; Arabic swipe and the complete original gesture preference set remain unported.
- [ ] Port voice input if the corresponding original service and permissions are still available and desired.
- [ ] Port legacy candidate-strip, key repeat/press timing, popup, and key-hitbox semantics.
- [ ] Verify typing in multiple external apps, password fields, search fields, multiline editors and RTL contexts on a physical device.

## 3. Settings and preferences

- [x] Current settings screen includes suggestions, number row, vibration, sound and key height.
- [x] Startup language preference Arabic/English.
- [x] Auto-capitalization, double-space period and Arabic diacritics-row settings are persisted and included in app backup; absent fields in older version-1 backups retain safe enabled defaults.
- [x] Local settings persistence in the current app's preferences store.
- [x] Theme indices 15–19 are read from legacy default SharedPreferences as either String or numeric values and migrated into native settings. Selecting an internal theme writes its mapped legacy index when available and clears `external_skin` to preserve the original mutually exclusive internal/external skin behavior.
- [ ] Inventory and port all original settings groups: Appearance, Backup, Tweaks, Layout, Languages, Voice, Suggestions and Gestures.
- [ ] Preserve exact legacy preference filenames, keys, types and defaults where compatible.
- [~] One-time migration covers the verified first-run and theme-index types only. Remaining preference groups and rollback require an exact type/schema inventory; unknown values are deliberately left untouched.
- [x] Versioned JSON backup/restore includes keyboard settings, first-run state and shortcuts; import is schema/size validated, previewed, confirmed and uses Android's Storage Access Framework.
- [ ] Verify defaults and migration from a device with an existing legacy installation/data set.

## 4. Themes, skins and appearance

- [x] Six current local theme presets are defined and selectable in Compose.
- [x] Theme selection is persisted in the current settings store.
- [~] Legacy indices 15–19 are mapped to current preset IDs; this is only partial catalogue compatibility.
- [ ] Port the complete legacy built-in theme/skin catalogue and previews.
- [ ] Port remote theme catalog browsing, search/filter, preview and comments/ratings if those backend contracts remain available.
- [ ] Port safe theme package download and install flow, including the distinction between appearance theme files (`st="t"`) and keyboard skin APKs (`st="ty"`).
- [ ] Preserve/port original skin selection behavior and preference keys `pref_keyboard_layout_20100902` and `external_skin`.
- [ ] Preserve/port legacy theme storage formats and compatibility paths only after validation: `/Prince Fahd/Themes Main/`, `/Prince Fahd/Themes K.Y/`, and `.fahd`.
- [ ] Add theme preview and keyboard-service refresh tests; verify persistence after force-stop/reboot.

## 5. Shortcuts and text expansion

- [x] Current auto-text shortcut CRUD is implemented in the native project.
- [x] Shortcut expansion on space is wired into the live IME service.
- [x] JSON and CSV shortcut import/export using Android's Storage Access Framework.
- [~] Verify import of historical legacy shortcut data and malformed/large files.
- [ ] Add data migration from the original AutoText storage format once its exact schema has been extracted.

## 6. About, social links and update centre

- [x] About screen has Telegram, Instagram and YouTube links.
- [x] Update centre checks the latest GitHub release over HTTPS and validates trusted release/APK URL hosts and paths.
- [~] Verify the Telegram shortcut hub, social link taps, APK download handling, version comparison and release-notes rendering on device.
- [ ] Restore any legacy policy/terms content and confirm authoritative text before exposing it.

## 7. Build, signing and delivery

- [x] Root Gradle/Kotlin Android project.
- [x] Application ID and namespace set to `com.anasgdxj.princekeyboard`.
- [x] CMake target configured for `arm64-v8a` and `armeabi-v7a`.
- [x] Release build is intentionally unsigned until the owner's existing signing key is supplied securely.
- [x] Generated Gradle/CMake caches and Python bytecode are excluded from Git.
- [x] GitHub Actions validation workflow completed successfully for commit `316f18acf2a9b478f1c4c86891cade90bbc94a93` (run 32): unit tests, Debug APK build, application identity, IME metadata, JNI libraries for both ABIs and dictionary assets verified.
- [ ] Verify the original release certificate fingerprint and keystore continuity from secure release secrets before preparing an update APK.
- [ ] Test installation/update on a real device with the existing app; never uninstall or replace the installed release with a Debug-signed APK.

## 8. Required acceptance evidence

A feature is accepted only when its evidence is recorded separately as:
1. Source implemented.
2. Unit/UI test passed.
3. CI build and package inspection passed.
4. Physical-device test passed (where interaction with Android IME/system behavior is involved).

Do not report full legacy parity until all applicable items above are complete and evidence is attached.

## 9. Latest validation evidence

- [x] CI run 34 completed successfully for commit `c602f5d90d2e457280539db8cabe2b2784e1d453`: Gradle unit tests, Debug APK assembly, application identity, IME metadata, native library and dictionary checks passed.
- [x] Key click audio work is bounded to one queued event so rapid typing does not accumulate stale click sounds; the unit test exercises a burst of 1,000 feedback events and verifies the queue bound.
- [ ] Physical-device audio/vibration latency, user preference behavior, and IME lifecycle still require testing on Android hardware.
- [ ] The successful CI artifact is a Debug APK only. It is not a signed release update and must not be installed over an existing production-signed app.


## 10. Legacy V8 feature inventory and current native rebuild

The public release archive describes four keyboard content sections (girls, boys, copy/paste, and V3), more than 80 decoration patterns with 24 choices per section and per-pattern enable/disable, Arabic and foreign decorations, rare symbols, dual emoticons/emoji, Arabic and English shortcuts, and separate keyboard/app theme stores. The native app now has a first rebuild of four grouped decoration catalogues with 24 options each (96 total), per-style persisted enable/disable, 25 quick emoticons, Arabic-letter variants, Latin mathematical alphabets, tatweel and manual diacritics. This is a newly implemented catalogue based on the documented feature scope, not a byte-for-byte import of the unavailable old asset database.

Source archive: https://t.me/keyboard_fahd/27 and https://t.me/s/keyboard_fahd?before=45.
The V8 APK link published from the old host (https://princefahdapp.com/PrinceFahdV8/Prince_Fahd_V8_IOS.apk) could not be fetched in this environment because the hostname failed DNS resolution during inspection. The old SheetDB endpoints also returned Invalid grant; remote theme stores, original per-style datasets and backend flows therefore remain pending rather than being represented as working features.


## 11. Native emoji keyboard

- [x] Add an emoji mode button on letter and symbol keyboard layouts.
- [x] Provide six selectable emoji categories (smileys, people/gestures, animals, food, travel and activities/symbols) with 216 built-in emoji entries.
- [x] Commit selected emoji directly through the active InputConnection; return to letters and switch to symbols without leaving emoji mode stuck.
- [x] Disable word suggestions, number row and English swipe tracking while the emoji panel is active.
- [x] Add test hooks and integration coverage for emoji category navigation, emoji commit, and mode transitions.
- [ ] Physical-device verification of emoji font coverage, clipboard behavior and grapheme deletion in target Android apps remains required.
- [ ] Original V8 artwork, full historical emoji inventory and exact original category ordering are not yet imported.


## 12. Directional keyboard gestures

- [x] Restore the original four direction preference keys: `swipe_right`, `swipe_left`, `swipe_up`, `swipe_down`.
- [x] Translate a conservative set of known old Arabic/English gesture labels; unknown labels are not guessed or deleted from legacy preferences.
- [x] Add per-direction action pickers and persist their selections in native settings.
- [x] Include the four actions in the JSON backup format; older backups without the gesture object continue to restore with gestures disabled.
- [x] Implement the supported actions: delete previous word, open app settings, hide keyboard, paste clipboard text, accept first suggestion, switch language, move cursor, switch symbols, and toggle caps.
- [x] Prevent clipboard gesture paste into password, email, URL and non-text editors.
- [x] Add directional drag recognition with a movement threshold and dominant-axis detection. English swipe-to-type keeps priority when it recognizes a word of at least three letters.
- [ ] Legacy T9/compact/split layout and voice actions remain unavailable and are intentionally not offered as active gesture actions.
- [ ] Verify all four gestures, editor actions and settings migration on a physical Android device.


## 13. Legacy clipboard history

- [x] Reuse the original private `Clipboard1.db` database and its `notes(note)` table without changing the historical schema.
- [x] Add an opt-in setting, disabled by default, for clipboard history capture.
- [x] Capture text only while the IME is visible in an ordinary text editor; avoid password, email, URL and non-text fields.
- [x] Display recent entries in a horizontally scrollable keyboard strip, insert by tap and delete an individual entry by long-press.
- [x] Bound individual entry size and use parameterized database statements for inserts/deletes.
- [x] Add tests for reading the original SQLite schema, quote-safe strings, deduplication order, deletion, clearing, default-off behavior and sensitive-editor exclusion.
- [ ] Physical-device verification of Android clipboard listener lifecycle, system privacy indicators and legacy history availability after an in-place signed update is required.


## 14. Legacy voice input

- [x] Add an explicit opt-in voice-input preference, disabled by default.
- [x] Declare the microphone permission and request it from the visible app Settings activity, not from the background input service.
- [x] Add a microphone key to the live keyboard surface; recognition starts only after the user presses it.
- [x] Use Android `SpeechRecognizer` and `RecognizerIntent` for Arabic or English free-form recognition, then commit the first recognized result at the active cursor.
- [x] Cancel and destroy the recognition session when the user stops it or the input view is hidden/destroyed.
- [x] Block voice recognition in password, email, URL, numeric and non-text editor fields.
- [x] Expose voice start as a supported directional gesture and translate the known legacy `gesture_start_voice` action label.
- [x] Include the opt-in flag in app backup while treating older backups as disabled.
- [ ] Physical-device verification is still required for installed recognition providers, language models, microphone permission prompts and result quality; no voice session was run in CI.


## 15. Android speech-recognition package visibility

- [x] Declare the `android.speech.RecognitionService` intent under the manifest `<queries>` element so Android 11+ package visibility restrictions do not hide installed speech-recognition providers from `SpeechRecognizer.isRecognitionAvailable()`.
- [ ] Physical-device verification is still required with the actual speech-recognition provider installed on the user's device.


## 16. Original nine-action Home menu

- [x] Restore an accessible additional-actions menu containing all nine original Home actions.
- [x] Map the built-in appearance action to the native theme gallery and refresh action to the current GitHub update centre.
- [x] Rebuild the setup/home reset confirmation with the exact legacy preference scope (`color`, `click`, `click1`, `view`); keyboard settings, shortcuts and clipboard history are retained.
- [x] Recreate current privacy and terms summaries for the features that now exist, rather than copying the old placeholder text or developer identity.
- [x] Explain that the legacy remote keyboard-theme store, dynamic external link, app catalogue and feedback POST endpoint are unavailable because their old server is no longer reachable; the feedback action provides the official Telegram channel as a manual alternative.
- [x] Add source-level checks for the nine action entries and the selective reset behavior.
- [ ] Physical-device verification of the dialog, confirmation, Telegram handoff and resulting first-run setup is still required.
