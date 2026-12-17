# GEMINI.md — Prince Anas Keyboard

## 1. Project overview

Rebuild the former **كيبورد البرنس فهودي** as a maintainable Android keyboard named **كيبورد البرنس أنس**.

The owner confirmed on 2026-12-17 that the old signing key and passwords are unavailable. The new app must therefore be a separate installation with a **new application ID and a newly generated signing key**. Do not attempt to update or overwrite the old installation.

## 2. Repository structure

- `legacy_reference/`: immutable APK/decompilation reference. Read only.
- `modern_app/`: the new Android project. All production implementation belongs here.
- `.github/workflows/`: repeatable analysis and build workflows.

The original package ID `com.prince_fahd08np` is historical reference only. Target application ID: `com.anasgdxj.princekeyboard`. Keep legacy Java class names where required for compatibility between reconstructed code, resources and manifest declarations; Android application ID and Java package names are separate concepts.

## 3. Requested branding and links

- App display name: `كيبورد البرنس أنس`
- Instagram: https://www.instagram.com/anasgdxj?evlk=MWoyMjNkZGc2Z201Yg==
- YouTube: https://youtube.com/@anasgdxj?si=BpWQSK-dfOrUpnTQ
- Telegram: https://t.me/Lightforever0

The original About page already has three social actions. Update those existing destinations; do not add duplicate buttons. Also audit other legacy entry points that open old channel URLs, but do not redirect unrelated tutorials/video links without verifying their purpose.

## 4. Functional requirements

Preserve/reconstruct the keyboard as an Android IME, not merely a launcher shell:
- IME service registration, metadata and system enable/select flow.
- Actual key rendering and text input through `InputConnection`.
- Arabic and English layouts and language switching.
- Suggestions, dictionary and user dictionary where source evidence supports them.
- Existing themes/skins, settings, keyboard height/size and other established preferences.
- Existing auxiliary screens/features and external links, subject to compatibility and current Android permission constraints.

Do not claim a feature is preserved until its implementation is found and tested. Separate confirmed functionality, reconstructed functionality, and features that remain unverified.

## 5. Reverse-engineering and implementation constraints

1. Keep `legacy_reference/` unchanged.
2. Use JADX output to understand Java behavior; do not assume decompiled Java is directly buildable.
3. Decode resources and manifest separately with APKTool or another verified tool.
4. Build the new app under `modern_app/` with the target application ID above.
5. Generate new signing material only in a secure build/release process. Never commit keystores, passwords, tokens or private credentials.
6. Preserve existing behavior where technically and legally possible; modernize obsolete APIs only when needed for a working Android build.
7. Do not alter legal creator/publisher attribution without the owner's explicit confirmation.
8. Do not publish a release APK until build, install, enable/select IME, Arabic/English typing, settings and social-link tests pass.

## 6. Completion report

Report:
- Files changed and why.
- Features reconstructed versus still pending.
- New application ID and signing approach (never disclose private signing secrets).
- Build status and APK artifact location.
- Tests actually run and their results.
