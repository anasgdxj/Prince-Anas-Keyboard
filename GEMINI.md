# GEMINI.md — Prince Anas Keyboard

## Product
Build **Prince Anas Keyboard — كيبورد البرنس أنس**, a native Android keyboard (IME). It is not a web app.

- Application ID: `com.anasgdxj.princekeyboard`
- Native source: root `app/` module, Kotlin + Jetpack Compose
- IME service: `com.anasgdxj.princekeyboard.ime.PrinceKeyboardService`
- Legacy APK reconstruction and native engine references: `modern_app/`
- Immutable legacy evidence: `legacy_reference/`

## Google AI Studio
Read `AI_STUDIO_IMPORT.md`. Select Android mode and import branch `feat/official-update-center`. Never replace this project with React, Vite, HTML, PWA or WebView.

The root Kotlin project is the first source-migration slice. It currently contains a basic native IME and setup screen. It is not yet a complete port of the legacy app. Continue the feature migration; do not state that dictionaries, suggestions, theme catalogue, settings, autotext, auxiliary screens or remote APIs are complete until implemented and tested.

## Functional requirements
Preserve and migrate:
- IME lifecycle, actual text entry/deletion via InputConnection, composing/selection behavior.
- Arabic and English layouts, language switching and key codes.
- Predictive suggestions, original binary dictionaries and user dictionary. The native C++ LatinIME engine is now wired into the Android CMake build with Kotlin JNI compatibility classes; do not mark dictionary suggestions complete until binary dictionaries are present and runtime-tested.
- Existing themes/skins, settings, keyboard height/size and preferences.
- Existing autotext database schema, editor and integration with suggestions.
- Auxiliary screens, dialogs and external actions.
- Native JNI engine and supported ABIs, or a verified equivalent.

## Migration constraints
1. Keep `legacy_reference/` unchanged.
2. Keep the legacy APK workflow operational until source parity is proven.
3. Preserve package ID and release signing identity. Never commit signing material or passwords.
4. Preserve preference keys, database schema, JNI descriptors and resource contracts unless a tested migration updates every reference.
5. Do not create a visual-only mockup or remove real keyboard functionality.
6. Do not publish a release until the source build and physical-device tests pass.

## Completion report
List changed files, features migrated and pending, build result, artifact location, tests actually run, and known limitations. Separate CI validation from physical-device testing.
