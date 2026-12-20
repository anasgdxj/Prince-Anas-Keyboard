# Prince Anas Keyboard — كيبورد البرنس أنس

This repository rebuilds the former **كيبورد البرنس فهودي V8** as a separate Android app.

## New application identity

- Display name: **كيبورد البرنس أنس**
- English display name: **Prince Anas Keyboard**
- Android application ID: \`com.anasgdxj.princekeyboard\`
- New signing key alias: \`princeanas\` (private keystore is distributed securely out-of-band and is not stored in this repository).
- Legacy application ID \`com.prince_fahd08np\` is reference-only. The new app is a separate installation and is not an in-place update of the old app.

## Requested social links

- Instagram: https://www.instagram.com/anasgdxj?evlk=MWoyMjNkZGc2Z201Yg==
- YouTube: https://youtube.com/@anasgdxj?si=BpWQSK-dfOrUpnTQ
- Telegram: https://t.me/Lightforever0

The old About activity already had three social actions; the new links were applied to those existing handlers without adding duplicate buttons.

## Reconstruction and build status — 2026-12-17

GitHub Actions run **14** completed successfully:
- APKTool 3.0.3 decoded the complete APK resources, manifest and DEX into Smali.
- The analysis tree contained 3,370 Smali files and 1,016 XML files.
- The branding patch updated the Android application ID, display names, supplied social destinations, app-facing brand text and self-package references.
- The old AOSP original-package migration alias was removed; stale original signing metadata was not retained.
- APKTool rebuilt an unsigned APK (~39.0 MB); ZIP integrity validation passed.
- A second APKTool decode of the rebuilt APK passed verification of the new application ID, Arabic/English labels, IME service, BIND_INPUT_METHOD permission, android.view.InputMethod action and android.view.im metadata.
- JADX produced 1,687 Java files but reported 19 decompilation errors; use the output as a behavioral reference, not as a clean Android Studio project.

The verified CI build is an APKTool rebuild of the existing legacy application, not yet a modernized Android Studio/Gradle source migration. Device-level installation, enabling/selecting the keyboard, Arabic/English typing, suggestions, theme persistence and social-link tap tests remain outstanding.

## Signed test APK

A separate signed test APK was created outside the repository using a newly generated JKS key (princeanas). The key file and password are provided separately to the owner. The APK was signed with the JAR/v1 signature mechanism because Android build-tools apksigner was not available in the local signing environment. Before Play distribution, produce a modern APK signature (v2/v3) using apksigner and verify on target Android versions.

Never commit the keystore, its password, signing tokens, or user data. Preserve the delivered keystore and password securely; future updates must use the same key.

## Repository structure

- legacy_reference/: read-only legacy APK analysis.
- modern_app/tools/normalize_apk_zip.py: repairs ZIP filename metadata for APK tooling.
- modern_app/tools/apply_branding_patch.py: reproducible branding, package and social-link patch.
- .github/workflows/decompile-legacy-apk.yml: decode, patch, rebuild and verify workflow.

## Legacy identity cleanup

- The supplied Instagram, YouTube and Telegram destinations replace the old profile destinations.
- Known previous Facebook, personal website and promotional-video destinations are removed from their old actions rather than redirected to unrelated accounts.
- Previous-owner display wording is replaced in decoded resources and app-facing bytecode strings.
- Internal bytecode namespaces such as `com.Prince.Fahd` are retained as implementation identifiers to avoid breaking class references. They are not the app's display identity and must not be renamed mechanically.

## Validation boundary — 2026-12-18

- GitHub Actions run 130 (commit `fe62bc6314ef70740de5cce97e788439c176c394`) completed successfully, including Gradle assembly, legacy DEX packaging, v2/v3 signing verification, resource-table/layout checks and ZIP/alignment checks.
- Future builds on this branch intentionally do **not** start an Android emulator. CI performs static build and package checks only.
- A successful CI build is not proof of real keyboard typing on every physical device. Do not describe input, suggestions, theme persistence or screen-by-screen behavior as fully device-tested until a real-device test is performed.
- The complete screen-to-code preservation map is in `modern_app/UI_FUNCTION_MAP.md`.


## Google AI Studio import — native Android only

This repository is the **Prince Anas Keyboard Android IME**, not a website. When importing it in Google AI Studio, use **Add files (+) → Import from GitHub** and choose **Android / Native Android** if the platform picker is shown. Do not accept a React/Vite/HTML, PWA or WebView recreation as the app.

**Important source limitation:** the current release pipeline reconstructs the installable APK from legacy DEX/Smali and packages Java UI bridges/native libraries. The repository does not yet contain a complete conventional Android Gradle source project at its root. GitHub import does not automatically decompile APK/DEX into editable Kotlin/Java source. Therefore a full native-source migration is still required before this repository can be considered a complete editable AI Studio Android project.

See [AI_STUDIO_IMPORT.md](AI_STUDIO_IMPORT.md) for import checks and the required migration contract. Preserve the existing APK build pipeline and release signing setup during that migration.
