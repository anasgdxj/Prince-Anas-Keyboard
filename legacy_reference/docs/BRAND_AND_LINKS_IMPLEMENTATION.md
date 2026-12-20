# Prince Anas Keyboard — identity and behavior preservation

## Approved application identity

- Arabic: **كيبورد البرنس أنس**
- English: **Prince Anas Keyboard**
- Android application ID: `com.anasgdxj.princekeyboard`
- Existing signing key: persistent release key configured in GitHub Actions secrets.

The original signing key was unavailable, so this package is a separately signed application identity. Keep the current application ID and signing key stable for subsequent updates.

## Approved social destinations

- Instagram: https://www.instagram.com/anasgdxj?evlk=MWoyMjNkZGc2Z201Yg==
- YouTube: https://youtube.com/@anasgdxj?si=BpWQSK-dfOrUpnTQ
- Telegram: https://t.me/Lightforever0

The existing social actions are updated in place. Do not add duplicate social buttons.

## Previous identity and external links

The branding patch replaces the known previous-owner display labels and approved social destinations in decoded resources, Smali and compiled-XML string pools. Known old Facebook, website and promotional-video URLs are removed rather than sent to an unapproved destination.

Internal class/package paths such as `com/Prince/Fahd` remain in DEX because app components and cross-references depend on those descriptors. They are internal implementation identifiers, not display names. Do not rename these paths without a complete DEX reference migration.

The patch also replaces app-facing previous publisher wording with **ANAS GDXJ**. This is a display-text change, not a legal determination of authorship or ownership.

## Preserved implementation contract

- Launcher entry: `com.android.inputmethod.latin.BackupPro`
- Intro flow: `com.Prince.Fahd.MainActivity` → `com.Prince.Fahd.SwitchLangActivity` → `com.Prince.Fahd.HomeActivity`
- Input method service: `com.android.inputmethod.latin.DictionaryEditor`
- Settings: `com.android.inputmethod.latin.DomainEditor`
- Skin/theme selection: `com.android.inputmethod.latin.SkinSelector`
- Existing resource IDs and legacy DEX remain authoritative while the interface is being redesigned.

See `UI_FUNCTION_MAP.md` for the screen, activity, layout and service relationship.

## Build and verification

The current build is a controlled Gradle/DEX bridge: Gradle compiles the bridge marker, while the original app's manifest, resource table, assets, native libraries and legacy DEX remain the final APK base. This is not yet a full source-level rewrite of the IME.

The build pipeline checks resource restoration, compiled layout XML, DEX presence, ZIP integrity, native-library alignment and APK v2/v3 signatures. Android-emulator execution is intentionally disabled for future runs on this branch.

## Remaining work

1. Complete a source-level map of every view ID, click handler and preference before replacing any screen.
2. Redesign the screens without changing the IME service contract or preference keys.
3. Reconnect every redesigned control to its original action and validate that relationship statically.
4. Arrange a real-device test for enabling the keyboard, typing, suggestions, settings and theme persistence before calling the release fully verified.

No full interface redesign is claimed at this stage.


## Size-sensitive asset retained for compatibility

The final static APK audit shows `assets/.fontFile` is approximately 27.3 MB uncompressed (about 26.7 MB in the APK). It is loaded by the embedded `DefaultFontProvider` and installed as an app-wide typeface hook. It may affect emoji/font appearance and is not treated as a dead asset. It remains in the package until the hook's feature requirements can be migrated and a safe replacement is validated. Removing it blindly would risk changing text and emoji rendering; the current APK therefore remains about 44.3 MB and does not meet the desired sub-20-MB size target.


## Screen redesign preparation

The CI workflow exports a prince-anas-ui-reference artifact from the decoded and patched reconstruction. It includes all 205 layouts, view IDs/listeners, supporting values resources, referenced graphics and the owning screen/service Smali. Use this export as the source of truth before replacing any layout. The export does not modify the product APK.


## Reference exporter implementation

The 205 layouts are exported as compiled binary XML, with readable tree dumps produced by AAPT2 against the final signed APK. Preference resource XML and associated screen/service Smali are included for source review. The export is diagnostic only.

 
The detailed source cross-check and screen-to-code contract are documented in `UI_FUNCTION_MAP.md`. It records concrete view IDs, click/long-click routes, preference file names, Intent extras, theme storage conventions and preference-activity XML mappings. These are the compatibility constraints for each screen redesign.


The exact primary-layout view IDs have now been recorded in UI_FUNCTION_MAP.md, including launcher XML callbacks, setup controls, home shortcuts, themes catalogue controls and About social targets. The successful build 50342633753 also uploaded the 1,015-file prince-anas-ui-reference artifact for detailed review.


## Encrypted setup help destination

The setup help button originally decrypted to a previous-owner YouTube video URL. The branding patch now replaces its AES-256-ECB ciphertext with the approved Prince Anas YouTube channel URL while preserving the original key derivation and click-handler flow. The patch validator rejects the old ciphertext.


## Encrypted contact actions audit — 2026-12-18

The home contact dialog contained five encrypted destinations. The build patch now re-encrypts the three previous-owner social destinations with the already-approved account URLs, preserving the original AES key derivation and click handlers:

- YouTube channel actions → the approved `@anasgdxj` channel.
- Telegram → `Lightforever0`.
- Instagram → `anasgdxj`.
- The previous Blogger website action had no replacement domain approved. Its row is hidden, and its dormant ciphertext is changed to the approved YouTube channel so the old domain is not retained in that handler.

The launcher icon is a separate asset from the keyboard's internal logo. The build continues generating the five density-specific `mipmap/ic_launcher.png` files and now validates the manifest icon reference, MAIN/LAUNCHER entry point, PNG signatures and dimensions. Do not remove or rename these launcher assets.

## Legacy service endpoints — intentionally not replaced with social links

The old `princefahdapp.com` and SheetDB URLs are API dependencies, not profile links. They return data or accept app requests. Replacing them with Instagram/YouTube/Telegram would break the app's catalogue, theme download, rating, comments or home data. Their exact inventory and migration requirements are recorded in `LEGACY_BACKEND_MIGRATION.md`. They remain pending until a new API host and compatible response contract are supplied and tested.
