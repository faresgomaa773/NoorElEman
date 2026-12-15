#!/usr/bin/env python3
"""حاجز WCAG 1.4.11 — المرحلة التانية: القياس من البكسل + النطاق + قرار الفشل.

الرياضيات والعيّنة هنا من أداة المدقق (boundaryreport2.py): اللون الغالب جوه
العنصر (مش المتوسط، عشان الحروف ما تعملش حافة وهمية)، وحلقة «برّا» على الأربع
جهات، وأقصى فرق في نافذة ±4 بكسل CSS، والمقارنة بكل من التعبئة واللي برّا.

النطاق (بقرار صاحب المشروع):
  - زرار/حقل/تاب/شريحة/توغل: الحافة ≥ 3:1
  - كروت /quran و/hadith: الحواف مستثناة
  - العنصر اللي مش بيعرّف حافة أصلًا (أيقونة أو نص بلا سطح) خارج البند
  - العنصر المغطّى (توست/مودال) بيتجاهل

الاستخدام: python3 scripts/a11y-nontext-report.py [OUTDIR]
"""
import json
import os
import sys

import numpy as np
from PIL import Image

base = sys.argv[1] if len(sys.argv) > 1 else os.environ.get("OUTDIR", "/tmp/audit/nontext")
OUT_MD = os.environ.get("A11Y_REPORT", "ci-results/a11y-nontext.md")
DPR = 2
MIN = 3.0
CARD_ROUTES = {"/quran", "/hadith"}


def lum(c):
    f = lambda v: v / 12.92 if v <= 0.03928 else ((v + 0.055) / 1.055) ** 2.4
    return 0.2126 * f(c[0] / 255) + 0.7152 * f(c[1] / 255) + 0.0722 * f(c[2] / 255)


def cr(a, b):
    l1, l2 = lum(a), lum(b)
    return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)


