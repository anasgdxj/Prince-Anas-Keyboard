#!/usr/bin/env python3
"""Add eleven compatible keyboard skins, including five new color themes.

Each theme is a LatinKeyboardView layout (same attributes as the original skins) plus a
key-background selector. They are appended to Calibration.THEMES (indices 9-19) and to the
SkinSelector list, so they use the original skin pipeline: selecting a skin writes the
pref_keyboard_layout_20100902 preference, the engine re-inflates the keyboard immediately, and
the choice is persisted by SharedPreferences. Key codes, labels and engine logic are untouched.
"""
from __future__ import annotations
import re
import sys
from pathlib import Path

# name, arabic label, keyboard bg, key, key pressed, special/checked key, text, dark?
THEMES = [
    ("royal_gold", "\u0627\u0644\u0630\u0647\u0628\u064a \u0627\u0644\u0645\u0644\u0643\u064a", "#ff120d05", "#ff2e2412", "#ff5c4818", "#ff201a0c", "#ffe8c866", True),
    ("midnight_navy", "\u0627\u0644\u0644\u064a\u0644 \u0627\u0644\u0643\u062d\u0644\u064a", "#ff0b1f44", "#ff1c3466", "#ff2e4d8a", "#ff0f2a5c", "#fff4daa4", True),
    ("pure_black", "\u0627\u0644\u0623\u0633\u0648\u062f \u0627\u0644\u0646\u0642\u064a", "#ff000000", "#ff1c1c1e", "#ff3a3a3c", "#ff2c2c2e", "#ffffffff", True),
    ("silver_luxury", "\u0627\u0644\u0641\u0636\u064a \u0627\u0644\u0641\u0627\u062e\u0631", "#ffc9cdd3", "#fff4f5f7", "#ffffffff", "#ffaeb4bd", "#ff1b2330", False),
    ("warm_sand", "\u0627\u0644\u0631\u0645\u0644\u064a \u0627\u0644\u062f\u0627\u0641\u0626", "#ffd9c7a3", "#fffaf1de", "#ffffffff", "#ffc3a971", "#ff4a3719", False),
    ("classic_light", "\u0627\u0644\u0641\u0627\u062a\u062d \u0627\u0644\u0643\u0644\u0627\u0633\u064a\u0643\u064a", "#ffe4e6ea", "#ffffffff", "#ffd0d4db", "#ffbfc4cd", "#ff202124", False),
    ("carbon_black", "أسود كربوني", "#ff0d0f14", "#ff161922", "#ff2b303b", "#ff252b35", "#ffffffff", True),
    ("porcelain_white", "أبيض خزفي", "#fff0f1f4", "#ffffffff", "#ffdce0e6", "#ffe6e9ef", "#ff20242b", False),
    ("aurora_color", "ألوان الشفق", "#ff101a26", "#ff26364b", "#ff3d536c", "#ff416c72", "#ffffffff", True),
    ("mono_contrast", "أبيض وأسود", "#ff000000", "#ffffffff", "#ffbfc4cc", "#ffe5e7eb", "#ff000000", False),
    ("rose", "وردي هادئ", "#ff21131d", "#ff492738", "#ff70435b", "#ff8b526b", "#fffff4fa", True),
]
BASE_INDEX = 9  # keep original indices 0-8 and append styles at 9-19


def shape(color: str) -> str:
    return (f'<inset android:insetLeft="2.0dp" android:insetTop="3.0dp" android:insetRight="2.0dp" android:insetBottom="3.0dp">'
            f'<shape android:shape="rectangle"><solid android:color="{color}" /><corners android:radius="8.0dp" /></shape></inset>')


def key_selector(key, pressed, special) -> str:
    return f'''<?xml version="1.0" encoding="utf-8"?>
<selector xmlns:android="http://schemas.android.com/apk/res/android">
    <item android:state_pressed="true">{shape(pressed)}</item>
    <item android:state_checkable="true" android:state_checked="true">{shape(special)}</item>
    <item>{shape(key)}</item>
</selector>
'''


