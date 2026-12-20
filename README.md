# Prince Anas Keyboard — كيبورد البرنس أنس

React + TypeScript + Vite web rewrite of the **Prince Anas Keyboard** application, preserving the core features, visual identity, binary dictionaries, text shortcut codec, and GitHub release update center.

## Features Ported

- **First-Run Setup (`setup`)**: Guided setup flow with persistent skip preference (`click` / `Checkbox1`) and direct activation of the live keyboard workbench.
- **Home Dashboard (`home`)**: Midnight navy & gold dashboard matching the original palette with quick access to all six management screens and the official Telegram channel.
- **Live Interactive Keyboard Surface**: Arabic, English (QWERTY), and Symbols layouts with Shift, Globe language switcher, optional Arabic/Latin number row, adjustable key height (`40–60 px`), Web Audio key click synthesis, Vibration API haptics, and real-time text expansion on Space.
- **Authentic Binary Dictionary Engine**: Reads the repository's original AOSP LatinIME Format v1 dictionaries (`public/dictionaries/raw_en_binary.dict` and `public/dictionaries/raw-en_en_binary.dict`) directly in the browser for prefix matching, proximity-key suggestions, and bigram next-word predictions.
- **Writing Settings (`settings`)**: Auto-saved preferences for suggestions, number row, vibration, sound, and key height.
- **Theme Gallery (`themes`)**: All six built-in themes (`midnight`, `carbon`, `ceramic`, `twilight`, `monochrome`, `pink`) with legacy index mapping (`15`–`19`).
- **Languages (`languages`)**: Default starting language selector (Arabic / English).
- **Text Shortcuts (`shortcuts`)**: Full CRUD backed by `localStorage` (`autotext.db::autotext`), case-insensitive lookup, live Space-bar expansion, and RFC-4180 CSV + `prince-anas-shortcuts` JSON import/export with size and length validation.
- **Update Center (`updates`)**: Live HTTPS check against GitHub Releases (`anasgdxj/Prince-Anas-Keyboard`) with trusted URL validation, version comparison against `v1.1.0`, and APK release details.
- **About (`about`)**: Brand emblem and official Telegram, Instagram, and YouTube links.

## Development

```bash
npm install
npm run dev      # Starts Vite on http://0.0.0.0:3000
npm run lint     # Type-checks with tsc --noEmit
npm run build    # Builds production bundle into dist/
```

## Browser Limitations

- Web browsers cannot register a system-level Android Input Method Editor (`InputMethodService`), launch Android system keyboard settings, or install APKs. Those actions focus the embedded live interactive keyboard or open the official GitHub release page.
- Persistence uses browser `localStorage` instead of Android `SharedPreferences` and SQLite `autotext.db`.
- Native C++ JNI dictionary acceleration is replaced with a TypeScript Format v1 binary dictionary reader using the same dictionary files.

## License & Notices

See `LICENSES/Apache-2.0.txt` and `NOTICE.md`.
