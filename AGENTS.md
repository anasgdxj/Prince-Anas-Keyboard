# Engineering rules for Prince Anas Keyboard

## Project structure
- The installable Android keyboard is the native application reconstructed under `modern_app/`.
- `modern_app/ui_src/` contains Java presentation bridges compiled into the APK by the Gradle DEX bridge.
- `modern_app/native/` contains the LatinIME native engine and dictionary compatibility code.
- The top-level React/Vite project under `src/` is a browser prototype. Do not treat browser state, browser controls, or localStorage as Android runtime functionality.
- Read `AI_STUDIO_IMPORT.md` before importing this repository into Google AI Studio.

## Google AI Studio: native Android only
- The product is an Android IME. Never convert the production app into React, Vite, HTML, a PWA, or a WebView wrapper.
- If AI Studio offers a platform selector, choose Android / Native Android.
- The current production pipeline reconstructs legacy DEX/Smali into an APK. This is not equivalent to a conventional editable Kotlin/Java Android Studio project.
- Do not claim the repository is ready for full editable native import until a complete Gradle project exists with root settings/build files, app module, AndroidManifest.xml, Kotlin/Java source, IME metadata and reproducible build.
- A native-source migration must port the real keyboard behavior, not merely recreate its screens. Keep the existing APK pipeline until the native source build passes parity checks.
- Never create a web app as a substitute when the native source migration is incomplete.

## Compatibility invariants
- Preserve applicationId / package name `com.anasgdxj.princekeyboard` and the configured release signing identity.
- Preserve the original InputMethodService registration, permission, service metadata, keyboard key codes, language switching, suggestion selection, and native engine behavior.
- When replacing a legacy Activity layout, recreate every view ID and widget type still consumed by the original Activity or its listeners.
- Do not remove, rename, or replace the original autotext.db database or its autotext table. The legacy AutoTextEditor is the source of truth for shortcut creation, editing, and deletion.
- Never introduce a second shortcut store that is disconnected from the keyboard suggestion engine.

## UI and design system
- Use KeyboardDesignSystem for the established midnight/navy, raised-surface, gold, ivory, and muted palette.
- Use PrinceIconView for app chrome icons. It extends ImageView, so existing view ID/type contracts remain intact.
- Keep layouts RTL-aware, responsive to display density, accessible, and usable with large text.
- Keep transitions short and non-blocking. Do not animate or intercept actual key input.

## Required validation
- Run `.github/workflows/decompile-legacy-apk.yml` after changes to native UI, tools, or native engine files.
- Verify the final APK package ID, launcher resources, IME service permission/action/metadata, required bridge DEX classes, native ABIs, 16 KB alignment, and signature.
- Add a compatibility assertion for every new Smali bridge or legacy view-ID contract.
- Report CI checks separately from physical-device testing. Never claim a device test occurred unless it actually did.
