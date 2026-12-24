#!/usr/bin/env python3
# SPDX-License-Identifier: MIT
"""Draws every sprite of BAYU, the original fighter of this port (character 11), from a small
jointed puppet: pencak silat jacket, batik waist cloth with a long tail, udeng head cloth.

Usage: mkbayu.py [output dir]      (default: port_assets/)
Writes gfx/11/z*.bmp (+ mirrored z*_.bmp) and the wind disc gfx/stuff/shot39-40.bmp.
Black is the transparent colour of the game, so no part uses pure black."""
import math, os, sys
import numpy as np
from PIL import Image

OUT = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(__file__), '..', 'port_assets')
LINE = (30, 22, 44)
SKIN = [(146, 84, 56), (204, 134, 90), (240, 180, 132)]
JACKET = [(18, 92, 98), (32, 150, 150), (96, 214, 200)]
PANTS = [(44, 40, 74), (66, 62, 108), (100, 96, 150)]
CLOTH = [(134, 30, 48), (190, 48, 56), (232, 98, 76)]
GOLD = [(176, 116, 32), (232, 176, 56), (255, 226, 130)]
WRAP = [(150, 148, 160), (206, 206, 214), (246, 246, 250)]
HAIR = [(40, 30, 52), (62, 48, 78), (96, 78, 116)]
WIND = [(90, 190, 200), (160, 232, 232), (236, 255, 252)]


class Canvas:
    def __init__(self, scale=1.0, size=200):
        self.k, self.n = scale, int(size * scale)
        self.img = np.zeros((self.n, self.n, 3), np.uint8)
        self.ox, self.oy = self.n // 2, int(self.n * 0.72)
        self.yy, self.xx = np.mgrid[0:self.n, 0:self.n]
        self.rot, self.piv = 0.0, (0, 0)

    def pt(self, p):
        x, y = p                                   # x forward, y up from the ground
        if self.rot:
            a = math.radians(self.rot)
            dx, dy = x - self.piv[0], y - self.piv[1]
            x = self.piv[0] + dx * math.cos(a) + dy * math.sin(a)
            y = self.piv[1] - dx * math.sin(a) + dy * math.cos(a)
        return self.ox + x * self.k, self.oy - y * self.k

    def limb(self, a, b, r0, r1, col, outline=True):
        """tapered capsule with 3 shades and a one pixel outline"""
        (ax, ay), (bx, by) = self.pt(a), self.pt(b)
        r0, r1 = r0 * self.k, r1 * self.k
        dx, dy = bx - ax, by - ay
        L = dx * dx + dy * dy
        px, py = self.xx + 0.5 - ax, self.yy + 0.5 - ay
        t = np.clip((px * dx + py * dy) / L, 0, 1) if L > 1e-6 else np.zeros_like(px)
        qx, qy = px - t * dx, py - t * dy
        d = np.sqrt(qx * qx + qy * qy)
        r = r0 + (r1 - r0) * t
        o = max(1.0, 0.8 * self.k)
        if outline:
            self.img[d <= r + o] = LINE
        inside = d <= r
        lum = (-qx * 0.55 - qy * 0.83) / np.maximum(r, 0.5)      # light from the upper left
        for m, c in ((lum < -0.25, col[0]), ((lum >= -0.25) & (lum < 0.45), col[1]), (lum >= 0.45, col[2])):
            self.img[inside & m] = c

    def dot(self, p, r, c):
        x, y = self.pt(p)
        self.img[(self.xx + .5 - x) ** 2 + (self.yy + .5 - y) ** 2 <= max(.6, r * self.k) ** 2] = c

    def ribbon(self, pts, w0, w1, col):
        n = len(pts) - 1
        for i in range(n):
            self.limb(pts[i], pts[i + 1], w0 + (w1 - w0) * i / n, w0 + (w1 - w0) * (i + 1) / n, col)
        for i in range(n):
            self.limb(pts[i], pts[i + 1], w0 + (w1 - w0) * i / n, w0 + (w1 - w0) * (i + 1) / n, col, False)

    def arc(self, c, rx, ry, a0, a1, w, col):
        """wind streak: a crescent, widest in the middle"""
        N = 26
        for i in range(N + 1):
            t = i / N
            a = math.radians(a0 + (a1 - a0) * t)
            r = w * math.sin(math.pi * t)
            if r > 0.25:
                self.dot((c[0] + rx * math.cos(a), c[1] + ry * math.sin(a)), r, col)


