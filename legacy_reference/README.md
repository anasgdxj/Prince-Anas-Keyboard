# Legacy reference material

This directory preserves source and design references from the previous reconstructed Android app so they remain available to Google AI Studio and future migration work.

- `ui_src/` contains the Java UI reference classes from the previous reconstruction workspace.
- `docs/UI_FUNCTION_MAP.md` records the prior app's screen and feature inventory.
- `docs/REDESIGN_SPEC.md` and related documents preserve prior design and backend migration notes.
- `assets/spacebar/` preserves original spacing/spacebar image assets.

These files are reference-only. They are deliberately outside `app/src/main/` and are not compiled into the active application. Port behavior and resources into the Kotlin/Compose implementation instead of adding duplicate Android activities or services.

The legacy extracted APK bundle remains available from the GitHub release v0.1.0:
https://github.com/anasgdxj/Prince-Anas-Keyboard/releases/tag/v0.1.0

Do not replace the active package identity, IME service, native engine, or signing continuity with legacy APK repackaging.
