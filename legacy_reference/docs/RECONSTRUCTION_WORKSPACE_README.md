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

## Rebuilt native runtime — build 53

The install blocker caused by missing ARM64 native code has been addressed in the build pipeline.

- The keyboard JNI implementation is rebuilt from pinned LatinIME source commit `ea575f0e110d829f479805b8aa4b117dc4e349e2`.
- The JNI registration path is adapted to this application's `com.android.inputmethod.latin.ProximityInfo` class.
- Legacy Java fields store native handles as 32-bit integers. The rebuilt native library uses a synchronized opaque-handle registry instead of truncating 64-bit pointers.
- The JNI library is built for `armeabi-v7a`, `arm64-v8a`, `x86`, and `x86_64`.
- All LOAD segments in the four generated libraries use 16 KB alignment.
- Obsolete AppCloner startup metadata/components were removed from the manifest. The keyboard service and LatinIME JNI remain registered.

### Signed candidate artifact

- GitHub Actions run: [53](https://github.com/anasgdxj/Prince-Anas-Keyboard/actions/runs/50131534683)
- Package ID: `com.anasgdxj.princekeyboard`
- Version: `1.0.0` (`versionCode=1`)
- minSdk: 24; targetSdk: 36
- APK SHA-256: `6769a07149630eaeb15ae563aa6fd1d6415b7ed6c6b0d16c2b4d68c43d82cb31`
- Signing certificate SHA-256: `0453ac30154e74c66bcdcf6afa2ec255722091f5e7dc5028560f5e0841911877`
- APK ZIP integrity and APK Signature Scheme v2/v3 verification passed.

This is a signed install candidate, not a claim of complete physical-device acceptance. No handset was connected to CI, so installation, enabling the IME, real Arabic/English typing, dictionary suggestions, themes, sound and vibration still require a device test. The full AndroidX Maven migration also remains deferred; the legacy runtime is preserved.