def go(p, ang, ln):                 # 0 = down, 90 = forward, 180 = up, -90 = back
    a = math.radians(ang)
    return p[0] + math.sin(a) * ln, p[1] - math.cos(a) * ln


def bayu(c, hip=(0, 21), lean=6, fl=(18, -6), bl=(-20, -30), fa=(50, 110), ba=(20, 95), head=0,
         tail=0, rot=0, piv=None, wind=None):
    """fl/bl: front/back leg (thigh, shin) angles, fa/ba: arms (upper, fore), tail: how much the
    cloth flies back, rot: turns the whole body clockwise around piv (default: the hip)"""
    c.rot, c.piv = rot, piv or hip
    neck = go(hip, 180 - lean, 12.5)
    hd = go(neck, 180 - lean - head, 5.6)
    sh = go(hip, 180 - lean, 11)
    # tail of the waist cloth and of the head cloth, behind everything
    t0 = (hip[0] - 3, hip[1] + 1)
    c.ribbon([t0, (t0[0] - 5 - tail * .4, t0[1] - 5 + tail * .35), (t0[0] - 8 - tail * .8, t0[1] - 11 + tail * .8),
              (t0[0] - 10 - tail * 1.3, t0[1] - 15 + tail * 1.1)], 2.2, 1.1, CLOTH)
    k0 = (hd[0] - 4.5, hd[1] + 1.5)
    c.ribbon([k0, (k0[0] - 5, k0[1] - 1 + tail * .25), (k0[0] - 9 - tail * .3, k0[1] - 4 + tail * .5)], 1.3, .7, CLOTH)

    def arm(a, back):
        s = (sh[0] + (-2.2 if back else 1.6), sh[1] - (0 if back else .6))
        e = go(s, a[0], 7.2); h = go(e, a[1], 7)
        c.limb(s, e, 2.7, 2.2, JACKET)
        c.limb(e, h, 1.8, 1.5, WRAP if not back else [WRAP[0], WRAP[0], WRAP[1]])
        c.limb(h, go(h, a[1], 1.4), 1.9, 1.7, SKIN)
        return h

    def leg(a, back):
        s = (hip[0] + (-1.8 if back else 1.8), hip[1])
        k = go(s, a[0], 9.6); f = go(k, a[1], 9)
        col = [PANTS[0], PANTS[0], PANTS[1]] if back else PANTS
        c.limb(s, k, 3.5, 2.9, col)
        c.limb(k, f, 2.8, 1.8, col)
        c.limb(go(k, a[1], 6.5), f, 1.6, 1.4, WRAP)
        toe = go(f, a[1] + 78, 4)
        c.limb(f, toe, 1.6, 1.2, SKIN)

    arm(ba, True); leg(bl, True); leg(fl, False)
    c.limb(hip, sh, 4.2, 4.9, JACKET)
    # open collar + gold trim, waist cloth
    c.limb(go(sh, 60, 2.6), go(hip, 150, 5), .9, .5, GOLD, False)
    c.limb((hip[0] - 3.2, hip[1] + 1.6), (hip[0] + 3.4, hip[1] + 1.2), 2.2, 2.2, CLOTH)
    c.limb((hip[0] - 3, hip[1] + 1.4), (hip[0] + 4, hip[1] + 1.0), .7, .7, GOLD, False)
    c.limb((hip[0] + 1.5, hip[1]), (hip[0] + 2.4 - tail * .15, hip[1] - 7.5), 1.9, 1.1, CLOTH)
    # head: face, hair, udeng with its peak
    c.limb(neck, hd, 1.8, 1.8, SKIN)
    c.limb(hd, (hd[0] + .7, hd[1] - 1.2), 4.7, 4.0, SKIN)
    c.limb((hd[0] - 2.9, hd[1] + .2), (hd[0] - 2.6, hd[1] - 2.6), 2.1, 1.5, HAIR, False)
    c.limb((hd[0] - 3, hd[1] + 2.7), (hd[0] + 3.4, hd[1] + 2.5), 2.5, 1.9, CLOTH)
    c.limb((hd[0] - 3.4, hd[1] + 1.4), (hd[0] + 4.4, hd[1] + 1.2), .8, .8, GOLD, False)
    c.limb((hd[0] + 1.6, hd[1] + 4), (hd[0] + .4, hd[1] + 8), 1.7, .6, CLOTH)
    c.dot((hd[0] + 2.6, hd[1] - .9), .75, LINE)
    if c.k > 1.5:                                 # details of the big picture
        c.dot((hd[0] + 2.9, hd[1] - .6), .25, (255, 255, 255))
        c.limb((hd[0] + 1.4, hd[1] + .3), (hd[0] + 3.7, hd[1] + .1), .22, .22, [HAIR[0]] * 3, False)
        c.limb((hd[0] + 2.4, hd[1] - 3.6), (hd[0] + 3.9, hd[1] - 3.4), .2, .2, [SKIN[0]] * 3, False)
    h = arm(fa, False)
    c.rot = 0
    if wind:
        wind(c, h)


