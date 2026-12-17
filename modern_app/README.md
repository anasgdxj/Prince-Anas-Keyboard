# modern_app

This is the target location for the clean, buildable Android application source.

**Status: source reconstruction pending.** Preliminary APK inspection has confirmed the current application ID, the InputMethodService class and superclass, and the three existing About-screen social click handlers. The original DEX files have not yet been fully decompiled to Java, and the app's resource tree has not yet been completely decoded with APKTool.

Do not add a placeholder keyboard service or claim this folder builds until the full decompilation is inspected and the existing keyboard behavior can be reconstructed responsibly.

The committed workflow at `.github/workflows/decompile-legacy-apk.yml` prepares a JADX/APKTool analysis artifact. Start it manually from GitHub Actions. After the artifact is available, use it to create the actual source project here and implement the branding/link changes without changing the package ID, internal resource IDs, or IME declaration.
