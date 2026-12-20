#!/usr/bin/env python3
"""Route the legacy HomeActivity update button to the native official update center."""
from __future__ import annotations

import argparse
import re
from pathlib import Path

SOURCE = Path("smali/com/Prince/Fahd/HomeActivity$5.smali")
MARKER = "UpdateCenterUi;->show(Landroid/app/Activity;)V"

NEW_METHOD = """.method public onClick(Landroid/view/View;)V
    .locals 1

    .prologue
    iget-object v0, p0, Lcom/Prince/Fahd/HomeActivity$5;->this$0:Lcom/Prince/Fahd/HomeActivity;

    invoke-static {v0}, Lcom/anasgdxj/princekeyboard/ui/UpdateCenterUi;->show(Landroid/app/Activity;)V

    return-void
.end method"""


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--project", required=True, type=Path)
    args = parser.parse_args()

    target = args.project / SOURCE
    if not target.is_file():
        raise SystemExit(f"Legacy HomeActivity update listener not found: {target}")

    source = target.read_text(encoding="utf-8")
    pattern = re.compile(
        r"(?ms)^\.method public onClick\(Landroid/view/View;\)V\s+.*?^\.end method\s*"
    )
    matches = list(pattern.finditer(source))
    if len(matches) != 1:
        raise SystemExit(
            "Expected one HomeActivity$5.onClick(View) method; "
            f"found {len(matches)}"
        )

    current = matches[0].group(0)
    if MARKER in current:
        print("HOME_UPDATE_CENTER_LISTENER=ALREADY_PATCHED")
    else:
        source = source[:matches[0].start()] + NEW_METHOD + "\n" + source[matches[0].end():]
        target.write_text(source, encoding="utf-8")
        print("HOME_UPDATE_CENTER_LISTENER=PATCHED")

    verified = target.read_text(encoding="utf-8")
    verified_matches = list(pattern.finditer(verified))
    if len(verified_matches) != 1 or MARKER not in verified_matches[0].group(0):
        raise SystemExit("Home update listener did not resolve to UpdateCenterUi.show(Activity)")
    if "Lcom/Prince/Fahd/HomeActivity$5;->this$0:Lcom/Prince/Fahd/HomeActivity;" not in verified_matches[0].group(0):
        raise SystemExit("Home update listener lost its owning Activity reference")

    print("HOME_UPDATE_CENTER_LEGACY_CALLBACK=REPLACED")
    print("HOME_UPDATE_CENTER_TARGET=OFFICIAL_RELEASES_AND_TELEGRAM")


if __name__ == "__main__":
    main()
