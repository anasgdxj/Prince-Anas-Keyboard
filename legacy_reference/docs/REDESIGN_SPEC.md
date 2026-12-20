# Prince Anas Keyboard — visual redesign specification

## Visual identity

Use the approved gold-on-midnight identity already represented by the new launcher mark. Avoid green.

### Core palette

| Token | Color | Use |
|---|---|---|
| Midnight | #0B1220 | Main dark background |
| Deep surface | #121D30 | Cards, sheets, grouped settings |
| Raised surface | #1B2940 | Pressed/raised interactive surfaces |
| Champagne gold | #D5B56D | Primary action, selected state, icon accents |
| Muted gold | #A98745 | Secondary borders and subtle dividers |
| Primary text | #F4F0E6 | Main text on dark surfaces |
| Secondary text | #AEB8C8 | Supporting labels and hints |
| Warm light surface | #F6F2E9 | Optional light theme background |
| Ink | #1C2638 | Text on light surfaces |

## Layout language

- Use an RTL-first composition for Arabic screens, with predictable mirrored alignment for system-driven controls.
- Use clear screen titles, short section descriptions and consistent spacing.
- Prefer a small number of meaningful cards instead of decorative borders around every item.
- Make primary actions visually distinct from secondary actions; avoid tiny touch targets.
- Keep the keyboard key grid, key hitboxes, candidate strip, composing behavior and popup geometry separate from app-screen redesign.
- Keep long text scrollable, especially terms/privacy and setup/help content.
- Preserve content and actions; redesign presentation only.

## Screen order

1. Setup: implemented as the native `SetupUi` bridge with two-step guidance to enable and select the keyboard; the original system intents and remember-choice checkbox listeners remain in `SwitchLangActivity`.
2. Home: brand header, keyboard setup/help actions, then grouped sections for themes, language, shortcuts and advanced keyboard settings. Keep the nine existing overflow actions.
3. Theme catalogue: modern search/header, clear preview/download/install states, while preserving st, url, name, DownloadManager and file paths.
4. Settings: retain every Preference XML and key; restyle groups and controls without renaming preference keys.
5. About: clean brand/credits section and the same three social destinations.
6. Splash/launcher: consistent mark, title and optional/reduced motion.

## Accessibility and responsive behavior

- Preserve font scaling and dynamic text sizes.
- Use at least 48dp interactive touch areas for newly authored controls.
- Keep contrast high for both dark and light surfaces.
- Avoid text baked into images; use live TextViews.
- Do not assume a fixed device width. Use scroll containers and weights for smaller displays.
- Honour system font scale and RTL direction.

## Compatibility gate

Before a redesigned screen replaces its existing one:
- the Activity must still resolve every view ID it looks up;
- all XML-declared click callback method names must still exist;
- all existing click and long-click distinctions must remain;
- preference files, keys, value types, defaults and intent extras must stay stable;
- APK static checks must confirm that all expected components/resources remain;
- physical typing remains a separate real-device verification and is not inferred from static APK checks.