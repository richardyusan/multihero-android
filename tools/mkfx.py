#!/usr/bin/env python3
"""Draws the original effect sprites of the enemies' jutsu (src/jutsu.bb) -> port_assets/gfx/stuff.

  python3 tools/mkfx.py

pt51 dark spike, pt52 lightning, pt53 dust wave, pt54 acid splash, pt56 acid drop and bomb, pt55 claw arc, shot41/42 blade wave.
Black (0,0,0) is the transparent colour; the "_" files are the mirrored versions.
"""
import math
import os
import random

import numpy as np
from PIL import Image, ImageDraw

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'port_assets', 'gfx', 'stuff')
os.makedirs(OUT, exist_ok=True)


def save(name, im):
    im.save(os.path.join(OUT, name + '.bmp'))
    im.transpose(Image.FLIP_LEFT_RIGHT).save(os.path.join(OUT, name + '_.bmp'))


def spike(h, seed):
    """a bundle of dark spikes that breaks through the floor"""
    w = 34
    im = Image.new('RGB', (w, h + 4))
    px = im.load()
    rnd = random.Random(seed)
    parts = [(17, h, 7.5, 0), (9, int(h * .62), 5, -5), (25, int(h * .7), 5, 5)]
    for cx, ph, r, lean in parts[1:] + parts[:1]:
        ph = max(ph, 4)
        for y in range(ph):
            t = y / ph                                   # 0 floor .. 1 tip
            half = r * (1 - t) ** .75 + .4
            mx = cx + lean * t * t + 1.3 * math.sin(t * 7 + seed)
            for x in range(int(mx - half), int(mx + half) + 1):
                if not 0 <= x < w:
                    continue
                u = (x - mx) / max(half, .5)
                c = (34, 30, 58)
                if u < -.25: c = (70, 70, 122)
                if u < -.62: c = (170, 180, 236)
                if u > .55: c = (22, 18, 40)
                if t > .9: c = (190, 200, 246)
                px[x, h + 3 - y] = c
    for _ in range(9):                                    # broken floor
        x, y = rnd.randint(1, w - 3), h + 3 - rnd.randint(0, 5)
        g = rnd.randint(90, 160)
        for dx, dy in ((0, 0), (1, 0), (0, -1)):
            if 0 <= y + dy < h + 4: px[x + dx, y + dy] = (g, g - 14, g - 30)
    return im


for i, h in enumerate((20, 52, 84, 90)):
    save(f'pt51_a{i+1}', spike(h, i + 3))


def bolt(seed):
    w, h = 46, 190
    rnd = random.Random(seed)
    a = np.zeros((h, w, 3), np.uint8)

    def line(pts, r, col):
        for (x0, y0), (x1, y1) in zip(pts, pts[1:]):
            n = int(max(abs(x1 - x0), abs(y1 - y0))) * 2 + 1
            for k in range(n + 1):
                x, y = x0 + (x1 - x0) * k / n, y0 + (y1 - y0) * k / n
                for dx in range(-r, r + 1):
                    if 0 <= int(x) + dx < w and 0 <= int(y) < h: a[int(y), int(x) + dx] = col
    pts, x, y = [(rnd.randint(16, 30), 0)], 23, 0
    while y < h - 14:
        y += rnd.randint(12, 24)
        x = min(max(pts[-1][0] + rnd.choice((-1, 1)) * rnd.randint(5, 13), 8), w - 9)
        pts.append((x, min(y, h - 8)))
    pts.append((23, h - 1))
    side = []
    for p in pts[2:-2:2]:                                 # small branches
        q = (p[0] + rnd.choice((-1, 1)) * rnd.randint(8, 13), p[1] + rnd.randint(8, 16))
        side.append([p, q, (q[0] + rnd.randint(-4, 4), q[1] + 9)])
    for s in side: line(s, 1, (60, 110, 255))
    line(pts, 3, (44, 74, 214)); line(pts, 2, (110, 180, 255))
    for s in side: line(s, 0, (200, 230, 255))
    line(pts, 1, (236, 248, 255))
    for ang in range(0, 181, 15):                         # flash on the floor
        r = rnd.randint(8, 20)
        line([(23, h - 2), (23 + r * math.cos(math.radians(ang)), h - 2 - r * .5 * math.sin(math.radians(ang)))], 0, (190, 225, 255))
    return Image.fromarray(a)


