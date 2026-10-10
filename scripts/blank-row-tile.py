#!/usr/bin/env python3
"""A row tile with its emblem painted out: the score tile's picture (ADR 0150).

    python3 scripts/blank-row-tile.py input-row.png output-score.png
    python3 scripts/blank-row-tile.py input-row.png output-score.png

The emblem is found by its gold in the tile's middle, widened to take its shadow, and each half of
it, row by row, is filled with the stone just beside it mirrored; the seam down the middle is
softened. Needs Pillow.
"""
import sys
from PIL import Image, ImageFilter
src, out = sys.argv[1], sys.argv[2]
im = Image.open(src).convert('RGBA')
w, h = im.size
px = im.load()
X0, X1, Y0, Y1 = 185, 330, 74, 440
mask = Image.new('L', (w, h), 0)
m = mask.load()
for y in range(Y0, Y1):
    for x in range(X0, X1):
        r, g, b, a = px[x, y]
        if r > 60 and g > 45 and g - b > 12 and r - b > 25:
            m[x, y] = 255
for _ in range(3):
    mask = mask.filter(ImageFilter.MaxFilter(9))
m = mask.load()
fill = im.copy()
f = fill.load()
for y in range(h):
    xs = [x for x in range(w) if m[x, y]]
    if not xs:
        continue
    l, r = min(xs), max(xs)
    mid = (l + r) / 2
    for x in xs:
        # each half mirrored from the stone just beside it
        sx = l - 1 - (x - l) if x < mid else r + 1 + (r - x)
        f[x, y] = px[sx, y]
blur = fill.filter(ImageFilter.GaussianBlur(2))
seam = Image.new('L', (w, h), 0)
s = seam.load()
for y in range(h):
    xs = [x for x in range(w) if m[x, y]]
    if xs:
        l, r = min(xs), max(xs)
        c = (l + r) // 2
        for x in range(max(0, c - 6), min(w, c + 7)):
            s[x, y] = 255
seam = seam.filter(ImageFilter.GaussianBlur(3))
fill = Image.composite(blur, fill, seam)
result = Image.composite(fill, im, mask.filter(ImageFilter.GaussianBlur(4)))
result.save(out)