def mode(px):
    flat = px.reshape(-1, 3).astype(int)
    if flat.size == 0:
        return None
    q = (flat // 4) * 4
    keys, counts = np.unique(q, axis=0, return_counts=True)
    return keys[counts.argmax()].astype(int)


def hexs(c):
    return "#%02x%02x%02x" % tuple(int(v) for v in c)


man = json.load(open(f"{base}/manifest.json"))
rows = []
skipped_noedge = 0
skipped_covered = 0
cards = 0

for page in man:
    im = np.asarray(Image.open(f"{base}/{page['name']}.png").convert("RGB")).astype(int)
    H, W, _ = im.shape
    for e in page["els"]:
        r = e["rect"]
        x, y, w, h = r["x"] * DPR, r["y"] * DPR, r["w"] * DPR, r["h"] * DPR
        if x < 8 or y < 8 or x + w + 8 > W or y + h + 8 > H or w < 12 or h < 12:
            continue
        if e.get("covered"):
            skipped_covered += 1
            continue
        if e.get("isLink"):
            skipped_noedge += 1
            continue
        fill = mode(im[y + 4:y + 10, x + 8:x + w - 8])
        ring = np.concatenate([
            im[y - 6:y - 2, x:x + w].reshape(-1, 3),
            im[y + h + 2:y + h + 6, x:x + w].reshape(-1, 3),
            im[y:y + h, x - 6:x - 2].reshape(-1, 3),
            im[y:y + h, x + w + 2:x + w + 6].reshape(-1, 3),
        ])
        outside = mode(ring)
        if fill is None or outside is None:
            continue
        edge = cr(fill, outside)
        best_px = None
        for side, (dx, dy) in {"t": (0, -1), "b": (0, 1), "l": (-1, 0), "r": (1, 0)}.items():
            for frac in (0.3, 0.5, 0.7):
                if dx == 0:
                    xx = int(x + w * frac)
                    for d in range(-8, 9):
                        yy = int(y + d * dy)
                        if not (0 <= yy < H and 0 <= xx < W):
                            continue
                        px = im[yy, xx]
                        v = max(cr(px, fill), cr(px, outside))
                        if v > edge:
                            edge, best_px = v, px
                else:
                    yy = int(y + h * frac)
                    for d in range(-8, 9):
                        xx = int(x + w * (1 if dx > 0 else 0) + d * dx)
                        if not (0 <= yy < H and 0 <= xx < W):
                            continue
                        px = im[yy, xx]
                        v = max(cr(px, fill), cr(px, outside))
                        if v > edge:
                            edge, best_px = v, px
        # كروت /quran و/hadith: صفوف القائمة عناصر <button>/<a> بعرض الكارت.
        is_card = (
            page["route"] in CARD_ROUTES
            and e["tag"] in ("a", "button")
            and r["w"] >= 200
            and r["h"] >= 40
        )
        if is_card:
            cards += 1
        # العنصر اللي تعبئته = اللي حواليه ومفيش برواز/ظل = مش بيعرّف حافة.
        defines_edge = round(cr(fill, outside), 2) > 1.0 or e["borderW"] > 0 or e.get("hasShadow")
        if not defines_edge:
            skipped_noedge += 1
            continue
        # طبقات التصنيف المتفق عليها: A برواز، B تعبئة مختلفة، C ظل بس، D شبح.
        bg, pbg = e.get("bg") or "", e.get("parentBg") or ""
        if e["borderW"] > 0:
            layer = "A"
        elif bg and bg != "rgba(0, 0, 0, 0)" and bg != "transparent" and bg != pbg:
            layer = "B"
        elif e.get("hasShadow"):
            layer = "C"
        else:
            layer = "D"
        rows.append({
            "layer": layer,
            "page": page["route"],
            "theme": page["theme"],
            "width": page.get("width", 0),
            "tag": e["tag"],
            "text": e["text"],
            "edge": round(edge, 2),
            "fill": round(cr(fill, outside), 2),
            "fillHex": hexs(fill),
            "outHex": hexs(outside),
            "borderW": e["borderW"],
            "isCard": is_card,
        })

bad = [r for r in rows if not r["isCard"] and r["layer"] in ("A", "B", "C") and r["edge"] < MIN]
layers = {}
for r in rows:
    L = layers.setdefault(r["layer"], {"total": 0, "bad": 0})
    L["total"] += 1
    if not r["isCard"] and r["layer"] in ("A", "B", "C") and r["edge"] < MIN:
        L["bad"] += 1
def stamp_sha():
    sha = os.environ.get("GITHUB_SHA")
    if sha:
        return sha
    try:
        import subprocess
        return subprocess.check_output(["git", "rev-parse", "HEAD"], text=True).strip()
    except Exception:
        return "unknown"


STAMP_SHA = stamp_sha()
STAMP_TIME = __import__("datetime").datetime.utcnow().strftime("%Y-%m-%d %H:%M UTC")

lines = [
    "# حاجز التباين غير النصي (WCAG 1.4.11)",
    "",
    f"- الكوميت: {STAMP_SHA}",
    f"- وقت التشغيل: {STAMP_TIME}",
    "",
    f"- صفحات × أوضاع: {len(man)}",
    f"- عناصر دخلت البند: {len(rows)}",
    f"- كروت /quran و/hadith مستثناة من الحواف: {cards}",
    f"- عناصر مش بتعرّف حافة (خارج البند): {skipped_noedge}",
    f"- عناصر مغطّاة اتجاهلت: {skipped_covered}",
    f"- **مخالفات تحت 3:1: {len(bad)}**",
    "",
    "## الطبقات",
    "| الطبقة | عناصر | مخالف |",
    "|---|---|---|",
    f"| A — برواز | {layers.get('A', {}).get('total', 0)} | {layers.get('A', {}).get('bad', 0)} |",
    f"| B — تعبئة مختلفة | {layers.get('B', {}).get('total', 0)} | {layers.get('B', {}).get('bad', 0)} |",
    f"| C — ظل بس | {layers.get('C', {}).get('total', 0)} | {layers.get('C', {}).get('bad', 0)} |",
    f"| D — شبح (خارج الحواف، بيتقاس الأيقونة/النص) | {layers.get('D', {}).get('total', 0)} | — |",
    "",
]
if bad:
    lines.append("## المخالفات")
    seen = set()
    for r in sorted(bad, key=lambda r: r["edge"]):
        k = (r["page"], r["theme"], r["width"], r["text"][:12], r["tag"])
        if k in seen:
            continue
        seen.add(k)
        lines.append(
            f"- `{r['page']}` · {r['width']}px · {r['theme']} · `<{r['tag']}>` \"{r['text']}\" — "
            f"الحافة {r['edge']:.2f} ({r['fillHex']} على {r['outHex']})"
        )
    lines.append("")
else:
    lines.append("مفيش عنصر تحت 3:1 في النطاق المتفق عليه.")

os.makedirs(os.path.dirname(OUT_MD) or ".", exist_ok=True)
open(OUT_MD, "w", encoding="utf-8").write("\n".join(lines) + "\n")
print("\n".join(lines[:8]))
if bad:
    sys.exit(1)
