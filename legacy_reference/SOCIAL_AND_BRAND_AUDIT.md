# Audit of existing brand and social actions

APK analyzed: `كيبورد_البرنس_فهودي_V8_بخط_الايفون.apk`  
APK SHA-256: `44cc870c2d398ed04f2f13253395bb5f377384a831b3fcec7d36b3168397247f`

## Existing About screen actions

The DEX bytecode identifies three distinct click handlers under `com.BenFadelWa.aboutapp.MainActivity`:

| Handler | Current destination | Required destination |
|---|---|---|
| `MainActivity$1.onClick` | `https://instagram.com/pr_fh_1?igshid=1f5scv2m2kywg` | `https://www.instagram.com/anasgdxj?evlk=MWoyMjNkZGc2Z201Yg==` |
| `MainActivity$2.onClick` | `https://t.me/Prince_fahd7` | `https://t.me/Lightforever0` |
| `MainActivity$3.onClick` | `https://www.youtube.com/channel/UCHrqkpR_5ICCwX1alAtapZA` | `https://youtube.com/@anasgdxj?si=BpWQSK-dfOrUpnTQ` |

**UI implication:** the About activity already has three separate social click actions. Update their targets in place; do not add duplicate buttons or redesign the screen for this task.

## Other old-link references found

| Location | Old reference | Treatment |
|---|---|---|
| `com.android.inputmethod.latin.BackupPro$3.onClick` | Old YouTube channel | Update the existing help/channel action. |
| `com.android.inputmethod.latin.DomainEditor$1.onPreferenceClick` | Old YouTube channel | Update only the existing preference action; preserve its ID. |
| `com.android.inputmethod.latin.SkinSelector.onListItemClick` | Old Telegram channel | Update only the existing destination; preserve selector behavior. |
| `com.android.inputmethod.latin.OK_Thanks` | HTML message includes old Telegram URL and old brand | Update text and URL without changing markup structure. |
| Resource strings `sm7`, `sm8`, `sm9` (`0x7f0d0186`–`0x7f0d0188`) | Instagram, YouTube, Telegram info text and old hashtag | Update links and visible brand text. |
| `empty_userdictionary_list` (`0x7f0d013d`) and `empty_shortcut_list` (`0x7f0d0143`) | Tell users to search YouTube for the old channel | Replace the channel wording. |
| `pref_select_background_summary` (`0x7f0d01af`) | Mentions old channel | Replace visible old brand reference. |
| Keyboard shortcut XMLs | `keyOutputText` includes old Telegram and Instagram URLs in at least two keyboard layouts | Update the destination values only, preserving shortcut key codes and behavior. |
| Keyboard XMLs | Key labels include `البرنس فهودي 3/8/10` and `Prince Fahd1` | Update visible labels only; preserve codes and widths. |

## Visible brand strings to review

- Manifest app label resource: `0x7f0d003f` (`english_ime_name`), currently `كيبورد البرنس فهودي V8` in Arabic.
- Secondary app-name resource: `0x7f0d0132` (`app_name`), currently `Prince Fahd`.
- Main activity welcome text: `com.Prince.Fahd.HomeActivity._number`.
- About title text: `com.BenFadelWa.aboutapp.MainActivity.initializeLogic` contains `Prince Fahd`.
- Keyboard key labels contain `البرنس فهودي` / `Prince Fahd`.
- Terms/privacy text contains creator/publisher references to `Prince Fahd` and `SIM ELHATTAP`. These are legal attributions and should not be silently rewritten without confirming the rights-holder wording.

## Preservation facts verified from the APK

- Package/application ID: `com.prince_fahd08np`.
- Manifest `original-package`: `com.android.inputmethod.latin`.
- IME service declaration: `com.android.inputmethod.latin.DictionaryEditor`.
- DEX superclass: `Landroid/inputmethodservice/InputMethodService;`.
- IME permission: `android.permission.BIND_INPUT_METHOD`.
- IME action: `android.view.InputMethod`; metadata key: `android.view.im`.
- `minSdkVersion=8`, `targetSdkVersion=14`, compile SDK 29.

Keep package ID, internal IDs, IME service, and its metadata unchanged for this request.

## Tooling limitation

The working environment has no JADX, APKTool, Android SDK, Gradle, or DEX assembler. Binary XML/resources were parsed locally and DEX string references were traced to their owning methods. This is not a full Java/Kotlin decompilation and does not produce a buildable app source tree. No APK/DEX/manifest/package ID/resource ID/service declaration has been changed.


## Confirmed by the first JADX decompilation artifact (2026-12-17)

GitHub Actions run `50075928444` completed successfully and produced artifact `prince-anas-legacy-decompilation` (artifact ID `17127695730`). The artifact was downloaded and inspected locally.

- JADX emitted **1,687 Java source files** and extracted a resources tree.
- JADX process exit code was **3**, with 19 decompilation errors. The relevant app classes below were nevertheless emitted and their handlers were readable.
- APKTool process exit code was **1**; it failed while opening the DEX container (`ZipDexContainer.NotAZipFileException`). No APKTool XML tree was produced in this run.
- JADX itself extracted a readable `resources/AndroidManifest.xml`, `resources/res/values/strings.xml`, and Arabic string resources. Therefore the manifest and resource observations below are supported by that extracted output, but this is not a clean full APKTool decode.

### Exact code locations confirmed in JADX output

- `com/BenFadelWa/aboutapp/MainActivity.java`: `imageview6`, `imageview7`, and `imageview8` click handlers open Instagram, Telegram, and YouTube respectively. Existing About-screen layout already has these three icons; update targets in place.
- `com/android/inputmethod/latin/BackupPro.java`: `shareKeyboardButton` opens the old YouTube channel.
- `com/android/inputmethod/latin/DomainEditor.java`: preference key `go_website` opens the old YouTube channel.
- `com/android/inputmethod/latin/SkinSelector.java`: the `goToMarket` action opens the old Telegram channel.
- `com/android/inputmethod/latin/OK_Thanks.java`: dialog HTML contains old Telegram link and old keyboard name.
- `com/Prince/Fahd/HomeActivity.java`: welcome/release-notes text names the old keyboard and says “البرنس فهودي”; privacy/terms strings also contain creator/publisher attributions. Do not rewrite legal attribution until its correct replacement wording is confirmed.

### Additional user-visible brand text confirmed

- Launcher label resource `english_ime_name`: Arabic `كيبورد البرنس فهودي V8`; English `Prince Fahd keyboard V8`.
- `app_name`: `Prince Fahd`.
- Launcher activity `BackupPro.java` sets visible title `Prince Fahd V8`.
- `HomeActivity.java` release-notes dialog title is `مالجديد في الإصدار 8.0`; its body contains multiple old-brand mentions.
- Arabic strings `sm7`, `sm8`, `sm9` contain the old Instagram, YouTube, and Telegram details.
- `empty_userdictionary_list`, `empty_shortcut_list`, and `pref_select_background_summary` refer users to the old YouTube channel.
- Keyboard XML resources contain old brand key labels and multi-line `keyOutputText` promotional text with old Instagram, Telegram, Facebook, website, and YouTube links. The new task only supplied replacements for Instagram, Telegram, and YouTube. Do not silently substitute new destinations for Facebook or the website; leave them unchanged or ask for the intended new destination.
