# Prince Anas Keyboard — كيبورد البرنس أنس

This repository is rebuilding the former **كيبورد البرنس فهودي V8** as a separate Android application.

## New app identity

- Display name: **كيبورد البرنس أنس**
- Target Android application ID: `com.anasgdxj.princekeyboard`
- Signing: a new signing key will be generated for the new app. The old key is not available, so the new APK will not be an in-place update of the legacy installation.
- Legacy application ID found in the old APK: `com.prince_fahd08np` (historical reference only).

## Requested social links

- Instagram: https://www.instagram.com/anasgdxj?evlk=MWoyMjNkZGc2Z201Yg==
- YouTube: https://youtube.com/@anasgdxj?si=BpWQSK-dfOrUpnTQ
- Telegram: https://t.me/Lightforever0

The legacy About page already contains three social actions. Reuse them rather than adding duplicate controls.

## Repository structure

- `legacy_reference/`: read-only APK analysis and decompilation evidence.
- `modern_app/`: target for the new Android application source.
- `.github/workflows/decompile-legacy-apk.yml`: prepares a repeatable analysis artifact from the archived APK extraction bundle.

## Reverse-engineering status

- JADX produced 1,687 Java source files from the previous artifact, but exited with code 3 and reported 19 decompilation errors. The output is useful as a behavioral reference, not yet a ready-to-build source tree.
- APKTool failed to decode the original resource package in the previous run. The prior run's resource-only decoding result was exit code 1 and no APKTool XML files were produced.
- The workflow file was found malformed on 2026-12-17: part of the DEX-removal step had been appended after the artifact-upload step. It has now been rewritten as a complete workflow. The new run must be checked before treating resource decoding as successful.

## Implementation status

The project is not yet a complete Android Studio app, and no release APK has been built or tested. The next milestone is to obtain a valid manifest/resource decode, inspect the JADX output and reconstruct the IME and its supporting screens under `modern_app/`.

## Safety of release material

Do not commit the new keystore, signing passwords, API secrets, tokens or user data. Keep legal creator/publisher attribution unchanged unless confirmed by the owner.
