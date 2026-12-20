# كيبورد البرنس أنس — Prince Anas Keyboard (Android)

An Arabic and English keyboard studio rewritten natively in **Kotlin** and **Jetpack Compose** with Material Design 3.

## Features

- **System-Wide Android Keyboard (`InputMethodService`)**: Registered in `AndroidManifest.xml` with `BIND_INPUT_METHOD` and `res/xml/method.xml` (`ar` and `en_US` subtypes), rendered via Jetpack Compose and writing into other apps via `InputConnection`.
- **Live Interactive Keyboard Surface**: Shared `KeyboardSurface` composable with Arabic and English QWERTY layouts, symbols mode, Shift toggle, optional number row, adjustable key height (40–60 dp), haptic vibration, and synthesized key click audio feedback.
- **Bundled Binary Dictionary Engine**: Android uses the original AOSP LatinIME C++/JNI engine through `libjni_latinime_pt2_new.so` when the library loads successfully. A pure-Kotlin LatinIME-format reader is retained as a fallback (including for host-side tests). The two bundled original dictionaries (`raw_en_binary.dict` and `raw-en_en_binary.dict`) are English dictionaries; they do not provide Arabic predictive coverage.
- **6 Built-in Themes**: Midnight Navy (`الليل الملكي`), Carbon Black (`أسود كربوني`), Ceramic White (`أبيض خزفي`), Twilight (`ألوان الشفق`), Monochrome (`أبيض وأسود`), and Soft Pink (`وردي هادئ`), preserving legacy theme index compatibility.
- **Text Shortcuts (Autotext)**: Add, edit, and delete expansion shortcuts persisted on device, automatic expansion on Space (in both the live preview and system IME), and JSON/CSV import and export via Android's zero-permission Storage Access Framework.
- **Language & System IME Setup**: Choose default startup language (Arabic or English), open Android Input Method Settings, and launch the system Input Method Picker with live enabled/selected status indicators.
- **GitHub Release Update Center**: Checks `https://api.github.com/repos/anasgdxj/Prince-Anas-Keyboard/releases/latest` over HTTPS with trusted URL verification for release pages and APK downloads.
- **Identity & Release Signing**: Uses `namespace = "com.anasgdxj.princekeyboard"` and `applicationId = "com.anasgdxj.princekeyboard"`. Release builds are intentionally unsigned until the original release keystore is supplied.

## Project Structure

- `app/src/main/java/com/anasgdxj/princekeyboard/MainActivity.kt` — App shell, edge-to-edge RTL layout, adaptive split/stacked studio view, and navigation.
- `app/src/main/java/com/anasgdxj/princekeyboard/ime/` — `PrinceAnasInputMethodService` (Compose-backed IME) and `ImeStatusHelper`.
- `app/src/main/java/com/anasgdxj/princekeyboard/ui/` — ViewModel, Material 3 theme, shared `KeyboardSurface` and `KeyboardWorkbench`, and all 8 screens.
- `app/src/main/java/com/anasgdxj/princekeyboard/engine/` — `BinaryDictionaryEngine`, `ProximityLayout`, and `KeyFeedback`.
- `app/src/main/java/com/android/inputmethod/latin/` — Java JNI declarations that must remain signature-compatible with C++ registration.
- `app/src/main/cpp/latinime_legacy/` — original C++/JNI LatinIME engine, CMake configuration and native tests.
- `app/src/main/java/com/anasgdxj/princekeyboard/data/` — `Models`, `SettingsStore`, `AutotextRepository`, and `ShortcutFileCodec`.
- `app/src/main/java/com/anasgdxj/princekeyboard/services/UpdateCenter.kt` — GitHub release checker.
- `app/src/main/res/xml/method.xml` — IME subtypes and settings activity metadata.
- `app/src/main/assets/dictionaries/` — Bundled English binary dictionaries.

## Notices

See `NOTICE.md` and `LICENSES/Apache-2.0.txt` for third-party licensing details.
