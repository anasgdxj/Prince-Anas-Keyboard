#!/usr/bin/env python3
"""Export a review-only UI/code reference from the APKTool project. Never changes the APK."""
from __future__ import annotations
import argparse, json, re, shutil
import xml.etree.ElementTree as ET
from pathlib import Path

ANDROID = "{http://schemas.android.com/apk/res/android}"
LAYOUT_DIR = re.compile(r"^layout(?:-[A-Za-z0-9_-]+)?$")
VALUES_FILES = {"public.xml","strings.xml","styles.xml","themes.xml","colors.xml","dimens.xml","bools.xml","arrays.xml","ids.xml","integers.xml"}
CORE_CLASSES = (
 "com/Prince/Fahd/BackupPro","com/Prince/Fahd/MainActivity",
 "com/Prince/Fahd/SwitchLangActivity","com/Prince/Fahd/HomeActivity",
 "com/Prince/Fahd/ThemesHomeActivity","com/BenFadelWa/aboutapp/MainActivity",
 "com/android/inputmethod/latin/BackupPro","com/android/inputmethod/latin/DictionaryEditor",
 "com/android/inputmethod/latin/DomainEditor","com/android/inputmethod/latin/SkinSelector",
 "com/android/inputmethod/latin/LatinKeyboard","com/android/inputmethod/latin/LatinKeyboardView",
 "com/android/inputmethod/latin/CandidateView","com/android/inputmethod/latin/Suggest",
 "com/android/inputmethod/latin/WordComposer",
)

def copy_file(src: Path, project: Path, out: Path, copied: set[str]) -> None:
 rel = src.relative_to(project).as_posix()
 if rel in copied: return
 dest = out / rel
 dest.parent.mkdir(parents=True, exist_ok=True)
 shutil.copy2(src, dest)
 copied.add(rel)

def parse_public_ids(project: Path):
 result = {}
 for path in (project/"res").glob("values*/public.xml"):
  try: root = ET.parse(path).getroot()
  except (ET.ParseError,OSError): continue
  for item in root.findall("public"):
   typ,name,rid=item.get("type"),item.get("name"),item.get("id")
   if typ and name and rid: result.setdefault(typ,{})[name]=rid.lower()
 return result

def collect_manifest(project: Path):
 root=ET.parse(project/"AndroidManifest.xml").getroot()
 app=root.find("application")
 components=[]
 if app is not None:
  for tag in ("activity","activity-alias","service","receiver","provider"):
   for node in app.findall(tag):
    components.append({
     "type":tag,"name":node.get(ANDROID+"name",""),
     "exported":node.get(ANDROID+"exported",""),
     "permission":node.get(ANDROID+"permission",""),
     "label":node.get(ANDROID+"label","")})
 return {"package":root.get("package",""),"components":components}

def collect_layouts(project: Path):
 rows=[]
 for folder in (project/"res").glob("layout*"):
  if not folder.is_dir() or not LAYOUT_DIR.match(folder.name): continue
  for path in sorted(folder.rglob("*.xml")):
   row={"path":path.relative_to(project).as_posix(),"qualifier":folder.name,
        "view_ids":[],"on_click":[],"includes":[],"text_refs":[],"drawable_refs":[],
        "root":None,"parse_error":None}
   try:
    root=ET.parse(path).getroot(); row["root"]=root.tag
    for node in root.iter():
     rid=node.get(ANDROID+"id")
     if rid: row["view_ids"].append(rid)
     click=node.get(ANDROID+"onClick")
     if click: row["on_click"].append(click)
     if node.tag=="include": row["includes"].append(node.get("layout",""))
     for key in ("text","hint","title","contentDescription"):
      val=node.get(ANDROID+key)
      if val and val.startswith("@string/"): row["text_refs"].append(val)
     for val in node.attrib.values():
      row["drawable_refs"].extend("/".join(x) for x in re.findall(r"@(drawable|mipmap)/([A-Za-z0-9_.$]+)",val))
   except (ET.ParseError,OSError) as exc: row["parse_error"]=str(exc)
   for key in ("view_ids","on_click","includes","text_refs","drawable_refs"):
    row[key]=sorted(set(row[key]))
   rows.append(row)
 return rows

def select_smali(project: Path,out: Path,copied: set[str],manifest):
 selected=[]
 roots=[p for p in project.glob("smali*") if p.is_dir()]
 component_paths=[x["name"].removeprefix(".").replace(".","/") for x in manifest["components"] if x["name"]]
 prefixes=CORE_CLASSES+tuple(component_paths)
 for root in roots:
  for path in sorted(root.rglob("*.smali")):
   rel=path.relative_to(root).as_posix()
   if any(rel==base+".smali" or rel.startswith(base+"$") for base in prefixes):
    copy_file(path,project,out,copied)
    selected.append(path.relative_to(project).as_posix())
 return sorted(selected)

def scan_layout_constants(project: Path,public_ids):
 reverse_layouts={rid:name for name,rid in public_ids.get("layout",{}).items()}
 reverse_ids={rid:name for name,rid in public_ids.get("id",{}).items()}
 const_re=re.compile(r"\bconst(?:/\w+)?\s+([vp]\d+),\s*(0x[0-9a-fA-F]+)")
 result={}
 roots=[p for p in project.glob("smali*") if p.is_dir()]
 for root in roots:
  for path in root.rglob("*.smali"):
   rel=path.relative_to(root).as_posix()
   if not any(rel==base+".smali" or rel.startswith(base+"$") for base in CORE_CLASSES): continue
   try: lines=path.read_text(encoding="utf-8").splitlines()
   except (OSError,UnicodeDecodeError): continue
   layout_hits,view_hits=set(),set()
   for i,line in enumerate(lines):
    m=const_re.search(line)
    if not m: continue
    rid=m.group(2).lower(); nearby="\n".join(lines[i+1:i+13])
    if rid in reverse_layouts and any(x in nearby for x in ("->setContentView(","->inflate(")):
     layout_hits.add(reverse_layouts[rid])
    if rid in reverse_ids and any(x in nearby for x in ("->findViewById(","->findPreference(")):
     view_hits.add(reverse_ids[rid])
   if layout_hits or view_hits: result[rel]={"layouts":sorted(layout_hits),"view_ids":sorted(view_hits)}
 return result

