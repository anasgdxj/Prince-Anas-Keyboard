# Prince Anas Keyboard — كيبورد البرنس أنس

This repository is the development home for **Prince Anas Keyboard**.

## Current status

- Original APK received: Keyboard Prince Fahoodi V8.
- Initial APK inventory completed.
- The supplied extraction bundle is an APK resource/manifest/DEX extraction only; it is **not** a ready-to-build Android Studio project.
- Next engineering stage: decode the manifest/resources with APKTool, decompile both DEX files with JADX, identify the original package/application ID and build technology, then construct and verify a maintainable source project.

## Project rules

- Preserve the existing keyboard behavior and assets unless a change is explicitly requested.
- Record the original package ID before deciding on a new application ID.
- Do not commit signing keys, passwords, service-account files, API secrets, or personal data.
- Treat decompiled output as a reconstruction reference; it may not match the original source exactly.

## Planned project identity

- Display name: **كيبورد البرنس أنس**
- English name: **Prince Anas Keyboard**
- Repository: `Prince-Anas-Keyboard`
- Android application ID: **pending APK manifest inspection**.
