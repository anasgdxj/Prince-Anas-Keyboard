# كيبورد البرنس أنس — Prince Anas Keyboard (Android)

An Arabic and English keyboard studio rewritten natively in **Kotlin** and **Jetpack Compose** with Material Design 3.

## Features

- **Live Interactive Keyboard Surface**: Arabic and English QWERTY layouts, symbols mode, Shift toggle, optional number row, adjustable key height (40–60 dp), haptic vibration, and synthesized key click audio feedback.
- **Bundled Binary Dictionary Engine**: Native Kotlin reader for AOSP LatinIME Format v1 binary dictionaries (`raw_en_binary.dict` and `raw-en_en_binary.dict`) loaded from `app/src/main/assets/dictionaries/`, supporting exact prefix matching, proximity-grid typo correction, and bigram next-word suggestions.
- **6 Built-in Themes**: Midnight Navy (`الليل الملكي`), Carbon Black (`أسود كربوني`), Ceramic White (`أبيض خزفي`), Twilight (`ألوان الشفق`), Monochrome (`أبيض وأسود`), and Soft Pink (`وردي هادئ`), preserving legacy theme index compatibility.
- **Text Shortcuts (Autotext)**: Add, edit, and delete expansion shortcuts persisted on device, automatic expansion on Space in the live keyboard preview, and JSON/CSV import and export via Android's zero-permission Storage Access Framework.
- **Language & First-Run Setup**: Choose default startup language (Arabic or English) and manage the welcome setup screen preference.
- **GitHub Release Update Center**: Checks `https://api.github.com/repos/anasgdxj/Prince-Anas-Keyboard/releases/latest` over HTTPS with trusted URL verification for release pages and APK downloads.
- **Adaptive RTL Interface**: Built with bundled `IBM Plex Sans Arabic`, `DM Sans`, and `IBM Plex Mono` fonts, edge-to-edge layout, and responsive phone/tablet layouts.

## Project Structure

- `app/src/main/java/com/example/MainActivity.kt` — App shell, edge-to-edge RTL layout, adaptive split/stacked studio view, and navigation.
- `app/src/main/java/com/example/ui/` — ViewModel, Material 3 theme, shared components (`BrandMark`, `KeyboardWorkbench`, `ScreenHeader`, `ToastBanner`), and all 8 screens.
- `app/src/main/java/com/example/engine/` — `BinaryDictionaryEngine`, `ProximityLayout`, and `KeyFeedback`.
- `app/src/main/java/com/example/data/` — `Models`, `SettingsStore`, `AutotextRepository`, and `ShortcutFileCodec`.
- `app/src/main/java/com/example/services/UpdateCenter.kt` — GitHub release checker.
- `app/src/main/assets/dictionaries/` — Bundled English binary dictionaries.

## Notices

See `NOTICE.md` and `LICENSES/Apache-2.0.txt` for third-party licensing details.
