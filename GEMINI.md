# GEMINI.md — Prince Anas Keyboard

## 1. Project overview

This repository is for rebuilding and maintaining the Android keyboard formerly branded **كيبورد البرنس فهودي**. The target display name is **كيبورد البرنس أنس**.

Core function: an Android soft keyboard (IME) that lets users enter text through the system input-method interface. Preserve existing keyboard behavior while reconstructing a maintainable source project.

Current state: only an APK extraction bundle is available. It contains binary Android resources and two DEX files; it is not a ready-to-build source project.

## 2. Repository structure

- `legacy_reference/`: immutable decoded/extracted reference from the original APK. Read-only. Never edit original files here.
- `modern_app/`: clean, buildable Android application source. All future app implementation and requested UI/link changes belong here.
- Root documentation: project requirements and build/test notes.

Do not invent a framework or package ID. Determine the original app technology, application ID, manifest declarations, and InputMethodService before making implementation decisions.

## 3. Requested branding and links

- App display name: `كيبورد البرنس أنس`
- Former display name/text to replace: `كيبورد البرنس فهودي` and `فهودي` when used as the developer/brand name.
- Instagram: https://www.instagram.com/anasgdxj?evlk=MWoyMjNkZGc2Z201Yg==
- YouTube: https://youtube.com/@anasgdxj?si=BpWQSK-dfOrUpnTQ
- Telegram: https://t.me/Lightforever0

Before changing UI structure, inspect the original settings/about/contact screens and determine how many social/contact actions already exist. Prefer updating existing controls. Add a control only when needed to expose one of the three requested links, matching the established layout.

## 4. Preservation constraints

1. Do not change the Android application ID/package name unless separately requested.
2. Do not change internal resource IDs, view IDs, component identifiers, or the InputMethodService declaration.
3. Do not remove or alter keyboard functionality unrelated to the branding/link task.
4. Do not modify files under `legacy_reference/`.
5. Do not alter signing keys, keystores, passwords, API secrets, or other credentials.
6. Never commit signing material, private tokens, personal data, or generated secrets.
7. Do not claim the APK is updated or buildable until an actual build and installation test succeeds.

## 5. Implementation approach

1. Decode the original manifest/resources and decompile both DEX files.
2. Search all readable resource/source text for the old brand and existing social/contact URLs.
3. Document the exact files and current UI locations before editing.
4. Reconstruct the app cleanly under `modern_app/`; use the original project technology only if evidence supports it. Otherwise document the chosen reconstruction framework and why.
5. Implement only the requested branding and link changes.
6. Keep the original package/application ID and InputMethodService contract.
7. Build a debug APK and test installation, keyboard enablement, keyboard selection, text entry, settings navigation, and all three external links.

## 6. Completion report

For every implementation change, report:
- Files modified.
- Old brand strings replaced.
- Exact UI locations where Instagram, YouTube, and Telegram are exposed.
- Confirmation that package ID, internal IDs, and InputMethodService were preserved.
- Build result and manual tests still required.