def save(c, name, air=False, size=None):
    """crop so that the image centre is the fighter's x and the bottom row is the ground"""
    ys, xs = np.where(c.img.any(2))
    half = max(c.ox - xs.min(), xs.max() + 1 - c.ox)
    bot = ys.max() + 1 if air else max(c.oy + 1, ys.max() + 1)
    a = c.img[ys.min():bot, c.ox - half:c.ox + half]
    d = os.path.join(OUT, 'gfx', '11'); os.makedirs(d, exist_ok=True)
    im = Image.fromarray(a)
    im.save(f'{d}/{name}.bmp')
    im.transpose(Image.FLIP_LEFT_RIGHT).save(f'{d}/{name}_.bmp')


def frame(name, air=False, **k):
    c = Canvas(); bayu(c, **k); save(c, name, air)


G = dict(fa=(55, 128), ba=(25, 105))                       # guard
frame('zwalk0', hip=(0, 19.5), fl=(32, -8), bl=(-26, -34), lean=5, **G)
frame('zwalk1', hip=(0, 20.5), fl=(34, 14), bl=(-24, -42), lean=8, tail=4, **G)
frame('zwalk2', hip=(0, 20.5), fl=(-18, -48), bl=(32, 10), lean=8, tail=5, **G)
frame('zwalk3', hip=(0, 21), fl=(6, -10), bl=(14, -40), lean=7, tail=3, **G)
frame('zduck', hip=(-2, 8), fl=(100, -12), bl=(54, -66), lean=38, head=-14, fa=(40, 120), ba=(20, 100))
frame('zair', hip=(0, 20), fl=(74, -6), bl=(-16, -58), lean=8, fa=(120, 150), ba=(-60, -20), tail=9)
for i in range(4):
    frame(f'zflip{i+1}', True, hip=(0, 14), fl=(120, 10), bl=(104, -4), lean=44, head=30, fa=(70, 30), ba=(60, 20), rot=90 * i, piv=(1, 16), tail=5)
