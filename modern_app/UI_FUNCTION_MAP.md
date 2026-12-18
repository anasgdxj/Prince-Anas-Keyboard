# UI-to-code preservation map

This map records the existing navigation and ownership points before visual replacement. It is based on the repository's Smali/resource analysis and is a compatibility guide, not a claim that every feature has already passed a physical-device test.

## Navigation and app screens

| Existing surface | Existing implementation | Layout/resource reference | Preserve |
|---|---|---|---|
| App launcher / bootstrap | `com.android.inputmethod.latin.BackupPro` | `main_luncher` — resource ID `0x7f03001a` | Launcher intent, application startup, next-screen routing |
| Intro / splash | `com.Prince.Fahd.MainActivity` | `main` — `0x7f030078` | Existing transition to language/setup flow |
| Language / first-run setup | `com.Prince.Fahd.SwitchLangActivity` | `switch_lang` — `0x7f030081` | `click` preference and first-run decision |
| Main app/home | `com.Prince.Fahd.HomeActivity` | `home` — `0x7f030077` | Existing click handlers, saved preferences, dialogs and navigation |
| About / social actions | `com.BenFadelWa.aboutapp.MainActivity` | Existing About layout and three social handlers | Keep the three existing buttons and their new destinations |
| Keyboard runtime | `com.android.inputmethod.latin.DictionaryEditor` | Input view + candidate view | InputMethodService lifecycle, key input, candidates, composing, dictionaries and suggestions |
| Keyboard settings | `com.android.inputmethod.latin.DomainEditor` | Existing Preference screen | Preference IDs, keys, defaults and click behavior |
| Theme landing/gallery | `com.Prince.Fahd.ThemesHomeActivity` | Existing theme screen and adapter | Theme previews, selection callbacks and persistence |
| Skin/theme chooser | `com.android.inputmethod.latin.SkinSelector` | Existing list screen | Selection, persistence and keyboard skin loading |

## Navigation and persistence dependencies

- The setup flow checks the SharedPreferences file/key named `click`; do not rename it while redesigning the first-run screen.
- `HomeActivity` also reads and writes existing first-run preference keys, including `click` and `click1`.
- Settings and keyboard appearance are backed by the existing default SharedPreferences and legacy preference keys. Preserve key strings and value types unless a deliberate migration is added.
- The IME declaration must remain associated with `com.android.inputmethod.latin.DictionaryEditor`, with `android.permission.BIND_INPUT_METHOD`, the `android.view.InputMethod` action and `android.view.im` metadata.
- The crash guards in the contacts-dictionary initialization and optional `help_screen` preference are compatibility fixes; do not remove them during UI work.

## Redesign rule

Replace visual presentation in controlled layers. Before replacing a layout, inventory every view ID read by its owning Activity/Preference class and every listener that uses it. Recreate the required IDs or update the references together. Never replace a layout with a visually similar but functionally empty screen.

Do not rename legacy class descriptors or resource IDs as a cosmetic cleanup. DEX method references, manifest declarations and resource lookups depend on them.

## Verification status

Static repository/build checks can confirm that the manifest contract, DEX classes, resources, layout XML, signatures and known old external strings are present/absent as expected. They cannot prove that typing, suggestions, a tap path or a theme change works on a physical phone. Those behaviors remain unverified until a real-device test is performed.


## Additional internal legacy identifiers found in the final APK

The final DEX scan also found generated resource-class descriptors under `com/prince_fahd08` and the old private storage suffix `.fahd`. These are not display strings or external destinations. They are kept untouched because resource references and saved-theme/file paths may depend on them. A future namespace migration must trace all class, field, manifest and stored-data references before renaming them.


## Generated UI source reference

Each successful CI build now exports a read-only prince-anas-ui-reference artifact containing all 205 decoded layout XML files, relevant values/preferences, referenced graphics and launcher icon variants, plus selected Smali for launcher, setup, home, theme, settings, About and IME components. The JSON index records view IDs, click listeners, included layouts, resource IDs and conservative layout references.

The reference export is diagnostic only and is not packaged into the APK. It is the basis for the next screen-by-screen redesign while preserving existing IDs and callbacks.


## Source export correction

The original APK stores its 205 layouts as compiled binary XML under APKTool's unknown resource tree, not as decoded XML under res/layout. The reference exporter now reads the resource restoration manifest, retains compiled layout payloads, and generates readable AAPT2 XML-tree dumps from the final signed APK's normalized resource paths.