def main():
 p=argparse.ArgumentParser()
 p.add_argument("--project",required=True,type=Path)
 p.add_argument("--output",required=True,type=Path)
 args=p.parse_args()
 project,out=args.project.resolve(),args.output.resolve()
 if not (project/"AndroidManifest.xml").is_file(): raise SystemExit("APKTool project with AndroidManifest.xml is required")
 if out.exists(): shutil.rmtree(out)
 out.mkdir(parents=True)
 copied=set(); manifest=collect_manifest(project); public_ids=parse_public_ids(project)
 layouts=collect_layouts(project)
 if len(layouts)!=205: raise SystemExit(f"Expected 205 restored layout XML files; found {len(layouts)}")
 copy_file(project/"AndroidManifest.xml",project,out,copied)
 for folder in (project/"res").glob("*"):
  if not folder.is_dir(): continue
  if LAYOUT_DIR.match(folder.name) or folder.name=="xml" or folder.name.startswith("menu"):
   for path in folder.rglob("*.xml"): copy_file(path,project,out,copied)
  elif folder.name.startswith("values"):
   for path in folder.iterdir():
    if path.is_file() and path.name in VALUES_FILES: copy_file(path,project,out,copied)
 referenced={ref for row in layouts for ref in row["drawable_refs"]}
 graphics={}
 for folder in (project/"res").glob("*"):
  if not folder.is_dir() or not folder.name.startswith(("drawable","mipmap")): continue
  for path in folder.rglob("*"):
   if not path.is_file(): continue
   stem=path.stem
   keep=(folder.name.startswith("mipmap") and stem.startswith("ic_launcher")) or any(ref.endswith("/"+stem) for ref in referenced)
   if keep:
    copy_file(path,project,out,copied)
    graphics[path.relative_to(project).as_posix()]=path.stat().st_size
 smali_files=select_smali(project,out,copied,manifest)
 smali_refs=scan_layout_constants(project,public_ids)
 parse_errors=[x for x in layouts if x["parse_error"]]
 resource_ids={typ:[{"name":name,"id":rid} for name,rid in sorted(items.items())]
               for typ,items in public_ids.items() if typ in ("layout","id","xml","menu","drawable","mipmap")}
 payload={"package":manifest["package"],"manifest_components":manifest["components"],
  "layout_count":len(layouts),"layouts":layouts,"resource_ids":resource_ids,
  "smali_files":smali_files,"smali_resource_references":smali_refs,
  "copied_file_count":len(copied),"copied_files":sorted(copied),
  "referenced_graphic_assets":graphics,"layout_parse_errors":parse_errors}
 (out/"ui_reference.json").write_text(json.dumps(payload,ensure_ascii=False,indent=2)+"\n",encoding="utf-8")
 lines=["# Prince Anas Keyboard — UI reference export","",
  "Read-only export from the APKTool reconstruction; it does not modify the APK.",
  f"- Package: {manifest['package']}",
  f"- Restored layout XML files: {len(layouts)}",
  f"- Exported files: {len(copied)+2}",
  f"- Selected activity/service Smali files: {len(smali_files)}",
  f"- Layout XML parse errors: {len(parse_errors)}","",
  "## Manifest components","","| Type | Class | Exported | Permission |","|---|---|---:|---|"]
 for item in manifest["components"]:
  lines.append(f"| {item['type']} | {item['name']} | {item['exported']} | {item['permission']} |")
 lines += ["","## Layout inventory","","| Layout XML | Root | Views with IDs | Click listeners | Includes |","|---|---|---:|---:|---|"]
 for row in layouts:
  lines.append(f"| {row['path']} | {row['root'] or ''} | {len(row['view_ids'])} | {len(row['on_click'])} | {', '.join(row['includes'])} |")
 lines += ["","## Layout/resource references discovered in Smali",""]
 if not smali_refs:
  lines.append("The conservative scanner did not resolve constant-to-layout links. Use the included Smali and resource IDs for manual review.")
 else:
  lines += ["| Smali file | Layout resources | View ID resources |","|---|---|---|"]
  for path,refs in sorted(smali_refs.items()):
   lines.append(f"| {path} | {', '.join(refs['layouts'])} | {', '.join(refs['view_ids'])} |")
 lines += ["","## Review notes","",
  "- Preserve every existing view ID, preference key and click handler when rebuilding a screen.",
  "- Smali is behavioral evidence, not a clean Java/Kotlin project.",
  "- Internal package/class names remain compatibility identifiers; do not rename them cosmetically.",
  "- This export is diagnostic only and is never packaged into the shipped APK.",""]
 (out/"INDEX.md").write_text("\n".join(lines),encoding="utf-8")
 print(f"UI_REFERENCE_LAYOUTS={len(layouts)}")
 print(f"UI_REFERENCE_SMALI_FILES={len(smali_files)}")
 print(f"UI_REFERENCE_FILES={len(copied)+2}")
 print(f"UI_REFERENCE_PARSE_ERRORS={len(parse_errors)}")
 print(f"UI_REFERENCE_OUTPUT={out}")

if __name__=="__main__": main()
