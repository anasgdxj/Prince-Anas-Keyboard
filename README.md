# Prince Anas Keyboard — كيبورد البرنس أنس

This repository is the development home for **Prince Anas Keyboard**.

## Confirmed APK facts

- Original APK received: Keyboard Prince Fahoodi V8.
- Android application ID: `com.prince_fahd08np` — preserve it.
- IME service: `com.android.inputmethod.latin.DictionaryEditor`.
- The service extends `android.inputmethodservice.InputMethodService` and uses `android.permission.BIND_INPUT_METHOD`.
- The About activity already has three distinct social click handlers for Instagram, Telegram and YouTube.
- The exact current-to-new URL mapping and additional old-brand references are documented in [legacy_reference/SOCIAL_AND_BRAND_AUDIT.md](legacy_reference/SOCIAL_AND_BRAND_AUDIT.md).

## Requested brand and links

- Display name: **كيبورد البرنس أنس**
- Instagram: https://www.instagram.com/anasgdxj?evlk=MWoyMjNkZGc2Z201Yg==
- YouTube: https://youtube.com/@anasgdxj?si=BpWQSK-dfOrUpnTQ
- Telegram: https://t.me/Lightforever0

## Repository structure

- `legacy_reference/`: read-only APK analysis notes and verified manifest/source findings.
- `modern_app/`: target location for the reconstructed, buildable Android app. It is not yet a complete app source project.
- `.github/workflows/decompile-legacy-apk.yml`: reproducible JADX/APKTool analysis workflow.

## Decompilation status (2026-12-17)

GitHub Actions run `50075928444` completed successfully. Its artifact was downloaded and inspected:
- JADX emitted 1,687 Java source files; the relevant About, launcher, settings, and IME classes were readable.
- JADX returned exit code 3 with 19 errors, so the source output is incomplete.
- APKTool returned exit code 1 while attempting DEX parsing, and produced no decoded resource tree.
- JADX did extract a readable manifest and resource strings. Findings are documented in `legacy_reference/SOCIAL_AND_BRAND_AUDIT.md`.

The APKTool step has now been changed to use `--no-src`, because JADX handles DEX decompilation separately. This updated workflow has **not yet been rerun**, so its resource-decoding result is not confirmed.

## Current implementation status

No application source code or APK has been modified yet. The repository still does not contain a complete buildable Android source project. Do not claim a successful build or release until the resources are decoded, the source project is reconstructed, and installation/IME tests pass.

## Preservation rules

- Keep the current Android application ID/package name unchanged.
- Preserve internal resource IDs and the InputMethodService declaration/metadata.
- Do not modify the original APK reference.
- Do not commit signing keys, passwords, service-account files, API secrets, or personal data.
- Keep legal creator/publisher attribution unchanged until the rights-holder wording is confirmed.
