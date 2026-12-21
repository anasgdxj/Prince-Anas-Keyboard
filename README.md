# كيبورد البرنس أنس — Prince Anas Keyboard (Android)

An Arabic and English keyboard studio rewritten natively in **Kotlin** and **Jetpack Compose** with Material Design 3.

## Features

- **System-Wide Android Keyboard (`InputMethodService`)**: Registered in `AndroidManifest.xml` with `BIND_INPUT_METHOD` and `res/xml/method.xml` (`ar` and `en_US` subtypes), rendered via Jetpack Compose and writing into other apps via `InputConnection`.
- **Live Interactive Keyboard Surface**: Shared `KeyboardSurface` composable with Arabic and English QWERTY layouts, symbols mode, Shift toggle, optional number row, adjustable key height (40–60 dp), haptic vibration, and synthesized key click audio feedback.
- **Offline English Dictionary Engine**: English uses the original AOSP LatinIME C++/JNI engine through `libjni_latinime_pt2_new.so` when the library loads successfully. A pure-Kotlin LatinIME-format reader is retained as a fallback (including for host-side tests). The two original binary dictionaries (`raw_en_binary.dict` and `raw-en_en_binary.dict`) are English-only.
- **Offline Arabic Suggestions**: Arabic uses a separate 10,000-entry Modern Standard Arabic (MSA) newswire frequency vocabulary for prefix completion. It is bundled locally and works without network access. It is not a morphology engine, dialect lexicon, typo-correction system or contextual bigram model. Source and CC BY 4.0 attribution are documented in `app/src/main/assets/dictionaries/ARABIC_DICTIONARY_LICENSE.txt`.
- **6 Built-in Themes**: Midnight Navy (`الليل الملكي`), Carbon Black (`أسود كربوني`), Ceramic White (`أبيض خزفي`), Twilight (`ألوان الشفق`), Monochrome (`أبيض وأسود`), and Soft Pink (`وردي هادئ`), preserving legacy theme index compatibility.
- **Text Shortcuts & App Backup**: Add, edit, delete, and search saved text expansions by trigger or expansion; automatic expansion on Space is limited to safe normal text fields and does not expand a selected token. JSON/CSV import is bounded to 2 MiB and export is supported; versioned full-app backup/restore covers settings, first-run state and shortcuts.
- **Arabic Text Decorations**: Four sections with 96 configurable styles, quick-copy emoticons, Arabic character variants, Latin Unicode styles, tatweel and diacritic tools. Disabled styles can be re-enabled together with Reset All.
- **Expanded Symbol Keyboard**: A second symbols page adds 30 rare typographic, currency, mathematical and arrow symbols. Both pages are part of the actual shared keyboard surface.
- **Direct Feature Access**: Decorations and shortcuts can be opened from the app navigation and from dedicated actions in the live keyboard strip. These actions must remain functional in both the app preview and system IME.
- **Language & System IME Setup**: Choose default startup language (Arabic or English), open Android Input Method Settings, and launch the system Input Method Picker with live enabled/selected status indicators.
- **GitHub Release Update Center**: Checks `https://api.github.com/repos/anasgdxj/Prince-Anas-Keyboard/releases/latest` over HTTPS with trusted URL verification for release pages and APK downloads.
- **Identity & Release Signing**: Uses `namespace = "com.anasgdxj.princekeyboard"` and `applicationId = "com.anasgdxj.princekeyboard"`. Release builds are intentionally unsigned until the original release keystore is supplied.

## Project Structure

- `app/src/main/java/com/anasgdxj/princekeyboard/MainActivity.kt` — App shell, edge-to-edge RTL layout, adaptive split/stacked studio view, and navigation.
- `app/src/main/java/com/anasgdxj/princekeyboard/ime/` — `PrinceAnasInputMethodService` (Compose-backed IME) and `ImeStatusHelper`.
- `app/src/main/java/com/anasgdxj/princekeyboard/ui/` — ViewModel, Material 3 theme, shared `KeyboardSurface` and `KeyboardWorkbench`, and all 8 screens.
- `app/src/main/java/com/anasgdxj/princekeyboard/engine/` — `BinaryDictionaryEngine`, `ArabicFrequencyDictionary`, `ProximityLayout`, and `KeyFeedback`.
- `app/src/main/java/com/android/inputmethod/latin/` — Java JNI declarations that must remain signature-compatible with C++ registration.
- `app/src/main/cpp/latinime_legacy/` — original C++/JNI LatinIME engine, CMake configuration and native tests.
- `app/src/main/java/com/anasgdxj/princekeyboard/data/` — `Models`, `SettingsStore`, `AutotextRepository`, and `ShortcutFileCodec`.
- `app/src/main/java/com/anasgdxj/princekeyboard/services/UpdateCenter.kt` — GitHub release checker.
- `app/src/main/res/xml/method.xml` — IME subtypes and settings activity metadata.
- `app/src/main/assets/dictionaries/` — Bundled English binary dictionaries and the attributed Arabic MSA frequency list.

## Notices

See `NOTICE.md` and `LICENSES/Apache-2.0.txt` for third-party licensing details.
