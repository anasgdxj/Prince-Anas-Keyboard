# Prince Anas Keyboard — reconstruction workspace

## Target identity

- Arabic name: كيبورد البرنس أنس
- English name: Prince Anas Keyboard
- Application ID: com.anasgdxj.princekeyboard
- New signing alias: princeanas (keystore/password are not stored in Git).

The legacy APK application ID com.prince_fahd08np is reference-only. This is a separately installed app, not an update over the old one.

## Verified first rebuild

GitHub Actions run 14 completed successfully on 2026-12-17.
- APKTool 3.0.3 decoded resources/manifest and Smali.
- 3,370 Smali files and 1,016 XML resources were available.
- Branding patch applied, including the new application ID and the three requested social links.
- APKTool rebuilt an unsigned APK around 39 MB.
- Re-decoding the output confirmed the new application ID, Arabic/English labels, IME service class, permission, intent action and metadata.
- A signed test APK has since been created outside the repository with a new owner-delivered JKS key.

This is a verified repack/reconstruction milestone, not proof that all legacy keyboard behavior works on a physical device. Device installation, enabling/selecting the keyboard, Arabic/English typing, suggestions, themes, sound/vibration and social link taps remain to be tested.

## Tooling

- tools/normalize_apk_zip.py: reserializes the source ZIP with valid UTF-8 entry names and clean ZIP extras.
- tools/apply_branding_patch.py: updates package/branding/social links in the decoded APKTool tree.
- ../.github/workflows/decompile-legacy-apk.yml: reproducible workflow.

## Security

Never commit the new keystore or its password. The owner must keep both safe; future signed updates need the same key. The current test APK uses a JAR/v1 signature and is not yet a Play-ready release. For store distribution, sign with Android apksigner (v2/v3) and run device compatibility tests.
