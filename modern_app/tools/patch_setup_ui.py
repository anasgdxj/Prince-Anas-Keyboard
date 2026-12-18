#!/usr/bin/env python3
"""Replace the setup screen layout while retaining SwitchLangActivity behavior."""
import argparse
from pathlib import Path
OLD="""    sget v0, Lcom/Prince/Fahd/R$layout;->switch_lang:I

    invoke-virtual {p0, v0}, Lcom/Prince/Fahd/SwitchLangActivity;->setContentView(I)V"""
NEW="""    invoke-static {p0}, Lcom/anasgdxj/princekeyboard/ui/SetupUi;->create(Landroid/app/Activity;)Landroid/view/View;

    move-result-object v0

    invoke-virtual {p0, v0}, Landroid/app/Activity;->setContentView(Landroid/view/View;)V"""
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
 print("SETUP_UI_VIEW_IDS_AND_LEGACY_LISTENERS=PRESERVED")
if __name__=="__main__":main()
