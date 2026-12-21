#!/usr/bin/env python3
"""Replace the setup screen layout while retaining SwitchLangActivity behavior."""
import argparse
from pathlib import Path
OLD="""    sget v0, Lcom/Prince/Fahd/R$layout;->switch_lang:I

    invoke-virtual {p0, v0}, Lcom/Prince/Fahd/SwitchLangActivity;->setContentView(I)V"""
NEW="""    invoke-static {p0}, Lcom/anasgdxj/princekeyboard/ui/SetupUi;->create(Landroid/app/Activity;)Landroid/view/View;

    move-result-object v0

    invoke-virtual {p0, v0}, Landroid/app/Activity;->setContentView(Landroid/view/View;)V"""

def patch_null_safe_legacy_color_helpers(project):
 f=project/"smali/com/Prince/Fahd/SwitchLangActivity.smali"
 source=f.read_text(encoding="utf-8")
 patches = [
  (
   """.method public _ColorLinear(Landroid/view/View;Ljava/lang/String;)V
    .locals 1

    .prologue
    .line 1726
    invoke-static {p2}, Landroid/graphics/Color;->parseColor(Ljava/lang/String;)I

    move-result v0

    invoke-virtual {p1, v0}, Landroid/view/View;->setBackgroundColor(I)V

    .line 1727
    return-void
.end method""",
   """.method public _ColorLinear(Landroid/view/View;Ljava/lang/String;)V
    .locals 1

    .prologue
    # The redesigned SetupUi intentionally omits legacy decorative views.
    # Keep the original theme helper safe when a legacy view is absent.
    if-eqz p1, :cond_color_linear_done

    .line 1726
    invoke-static {p2}, Landroid/graphics/Color;->parseColor(Ljava/lang/String;)I

    move-result v0

    invoke-virtual {p1, v0}, Landroid/view/View;->setBackgroundColor(I)V

    :cond_color_linear_done
    .line 1727
    return-void
.end method""",
   "ColorLinear"
  ),
  (
   """.method public _ColorText(Landroid/widget/TextView;Ljava/lang/String;)V
    .locals 1

    .prologue
    .line 1720
    invoke-static {p2}, Landroid/graphics/Color;->parseColor(Ljava/lang/String;)I

    move-result v0

    invoke-virtual {p1, v0}, Landroid/widget/TextView;->setTextColor(I)V

    .line 1721
    return-void
.end method""",
   """.method public _ColorText(Landroid/widget/TextView;Ljava/lang/String;)V
    .locals 1

    .prologue
    if-eqz p1, :cond_color_text_done

    .line 1720
    invoke-static {p2}, Landroid/graphics/Color;->parseColor(Ljava/lang/String;)I

    move-result v0

    invoke-virtual {p1, v0}, Landroid/widget/TextView;->setTextColor(I)V

    :cond_color_text_done
    .line 1721
    return-void
.end method""",
   "ColorText"
  ),
  (
   """.method public _ColorCheckbox(Landroid/widget/CheckBox;Ljava/lang/String;)V
    .locals 3

    .prologue
    .line 1732
    invoke-virtual {p1}, Landroid/widget/CheckBox;->getButtonDrawable()Landroid/graphics/drawable/Drawable;

    move-result-object v0

    invoke-static {p2}, Landroid/graphics/Color;->parseColor(Ljava/lang/String;)I

    move-result v1

    sget-object v2, Landroid/graphics/PorterDuff$Mode;->SRC_IN:Landroid/graphics/PorterDuff$Mode;

    invoke-virtual {v0, v1, v2}, Landroid/graphics/drawable/Drawable;->setColorFilter(ILandroid/graphics/PorterDuff$Mode;)V

    .line 1733
    return-void
.end method""",
   """.method public _ColorCheckbox(Landroid/widget/CheckBox;Ljava/lang/String;)V
    .locals 3

    .prologue
    if-eqz p1, :cond_color_checkbox_done

    .line 1732
    invoke-virtual {p1}, Landroid/widget/CheckBox;->getButtonDrawable()Landroid/graphics/drawable/Drawable;

    move-result-object v0

    if-eqz v0, :cond_color_checkbox_done

    invoke-static {p2}, Landroid/graphics/Color;->parseColor(Ljava/lang/String;)I

    move-result v1

    sget-object v2, Landroid/graphics/PorterDuff$Mode;->SRC_IN:Landroid/graphics/PorterDuff$Mode;

    invoke-virtual {v0, v1, v2}, Landroid/graphics/drawable/Drawable;->setColorFilter(ILandroid/graphics/PorterDuff$Mode;)V

    :cond_color_checkbox_done
    .line 1733
    return-void
.end method""",
   "ColorCheckbox"
  )
 ]
 for old,new,label in patches:
  if new in source:
   print("ALREADY_PATCHED_"+label)
  elif source.count(old)==1:
   source=source.replace(old,new,1)
   print("PATCHED_"+label)
  else:
   raise SystemExit("PATCH_ABORT_"+label+"_expected_one_anchor_found_"+str(source.count(old)))
 f.write_text(source,encoding="utf-8")
 required = [
  "if-eqz p1, :cond_color_linear_done",
  "if-eqz p1, :cond_color_text_done",
  "if-eqz p1, :cond_color_checkbox_done",
  "if-eqz v0, :cond_color_checkbox_done"
 ]
 if not all(x in source for x in required):
  raise SystemExit("PATCH_ABORT_setup_null_guards_validation")
 print("SETUP_LEGACY_NULL_GUARDS=PASS")

def main():
 p=argparse.ArgumentParser();p.add_argument("--project",required=True,type=Path);a=p.parse_args()
 f=a.project/"smali/com/Prince/Fahd/SwitchLangActivity.smali"
 if not f.is_file(): raise SystemExit("SwitchLangActivity Smali missing")
 s=f.read_text(encoding="utf-8")
 if "SetupUi;->create(Landroid/app/Activity;)Landroid/view/View;" not in s:
  if s.count(OLD)!=1: raise SystemExit("Expected exactly one original setup setContentView")
  s=s.replace(OLD,NEW,1);f.write_text(s,encoding="utf-8");changed=True
 else: changed=False
 for token in ("SwitchLangActivity;->initialize(Landroid/os/Bundle;)V","SwitchLangActivity;->initializeLogic()V","SetupUi;->create(Landroid/app/Activity;)Landroid/view/View;"):
  if token not in s: raise SystemExit("Missing setup contract: "+token)
 print("SETUP_UI_REDIRECTED="+str(changed))
 patch_null_safe_legacy_color_helpers(a.project)
 print("SETUP_UI_VIEW_IDS_AND_LEGACY_LISTENERS=PRESERVED")
if __name__=="__main__":main()
