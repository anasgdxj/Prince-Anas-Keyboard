# Requested brand and social-link implementation plan

## Target identity
- Display name: **كيبورد البرنس أنس**
- English name: **Prince Anas Keyboard**
- Existing Android application ID to preserve: `com.prince_fahd08np`

## Social destinations
- Instagram: https://www.instagram.com/anasgdxj?evlk=MWoyMjNkZGc2Z201Yg==
- YouTube: https://youtube.com/@anasgdxj?si=BpWQSK-dfOrUpnTQ
- Telegram: https://t.me/Lightforever0

## Existing UI decision
The About activity already exposes three separate social click handlers. Keep the layout and update the three destinations in place. Do not add duplicate buttons.

## Implementation order
1. Complete full source/resource decompilation or obtain the original source project.
2. Reconstruct under this directory using technology evidenced by the original project; do not guess a framework.
3. Preserve package/application ID, internal resource IDs, IME service class, `BIND_INPUT_METHOD` permission, `android.view.InputMethod` action, and `android.view.im` metadata.
4. Replace the visible app label and brand strings, including keyboard labels and help text.
5. Update the three About links and other confirmed user-facing link actions identified in `../legacy_reference/SOCIAL_AND_BRAND_AUDIT.md`.
6. Keep legal creator/publisher attribution unchanged until the rights-holder wording is confirmed.
7. Build, install, enable the keyboard in Android Settings, select it, type text, open the About screen, and verify all three links.

## Status
This directory is not yet a complete Android source project. No Kotlin/Java implementation is claimed complete. The APK analysis identified the original link handlers and preservation constraints, supporting the next integration stage.