def layout(bg, drawable, text, dark) -> str:
    preview, popup = ("key_preview_ics1", "ab_theme_layout_v5") if dark else ("key_preview_ics", "ab_theme_layout_v3")
    return f'''<?xml version="1.0" encoding="utf-8"?>
<com.android.inputmethod.latin.LatinKeyboardView android:id="@id/LatinkeyboardBaseView" android:background="{bg}" android:paddingBottom="@dimen/keyboard_bottom_padding" android:layout_width="match_parent" android:layout_height="wrap_content" android:layout_alignParentBottom="true" latin:keyBackground="@drawable/{drawable}" latin:keyTextColor="{text}" latin:keyPreviewLayout="@layout/{preview}" latin:popupLayout="@layout/{popup}"
  xmlns:android="http://schemas.android.com/apk/res/android" xmlns:latin="http://schemas.android.com/apk/res-auto" />
'''


def smali_escape(s: str) -> str:
    return "".join(c if ord(c) < 128 else f"\\u{ord(c):04x}" for c in s)


def must_sub(text: str, old: str, new: str, count: int = 1) -> str:
    if text.count(old) != count:
        raise RuntimeError(f"Expected {count} occurrence(s) of {old!r}, found {text.count(old)}")
    return text.replace(old, new)




def apply_selector_branding(project: Path) -> None:
    """Brand the legacy ListActivity theme picker without changing selection behavior."""
    manifest = project / "AndroidManifest.xml"
    xml = manifest.read_text(encoding="utf-8")
    target = 'android:name="com.android.inputmethod.latin.SkinSelector"'
    if xml.count(target) != 1:
        raise RuntimeError(f"Expected one SkinSelector activity in manifest, found {xml.count(target)}")
    name_at = xml.index(target)
    tag_start = xml.rfind("<activity", 0, name_at)
    tag_end = xml.find(">", name_at)
    if tag_start < 0 or tag_end < 0:
        raise RuntimeError("Could not isolate SkinSelector activity tag")
    tag = xml[tag_start:tag_end + 1]
    if 'android:theme="@style/PrinceAnasSkinSelector"' not in tag:
        if 'android:theme="' in tag:
            tag = re.sub(r'android:theme="[^"]+"', 'android:theme="@style/PrinceAnasSkinSelector"', tag, count=1)
        else:
            tag = tag[:-1] + ' android:theme="@style/PrinceAnasSkinSelector">'
        xml = xml[:tag_start] + tag + xml[tag_end + 1:]
        manifest.write_text(xml, encoding="utf-8")

    values = project / "res" / "values"
    values.mkdir(parents=True, exist_ok=True)
    styles_path = values / "styles.xml"
    styles = styles_path.read_text(encoding="utf-8")
    if 'name="PrinceAnasSkinSelector"' not in styles:
        style_block = """
    <style name="PrinceAnasSkinSelector" parent="@android:style/Theme.Material">
        <item name="android:colorPrimary">#161922</item>
        <item name="android:colorPrimaryDark">#0D0F14</item>
        <item name="android:colorAccent">#F5B742</item>
        <item name="android:colorControlActivated">#F5B742</item>
        <item name="android:colorControlHighlight">#33F5B742</item>
        <item name="android:windowBackground">#0D0F14</item>
        <item name="android:colorBackground">#0D0F14</item>
        <item name="android:textColorPrimary">#FFFFFF</item>
        <item name="android:textColorSecondary">#949BA4</item>
        <item name="android:statusBarColor">#0D0F14</item>
        <item name="android:navigationBarColor">#0D0F14</item>
        <item name="android:windowLightStatusBar">false</item>
        <item name="android:windowActionModeOverlay">true</item>
        <item name="android:listDivider">@drawable/pa_theme_divider</item>
        <item name="android:actionBarStyle">@style/PrinceAnasSkinSelector.ActionBar</item>
    </style>
    <style name="PrinceAnasSkinSelector.ActionBar" parent="@android:style/Widget.Material.ActionBar.Solid">
        <item name="android:background">#161922</item>
        <item name="android:titleTextStyle">@style/PrinceAnasSkinSelector.ActionBarTitle</item>
        <item name="android:elevation">0dp</item>
    </style>
    <style name="PrinceAnasSkinSelector.ActionBarTitle" parent="@android:style/TextAppearance.Material.Widget.ActionBar.Title">
        <item name="android:textColor">#FFFFFF</item>
        <item name="android:textSize">18sp</item>
    </style>
"""
        if "</resources>" not in styles:
            raise RuntimeError("Could not locate resources closing tag in values/styles.xml")
        styles_path.write_text(styles.replace("</resources>", style_block + "</resources>", 1), encoding="utf-8")

    divider = project / "res" / "drawable" / "pa_theme_divider.xml"
    divider.parent.mkdir(parents=True, exist_ok=True)
    if not divider.exists():
        divider.write_text("""<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android">
    <size android:height="1dp" />
    <solid android:color="#2A303B" />
</shape>
""", encoding="utf-8")

    for relative, old_value, label in (
        ("values/strings.xml", "Keyboard Themes", "Keyboard Themes"),
        ("values-ar/strings.xml", "الثيمات", "المظاهر"),
    ):
        string_file = project / "res" / relative
        if not string_file.is_file():
            raise FileNotFoundError(string_file)
        text = string_file.read_text(encoding="utf-8")
        old_tag = f'<string name="skins_title">{old_value}</string>'
        new_tag = f'<string name="skins_title">{label}</string>'
        if old_tag in text:
            text = text.replace(old_tag, new_tag, 1)
        elif new_tag not in text:
            raise RuntimeError(f"Could not find skins_title in {relative}")
        string_file.write_text(text, encoding="utf-8")

    print("Branded the original SkinSelector with the carbon/amber theme; selection and preference logic unchanged.")

