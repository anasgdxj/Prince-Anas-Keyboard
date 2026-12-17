# Prince Anas Keyboard — كيبورد البرنس أنس

This repository is the development home for **Prince Anas Keyboard**.

## Current status

- Original APK received: Keyboard Prince Fahoodi V8.
- Initial inventory and extraction bundle reviewed.
- The uploaded bundle contains APK entries, binary Android resources, and two DEX files. It is **not** an editable Android Studio source project.
- The repository currently contains project documentation and the APK extraction ZIP as a GitHub Release asset; the decoded source tree has not yet been added.
- No application code, manifest, service declaration, package ID, or signing configuration has been changed.

## Requested app identity and social links

- Display name: **كيبورد البرنس أنس**
- English name: **Prince Anas Keyboard**
- Instagram: https://www.instagram.com/anasgdxj?evlk=MWoyMjNkZGc2Z201Yg==
- YouTube: https://youtube.com/@anasgdxj?si=BpWQSK-dfOrUpnTQ
- Telegram: https://t.me/Lightforever0

These are implementation requirements only; they have not yet been inserted into the APK or a buildable app.

## Preservation rules

- Keep the existing Android application ID/package name unchanged unless a separate explicit request authorizes changing it.
- Preserve all existing internal IDs and the InputMethodService declaration.
- Do not modify the original extracted reference.
- Do not commit signing keys, passwords, service-account files, API secrets, or personal data.
- Treat decompiled output as a reconstruction reference; it may not reproduce the original source or build configuration exactly.

## Next engineering stage

1. Decode the manifest and resources with APKTool.
2. Decompile both DEX files with JADX.
3. Locate the exact existing name strings and any current social/contact entries.
4. Reconstruct a clean, buildable Android project under `modern_app/`.
5. Apply the display-name and social-link changes only after confirming the original settings screen and app navigation.
6. Build and test the keyboard, including enabling it in Android settings and checking that its InputMethodService still works.

See [GEMINI.md](GEMINI.md) for the project-specific working rules.
