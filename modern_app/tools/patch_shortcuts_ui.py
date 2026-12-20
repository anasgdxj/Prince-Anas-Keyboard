#!/usr/bin/env python3
"""Attach the native shortcut workspace while preserving AutoTextEditor's SQLite CRUD."""
from __future__ import annotations

import argparse
import re
from pathlib import Path

SOURCE = Path("smali/com/android/inputmethod/latin/AutoTextEditor.smali")
OLD_CONTENT_VIEW = re.compile(
    r"    const v1, 0x7f030008\s+invoke-virtual \{p0, v1\}, "
    r"Lcom/android/inputmethod/latin/AutoTextEditor;->setContentView\(I\)V"
)
NEW_CONTENT_VIEW = """    invoke-static {p0}, Lcom/anasgdxj/princekeyboard/ui/AutoTextEditorUi;->create(Landroid/app/Activity;)Landroid/view/View;

    move-result-object v1

    invoke-virtual {p0, v1}, Landroid/app/Activity;->setContentView(Landroid/view/View;)V"""
ACTIVITY_RESULT_MARKER = "AutoTextEditorUi;->onActivityResult(Landroid/app/Activity;IILandroid/content/Intent;)Z"
ACTIVITY_RESULT_METHOD = """.method protected onActivityResult(IILandroid/content/Intent;)V
    .locals 1

    invoke-static {p0, p1, p2, p3}, Lcom/anasgdxj/princekeyboard/ui/AutoTextEditorUi;->onActivityResult(Landroid/app/Activity;IILandroid/content/Intent;)Z

    move-result v0

    if-nez v0, :shortcuts_result_done

    invoke-super {p0, p1, p2, p3}, Landroid/app/ListActivity;->onActivityResult(IILandroid/content/Intent;)V

    :shortcuts_result_done
    return-void
.end method

"""
ROW_XML = """<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:minHeight="62dp"
    android:layout_marginHorizontal="2dp"
    android:layout_marginVertical="3dp"
    android:gravity="center_vertical"
    android:orientation="vertical"
    android:paddingStart="16dp"
    android:paddingTop="13dp"
    android:paddingEnd="16dp"
    android:paddingBottom="13dp"
    android:background="@drawable/prince_anas_shortcut_row">

    <TextView
        android:id="@id/key"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:textColor="#F4F0E6"
        android:textSize="15sp"
        android:textStyle="bold"
        android:fontFamily="sans-serif"
        android:gravity="right"
        android:textDirection="rtl"
        android:maxLines="3"
        android:ellipsize="end" />
</LinearLayout>
"""
ADD_EDIT_XML = """<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:orientation="vertical"
    android:paddingStart="20dp"
    android:paddingTop="12dp"
    android:paddingEnd="20dp"
    android:paddingBottom="16dp"
    android:background="#121D30">

    <TextView
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="كلمة الاختصار"
        android:textColor="#D5B56D"
        android:textSize="12sp"
        android:textStyle="bold"
        android:gravity="right" />

    <EditText
        android:id="@id/key"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:layout_marginTop="6dp"
        android:layout_marginBottom="16dp"
        android:background="@drawable/prince_anas_shortcut_input"
        android:padding="12dp"
        android:textColor="#F4F0E6"
        android:textColorHint="#AEB8C8"
        android:hint="مثال: سل"
        android:textSize="15sp"
        android:singleLine="true"
        android:inputType="textCapSentences" />

    <TextView
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="النص الذي سيظهر بدلاً منها"
        android:textColor="#D5B56D"
        android:textSize="12sp"
        android:textStyle="bold"
        android:gravity="right" />

    <EditText
        android:id="@id/value"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:layout_marginTop="6dp"
        android:background="@drawable/prince_anas_shortcut_input"
        android:padding="12dp"
        android:minHeight="90dp"
        android:gravity="right|top"
        android:textColor="#F4F0E6"
        android:textColorHint="#AEB8C8"
        android:hint="اكتب العبارة الكاملة هنا"
        android:textSize="15sp"
        android:inputType="textMultiLine|textCapSentences"
        android:lines="3" />
</LinearLayout>
"""
ROW_BG = """<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
    <solid android:color="#1B2940" />
    <corners android:radius="15dp" />
    <stroke android:width="1dp" android:color="#574C34" />
</shape>
"""
INPUT_BG = """<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
    <solid android:color="#0B1220" />
    <corners android:radius="12dp" />
    <stroke android:width="1dp" android:color="#574C34" />
</shape>
"""


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--project", required=True, type=Path)
    args = parser.parse_args()
    root = args.project.resolve()
    source_path = root / SOURCE
    if not source_path.is_file():
        raise SystemExit(f"AutoTextEditor Smali not found: {source_path}")

    source = source_path.read_text(encoding="utf-8")
    if NEW_CONTENT_VIEW in source:
        layout_changed = False
    else:
        source, substitutions = OLD_CONTENT_VIEW.subn(NEW_CONTENT_VIEW, source, count=1)
        if substitutions != 1:
            raise SystemExit(f"Expected one AutoTextEditor setContentView call; found {substitutions}")
        layout_changed = True

    if ACTIVITY_RESULT_MARKER not in source:
        anchor = ".method public onCreateContextMenu("
        if source.count(anchor) != 1:
            raise SystemExit("Could not locate unique AutoTextEditor method insertion anchor")
        source = source.replace(anchor, ACTIVITY_RESULT_METHOD + anchor, 1)
        result_changed = True
    else:
        result_changed = False

    for marker in (
        "AutoTextEditorUi;->create(Landroid/app/Activity;)Landroid/view/View;",
        ACTIVITY_RESULT_MARKER,
        "Landroid/app/Activity;->setContentView(Landroid/view/View;)V",
    ):
        if marker not in source:
            raise SystemExit("Missing shortcut editor contract: " + marker)
    source_path.write_text(source, encoding="utf-8")

    (root / "res" / "layout" / "row.xml").write_text(ROW_XML, encoding="utf-8")
    (root / "res" / "layout" / "add_edit.xml").write_text(ADD_EDIT_XML, encoding="utf-8")
    drawable = root / "res" / "drawable"
    drawable.mkdir(parents=True, exist_ok=True)
    (drawable / "prince_anas_shortcut_row.xml").write_text(ROW_BG, encoding="utf-8")
    (drawable / "prince_anas_shortcut_input.xml").write_text(INPUT_BG, encoding="utf-8")

    row = (root / "res" / "layout" / "row.xml").read_text(encoding="utf-8")
    dialog = (root / "res" / "layout" / "add_edit.xml").read_text(encoding="utf-8")
    for token in ("@id/key", "prince_anas_shortcut_row"):
        if token not in row:
            raise SystemExit("Shortcut row lost its original adapter contract: " + token)
    for token in ("@id/key", "@id/value"):
        if token not in dialog:
            raise SystemExit("Shortcut dialog lost its original EditText contract: " + token)

    print(f"SHORTCUTS_NATIVE_UI_REDIRECTED={layout_changed}")
    print(f"SHORTCUTS_DOCUMENT_RESULT_HANDLER_ADDED={result_changed}")
    print("SHORTCUTS_DATABASE=existing autotext.db preserved")
    print("SHORTCUTS_LEGACY_ADD_EDIT_DELETE=preserved")
    print("SHORTCUTS_ROW_BINDING_ID=0x7f080005 preserved")
    print("SHORTCUTS_DIALOG_EDITTEXT_IDS=0x7f080007,0x7f080008 preserved")
    print("SHORTCUTS_IMPORT_EXPORT=JSON+CSV via Android Storage Access Framework")


if __name__ == "__main__":
    main()
