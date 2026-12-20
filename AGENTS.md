# Engineering rules for Prince Anas Keyboard

## Product structure
- Root `app/` is the editable native Android source project (Kotlin + Jetpack Compose).
- `app/src/main/java/` contains native Android application and IME source.
- `modern_app/ui_src/` contains Java UI bridge sources for the legacy APK reconstruction pipeline.
- `modern_app/native/` contains the LatinIME native engine and dictionary compatibility code.
- `legacy_reference/` is immutable reference material.
- Read `AI_STUDIO_IMPORT.md` before Google AI Studio work.

## Platform and import
- This product is a native Android Input Method Editor, never a website, PWA or WebView.
- In Google AI Studio choose Android mode and import branch `feat/official-update-center`.
- Do not create React/Vite/HTML substitutes.
- The root Android source is an initial functional slice, not yet feature parity with the legacy APK. Explicitly track every unported feature.

## Compatibility invariants
- Preserve applicationId `com.anasgdxj.princekeyboard` and the configured release signing identity.
- Preserve IME service registration, permission, metadata, key codes, language switching, suggestion selection and native engine behavior.
- Preserve original dictionaries and user dictionary semantics.
- Do not remove, rename, or replace the original autotext.db database or its autotext table. Shortcut editing must remain connected to the keyboard engine.
- Preserve theme/settings preferences or provide a tested migration.
- Do not remove legacy APK reconstruction workflows until native-source parity is demonstrated.

## UI and design system
- Use the midnight/navy, raised-surface, gold, ivory and muted palette.
- Keep UI RTL-aware, responsive, accessible and usable with large text.
- Do not block or intercept actual key input with animations.

## Required validation
- Run `.github/workflows/native-android-source.yml` after root Android source changes.
- Run `.github/workflows/decompile-legacy-apk.yml` after legacy pipeline/native bridge changes.
- Verify APK package ID, IME service permission/action/metadata, source build, ABI compatibility, alignment and signing.
- CI/static checks are not physical-device tests. Never claim device verification unless it happened.
