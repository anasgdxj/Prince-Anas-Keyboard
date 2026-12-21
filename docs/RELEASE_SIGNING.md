# Verified Android release signing

The Android application must retain the existing package ID and original release certificate. Never generate a replacement keystore for an update release.

## Required GitHub Actions secrets

Configure these repository secrets before pushing a release tag:

- `ANDROID_KEYSTORE_BASE64`: Base64-encoded original JKS/PKCS12 keystore file.
- `ANDROID_KEYSTORE_PASSWORD`: keystore password.
- `ANDROID_KEY_ALIAS`: original signing key alias.
- `ANDROID_KEY_PASSWORD`: original signing key password.

The workflow accepts Base64 values with or without line breaks. It removes whitespace before decoding. The workflow does not print or upload these values or the keystore.

## Release certificate gate

The keystore is decoded by a dedicated Gradle task after the `clean` task and immediately before release signing. This prevents a clean build from deleting the temporary keystore before the APK is signed.

The publish step updates an existing GitHub Release asset on a retry instead of failing because the release already exists.

The signed release workflow accepts only the previously recorded certificate SHA-256:

`0453ac30154e74c66bcdcf6afa2ec255722091f5e7dc5028560f5e0841911877`

If the supplied keystore does not produce this exact certificate fingerprint, the release is rejected and no APK is published.

## Publishing

Push a tag whose version matches `app/build.gradle.kts` `versionName`, for example `v1.1.0`. The workflow runs release unit tests, builds the APK, verifies package identity, version/tag parity, signature, 16 KB alignment and both native ABIs, then attaches the APK to the GitHub Release.

Debug APKs are not update-compatible release packages and must not be distributed as official updates.
