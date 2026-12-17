# Prince Anas Keyboard — reconstruction and branding plan

## Target identity

- Arabic display name: **كيبورد البرنس أنس**
- English display name: **Prince Anas Keyboard**
- New Android application ID: `com.anasgdxj.princekeyboard`
- Signing: generate a new signing key for the new application. The old key is unavailable; this application is a separate installation, not an in-place update.

The old application ID `com.prince_fahd08np` is historical reference only. Do not preserve it as the new application ID.

## Social destinations

- Instagram: https://www.instagram.com/anasgdxj?evlk=MWoyMjNkZGc2Z201Yg==
- YouTube: https://youtube.com/@anasgdxj?si=BpWQSK-dfOrUpnTQ
- Telegram: https://t.me/Lightforever0

## Existing UI decision

The old About activity already has three separate social click handlers:
- `imageview6`: Instagram
- `imageview7`: Telegram
- `imageview8`: YouTube

Reuse these three positions in the reconstructed About screen. Do not add duplicate buttons.

## Functionality evidenced by JADX

The IME is not a simple text-entry shell. The decompiled `DictionaryEditor` class extends `InputMethodService` and implements the keyboard action listener, voice-input listener and shared-preference listener. Related source classes include:
- `LatinKeyboard`, `LatinKeyboardView`, `LatinKeyboardBaseView`
- `CandidateView`, `Suggest`, `WordComposer`, dictionary classes and correction helpers
- `VoiceInput` and voice recognition integration
- `DomainEditor`, `SkinSelector`, `BackupPro`, `HomeActivity` and the About activity

Confirmed preference keys include language selection, auto-capitalization, autocorrect, suggestions, double-space period, auto-space, keyboard sound/volume, vibration, key popup, gesture sensitivity, portrait/landscape layouts, custom keyboard and suggestion colors, themes/skins and cursor behavior.

These are source-level observations, not yet a claim that every feature has been reconstructed or tested.

## Implementation order

1. Finish normalizing and decoding the APK manifest/resources.
2. Use JADX output as behavioral evidence; it is not a drop-in buildable project because the decompiler reports errors.
3. Establish a clean Android Gradle project under `modern_app/` with the new application ID.
4. Reconstruct the real IME service and its input, key rendering, language switching, suggestions and preferences.
5. Reconstruct supporting About/settings/theme screens based on the extracted resources and source.
6. Update the old-brand display strings and the three social destinations without duplicating UI.
7. Audit other confirmed YouTube/Telegram entry points. Leave Facebook and old website targets unchanged until replacement URLs are provided.
8. Keep privacy, terms and creator/publisher attributions unchanged unless the rights-holder wording is explicitly confirmed.
9. Build, sign with a new key, install as a separate app and test IME enable/select, Arabic/English typing, suggestions, settings, themes and all three external links.

## Current implementation status

The repository has analysis and reconstruction documentation plus a repeatable decompilation workflow and ZIP normalization utility. `modern_app/` is not yet a complete Android application source project. No new APK has been built, signed or device-tested. Do not describe the reconstruction as complete until these checks pass.
