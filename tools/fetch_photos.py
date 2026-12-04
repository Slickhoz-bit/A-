"""Fetch freely licensed photos from Wikimedia Commons for the study app.

photos/list.json holds entries like
  {"id": "ram-dimm", "query": "DDR4 SDRAM module"}      -> candidates mode
  {"id": "ram-dimm", "title": "File:Example.jpg", "cap": "..."}  -> final mode

Candidates go to photos/_candidates/ for review. Final picks go to photos/<id>.<ext>
with their credits in photos/credits.json. Only CC0, public domain, CC BY and
CC BY-SA files are accepted.
"""
import json, os, re, sys, time, urllib.error, urllib.parse, urllib.request

API = "https://commons.wikimedia.org/w/api.php"
UA = "APlusStudyBench/1.0 (https://github.com/Slickhoz-bit/A-; study app photo fetch)"
OK_LICENSE = re.compile(r"^(cc0|public domain|pd\b|pd-|cc by(-sa)? \d)", re.I)


def get(url, binary=False):
    for attempt in range(6):
        try:
            req = urllib.request.Request(url, headers={"User-Agent": UA})
            with urllib.request.urlopen(req, timeout=60) as r:
                data = r.read()
            return data if binary else json.loads(data)
        except urllib.error.HTTPError as e:
            wait = int(e.headers.get("Retry-After") or 0) or 10 * (attempt + 1)
            print("  retry", attempt, e.code, "waiting", wait)
            time.sleep(min(wait, 90))
        except Exception as e:
            print("  retry", attempt, e)
            time.sleep(10 * (attempt + 1))
    raise RuntimeError("failed: " + url)


def strip(html):
    return re.sub(r"\s+", " ", re.sub(r"<[^>]+>", "", html or "")).strip()


def info_params(width):
    return {
        "action": "query", "format": "json", "prop": "imageinfo",
        "iiprop": "url|extmetadata|size|mime", "iiurlwidth": str(width),
        "iiextmetadatafilter": "LicenseShortName|Artist|LicenseUrl|Credit",
    }


def describe(page):
    ii = (page.get("imageinfo") or [{}])[0]
    md = ii.get("extmetadata", {})
    lic = strip(md.get("LicenseShortName", {}).get("value", ""))
    return {
        "title": page.get("title"),
        "thumb": ii.get("thumburl"),
        "page": ii.get("descriptionurl"),
        "w": ii.get("width", 0), "h": ii.get("height", 0),
        "mime": ii.get("mime", ""),
        "license": lic,
        "license_url": strip(md.get("LicenseUrl", {}).get("value", "")),
        "artist": strip(md.get("Artist", {}).get("value", ""))[:120] or strip(md.get("Credit", {}).get("value", ""))[:120],
    }


def usable(d):
    return d["thumb"] and d["mime"] in ("image/jpeg", "image/png") and d["w"] >= 500 and OK_LICENSE.match(d["license"] or "")


def save(d, path):
    try:
        data = get(d["thumb"], binary=True)
    except Exception as e:
        print("  SKIP download", d["title"], e)
        return False
    with open(path, "wb") as f:
        f.write(data)
    time.sleep(2)
    return True


def main():
    items = json.load(open("photos/list.json"))
    os.makedirs("photos/_candidates", exist_ok=True)
    cand_index, credits = {}, {}
    if os.path.exists("photos/credits.json"):
        credits = json.load(open("photos/credits.json"))
    for it in items:
        pid = it["id"]
        if "title" in it:
            p = info_params(960); p["titles"] = it["title"]
            pages = get(API + "?" + urllib.parse.urlencode(p))["query"]["pages"]
            d = describe(next(iter(pages.values())))
            if not usable(d):
                print("SKIP final", pid, d["title"], d["license"], d["mime"]); continue
            ext = ".png" if d["thumb"].lower().endswith(".png") else ".jpg"
            for old in (".jpg", ".png"):
                if os.path.exists(f"photos/{pid}{old}"): os.remove(f"photos/{pid}{old}")
            if not save(d, f"photos/{pid}{ext}"):
                continue
            credits[pid] = {"file": f"photos/{pid}{ext}", "cap": it.get("cap", ""), "title": d["title"],
                            "artist": d["artist"], "license": d["license"], "license_url": d["license_url"],
                            "page": d["page"], "w": d["w"], "h": d["h"]}
            print("final", pid, d["title"], d["license"])
        else:
            p = info_params(330)
            p.update({"generator": "search", "gsrnamespace": "6", "gsrlimit": "20",
                      "gsrsearch": it["query"] + " filetype:bitmap"})
            res = get(API + "?" + urllib.parse.urlencode(p)).get("query", {}).get("pages", {})
            pages = sorted(res.values(), key=lambda x: x.get("index", 99))
            picks = [d for d in map(describe, pages) if usable(d)][: it.get("n", 4)]
            cand_index[pid] = []
            for n, d in enumerate(picks):
                path = f"photos/_candidates/{pid}-{n}.jpg"
                if not save(d, path):
                    continue
                cand_index[pid].append({"n": n, "title": d["title"], "license": d["license"], "artist": d["artist"]})
            print("candidates", pid, len(picks))
        time.sleep(2)
    if cand_index:
        json.dump(cand_index, open("photos/_candidates/index.json", "w"), indent=1)
    json.dump(credits, open("photos/credits.json", "w"), indent=1)


if __name__ == "__main__":
    main()
