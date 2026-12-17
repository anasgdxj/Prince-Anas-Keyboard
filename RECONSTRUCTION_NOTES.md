# APK reverse-engineering findings — Prince Anas Keyboard

## Input reviewed

- Original APK: `كيبورد_البرنس_فهودي_V8_بخط_الايفون.apk`
- Extraction bundle: `keyboard_prince_fahoodi_extracted_bundle.zip`
- DEX files present: `classes.dex` and `classes2.dex`
- Manifest: binary Android XML; not yet decoded to a readable manifest.
- This extraction is not a buildable Android Studio source project.

## Confirmed strings and legacy social URLs found in DEX

The DEX bytecode contains the old brand text `حمل كيبورد البرنس فهودي V8` and these legacy links:

- Instagram: `https://instagram.com/pr_fh_1?igshid=OGQ2MjdiOTE=`
- Telegram: `https://t.me/Prince_fahd7`
- YouTube channel: `https://www.youtube.com/channel/UCHrqkpR_5ICCwX1alAtapZA`
- Other YouTube video links also exist in the bytecode:
  - `https://youtu.be/zmF2huAM5dE`
  - `https://youtu.be/GMnAI-9REqs`
  - `https://youtu.be/lwTh5QnTKTA`
- An old website link was also found:
  `https://www.princefahd.com/2022/12/blog-post.html?m=1`

These findings establish that the old links are embedded in DEX strings. They do **not** yet establish which exact screen or click handler uses each string; that requires JADX decompilation and navigation tracing.

## New links requested by the owner

- Instagram: `https://www.instagram.com/anasgdxj?evlk=MWoyMjNkZGc2Z201Yg==`
- YouTube: `https://youtube.com/@anasgdxj?si=BpWQSK-dfOrUpnTQ`
- Telegram: `https://t.me/Lightforever0`

## Important preservation notes

- The binary manifest contains the visible app label `كيبورد البرنس فهودي V8`.
- App Cloner metadata includes an encoded `originalPackageName` value which decodes to `com.prince_fahd08np`. This is metadata only; do not treat it as verified final Android manifest package/application ID until the binary manifest is decoded.
- DEX strings show Android IME classes including `InputMethodService` and LatinIME-related classes. Preserve the existing service declaration and IDs.
- No application code or binary DEX/manifest was modified during this documentation pass.

## Next required step before app edits

Decode the binary manifest/resources and decompile both DEX files with APKTool/JADX. Then identify the actual application ID, the InputMethodService declaration, the settings/about UI, the existing social buttons, and the handlers that open legacy URLs. Only then implement the new display name and the three requested URLs in a reconstructed, buildable project under `modern_app/`.