def main() -> int:
    project = Path(sys.argv[1])
    res = project / "res"
    pub = res / "values" / "public.xml"
    ptext = pub.read_text(encoding="utf-8")
    if "input_pa_royal_gold" in ptext:
        print("themes already present")
        apply_selector_branding(project)
        return 0
    ids = [int(x, 16) for x in re.findall(r'type="layout"[^>]*id="(0x[0-9a-f]+)"', ptext)]
    next_id = max(ids) + 1
    (res / "layout").mkdir(exist_ok=True)
    (res / "drawable").mkdir(exist_ok=True)
    entries, id_list = [], []
    for name, _label, bg, key, pressed, special, text, dark in THEMES:
        (res / "drawable" / f"pa_key_{name}.xml").write_text(key_selector(key, pressed, special), encoding="utf-8")
        (res / "layout" / f"input_pa_{name}.xml").write_text(layout(bg, f"pa_key_{name}", text, dark), encoding="utf-8")
        entries.append(f'    <public type="layout" name="input_pa_{name}" id="0x{next_id:08x}" />')
        id_list.append(f"        0x{next_id:08x}")
        next_id += 1
    pub.write_text(ptext.replace("</resources>", "\n".join(entries) + "\n</resources>"), encoding="utf-8")

    cal = project / "smali/com/android/inputmethod/latin/Calibration.smali"
    t = cal.read_text(encoding="utf-8")
    total = BASE_INDEX + len(THEMES)
    t = must_sub(t, "    const/16 v0, 0x9\n\n    new-array v0, v0, [I\n\n    fill-array-data v0, :array_0\n\n    sput-object v0, Lcom/android/inputmethod/latin/Calibration;->THEMES:[I",
                 f"    const/16 v0, 0x{total:x}\n\n    new-array v0, v0, [I\n\n    fill-array-data v0, :array_0\n\n    sput-object v0, Lcom/android/inputmethod/latin/Calibration;->THEMES:[I")
    t = must_sub(t, "        0x7f03000f\n    .end array-data", "        0x7f03000f\n" + "\n".join(id_list) + "\n    .end array-data")
    # The original code treats the LAST skin specially (iPhone hint color). Keep that on index 8.
    t = must_sub(t, "    array-length v5, v5\n\n    add-int/lit8 v5, v5, -0x1\n\n    if-ne p1, v5, :cond_4", "    array-length v5, v5\n\n    const/16 v5, 0x8\n\n    if-ne p1, v5, :cond_4")
    # Default skin for fresh installs: Carbon Black (index 15); out-of-range fallback too.
    default = str(BASE_INDEX + 6)
    t = must_sub(t, '    const-string v5, "8"\n\n    invoke-static {v5}, Ljava/lang/Integer;->valueOf(Ljava/lang/String;)Ljava/lang/Integer;', f'    const-string v5, "{default}"\n\n    invoke-static {{v5}}, Ljava/lang/Integer;->valueOf(Ljava/lang/String;)Ljava/lang/Integer;')
    t = must_sub(t, '.field public static final DEFAULT_LAYOUT_ID:Ljava/lang/String; = "8"', f'.field public static final DEFAULT_LAYOUT_ID:Ljava/lang/String; = "{default}"')
    t = must_sub(t, '    const-string v3, "8"\n\n    .line 266', f'    const-string v3, "{default}"\n\n    .line 266')
    t = must_sub(t, '    const-string v0, "8"\n\n    invoke-interface {p1, p2, v0}, Landroid/content/SharedPreferences;->getString', f'    const-string v0, "{default}"\n\n    invoke-interface {{p1, p2, v0}}, Landroid/content/SharedPreferences;->getString')
    # Theme flag: modifier-key labels use the theme text color (not hard-coded white) for new themes.
    t = must_sub(t, "    :cond_3\n    sget-boolean v5, Lcom/android/inputmethod/latin/DictionaryEditor;->mUseCustomBackgrounColors:Z",
                 "    :cond_3\n    const/4 v5, 0x0\n\n    const/16 v6, 0x9\n\n    if-lt p1, v6, :pa_old_skin\n\n    const/4 v5, 0x1\n\n    :pa_old_skin\n    sput-boolean v5, Lcom/android/inputmethod/latin/LatinKeyboard;->mPaTheme:Z\n\n    sget-boolean v5, Lcom/android/inputmethod/latin/DictionaryEditor;->mUseCustomBackgrounColors:Z")
    cal.write_text(t, encoding="utf-8")
    lk = project / "smali/com/android/inputmethod/latin/LatinKeyboard.smali"
    k = lk.read_text(encoding="utf-8")
    k = must_sub(k, ".field public static mHintColor:I", ".field public static mHintColor:I\n\n.field public static mPaTheme:Z")
    lk.write_text(k, encoding="utf-8")
    bv = project / "smali/com/android/inputmethod/latin/LatinKeyboardBaseView.smali"
    b = bv.read_text(encoding="utf-8")
    b = must_sub(b, "    if-eqz v3, :cond_1e\n\n    .line 968\n    const/4 v3, -0x1\n",
                 "    if-eqz v3, :cond_1e\n\n    sget-boolean v3, Lcom/android/inputmethod/latin/LatinKeyboard;->mPaTheme:Z\n\n    if-nez v3, :cond_1e\n\n    .line 968\n    const/4 v3, -0x1\n")
    bv.write_text(b, encoding="utf-8")

    sk = project / "smali/com/android/inputmethod/latin/SkinSelector.smali"
    s = sk.read_text(encoding="utf-8")
    s = must_sub(s, "    const/16 v0, 0x9\n\n    new-array v0, v0, [Ljava/lang/String;", f"    const/16 v0, 0x{total:x}\n\n    new-array v0, v0, [Ljava/lang/String;")
    puts = ""
    for i, th in enumerate(THEMES):
        puts += f'    const/16 v1, 0x{BASE_INDEX + i:x}\n\n    const-string v2, "{smali_escape(th[1])}"\n\n    aput-object v2, v0, v1\n\n'
    s = must_sub(s, "    iput-object v0, p0, Lcom/android/inputmethod/latin/SkinSelector;->names:[Ljava/lang/String;", puts + "    iput-object v0, p0, Lcom/android/inputmethod/latin/SkinSelector;->names:[Ljava/lang/String;")
    sk.write_text(s, encoding="utf-8")
    apply_selector_branding(project)
    print(f"Added {len(THEMES)} themes at skin indices {BASE_INDEX}-{total-1}; default carbon theme {default}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