frame('zblock1', hip=(-1, 19), fl=(30, -4), bl=(-28, -36), lean=-2, fa=(78, 172), ba=(64, 160))
# falling: hit, bend, flying, lying in the air, and the same upside down
frame('zfalling1', hip=(1, 20), fl=(14, -10), bl=(-12, -30), lean=-16, head=-18, fa=(70, 40), ba=(50, 20))
frame('zfalling2', hip=(0, 20), fl=(24, -4), bl=(-6, -28), lean=26, head=24, fa=(80, 60), ba=(60, 40))
frame('zfalling3', True, hip=(0, 20), fl=(66, 40), bl=(40, 10), lean=-46, head=-16, fa=(110, 130), ba=(130, 160), tail=-4)
frame('zfalling4', True, hip=(0, 8), fl=(110, 74), bl=(92, 60), lean=-78, head=-10, fa=(150, 120), ba=(-120, -80))
frame('zfalling5', True, hip=(0, 14), fl=(110, 74), bl=(92, 60), lean=-78, head=-10, fa=(150, 120), ba=(-120, -80), rot=180, piv=(0, 14))
frame('zfalling6', True, hip=(0, 24), fl=(14, -10), bl=(-10, -30), lean=-10, fa=(120, 160), ba=(-130, -160), rot=180, piv=(0, 24))
frame('zfalling7', True, hip=(0, 24), fl=(30, -6), bl=(0, -34), lean=18, fa=(120, 160), ba=(-130, -160), rot=168, piv=(0, 24))
frame('zfallen', hip=(0, 4.5), fl=(88, 90), bl=(96, 82), lean=-88, fa=(84, 80), ba=(-100, -84))


def gust(x0, y0, rx, ry, a0=-60, a1=60, w=2.2):
    def f(c, h):
        c.arc((x0, y0), rx, ry, a0, a1, w, WIND[0]); c.arc((x0 - 1, y0), rx, ry, a0 + 8, a1 - 8, w * .62, WIND[1])
        c.arc((x0 - 2, y0), rx, ry, a0 + 22, a1 - 22, w * .3, WIND[2])
    return f


frame('zblow1', hip=(-2, 18.5), fl=(34, -4), bl=(-30, -36), lean=-4, fa=(-46, 70), ba=(60, 120))
frame('zblow2', hip=(3, 17.5), fl=(46, -4), bl=(-44, -48), lean=16, fa=(92, 92), ba=(-30, 60), tail=9, wind=gust(20, 28, 9, 11))
frame('zblow3', hip=(4, 17.5), fl=(48, -2), bl=(-46, -50), lean=22, fa=(-40, 40), ba=(98, 94), tail=11, wind=gust(18, 26, 12, 13))
frame('zblow4', hip=(0, 9.5), fl=(96, -10), bl=(40, -66), lean=40, fa=(30, 20), ba=(-20, 20))
frame('zblow5', hip=(3, 17), fl=(48, -4), bl=(-44, -50), lean=26, fa=(66, 72), ba=(60, 70), tail=8)
frame('zlowkick1', hip=(-2, 9), fl=(98, -10), bl=(50, -64), lean=4, fa=(-30, 40), ba=(50, 110))
frame('zlowkick2', hip=(-3, 8.5), fl=(80, 84), bl=(58, -60), lean=-30, fa=(-40, -10), ba=(60, 100), tail=6, wind=gust(9, 8, 17, 9, -44, 44, 1.9))
frame('zlowkick3', hip=(-2, 9), fl=(92, 40), bl=(52, -62), lean=-14, fa=(-20, 20), ba=(50, 100), tail=4)
frame('zflykick1', hip=(0, 20), fl=(112, 0), bl=(34, -60), lean=4, fa=(-40, 30), ba=(60, 120), tail=8)
frame('zflykick2', hip=(0, 18), fl=(78, 76), bl=(66, -50), lean=-24, fa=(-70, -40), ba=(70, 110), tail=14, wind=gust(12, 17, 13, 10, -50, 50, 1.9))
frame('zupblow1', hip=(-1, 14), fl=(70, -10), bl=(-10, -56), lean=14, fa=(20, 50), ba=(-30, 30))
frame('zupblow2', hip=(0, 20.5), fl=(158, 162), bl=(-6, -10), lean=-26, fa=(-50, -20), ba=(60, 100), tail=6, wind=gust(0, 36, 17, 20, 10, 86, 2.2))
frame('zspecial1', hip=(-2, 19), fl=(30, -6), bl=(-28, -36), lean=-6, fa=(-40, -110), ba=(70, 100), tail=3)
frame('zspecial2', hip=(2, 18), fl=(44, -4), bl=(-40, -46), lean=14, fa=(90, 88), ba=(-50, -20), tail=8)
frame('zgrab1', hip=(2, 18.5), fl=(40, -4), bl=(-36, -42), lean=14, fa=(84, 86), ba=(74, 88), tail=3)
frame('zgrab2', hip=(0, 18), fl=(36, -10), bl=(-32, -36), lean=-6, fa=(172, 178), ba=(160, 184))
frame('zgrab3', hip=(3, 17.5), fl=(46, -4), bl=(-42, -48), lean=28, fa=(104, 82), ba=(96, 76), tail=9)


