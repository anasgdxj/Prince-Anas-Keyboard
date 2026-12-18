#!/usr/bin/env python3
"""Export a read-only UI/code reference from the rebuilt APK and APKTool project."""
from __future__ import annotations
import argparse, json, re, shutil, subprocess
import xml.etree.ElementTree as ET
from pathlib import Path

ANDROID = "{http://schemas.android.com/apk/res/android}"
VALUES_FILES = {"public.xml","strings.xml","styles.xml","themes.xml","colors.xml","dimens.xml","bools.xml","arrays.xml","ids.xml","integers.xml"}
PREFERENCE_XML_NAMES = {"prefs","language_prefs","elhattapAppearance","elhattapBackup","elhattapTweaks","elhattapLayout","elhattapLanguages","elhattapvoice","elhattapsuggestions","elhattapgesters","Elhattap_Xml_1"}
CORE_CLASSES = (
 "com/Prince/Fahd/BackupPro","com/Prince/Fahd/MainActivity","com/Prince/Fahd/SwitchLangActivity",
 "com/Prince/Fahd/HomeActivity","com/Prince/Fahd/ThemesHomeActivity","com/Prince/Fahd/OpinionActivity",
 "com/Prince/Fahd/ViewimageActivity","com/BenFadelWa/aboutapp/MainActivity",
 "com/android/inputmethod/latin/BackupPro","com/android/inputmethod/latin/DictionaryEditor",
 "com/android/inputmethod/latin/DomainEditor","com/android/inputmethod/latin/SkinSelector",
 "com/android/inputmethod/latin/AutoTextEditor","com/android/inputmethod/latin/PerfectInputLanguageSelection",
 "com/android/inputmethod/latin/LatinKeyboard","com/android/inputmethod/latin/LatinKeyboardView",
 "com/android/inputmethod/latin/CandidateView","com/android/inputmethod/latin/Suggest",
 "com/android/inputmethod/latin/WordComposer","com/tools/Appearance","com/tools/Backup",
 "com/tools/Tweaks","com/tools/Layout","com/tools/Languages","com/tools/voice",
 "com/tools/suggestions","com/tools/gesters","com/SimElhattap/MoreElhattap/Elhattap",
)

def copy_file(src: Path, out: Path, copied: set[str], rel: str) -> bool:
    if not src.is_file(): return False
    if rel in copied: return True
    dest=out/rel
    dest.parent.mkdir(parents=True,exist_ok=True)
    shutil.copy2(src,dest)
    copied.add(rel)
    return True

def components(project: Path):
    root=ET.parse(project/"AndroidManifest.xml").getroot()
    app=root.find("application")
    rows=[]
    if app is not None:
        for tag in ("activity","activity-alias","service","receiver","provider"):
            for node in app.findall(tag):
                rows.append({"type":tag,"name":node.get(ANDROID+"name",""),
                    "exported":node.get(ANDROID+"exported",""),
                    "permission":node.get(ANDROID+"permission",""),
                    "label":node.get(ANDROID+"label","")})
    return {"package":root.get("package",""),"components":rows}

def public_ids(project: Path):
    out={}
    for path in (project/"res").glob("values*/public.xml"):
        try: root=ET.parse(path).getroot()
        except (ET.ParseError,OSError): continue
        for node in root.findall("public"):
            rid,name,typ=node.get("id"),node.get("name"),node.get("type")
            if rid and name and typ: out[rid.lower()]={"name":name,"type":typ}
    return out

def original_file(project: Path,item):
    rel=item.get("original_path",item["path"])
    for path in (project/"unknown"/rel,project/rel):
        if path.is_file(): return path
    return None

def select_smali(project: Path,out: Path,copied: set[str],manifest):
    roots=[p for p in project.glob("smali*") if p.is_dir()]
    components_paths=[x["name"].removeprefix(".").replace(".","/") for x in manifest["components"] if x["name"]]
    prefixes=CORE_CLASSES+tuple(components_paths)
    result=[]
    for root in roots:
        for path in sorted(root.rglob("*.smali")):
            rel=path.relative_to(root).as_posix()
            if any(rel==base+".smali" or rel.startswith(base+"$") for base in prefixes):
                repo_rel=path.relative_to(project).as_posix()
                copy_file(path,out,copied,repo_rel)
                result.append(repo_rel)
    return sorted(result)

