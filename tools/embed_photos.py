"""Copy photos/credits.json into index.html so the app knows each photo's caption and credit."""
import json, re
c = json.load(open("photos/credits.json"))
keep = {k: {f: v[f] for f in ("file", "cap", "artist", "license", "page", "w", "h")} for k, v in c.items()}
for v in keep.values():
    m = re.match(r"No machine-readable author provided\. (.+?) assumed", v["artist"] or "")
    if m:
        v["artist"] = m.group(1)
s = open("index.html").read()
s, n = re.subn(r"const PHOTOS=/\*PHOTOS\*/.*?/\*END\*/;|const PHOTOS=/\*PHOTOS\*/\{\};",
               "const PHOTOS=/*PHOTOS*/" + json.dumps(keep, ensure_ascii=False) + "/*END*/;", s, count=1, flags=re.S)
assert n == 1, "PHOTOS marker not found"
open("index.html", "w").write(s)
print("embedded", len(keep), "photos")
