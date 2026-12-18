# UI-to-code preservation map

This map records the existing navigation and ownership points before visual replacement. It is based on the repository's Smali/resource analysis and is a compatibility guide, not a claim that every feature has already passed a physical-device test.

## Navigation and app screens

| Existing surface | Existing implementation | Layout/resource reference | Preserve |
|---|---|---|---|
| App launcher / bootstrap | `com.android.inputmethod.latin.BackupPro` | `main_luncher` — resource ID `0x7f03001a` | Launcher intent, application startup, next-screen routing |
| Intro / splash | `com.Prince.Fahd.MainActivity` | `main` — `0x7f030078` | Existing transition to language/setup flow |
| Language / first-run setup | `com.Prince.Fahd.SwitchLangActivity` + `com.anasgdxj.princekeyboard.ui.SetupUi` | `switch_lang` — `0x7f030081` (presentation replaced) | All 15 legacy view IDs, click/checked listeners, `click` preference and first-run decision |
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


## Detailed screen-to-code contract (JADX source cross-check)

The following behavior was checked against the decompiled Java reference for the existing APK. JADX reported decompilation errors elsewhere, so this section records only the readable methods listed here. The legacy DEX remains the executable source of truth.

### Launcher and first-run setup

**Launcher:** \`com.android.inputmethod.latin.BackupPro\`, layout \`main_luncher\`.
- \`enable_keyboard\`: opens the system input-method settings entry.
- \`switch_to_keyboard\`: calls \`InputMethodManager.showInputMethodPicker()\`.
- \`share_keyboard\`: opens the existing channel action; its destination is supplied by the branding patch.
- The launcher immediately starts \`com.Prince.Fahd.MainActivity\` in its current implementation.

**Splash:** \`com.Prince.Fahd.MainActivity\`, layout \`main\`.
- Reads the shared-preference file \`color\` and keys \`colour\`, \`colourBackgrund\`, \`colourText\`.
- Transitions to \`SwitchLangActivity\` after the existing timer.
- The three color-key spellings are compatibility keys; do not correct their spelling during visual work.

**Setup:** \`com.Prince.Fahd.SwitchLangActivity\`, layout \`switch_lang\`.
- \`button1\`: opens Android input-method settings.
- \`button2\`: opens the IME picker.
- \`imageview3\`: continues to \`HomeActivity\`.
- \`imageview1\`: exits the current app task via \`finishAffinity()\`.
- \`button3\`: opens an obfuscated/decrypted external URL; preserve its existing handler rather than replacing it with an unverified URL.
- Checkbox \`checkbox1\` stores first-run state in preference file \`click\`, keys \`click\` and \`Checkbox1\`.
- The activity reads the \`view\` and \`color\` preference files. It checks \`click == "1"\` to skip setup.

### Main home screen

**Owner:** \`com.Prince.Fahd.HomeActivity\`, layout \`home\`.
- Reads preference files \`color\`, \`click1\`, \`click\`, and \`view\`.
- Main view IDs wired in \`initialize()\`: \`linear1\`, \`linear6\`, \`vscroll1\`, \`textview1\`, \`imageview3\`, \`linear8\`, \`linear13\`, \`imageview1\`, \`linear9\`, \`textview3\`, \`linear14\`, \`button1\`, \`linear15\`, \`linear18\`, \`button2\`, \`linear16\`, \`linear17\`, \`imageview4\`, \`textview4\`, \`imageview5\`, \`textview5\`, \`linear19\`, \`linear20\`, \`imageview6\`, \`textview6\`, \`imageview7\`, \`textview7\`.
- \`imageview3\` long-press starts a multi-image content picker; keep the long-press behavior separate from its tap action.
- Tapping \`imageview3\` opens an action dialog (\`dilaog\`) with nine existing actions wired to:
  1. \`_intent_themesMainChang()\`
  2. \`_themes()\`
  3. \`_coom()\`
  4. \`_dataHome()\`
  5. \`_in()\`
  6. \`_Refrsh()\`
  7. \`_anopinion()\`
  8. \`_siast()\`
  9. \`_itfaqia()\`
- \`imageview1\` returns to setup by setting \`click/click="2"\` and launching \`SwitchLangActivity\`.
- \`linear16\` opens \`AutoTextEditor\`.
- \`linear17\` opens the chooser for keyboard themes and dialog themes.
- \`linear19\` opens the detailed keyboard settings hub.
- \`linear20\` opens \`PerfectInputLanguageSelection\`.
- \`button1\` opens dialog layout \`dialog1\` with edit fields \`t1\`, \`t2\` and action \`b1\`.
- \`button2\` opens dialog layout \`call\`; keep all its inner IDs and listener behavior.
- The home reset action clears the \`color\`, \`click\`, \`click1\`, and \`view\` preference files. Do not reuse this action as an ordinary theme reset.

### Themes

**Theme catalogue:** \`com.Prince.Fahd.ThemesHomeActivity\`, layout \`themes_home\`.
- Bound IDs: \`linear4\`, \`linear2\`, \`linear3\`, \`linear5\`, \`linear1\`, \`imageview1\`, \`edittext1\`, \`textview1\`, \`imageview2\`, \`imageview3\`, \`webview1\`, \`listview1\`, \`progressbar1\`.
- Reads Intent extras \`st\`, \`url\`, and \`name\`. Preserve the exact extra names and the distinction between \`st="t"\` (dialog/app appearance theme files) and \`st="ty"\` (keyboard skin APKs).
- Uses \`DownloadManager\`, list adapter actions, preview navigation to \`ViewimageActivity\`, and the existing install handler for downloaded keyboard skin APKs.
- Current storage directories include \`/Prince Fahd/Themes Main/\` and \`/Prince Fahd/Themes K.Y/\`; the \`.fahd\` file suffix is an existing data format. These are internal backward-compatible paths and must not be renamed as a cosmetic brand cleanup.

**Keyboard skin chooser:** \`com.android.inputmethod.latin.SkinSelector\`.
- Internal skin selection writes \`Calibration.PREF_KEYBOARD_LAYOUT\`.
- External skin selection writes \`external_skin\`.
- Selecting an internal skin clears \`external_skin\`; preserve that mutually exclusive behavior.

**Appearance/settings PreferenceActivities:**
- \`com.tools.Appearance\` → \`elhattapAppearance\`
- \`com.tools.Backup\` → \`elhattapBackup\`
- \`com.tools.Tweaks\` → \`elhattapTweaks\`
- \`com.tools.Layout\` → \`elhattapLayout\`
- \`com.tools.Languages\` → \`elhattapLanguages\`
- \`com.tools.voice\` → \`elhattapvoice\`
- \`com.tools.suggestions\` → \`elhattapsuggestions\`
- \`com.tools.gesters\` → \`elhattapgesters\`
- \`com.SimElhattap.MoreElhattap.Elhattap\` → \`Elhattap_Xml_1\`
- \`com.android.inputmethod.latin.PerfectInputLanguageSelection\` → \`language_prefs\`
- \`com.android.inputmethod.latin.DomainEditor\` → \`prefs\`
- \`com.android.inputmethod.latin.AutoTextEditor\` → layout \`edit_list\`.

### About

**Owner:** \`com.BenFadelWa.aboutapp.MainActivity\`, layout \`BenFadelWa_about\`.
- Social image IDs \`imageview6\`, \`imageview7\`, \`imageview8\` are three separate existing click targets for Instagram, Telegram and YouTube.
- Keep these IDs/listeners and update only their destination strings; do not duplicate the social actions.

### IME engine (must not be visually or behaviorally rewritten as a screen)

**Service:** \`com.android.inputmethod.latin.DictionaryEditor\`.
- Maintains the InputMethodService lifecycle, composing/input connection, candidates, correction/suggestions and dictionary integrations.
- Related classes include \`LatinKeyboard\`, \`LatinKeyboardView\`, \`CandidateView\`, \`Suggest\`, \`WordComposer\`, and dictionary classes.
- The keyboard view, candidate strip, key hitboxes and action-key semantics must remain unchanged while branding assets/theme presentation are updated.
- Keep \`BIND_INPUT_METHOD\`, \`android.view.InputMethod\`, and \`android.view.im\` manifest contract.

### Rules for a safe redesign

1. Rebuild each surface without changing the IDs listed above unless the owning Activity/Smali references are migrated in the same change.
2. Preserve the exact preference file names, keys, types and default values.
3. Preserve Intent extra names, result request codes, long-click versus click distinction, and DownloadManager destinations.
4. Preserve the theme file directories and \`.fahd\` extension until a versioned file migration exists.
5. Keep the contacts dictionary permission guard and nullable \`help_screen\` preference guard.
6. A visual redesign is not accepted until a static listener/reference audit finds no missing IDs and the relevant Activity/Service classes still assemble into DEX. Physical typing remains a separate real-device verification.

## Exact view-ID inventory from the signed-build reference

The following IDs were cross-checked in the generated AAPT2 trees and public resource-ID map. Keep them intact in replacements.

### Launcher layout main_luncher — 0x7f03001a

- Primary title: textView1 (0x7f080015)
- Enable keyboard: enable_keyboard (0x7f080017)
- Show keyboard picker: switch_to_keyboard (0x7f080018)
- Share/action: share_keyboard (0x7f080019)
- Layout-defined callbacks: Abo_Smhan_About, Abo_Smhan_Language, Abo_Smhan_Settings, Abo_Smhan_Shortcuts, Abo_Smhan_Themes
- Supporting IDs include vscroll1, linear11, linear12, imageview3–imageview10, textview4–textview11 and several linear containers.

### Splash main — 0x7f030078

- linear1 (0x7f080069)
- imageview1 (0x7f080044)
- textview2 (0x7f08004a)

### Setup switch_lang — 0x7f030081

- button1 (0x7f080035): Android input-method settings
- button2 (0x7f0800aa): IME picker
- button3 (0x7f0800c6): existing obfuscated external action
- checkbox1 (0x7f0800c7): first-run preference
- imageview1 (0x7f080044), imageview2 (0x7f080049), imageview3 (0x7f080046)
- textview1 (0x7f080062), textview2 (0x7f08004a)
- Containers: linear1, linear2, linear3, linear6, linear7, linear8

### Home home — 0x7f030077

- button1 (0x7f080035), button2 (0x7f0800aa)
- imageview1 (0x7f080044), imageview3 (0x7f080046)
- textview1 (0x7f080062), textview3 (0x7f080047)
- linear16 (0x7f080048): AutoTextEditor
- linear19 (0x7f08004b): detailed keyboard-settings hub
- linear20 (0x7f08004f): language selection
- linear17 (0x7f0800b3): theme choices
- Other wired/display IDs: imageview4–imageview7, textview4–textview7, linear1, linear6, linear8, linear9, linear13, linear14, linear15, linear18, vscroll1

### Theme catalogue themes_home — 0x7f030084

- imageview1 (0x7f080044), imageview2 (0x7f080049), imageview3 (0x7f080046)
- edittext1 (0x7f0800af): filter/search
- textview1 (0x7f080062)
- listview1 (0x7f0800ad)
- progressbar1 (0x7f0800ae)
- webview1 (0x7f0800c8)
- Containers: linear1, linear2, linear3, linear4, linear5

### About BenFadelWa_about — 0x7f030029 (qualifier v1)

- imageview6 (0x7f080055): Instagram
- imageview7 (0x7f080059): Telegram
- imageview8 (0x7f080068): YouTube
- Header/content: textview1 (0x7f080062), textview2 (0x7f08004a), textview3 (0x7f080047), textview4 (0x7f08004e)
- Supporting containers and icons: linear1–linear9, vscroll1, imageview2–imageview5

### Dialog layouts called by HomeActivity

- dilaog (0x7f030076): nine-action home menu. Preserve textview2–textview10 because nine listeners are attached in code.
- dialog1 (0x7f030074): custom input dialog; IDs t1, t2, b1, bg, linear1, imageview1.
- call (0x7f030070): multi-action dialog; IDs t1, textview3–textview8, bg, linear1, imageview1.
- dialog_1 (0x7f030075): policy/terms dialog; IDs t1, t2, b1, bg, linear1, linear3, imageview1, vscroll1.

## Exported source-reference inventory

The successful UI-reference artifact for build run 50342633753 contains:
- 205 layout records with IDs and AAPT2 tree dumps.
- 12 preference XML entries (including qualifier-specific variants).
- 356 selected activity/service Smali files.
- 102 referenced graphics assets.
- 1,015 exported files in total, including compiled layout payloads and the resource restoration report.

This artifact was produced from the same signed APK resource paths checked by the build. It is diagnostic and is not added to the app APK.

## First-run setup redesign implementation

- `SetupUi` now provides the gold-on-midnight RTL setup screen.
- `SwitchLangActivity.onCreate()` calls `SetupUi.create(Activity)` instead of inflating the old `switch_lang` layout.
- The Activity's original `initialize()` and `initializeLogic()` methods still run unchanged after the view is created. This preserves the existing button listeners, checkbox listeners, SharedPreferences keys, system input-method settings intent and IME picker action.
- All 15 view IDs/types consumed by `SwitchLangActivity` are recreated: six LinearLayouts, three ImageViews, three Buttons, one CheckBox and two TextViews.
- The setup help action's AES-encrypted previous-owner YouTube video was decoded during audit and replaced with the approved Prince Anas YouTube channel URL. The same AES/key/decryption flow remains intact.
- CI requires the compiled `SetupUi` class in the final DEX. This is a structural check; setup taps still require a real-device check.
