# Prince Anas Keyboard — Architecture & Design Rules

## Source of truth
The Android installable is the reconstructed native app, not the browser preview. The Vite/React project in src/ is useful for layout exploration and interaction concepts, but its localStorage, mock IME switches, and browser-only gesture surface are not Android keyboard behavior.

The APK build pipeline is deliberately split:
1. Apktool decodes the original APK and preserves its resource table, executable legacy DEX, dictionaries, and native payload.
2. Python patchers apply branding and targeted layout/Smali redirects.
3. Gradle compiles only app-owned Java bridge classes.
4. The DEX injector merges those bridge classes into the rebuilt APK.
5. The native LatinIME engine is built for the supported ABIs, then the APK is aligned, audited, signed, and verified.

Do not replace this pipeline with a conventional app rebuild unless the migration plan explicitly accounts for original resource IDs, legacy DEX, keyboard dictionaries, and signing continuity.

## Shortcut data model
- Canonical database: autotext.db.
- Table: autotext.
- Columns: _id INTEGER PRIMARY KEY AUTOINCREMENT, key TEXT, value TEXT.
- Existing AutoTextEditor owns add/edit/delete flows and its cursor adapter.
- The redesigned view must keep android.R.id.list, android.R.id.empty, the row TextView ID 0x7f080005, and the dialog EditText IDs 0x7f080007 / 0x7f080008.
- Imports merge by key inside a SQLite transaction. They update matching keys and insert missing keys; they never clear unrelated entries.
- JSON export/import uses UTF-8 and the prince-anas-shortcuts format. CSV uses quoted-field escaping and a key,value header.
- File access must use Android's Storage Access Framework. Limit imports to 2 MiB and reject malformed or overlong entries.

## Design system
- Midnight background: #0B1220.
- Surface: #121D30.
- Raised surface: #1B2940.
- Gold accent: #D5B56D.
- Ivory primary text: #F4F0E6.
- Muted text: #AEB8C8.
- Borders: #574C34.
- Use KeyboardDesignSystem shape, palette, and transition helpers.
- Use PrinceIconView for 28 outline icons. Since it subclasses ImageView, retain all legacy IDs and view types.
- Motion is limited to subtle screen entry, navigation fade, and tactile press feedback. Do not intercept keystrokes or IME gestures.

## Safety checks before merge
- Confirm the exact application ID and signer certificate are unchanged.
- Confirm the InputMethodService still has android.permission.BIND_INPUT_METHOD, android.view.InputMethod, and android.view.im metadata.
- Confirm the existing key codes, language toggling, suggestion-selection path, and database contract were not changed.
- Ensure every bridge class appears in the final APK DEX.
- Check APK ZIP integrity, ABI payloads, 16 KB alignment, and apksigner verification.
- CI does not replace a real installation/typing test on Android hardware.
