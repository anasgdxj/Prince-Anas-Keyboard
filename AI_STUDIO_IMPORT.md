# Google AI Studio import contract — Android native app only

## Important status

The product in this repository is a **native Android Input Method Editor (IME)** named Prince Anas Keyboard. It is not a website, PWA, or web wrapper.

The current build pipeline reconstructs the executable app from a legacy APK using APKTool, preserves legacy DEX/Smali, adds Java UI bridges and native libraries, then packages and signs an APK. The repository currently does **not** contain a complete, conventional Android Studio source project at its root (no root `settings.gradle(.kts)`, `app/build.gradle(.kts)`, or complete `app/src/main` tree). Therefore GitHub import alone cannot turn the reconstructed APK/DEX into fully editable Kotlin source.

**Do not present a React/Vite/HTML web recreation as the Android app. Do not replace the keyboard with a WebView or PWA. Do not claim the current repository is already a complete editable Kotlin project.**

## Google AI Studio import steps

1. Open Google AI Studio Build mode.
2. Use **Add files (+) → Import from GitHub** and choose `anasgdxj/Prince-Anas-Keyboard`.
3. If AI Studio asks for an app platform, choose **Android / Native Android**, not Web.
4. Before accepting generated changes, inspect the Code view. A valid native Android project must contain, at minimum:
   - `settings.gradle.kts` (or `settings.gradle`)
   - root `build.gradle.kts` (or `build.gradle`)
   - `app/build.gradle.kts` (or `app/build.gradle`)
   - `app/src/main/AndroidManifest.xml`
   - Kotlin/Java source under `app/src/main/java` or `app/src/main/kotlin`
   - IME service declaration and `res/xml/method.xml` (or equivalent input-method metadata)
5. If the generated project contains `package.json`, React, Vite, HTML pages, or a browser-only preview as its application implementation, stop: that is a web project, not this Android keyboard.
6. Do not overwrite the repository's existing APK reconstruction workflow or release-signing configuration during import.

## Required native-source migration before claiming full editability

The current legacy runtime must be migrated into a conventional Android Gradle project while preserving the actual keyboard behavior. This is a source migration, not a visual redesign. It must include:

- The real IME service, lifecycle, `InputConnection` text insertion/deletion, composing text and selection behavior.
- Arabic and English keyboard layouts, key codes, language switching, candidate/suggestion UI and dictionary integration.
- Existing app screens, settings, themes, preferences and shortcut/autotext database behavior.
- Native engine/JNI implementation and supported ABI libraries, or a verified replacement with equivalent behavior.
- Original resources, drawables, fonts, sounds and required XML metadata.
- Application ID `com.anasgdxj.princekeyboard`, display identity **كيبورد البرنس أنس / Prince Anas Keyboard**, and Telegram update channel `https://t.me/PrinceAnasApp_Official`.
- A reproducible Gradle build, wrapper, unit/static tests and APK packaging.
- A safe signing setup that reads credentials from CI secrets only. Never commit JKS/keystore files, passwords, API keys or signing tokens.

The source migration must be reviewed against `modern_app/UI_FUNCTION_MAP.md` and `GEMINI.md`. Keep `legacy_reference/` immutable. Keep the existing APK reconstruction pipeline available until the new native source build has passed equivalent package, IME, ABI, signing and physical-device tests.

## Prompt to use after the repository is imported

> Work on the existing **Prince Anas Keyboard native Android application**, not a website. The required output is a complete, editable Kotlin/Java Android Gradle project. First inspect the repository and report that the current production APK is reconstructed from legacy DEX/Smali and is not yet a conventional editable Android source project. Do not generate React, Vite, HTML, a PWA, or a WebView replacement. Migrate the real keyboard runtime and every existing screen/feature into native Android source, preserving the IME service, InputConnection behavior, Arabic/English layouts, dictionaries, suggestions, themes, settings, preferences, shortcut database and native engine. Preserve applicationId `com.anasgdxj.princekeyboard` and the Prince Anas identity. Do not delete or replace the legacy build pipeline, do not invent implementations for unverified behavior, and do not claim completion until the Gradle project builds and the keyboard is tested on a physical Android device. Make changes in small reviewable commits and list any behavior that remains unported.

## Current readiness

- Native Android APK build: available through the existing GitHub Actions workflow.
- Conventional editable Android Gradle source project: **not yet present at repository root**.
- Safe one-click AI Studio native import as a complete editable keyboard: **not yet ready**; complete the native-source migration first.
