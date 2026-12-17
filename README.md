# Prince Anas Keyboard — كيبورد البرنس أنس

This repository is the development home for **Prince Anas Keyboard**.

## Confirmed APK facts

- Original APK received: Keyboard Prince Fahoodi V8.
- Android application ID: `com.prince_fahd08np` — preserve it.
- IME service: `com.android.inputmethod.latin.DictionaryEditor`.
- The service extends `android.inputmethodservice.InputMethodService` and uses `android.permission.BIND_INPUT_METHOD`.
- The About activity already has three distinct social click handlers for Instagram, Telegram and YouTube.
- The exact current-to-new URL mapping is documented in [legacy_reference/SOCIAL_AND_BRAND_AUDIT.md](legacy_reference/SOCIAL_AND_BRAND_AUDIT.md).

## Requested brand and links

- Display name: **كيبورد البرنس أنس**
- Instagram: https://www.instagram.com/anasgdxj?evlk=MWoyMjNkZGc2Z201Yg==
- YouTube: https://youtube.com/@anasgdxj?si=BpWQSK-dfOrUpnTQ
- Telegram: https://t.me/Lightforever0

## Repository structure

- `legacy_reference/`: read-only APK analysis notes and decoded manifest summary. The original APK extraction bundle remains attached to Release `v0.1.0`.
- `modern_app/`: target location for the reconstructed, buildable Android app. It is not yet a complete app source project.
- `.github/workflows/decompile-legacy-apk.yml`: workflow that downloads the Release extraction bundle and runs JADX + APKTool, then publishes the result as a temporary GitHub Actions artifact.

## Current status

The APK manifest and DEX references were inspected locally. The three existing About handlers have been identified. No app code or APK has been modified yet: the current container lacks JADX, APKTool, Android SDK and Gradle. The decompilation workflow has been committed, but because repository API commits do not automatically launch GitHub Actions, it must be started once from **Actions → Decompile legacy keyboard APK → Run workflow**.

Do not claim a new APK or a successful build until the full decompilation, source reconstruction, build and device tests have completed.

## Preservation rules

- Keep the current Android application ID/package name unchanged.
- Preserve internal resource IDs and the InputMethodService declaration/metadata.
- Do not modify the original APK reference.
- Do not commit signing keys, passwords, service-account files, API secrets, or personal data.
- Keep legal creator/publisher attribution unchanged until the rights-holder wording is confirmed.
