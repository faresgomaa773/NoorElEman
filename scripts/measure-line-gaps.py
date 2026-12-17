#!/usr/bin/env python3
"""يقيس فراغ الحبر بين سطور النص العربي في لقطة، ويطلعه بالبكسل والـdp.

الطريقة: الصورة灰度، السطور اللي فيها حبر = صفوف فيها بكسلات أغمق من العتبة،
وبنحسب الفجوات بين المجموعات المتتالية. أقل فجوة هي الرقم اللي بيهمنا:
لو صفر أو سالب (تلاصق) يبقى العلامات فوق السطر بتلم اللي تحته.

الاستخدام: python3 scripts/measure-line-gaps.py <png> [--width-dp 411]
"""
import sys
from PIL import Image
import numpy as np

path = sys.argv[1]
width_dp = 411.0
if "--width-dp" in sys.argv:
    width_dp = float(sys.argv[sys.argv.index("--width-dp") + 1])

img = Image.open(path).convert("L")
a = np.asarray(img)
h, w = a.shape
px_per_dp = w / width_dp

ink = (a < 140).sum(axis=1) > 0
bands = []
start = None
for y in range(h):
    if ink[y] and start is None:
        start = y
    elif not ink[y] and start is not None:
        bands.append((start, y - 1))
        start = None
if start is not None:
    bands.append((start, h - 1))

gaps = [(bands[i + 1][0] - bands[i][1] - 1, bands[i][1], bands[i + 1][0]) for i in range(len(bands) - 1)]
print(f"file: {path}")
print(f"image: {w}x{h} px, {px_per_dp:.2f} px/dp")
print(f"ink bands: {len(bands)}")
if gaps:
    worst = min(gaps, key=lambda g: g[0])
    print(f"min gap: {worst[0]} px = {worst[0] / px_per_dp:.2f} dp  (between y={worst[1]} and y={worst[2]})")
    print(f"min gap at 1233px width: {worst[0] * (1233.0 / w):.1f} px")
    print("gaps px: " + ", ".join(str(g[0]) for g in gaps))