def spin(i):
    def f(c, h):
        for y, r in ((8, 16), (20, 21), (32, 19), (44, 13)):
            a = i * 90 + y * 7
            gust(0, y, r, 4.5, a, a + 170, 2.0)(c, h)
    return f


for i in range(4):          # rising whirl: the body turns under the wind
    f = [(22, -10), (4, -14), (-22, -30), (4, -14)][i]
    frame(f'zuspecial{i+1}', hip=(0, 21), fl=f, bl=(-f[0], -f[0] - 16), lean=[8, 0, -8, 0][i],
          fa=[(120, 150), (170, 180), (-120, -150), (170, 180)][i], ba=[(-90, -80), (150, 176), (90, 80), (150, 176)][i], tail=12, wind=spin(i))
frame('zdspecial1', hip=(0, 14), fl=(66, -14), bl=(-30, -62), lean=48, fa=(-60, -76), ba=(-70, -84), tail=12, head=-20)
frame('zdspecial2', hip=(2, 14), fl=(78, 0), bl=(-56, -72), lean=54, fa=(92, 90), ba=(-70, -84), tail=16, head=-24, wind=gust(20, 23, 14, 15, -56, 56, 2.6))


def tornado(i):
    def f(c, h):
        for q, y in enumerate(range(3, 82, 6)):
            r = 9 + y * .42
            a = i * 90 + q * 47
            sx = 2.5 * math.sin((q + i * 1.5) * .9)
            gust(sx, y, r, 3.6 + r * .1, a, a + 200, 2.3)(c, h)
    return f


for i in range(4):          # super move: the big whirlwind around him
    frame(f'zdspecial{i+3}', hip=(0, 22), fl=(12, -20), bl=(-10, -40), lean=0, fa=(168, 180), ba=(-160, -176), tail=12, wind=tornado(i))

# big picture for the super move + life icon
c = Canvas(2.35, 90)
bayu(c, hip=(0, 18.5), fl=(48, -6), bl=(-42, -48), lean=14, fa=(88, 96), ba=(-50, 20), tail=9, wind=gust(17, 29, 12, 14, -64, 64, 2.6))
ys, xs = np.where(c.img.any(2))
a = Image.fromarray(c.img[ys.min():ys.max() + 1, xs.min():xs.max() + 1])
a.save(os.path.join(OUT, 'gfx', '11', 'zsuperpic.bmp'))
c = Canvas(); bayu(c, hip=(0, 19.5), lean=5, **G)
ys, xs = np.where(c.img.any(2))
top = ys.min() + 3
Image.fromarray(c.img[top:top + 12, c.ox - 5:c.ox + 8]).save(os.path.join(OUT, 'gfx', '11', 'zicon.bmp'))

# wind disc (projectile): two frames
os.makedirs(os.path.join(OUT, 'gfx', 'stuff'), exist_ok=True)
for i in range(2):
    c = Canvas(1, 60)
    for a in (0, 120, 240):
        gust(0, 0, 6.5, 6.5, a + i * 60, a + i * 60 + 105, 2.2)(c, None)
    c.dot((0, 0), 1.6, WIND[2])
    im = Image.fromarray(c.img[c.oy - 9:c.oy + 9, c.ox - 9:c.ox + 9])
    im.save(os.path.join(OUT, 'gfx', 'stuff', f'shot{39+i}.bmp'))
print('bayu:', len(os.listdir(os.path.join(OUT, 'gfx', '11'))), 'sprites')
