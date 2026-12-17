# modern_app — Prince Anas Keyboard

This directory is the target for the new, separately installable Android application.

## Application identity

- Display name: `كيبورد البرنس أنس`
- Target application ID: `com.anasgdxj.princekeyboard`
- Signing: new signing key; never reuse or claim to recover the unavailable legacy key.
- The old ID `com.prince_fahd08np` is reference-only.

## Current status

This is not yet a complete buildable app source project. The previous JADX artifact contains 1,687 Java files but has 19 decompilation errors; JADX output must be reviewed and repaired before inclusion in a build. APKTool resource decoding did not succeed in that run. A corrected analysis workflow is now committed and must be verified.

## Required implementation

Reconstruct a functional Android IME, including service declaration, key rendering/input, Arabic and English layouts, language switching, suggestions/dictionary, themes/skins, settings and the existing auxiliary screens where evidence supports them. Keep a feature checklist distinguishing implemented and unverified behavior.

The old app must remain untouched. Do not claim that the new app builds or preserves all legacy features until build and device-level IME tests pass. Keep all signing material out of source control.
