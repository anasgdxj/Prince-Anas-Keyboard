# GEMINI.md — Prince Anas Keyboard

## 1. Product and platform
This repository contains **Prince Anas Keyboard — كيبورد البرنس أنس**, a native Android keyboard (Input Method Editor / IME). It is not a web app.

The target application ID is `com.anasgdxj.princekeyboard`. The legacy package ID `com.prince_fahd08np` is reference-only. The old signing key is unavailable; this app is a separate installation signed with the new owner-controlled release identity. Never claim it can update the old package.

## 2. Google AI Studio import contract
Read `AI_STUDIO_IMPORT.md` before importing or modifying this repository in Google AI Studio.

- Select **Android / Native Android** whenever a platform choice is offered.
- Never create a React/Vite/HTML app, PWA, or WebView wrapper as a substitute for the keyboard.
- The existing production APK is reconstructed from legacy DEX/Smali by the CI pipeline. This is not yet a complete conventional editable Kotlin/Java Android Gradle project.
- Do not claim full native-source editability until a complete Gradle project and source migration exist.
- If asked to migrate, port the real keyboard runtime and screens into Kotlin/Java source. Do not produce a visual-only mockup or delete the current APK pipeline.

## 3. Repository structure
- `legacy_reference/`: immutable APK/decompilation reference. Read only.
- `modern_app/`: reconstruction tooling, native engine sources and UI bridges.
- `.github/workflows/`: repeatable analysis and APK build workflows.
- `modern_app/UI_FUNCTION_MAP.md`: screen, navigation and persistence contracts.

The production pipeline uses APKTool/Smali reconstruction plus native libraries and injected UI bridge DEX. JADX output is a behavioral reference, not a clean source project.

## 4. Requested branding and links
- App display name: `كيبورد البرنس أنس`
- English name: `Prince Anas Keyboard`
- Telegram update channel: https://t.me/PrinceAnasApp_Official
- Instagram: https://www.instagram.com/anasgdxj?evlk=MWoyMjNkZGc2Z201Yg==
- YouTube: https://youtube.com/@anasgdxj?si=BpWQSK-dfOrUpnTQ

Do not add duplicate social buttons or redirect unrelated destinations without verifying their purpose.

## 5. Functional requirements
Preserve/reconstruct the keyboard as a real Android IME, not merely a launcher shell:
- IME service registration, metadata and system enable/select flow.
- Actual key rendering and text input through `InputConnection`.
- Arabic and English layouts and language switching.
- Suggestions, dictionary and user dictionary where source evidence supports them.
- Existing themes/skins, settings, keyboard height/size and established preferences.
- Existing shortcut/autotext database behavior and auxiliary screens/features.

Do not claim a feature is preserved until its implementation is found and tested. Separate confirmed functionality, reconstructed functionality, and unverified features.

## 6. Migration and compatibility constraints
1. Keep `legacy_reference/` unchanged.
2. Keep the existing APK reconstruction workflow operational until native source parity is proven.
3. Preserve the InputMethodService manifest contract, view IDs, preference keys, database schema, JNI descriptors and key codes unless a verified migration updates all references.
4. Preserve package ID `com.anasgdxj.princekeyboard` and release signing identity.
5. Keep secrets outside Git. Never commit keystores, passwords, tokens or user data.
6. Do not replace the native app with a website, PWA, WebView or static screen mockup.
7. Do not publish a release until build, install, enable/select IME, Arabic/English typing, suggestions, settings and social-link tests pass on a physical device.

## 7. Completion report
Report files changed, native features migrated versus pending, application ID, signing approach (never disclose private signing secrets), build status, APK artifact location, tests actually run and all known limitations.