for i in range(3):
    save(f'pt52_a{i+1}', bolt(11 + i * 5))


def puffs(w, h, blobs, cols):
    im = Image.new('RGB', (w, h)); d = ImageDraw.Draw(im)
    for k, c in enumerate(cols):
        for x, y, r in blobs:
            q = r - k * max(1.4, r * .27)
            if q > .6: d.ellipse((x - q - k * .4, y - q - k * .8, x + q - k * .4, y + q - k * .8), fill=c)
    return im


DUST = ((92, 74, 52), (146, 120, 86), (198, 174, 134), (236, 220, 188))
save('pt53_a1', puffs(44, 34, [(22, 27, 7), (13, 29, 5), (31, 29, 5)], DUST))
save('pt53_a2', puffs(44, 34, [(22, 18, 9), (11, 25, 7), (33, 25, 7), (20, 28, 6), (28, 9, 4)], DUST))
save('pt53_a3', puffs(44, 34, [(22, 9, 4.5), (8, 17, 5), (36, 17, 5), (16, 26, 3), (29, 25, 3), (30, 5, 2.2), (13, 6, 2.2)], DUST))

ACID = ((22, 84, 22), (48, 168, 34), (132, 236, 62), (224, 255, 168))
save('pt54_a1', puffs(44, 26, [(22, 20, 6), (14, 22, 4), (30, 22, 4)], ACID))
save('pt54_a2', puffs(44, 26, [(22, 11, 4.5), (11, 14, 4), (33, 14, 4), (17, 22, 4), (27, 22, 4), (5, 20, 2.4), (39, 20, 2.4)], ACID))
save('pt54_a3', puffs(44, 26, [(22, 4, 2.2), (6, 8, 2.4), (38, 8, 2.4), (12, 23, 2.6), (32, 23, 2.6), (22, 24, 2.2)], ACID))


save('pt56_a1', puffs(14, 14, [(7, 7, 6)], ACID))          # flying drop

for i in range(2):                                        # round bomb with a burning fuse
    im = Image.new('RGB', (15, 18)); d = ImageDraw.Draw(im)
    d.ellipse((1, 5, 13, 17), fill=(214, 206, 240))
    d.ellipse((2, 6, 12, 16), fill=(84, 44, 128))
    d.ellipse((3, 7, 9, 13), fill=(132, 78, 184))
    d.rectangle((5, 9, 6, 10), fill=(255, 255, 255))
    d.line((8, 5, 10, 3), fill=(200, 170, 110))
    for x, y in (((11, 2), (12, 1), (10, 1), (12, 3)), ((11, 1), (13, 2), (11, 3), (10, 2), (12, 0)))[i]:
        im.putpixel((x, y), (255, 220 - 90 * i, 60))
    save(f'pt56_a{i+2}', im)


def arc(img, cx, cy, r, a0, a1, th, cols):
    n = int(r * abs(a1 - a0) / 20)
    for k in range(n + 1):
        t = k / n
        a = math.radians(a0 + (a1 - a0) * t)
        q = th * math.sin(math.pi * min(1, t * .96 + .02)) ** .8
        for s in np.arange(-q, q + .1, .5):
            x, y = int(round(cx + (r + s) * math.cos(a))), int(round(cy - (r + s) * math.sin(a)))
            if 0 <= y < img.shape[0] and 0 <= x < img.shape[1]:
                u = abs(s) / max(q, .3)
                img[y, x] = cols[0] if u < .4 else cols[1] if u < .75 else cols[2]


STEEL = ((255, 255, 255), (208, 214, 255), (196, 70, 150))
for i, (a0, a1) in enumerate(((88, 30), (84, -46), (24, -70))):    # three claws cut from top to bottom
    a = np.zeros((88, 52, 3), np.uint8)
    for q in range(3):
        arc(a, 2 + q * 1.5, 44, 41 - q * 9, a0 - q * 5, a1 + q * 5, 2.4 - q * .3, STEEL)
    save(f'pt55_a{i+1}', Image.fromarray(a))

for i in range(2):                                        # flying blade wave
    a = np.zeros((46, 24, 3), np.uint8)
    arc(a, -8, 23, 24, 66, -66, 4.6, STEEL)
    arc(a, -8 - 4, 23, 17 + i * 3, 50, -50, 1.4, STEEL)
    save(f'shot{41+i}', Image.fromarray(a))
print('effects:', len(os.listdir(OUT)), 'files')