def aapt_tree(aapt2: Path,apk: Path,resource_path: str):
    p=subprocess.run([str(aapt2),"dump","xmltree",str(apk),"--file",resource_path],
                     check=False,capture_output=True,text=True,errors="replace")
    output=(p.stdout or "")+(("\n"+p.stderr) if p.stderr else "")
    if p.returncode or "failed to find file" in output.lower():
        raise RuntimeError(f"AAPT2 failed for {resource_path}: {output[-500:]}")
    return output

def main():
    ap=argparse.ArgumentParser()
    ap.add_argument("--project",required=True,type=Path)
    ap.add_argument("--apk",required=True,type=Path)
    ap.add_argument("--restore-report",required=True,type=Path)
    ap.add_argument("--aapt2",required=True,type=Path)
    ap.add_argument("--output",required=True,type=Path)
    args=ap.parse_args()
    project,apk=args.project.resolve(),args.apk.resolve()
    report_path,aapt2=args.restore_report.resolve(),args.aapt2.resolve()
    out=args.output.resolve()
    if not (project/"AndroidManifest.xml").is_file(): raise SystemExit("APKTool manifest missing")
    if not apk.is_file() or not report_path.is_file() or not aapt2.is_file(): raise SystemExit("APK, report or AAPT2 missing")
    report=json.loads(report_path.read_text(encoding="utf-8"))
    resources=report.get("resources",[])
    layouts=[x for x in resources if x.get("type")=="layout"]
    if len(layouts)!=205: raise SystemExit(f"Expected 205 layouts; found {len(layouts)}")
    if out.exists(): shutil.rmtree(out)
    out.mkdir(parents=True)
    copied=set()
    manifest=components(project)
    id_map=public_ids(project)
    copy_file(project/"AndroidManifest.xml",out,copied,"AndroidManifest.xml")

    for folder in (project/"res").glob("values*"):
        if folder.is_dir():
            for path in folder.iterdir():
                if path.is_file() and path.name in VALUES_FILES:
                    copy_file(path,out,copied,path.relative_to(project).as_posix())

    layout_rows=[]
    all_resource_ids=set()
    for item in layouts:
        path=item["path"]
        source=original_file(project,item)
        raw_exported=False
        if source:
            raw_rel="compiled-layouts/"+path+".bin"
            copy_file(source,out,copied,raw_rel)
            raw_exported=True
        tree=aapt_tree(aapt2,apk,path)
        dump_rel="layout-trees/"+item["name"]+"-"+item.get("id","no-id")+".txt"
        dump_path=out/dump_rel
        dump_path.parent.mkdir(parents=True,exist_ok=True)
        dump_path.write_text(tree,encoding="utf-8")
        copied.add(dump_rel)
        refs=sorted(set("0x"+x.lower() for x in re.findall(r"@0x([0-9a-fA-F]{8})",tree)))
        all_resource_ids.update(refs)
        view_ids=sorted(set("0x"+x.lower() for x in re.findall(r"android:id[^\n]*?@0x([0-9a-fA-F]{8})",tree)))
        clicks=sorted(set(re.findall(r"android:onClick[^\n]*?=([^\s]+)",tree)))
        layout_rows.append({"name":item["name"],"id":item.get("id",""),
            "qualifier":item.get("qualifier",""),"path":path,
            "original_path":item.get("original_path",path),"size_bytes":item.get("size_bytes",0),
            "compiled_file_exported":raw_exported,"tree_dump":dump_rel,
            "referenced_resource_ids":refs,"view_ids":view_ids,"on_click_handlers":clicks})

    preferences=[]
    for item in resources:
        if item.get("type")!="xml" or item.get("name") not in PREFERENCE_XML_NAMES: continue
        source=original_file(project,item)
        raw_ok=False
        if source:
            raw_ok=copy_file(source,out,copied,"preference-xml/"+item["path"]+".bin")
        try: tree=aapt_tree(aapt2,apk,item["path"])
        except RuntimeError as exc: tree=str(exc)
        dump_rel="preference-trees/"+item["name"]+"-"+item.get("id","no-id")+".txt"
        (out/dump_rel).parent.mkdir(parents=True,exist_ok=True)
        (out/dump_rel).write_text(tree,encoding="utf-8")
        copied.add(dump_rel)
        preferences.append({"name":item["name"],"id":item.get("id",""),
            "path":item["path"],"compiled_file_exported":raw_ok,"tree_dump":dump_rel})

    smali=select_smali(project,out,copied,manifest)
    by_id={x.get("id","").lower():x for x in resources if x.get("id")}
    graphics=[]
    for rid in sorted(all_resource_ids):
        item=by_id.get(rid)
        if not item or item.get("type") not in ("drawable","mipmap","font"): continue
        source=original_file(project,item)
        if source:
            dest="referenced-assets/"+item["type"]+"/"+item.get("name","asset")+source.suffix
            copy_file(source,out,copied,dest)
            graphics.append({"id":rid,"type":item["type"],"name":item["name"],"exported_as":dest})

    copy_file(report_path,out,copied,"resource-tree-restore-report.json")
    payload={"package":manifest["package"],"manifest_components":manifest["components"],
        "layouts":layout_rows,"layout_count":len(layout_rows),"preferences":preferences,
        "public_ids":id_map,"smali_files":smali,"referenced_graphics":graphics,
        "copied_file_count":len(copied),"copied_files":sorted(copied)}
    (out/"ui_reference.json").write_text(json.dumps(payload,ensure_ascii=False,indent=2)+"\n",encoding="utf-8")
    lines=["# Prince Anas Keyboard — UI source reference","",
      "Read-only export. The app APK is not modified by this step.",
      f"- Package: {manifest['package']}",f"- Restored compiled layouts: {len(layout_rows)}",
      f"- Preference XML resources: {len(preferences)}",f"- Selected activity/service Smali files: {len(smali)}",
      f"- Referenced graphics exported: {len(graphics)}",f"- Exported files: {len(copied)+2}","",
      "## Manifest components","","| Type | Class | Exported | Permission |","|---|---|---:|---|"]
    for x in manifest["components"]: lines.append(f"| {x['type']} | {x['name']} | {x['exported']} | {x['permission']} |")
    lines += ["","## Layout inventory","","| Layout | Resource ID | Qualifier | Bound view IDs | AAPT2 tree |","|---|---|---|---:|---|"]
    for x in layout_rows: lines.append(f"| {x['name']} | {x['id']} | {x['qualifier']} | {len(x['view_ids'])} | {x['tree_dump']} |")
    lines += ["","## Preference XML","","| Resource | ID | AAPT2 tree |","|---|---|---|"]
    for x in preferences: lines.append(f"| {x['name']} | {x['id']} | {x['tree_dump']} |")
    lines += ["","## Redesign rules","",
      "- Keep resource IDs, view IDs, preference keys, intent extras and click listeners stable.",
      "- Each layout has a readable AAPT2 XML-tree dump and its original compiled binary XML when available.",
      "- Smali is behavior evidence, not a clean Java/Kotlin source project.",
      "- Internal class/package names are compatibility identifiers and must not be changed cosmetically.",
      "- This reference is diagnostic only and is not packaged into the app.",""]
    (out/"INDEX.md").write_text("\n".join(lines),encoding="utf-8")
    print(f"UI_REFERENCE_LAYOUTS={len(layout_rows)}")
    print(f"UI_REFERENCE_PREFERENCES={len(preferences)}")
    print(f"UI_REFERENCE_SMALI={len(smali)}")
    print(f"UI_REFERENCE_GRAPHICS={len(graphics)}")
    print(f"UI_REFERENCE_FILES={len(copied)+2}")

if __name__=="__main__": main()
