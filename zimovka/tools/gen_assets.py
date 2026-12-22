#!/usr/bin/env python3
"""Draws every texture and synthesises the cough sound of Zimovka.

All art is generated here, so nothing is taken from other mods or games.
Run from the mod folder:  python3 tools/gen_assets.py
Needs pillow, numpy and soundfile.
"""
import math
import os
import random

import numpy as np
import soundfile
from PIL import Image, ImageDraw, ImageFilter

ROOT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources")
ASSETS = os.path.join(ROOT, "assets", "zimovka")

# Winter survivor palette: worn leather, olive canvas, brass and frost.
P = {
    "O": (18, 13, 10, 255),      # outline
    "K": (34, 24, 17, 255),      # deep leather shadow
    "D": (52, 35, 24, 255),      # leather dark
    "M": (84, 58, 38, 255),      # leather
    "L": (116, 84, 54, 255),     # leather light
    "S": (198, 172, 128, 255),   # stitch
    "c": (50, 56, 46, 255),      # canvas dark
    "C": (74, 82, 66, 255),      # canvas
    "v": (102, 112, 90, 255),    # canvas light
    "F": (228, 242, 252, 255),   # frost white
    "f": (170, 204, 228, 255),   # frost
    "B": (104, 146, 186, 255),   # frost dark
    "y": (122, 90, 46, 255),     # brass dark
    "Y": (182, 142, 80, 255),    # brass
    "Z": (234, 204, 136, 255),   # brass light
    "r": (188, 56, 48, 255),     # red
    "R": (232, 100, 88, 255),    # red light
    "q": (120, 30, 28, 255),     # red dark
    "a": (196, 126, 46, 255),    # amber
    "A": (236, 172, 84, 255),    # amber light
    "b": (132, 80, 28, 255),     # amber dark
    "g": (84, 160, 82, 255),     # green
    "G": (146, 210, 128, 255),   # green light
    "n": (48, 102, 48, 255),     # green dark
    "u": (74, 143, 209, 255),    # blue
    "U": (150, 205, 250, 255),   # blue light
    "w": (240, 240, 240, 255),   # white
    "e": (196, 196, 196, 255),   # light grey
    "s": (148, 158, 168, 255),   # steel
    "t": (96, 106, 118, 255),    # steel dark
    "o": (232, 140, 48, 255),    # orange
    "Q": (250, 214, 90, 255),    # yellow
    "k": (40, 40, 44, 255),      # charcoal
    "h": (80, 80, 88, 255),      # charcoal light
    "p": (206, 120, 128, 255),   # lung pink
    "P": (240, 170, 170, 255),   # lung pink light
    "x": (232, 190, 160, 255),   # skin
    "X": (196, 140, 112, 255),   # skin shade
    "i": (120, 190, 200, 255),   # ice skin
    "j": (70, 130, 160, 255),    # ice skin shade
    "z": (122, 74, 30, 255),     # tea brown
    "W": (222, 212, 190, 255),   # wool
    "E": (180, 168, 144, 255),   # wool shade
    "V": (44, 66, 112, 255),     # navy
    "I": (138, 134, 126, 255),   # felt
    "H": (100, 96, 90, 255),     # felt dark
    "J": (158, 112, 70, 255),    # fur
    "N": (110, 76, 46, 255),     # fur dark
    "T": (98, 104, 76, 255),     # quilting
    "d": (66, 72, 52, 255),      # quilting seam
}


def img(width, height):
    return Image.new("RGBA", (width, height), (0, 0, 0, 0))


def art(rows, palette=P):
    """Turns rows of palette letters into an image; '.' is transparent."""
    width = max(len(r) for r in rows)
    out = img(width, len(rows))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != ".":
                out.putpixel((x, y), palette[ch])
    return out


def outline(source, color=P["O"]):
    """Adds a one pixel outline around everything that is not transparent."""
    out = source.copy()
    w, h = source.size
    for y in range(h):
        for x in range(w):
            if source.getpixel((x, y))[3] != 0:
                continue
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                nx, ny = x + dx, y + dy
                if 0 <= nx < w and 0 <= ny < h and source.getpixel((nx, ny))[3] > 128:
                    out.putpixel((x, y), color)
                    break
    return out


def rect(target, x0, y0, x1, y1, color):
    """Fills the rectangle [x0, x1) x [y0, y1)."""
    for y in range(y0, y1):
        for x in range(x0, x1):
            if 0 <= x < target.width and 0 <= y < target.height:
                target.putpixel((x, y), color)


def frame(target, x0, y0, x1, y1, color):
    rect(target, x0, y0, x1, y0 + 1, color)
    rect(target, x0, y1 - 1, x1, y1, color)
    rect(target, x0, y0, x0 + 1, y1, color)
    rect(target, x1 - 1, y0, x1, y1, color)


def shade(color, factor):
    return tuple(max(0, min(255, int(c * factor))) for c in color[:3]) + (color[3],)


def speckle(target, x0, y0, x1, y1, color, amount, rng):
    """Random worn pixels: gives leather and canvas their texture."""
    for y in range(y0, y1):
        for x in range(x0, x1):
            if rng.random() < amount and target.getpixel((x, y))[3] > 0:
                target.putpixel((x, y), color)


def leather(target, x0, y0, x1, y1, rng):
    rect(target, x0, y0, x1, y1, P["M"])
    speckle(target, x0, y0, x1, y1, P["D"], 0.16, rng)
    speckle(target, x0, y0, x1, y1, P["L"], 0.08, rng)


def canvas(target, x0, y0, x1, y1, rng, base="C"):
    rect(target, x0, y0, x1, y1, P[base])
    for y in range(y0, y1):
        for x in range(x0, x1):
            if (x + y) % 2 == 0 and rng.random() < 0.35:
                target.putpixel((x, y), shade(P[base], 1.08))
            elif rng.random() < 0.10:
                target.putpixel((x, y), shade(P[base], 0.9))


def snow_cap(target, x0, x1, y, rng):
    """A ragged line of snow lying on the upper edge of something."""
    for x in range(x0, x1):
        roll = rng.random()
        if roll < 0.55:
            target.putpixel((x, y), P["F"])
        elif roll < 0.75:
            target.putpixel((x, y), P["f"])
        if roll < 0.12 and y + 1 < target.height:
            target.putpixel((x, y + 1), P["f"])


def save(image, *parts):
    path = os.path.join(ASSETS, *parts)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    image.save(path, optimize=True)


# --------------------------------------------------------------------------- smooth drawing
#
# The HUD is drawn in the manner of survival games: white silhouettes, rings and smoky black
# panels. Shapes are drawn several times larger and scaled down, so their edges stay smooth.

HUD = ("textures", "gui", "hud")


def save_smooth(image, *parts):
    """Saves a texture that Minecraft should filter smoothly instead of as pixel art."""
    save(image, *parts)
    with open(os.path.join(ASSETS, *parts) + ".mcmeta", "w", encoding="utf-8") as meta:
        meta.write('{"texture": {"blur": true, "clamp": true}}\n')


class Shape:
    """A mask drawn in design units, rendered at {@code scale} pixels per unit, supersampled."""

    def __init__(self, width, height, scale=1, supersample=8):
        self.size = (round(width * scale), round(height * scale))
        self.factor = scale * supersample
        self.mask = Image.new("L", (self.size[0] * supersample, self.size[1] * supersample), 0)
        self.draw = ImageDraw.Draw(self.mask)

    def pts(self, points):
        return [(x * self.factor, y * self.factor) for x, y in points]

    def box(self, x0, y0, x1, y1):
        return [x0 * self.factor, y0 * self.factor, x1 * self.factor - 1, y1 * self.factor - 1]

    def circle(self, x, y, r, value=255):
        self.draw.ellipse(self.box(x - r, y - r, x + r, y + r), fill=value)

    def ellipse(self, x0, y0, x1, y1, value=255):
        self.draw.ellipse(self.box(x0, y0, x1, y1), fill=value)

    def rect(self, x0, y0, x1, y1, value=255):
        self.draw.rectangle(self.box(x0, y0, x1, y1), fill=value)

    def rounded(self, x0, y0, x1, y1, radius, value=255):
        self.draw.rounded_rectangle(self.box(x0, y0, x1, y1), radius=radius * self.factor, fill=value)

    def outline(self, x0, y0, x1, y1, radius, width, value=255):
        self.draw.rounded_rectangle(self.box(x0, y0, x1, y1), radius=radius * self.factor,
                                    outline=value, width=max(1, round(width * self.factor)))

    def polygon(self, points, value=255):
        self.draw.polygon(self.pts(points), fill=value)

    def line(self, points, width, value=255):
        """A polyline with round joints and ends."""
        self.draw.line(self.pts(points), fill=value, width=max(1, round(width * self.factor)), joint="curve")
        for x, y in (points[0], points[-1]):
            self.circle(x, y, width / 2, value)

    def alpha(self):
        return self.mask.resize(self.size, Image.LANCZOS)


def curve(p0, p1, p2, p3, steps=24):
    """Points of a cubic Bezier curve."""
    return [tuple((1 - t) ** 3 * p0[i] + 3 * (1 - t) ** 2 * t * p1[i] + 3 * (1 - t) * t ** 2 * p2[i]
                  + t ** 3 * p3[i] for i in range(2)) for t in (k / steps for k in range(steps + 1))]


def path(start, *segments):
    """A closed outline: each segment is a point (straight line) or two control points and an end."""
    points = [start]
    for segment in segments:
        if isinstance(segment[0], tuple):
            points += curve(points[-1], *segment)[1:]
        else:
            points.append(segment)
    return points


def flat(alpha, color):
    """A single colour with the given alpha mask."""
    out = Image.new("RGBA", alpha.size, color + (0,))
    out.putalpha(alpha)
    return out


def over(base, alpha, color, opacity=1.0):
    """Paints a colour onto an RGBA image through a mask."""
    if opacity < 1:
        alpha = alpha.point(lambda a: int(a * opacity))
    base.alpha_composite(flat(alpha, color))
    return base


def noise(width, height, cell, seed):
    """Smooth value noise from 0 to 1, with features about {@code cell} pixels wide."""
    rng = np.random.default_rng(seed)
    columns, rows = width // cell + 3, height // cell + 3
    small = Image.fromarray((rng.random((rows, columns)) * 255).astype(np.uint8), "L")
    large = small.resize((columns * cell, rows * cell), Image.BICUBIC)
    return np.asarray(large, dtype=np.float64)[cell:cell + height, cell:cell + width] / 255.0


def as_alpha(array):
    return Image.fromarray((np.clip(array, 0, 1) * 255).astype(np.uint8), "L")


# --------------------------------------------------------------------------- icons

def heart(s):
    s.polygon(path((24, 14), ((27, 7), (37, 4), (43, 11)), ((48, 18), (45, 27), (39, 31)), (24, 44),
                   (9, 31), ((3, 27), (0, 18), (5, 11)), ((11, 4), (21, 7), (24, 14))))


def thermometer(s):
    s.rounded(16, 3, 30, 34, 7)
    s.circle(23, 36, 10)
    s.rounded(20, 7, 26, 34, 3, 0)
    s.circle(23, 36, 6.5, 0)
    s.rect(21.5, 18, 24.5, 34)
    s.circle(23, 36, 4.5)
    for y in (10, 17, 24):
        s.line([(34, y), (39, y)], 3)


def droplet(s):
    s.polygon(path((24, 3), ((29, 12), (38, 22), (38, 31)), ((38, 39), (32, 45), (24, 45)),
                   ((16, 45), (10, 39), (10, 31)), ((10, 22), (19, 12), (24, 3))))
    s.line(curve((16, 31), (16, 35), (18, 38), (22, 39)), 3, 0)


def stomach(s):
    """Fork and knife: the sign of hunger."""
    for x in (11, 17, 23):
        s.line([(x, 4), (x, 16)], 3)
    s.polygon(path((9.5, 15), (24.5, 15), ((24.5, 22), (21, 24), (19.5, 24)), (19.5, 43),
                   ((19.5, 45.5), (14.5, 45.5), (14.5, 43)), (14.5, 24), ((13, 24), (9.5, 22), (9.5, 15))))
    s.polygon(path((37, 3), ((31, 6), (28, 15), (29, 27)), (33, 28), (33, 43),
                   ((33, 45.5), (39, 45.5), (39, 43)), (39, 4)))

def shield(s):
    s.polygon(path((24, 3), (43, 10), ((43, 28), (36, 39), (24, 45)), ((12, 39), (5, 28), (5, 10))))
    s.rect(21, 13, 27, 33, 0)
    s.rect(14, 20, 34, 26, 0)


def armor(s):
    s.polygon([(8, 9), (17, 5), (19, 10), (29, 10), (31, 5), (40, 9), (46, 22), (37, 26), (36, 22),
               (36, 43), (12, 43), (12, 22), (11, 26), (2, 22)])
    s.ellipse(19, 2, 29, 12, 0)
    s.rect(23, 17, 25, 38, 0)


def lungs(s, spots=()):
    lobe = path((20, 13), ((11, 13), (4, 28), (4, 39)), ((4, 46), (10, 46), (15, 44)),
                ((20, 42), (22, 38), (22, 32)), (22, 17), ((22, 14), (21, 13), (20, 13)))
    s.polygon(lobe)
    s.polygon([(48 - x, y) for x, y in lobe])
    for side in (-1, 1):
        s.line([(24 + side * 2, 25), (24 + side * 9, 32)], 2.2, 0)
        s.line([(24 + side * 6, 29), (24 + side * 6, 37)], 1.8, 0)
    s.rounded(22, 2, 26, 21, 2)
    for side in (-1, 1):
        s.line([(24, 19), (24 + side * 5, 24)], 3)
    for x, y, r in spots:
        s.circle(x, y, r, 0)


def horseshoe(s):
    s.ellipse(6, 4, 42, 46)
    s.ellipse(15, 12, 33, 38, 0)
    s.rect(16, 33, 32, 48, 0)
    s.rect(6, 41, 16, 48, 0)
    s.rect(32, 41, 42, 48, 0)
    for x, y in ((10.5, 20), (11, 31), (37.5, 20), (37, 31), (18, 8.5), (30, 8.5)):
        s.circle(x, y, 1.8, 0)


def snowflake(s):
    for k in range(6):
        a = math.radians(60 * k - 90)
        s.line([(24, 24), (24 + 21 * math.cos(a), 24 + 21 * math.sin(a))], 3.4)
        for r, length in ((11, 7), (17, 4.5)):
            x, y = 24 + r * math.cos(a), 24 + r * math.sin(a)
            for turn in (-0.8, 0.8):
                s.line([(x, y), (x + length * math.cos(a + turn), y + length * math.sin(a + turn))], 2.8)


def sun(s):
    s.circle(24, 24, 10)
    for k in range(8):
        a = math.radians(45 * k)
        s.line([(24 + 15 * math.cos(a), 24 + 15 * math.sin(a)), (24 + 20 * math.cos(a), 24 + 20 * math.sin(a))], 4)


def flame(s):
    s.polygon(path((25, 2), ((31, 13), (42, 19), (41, 31)), ((40, 40), (33, 46), (24, 46)),
                   ((15, 46), (7, 40), (7, 31)), ((7, 22), (14, 19), (16, 11)),
                   ((18, 18), (20, 21), (23, 20)), ((22, 13), (23, 7), (25, 2))))
    s.polygon(path((25, 24), ((29, 29), (33, 32), (32, 37)), ((31, 42), (27, 43), (24, 43)),
                   ((20, 43), (16, 41), (16, 37)), ((16, 32), (23, 30), (25, 24))), 0)


def pill(s):
    capsule = Shape(48, 48)
    capsule.rounded(16, 3, 32, 45, 8)
    capsule.rounded(19.5, 26, 28.5, 41.5, 4.5, 0)
    capsule.rect(16, 22.5, 32, 25, 0)
    turned = capsule.mask.rotate(-45, resample=Image.BICUBIC)
    s.mask.paste(turned)


def check(s):
    s.line([(8, 26), (19, 37), (40, 12)], 7)


def chevron_up(s):
    s.line([(10, 31), (24, 17), (38, 31)], 9)


def chevron_down(s):
    s.line([(10, 17), (24, 31), (38, 17)], 9)


def sneeze(s):
    s.circle(19, 19, 14)
    s.polygon([(29, 15), (36, 24), (30, 26)])
    s.rounded(11, 27, 24, 45, 4)
    s.line([(22, 17), (28, 17)], 2.4, 0)
    s.circle(29, 30, 3, 0)
    for x, y, r in ((40, 24, 2.8), (45, 31, 2.3), (39, 35, 2.4), (44, 17, 1.8), (36, 42, 1.6)):
        s.circle(x, y, r)


def virus(s):
    s.circle(24, 24, 11.5)
    for k in range(8):
        a = math.radians(45 * k + 10)
        end = (24 + 18.5 * math.cos(a), 24 + 18.5 * math.sin(a))
        s.line([(24 + 9 * math.cos(a), 24 + 9 * math.sin(a)), end], 3)
        s.circle(end[0], end[1], 3.3)
    for x, y, r in ((20, 21, 3), (28, 27, 2.2), (28, 18, 1.5)):
        s.circle(x, y, r, 0)


def sick_lungs(s):
    lungs(s, spots=((11, 35, 2.8), (16, 40, 1.7), (9, 41, 1.3), (36, 31, 2.4), (38, 39, 1.5)))


def hand(s):
    s.rounded(13, 22, 36, 45, 9)
    for x0, y0, x1 in ((13, 9, 18.6), (19.2, 3, 24.6), (25.2, 4, 30.6), (31.2, 10, 36)):
        s.rounded(x0, y0, x1, 29, 2.7)
    s.line([(16, 36), (7, 25)], 6.5)
    for k in range(3):
        a = math.radians(60 * k + 90)
        s.line([(24.5 - 7 * math.cos(a), 34 - 7 * math.sin(a)), (24.5 + 7 * math.cos(a), 34 + 7 * math.sin(a))], 2, 0)


def heatstroke(s):
    for x in (13, 24, 35):
        s.line([(x + 2.6 * math.sin(t / 2.2), 2 + t) for t in range(0, 14)], 3.2)
    s.circle(24, 27, 9)
    s.polygon(path((9, 46), ((11, 37), (17, 35), (24, 35)), ((31, 35), (37, 37), (39, 46))))


def skull(s):
    s.ellipse(8, 4, 40, 35)
    s.rounded(15, 27, 33, 44, 4)
    s.circle(17.5, 22, 5, 0)
    s.circle(30.5, 22, 5, 0)
    s.polygon([(24, 26), (21.5, 32), (26.5, 32)], 0)
    for x in (20, 24, 28):
        s.line([(x, 38), (x, 45)], 1.8, 0)


def wound(s):
    """A gash that bleeds."""
    s.polygon(path((6, 30), ((18, 26), (30, 14), (43, 5)), ((35, 22), (22, 34), (6, 30))))
    for k in range(3):
        x, y = 15 + 9 * k, 33 - 8 * k
        s.line([(x - 3.5, y - 4.5), (x + 3.5, y + 4.5)], 2.6)
    for x, y, r in ((33, 34, 4.2), (40, 27, 2.6)):
        s.circle(x, y, r)
        s.polygon([(x - r * 0.9, y - r * 0.4), (x, y - r * 2.4), (x + r * 0.9, y - r * 0.4)])

def helmet(s):
    s.polygon(path((8, 40), (8, 22), ((8, 10), (15, 5), (24, 5)), ((33, 5), (40, 10), (40, 22)),
                   (40, 40), (31, 43), (31, 27), (27, 25), (27, 33), (21, 33), (21, 25), (17, 27), (17, 43)))
    s.line([(8, 19), (40, 19)], 2.4, 0)

def leggings(s):
    s.polygon([(11, 5), (37, 5), (37, 19), (34, 44), (27, 44), (24, 21), (21, 44), (14, 44), (11, 19)])
    s.line([(11, 11), (37, 11)], 2, 0)


def boots(s):
    for dx, dy, gap in ((11, 0, 0), (0, 8, 2.5)):
        boot = path((9 + dx, 5 + dy), (21 + dx, 5 + dy), (21 + dx, 22 + dy), ((24 + dx, 25 + dy), (35 + dx, 25 + dy), (35 + dx, 31 + dy)),
                    (35 + dx, 36 + dy), (9 + dx, 36 + dy))
        if gap:
            s.line(boot + [boot[0]], gap * 2, 0)
        s.polygon(boot)

def offhand_shield(s):
    outer = path((24, 4), (42, 10), ((42, 28), (35, 38), (24, 44)), ((13, 38), (6, 28), (6, 10)))
    s.polygon(outer)
    s.polygon([(24 + (x - 24) * 0.68, 22 + (y - 22) * 0.68) for x, y in outer], 0)
    s.circle(24, 22, 5)


# Order must match com.zimovka.client.hud.Icon.
ICONS = [heart, thermometer, droplet, stomach, shield, armor, lungs, horseshoe,
         snowflake, sun, flame, pill, check, chevron_up, chevron_down, sneeze,
         virus, sick_lungs, hand, heatstroke, skull, wound, helmet, leggings,
         boots, offhand_shield]


def icons():
    columns = 8
    rows = (len(ICONS) + columns - 1) // columns
    sheet = Image.new("L", (columns * 48, rows * 48), 0)
    for index, drawing in enumerate(ICONS):
        shape = Shape(48, 48)
        drawing(shape)
        sheet.paste(shape.alpha(), ((index % columns) * 48, (index // columns) * 48))
    save_smooth(flat(sheet, (255, 255, 255)), *HUD, "icons.png")


# --------------------------------------------------------------------------- meters and plates

def ring_and_disc():
    ring = Shape(64, 64)
    ring.circle(32, 32, 31.5)
    ring.circle(32, 32, 25.5, 0)
    save_smooth(flat(ring.alpha(), (255, 255, 255)), *HUD, "ring.png")
    disc = Shape(64, 64)
    disc.circle(32, 32, 31.5)
    save_smooth(flat(disc.alpha(), (255, 255, 255)), *HUD, "disc.png")


def tile():
    """A rounded square for afflictions, grainy like worn paint; tinted in the game."""
    shape = Shape(64, 64)
    shape.rounded(1, 1, 63, 63, 9)
    grain = 0.82 + 0.18 * noise(64, 64, 6, 5) - 0.06 * noise(64, 64, 2, 6)
    y, x = np.mgrid[0:64, 0:64]
    rim = np.clip(np.minimum(np.minimum(x, 63 - x), np.minimum(y, 63 - y)) / 9.0, 0, 1)
    value = (np.clip(grain * (0.8 + 0.2 * rim), 0, 1) * 255).astype(np.uint8)
    out = Image.merge("RGBA", [Image.fromarray(value, "L")] * 3 + [shape.alpha()])
    save_smooth(out, *HUD, "tile.png")


def smudge():
    """A soft blot of darkness that keeps white icons readable against snow."""
    size = 128
    y, x = np.mgrid[0:size, 0:size].astype(np.float64)
    r = np.hypot(x - 63.5, y - 63.5) / 64
    alpha = np.clip(1 - r ** 1.5, 0, 1) ** 1.4 * (0.9 + 0.2 * noise(size, size, 20, 9))
    alpha *= np.clip((1 - r) * 5, 0, 1)
    save_smooth(flat(as_alpha(alpha), (0, 0, 0)), *HUD, "smudge.png")

# Texture pixels per GUI pixel of the panels and slots.
K = 3


def smoky(width, height, margin, color, opacity, seed, core=False):
    """A dark, grainy panel with smoky edges, drawn margin GUI pixels around its box.

    With core the box itself stays fully opaque (to cover a vanilla background).
    """
    w, h = (width + 2 * margin) * K, (height + 2 * margin) * K
    y, x = np.mgrid[0:h, 0:w].astype(np.float64)
    x0, y0, x1, y1 = margin * K, margin * K, (margin + width) * K, (margin + height) * K
    dx = np.maximum(np.maximum(x0 - x, x - (x1 - 1)), 0)
    dy = np.maximum(np.maximum(y0 - y, y - (y1 - 1)), 0)
    outside = np.hypot(dx, dy)
    inside = np.minimum(np.minimum(x - x0, x1 - 1 - x), np.minimum(y - y0, y1 - 1 - y))
    rough = noise(w, h, 12, seed) * 0.6 + noise(w, h, 4, seed + 1) * 0.4
    if core:
        alpha = np.where(outside == 0, 1.0, np.clip(1 - outside / (margin * K) - (rough - 0.5), 0, 1) * 0.6)
    else:
        edge = np.where(outside > 0, -outside, inside)
        alpha = np.clip((edge + (rough - 0.45) * 5 * K) / (5 * K), 0, 1) ** 0.8 * opacity
    grain = (noise(w, h, 2, seed + 2) - 0.5) * 7 + (noise(w, h, 24, seed + 3) - 0.5) * 8
    data = np.zeros((h, w, 4), dtype=np.uint8)
    for channel in range(3):
        data[..., channel] = np.clip(color[channel] + grain, 0, 255).astype(np.uint8)
    data[..., 3] = (np.clip(alpha, 0, 1) * 255).astype(np.uint8)
    return Image.fromarray(data, "RGBA")

def part(image, margin, x0, y0, x1, y1, radius, color, opacity=1.0, width=None):
    """A rounded rectangle, or its outline, in GUI coordinates of a panel drawn with a margin."""
    shape = Shape(image.width, image.height, 1, 3)
    box = [(v + margin) * K for v in (x0, y0, x1, y1)]
    if width is None:
        shape.rounded(*box, radius * K)
    else:
        shape.outline(*box, radius * K, width)
    over(image, shape.alpha(), color, opacity)


def slot(image, margin, x, y):
    part(image, margin, x + 0.2, y + 0.2, x + 17.8, y + 17.8, 1.5, (34, 36, 40))
    part(image, margin, x + 0.2, y + 0.2, x + 17.8, y + 17.8, 1.5, (72, 76, 82), width=1)


INVENTORY_SLOTS = ([(97, 17), (115, 17), (97, 35), (115, 35), (153, 27), (76, 61)]
                   + [(7, 7 + 18 * i) for i in range(4)]
                   + [(7 + 18 * c, 83 + 18 * r) for r in range(3) for c in range(9)]
                   + [(7 + 18 * c, 141) for c in range(9)])


def inventory():
    """176x166 of the vanilla inventory, with smoke 6 pixels around it."""
    margin = 6
    image = smoky(176, 166, margin, (17, 18, 20), 1, 31, core=True)
    part(image, margin, 0.5, 0.5, 175.5, 165.5, 2, (60, 63, 68), width=1)
    # Where the character stands.
    part(image, margin, 26, 8, 75, 78, 2, (8, 9, 11))
    glow = Shape(image.width, image.height, 1, 2)
    glow.ellipse((34 + margin) * K, (16 + margin) * K, (67 + margin) * K, (74 + margin) * K)
    halo = glow.alpha().filter(ImageFilter.GaussianBlur(7 * K))
    over(image, halo, (52, 56, 64), 0.85)
    part(image, margin, 26, 8, 75, 78, 2, (48, 51, 56), width=1)
    for x, y in INVENTORY_SLOTS:
        slot(image, margin, x, y)
    # The arrow of crafting.
    arrow = Shape(image.width, image.height, 1, 3)
    arrow.line([((135 + margin) * K, (36 + margin) * K), ((148 + margin) * K, (36 + margin) * K)], 1.6 * K)
    arrow.line([((143.5 + margin) * K, (31.5 + margin) * K), ((148.5 + margin) * K, (36 + margin) * K),
                ((143.5 + margin) * K, (40.5 + margin) * K)], 1.6 * K)
    over(image, arrow.alpha(), (150, 148, 142))
    part(image, margin, 8, 80.4, 168, 80.9, 0, (72, 74, 80))
    save_smooth(image, *HUD, "inventory.png")


# The item and tool slots, the parts, and the player's own slots below.
DISASSEMBLY_SLOTS = ([(15, 23), (15, 49)] + [(115 + 18 * c, 17 + 18 * r) for r in range(3) for c in range(3)]
                     + [(7 + 18 * c, 83 + 18 * r) for r in range(3) for c in range(9)]
                     + [(7 + 18 * c, 141) for c in range(9)])


def disassembly():
    """176x166 of the disassembly tab, laid out like the inventory."""
    margin = 6
    image = smoky(176, 166, margin, (17, 18, 20), 1, 31, core=True)
    part(image, margin, 0.5, 0.5, 175.5, 165.5, 2, (60, 63, 68), width=1)
    # Where the numbers and the button are.
    part(image, margin, 37, 16, 112, 76, 2, (11, 12, 14))
    part(image, margin, 37, 16, 112, 76, 2, (48, 51, 56), width=1)
    for x, y in DISASSEMBLY_SLOTS:
        slot(image, margin, x, y)
    part(image, margin, 8, 80.4, 168, 80.9, 0, (72, 74, 80))
    save_smooth(image, *HUD, "disassembly.png")


# Underwear, clothing and armor for the head, chest, legs and feet, and the player's own slots below.
CLOTHING_SLOTS = ([(7 + 18 * c, 7 + 18 * r) for c in range(3) for r in range(4)]
                  + [(7 + 18 * c, 83 + 18 * r) for r in range(3) for c in range(9)]
                  + [(7 + 18 * c, 141) for c in range(9)])
# Marks above the columns, in the colors of their numbers.
LAYER_COLORS = [(200, 188, 166), (196, 140, 84), (150, 156, 166)]


def clothing():
    """176x166 of the clothing tab, laid out like the inventory."""
    margin = 6
    image = smoky(176, 166, margin, (17, 18, 20), 1, 31, core=True)
    part(image, margin, 0.5, 0.5, 175.5, 165.5, 2, (60, 63, 68), width=1)
    # Where the character stands.
    part(image, margin, 65, 7, 112, 79, 2, (8, 9, 11))
    glow = Shape(image.width, image.height, 1, 2)
    glow.ellipse((72 + margin) * K, (15 + margin) * K, (105 + margin) * K, (73 + margin) * K)
    halo = glow.alpha().filter(ImageFilter.GaussianBlur(7 * K))
    over(image, halo, (52, 56, 64), 0.85)
    part(image, margin, 65, 7, 112, 79, 2, (48, 51, 56), width=1)
    # Where the numbers are.
    part(image, margin, 115, 7, 170, 79, 2, (11, 12, 14))
    part(image, margin, 115, 7, 170, 79, 2, (48, 51, 56), width=1)
    for x, y in CLOTHING_SLOTS:
        slot(image, margin, x, y)
    for column, color in enumerate(LAYER_COLORS):
        part(image, margin, 7 + 18 * column + 3, 3, 7 + 18 * column + 15, 5, 1, color)
    part(image, margin, 8, 80.4, 168, 80.9, 0, (72, 74, 80))
    save_smooth(image, *HUD, "clothing.png")


def panel():
    """The 112x166 side panel of the inventory, with 6 pixels of ragged edge."""
    margin = 6
    image = smoky(112, 166, margin, (13, 14, 16), 0.9, 41)
    part(image, margin, 8, 19, 104, 19.6, 0, (190, 186, 176), 0.35)
    part(image, margin, 8, 18.5, 24, 20, 0, (216, 71, 74))
    save_smooth(image, *HUD, "panel.png")


def journal():
    """The 256x220 background of the health diary, with 6 pixels of ragged edge."""
    margin = 6
    image = smoky(256, 220, margin, (13, 14, 16), 0.95, 51)
    part(image, margin, 10, 29, 246, 29.6, 0, (190, 186, 176), 0.3)
    save_smooth(image, "textures", "gui", "journal.png")


def hotbar():
    margin = 6
    image = smoky(182, 22, margin, (8, 9, 10), 0.35, 61)
    for i in range(9):
        x = 1.5 + 20 * i
        part(image, margin, x, 1.5, x + 19, 20.5, 2.5, (18, 19, 21), 0.72)
        part(image, margin, x, 1.5, x + 19, 20.5, 2.5, (214, 210, 200), 0.28, width=1.2)
    save_smooth(image, *HUD, "hotbar.png")

    offhand = smoky(22, 22, margin, (8, 9, 10), 0.35, 62)
    part(offhand, margin, 1.5, 1.5, 20.5, 20.5, 2.5, (18, 19, 21), 0.72)
    part(offhand, margin, 1.5, 1.5, 20.5, 20.5, 2.5, (214, 210, 200), 0.28, width=1.2)
    save_smooth(offhand, *HUD, "offhand.png")

    selection_margin = 4
    w = (24 + 2 * selection_margin) * K
    selection = Image.new("RGBA", (w, w), (255, 255, 255, 0))
    frame_shape = Shape(w, w, 1, 4)
    box = [(v + selection_margin) * K for v in (1.5, 1.5, 22.5, 22.5)]
    frame_shape.outline(*box, 3 * K, 1.4 * K)
    glow = frame_shape.alpha().filter(ImageFilter.GaussianBlur(2 * K))
    over(selection, glow, (255, 252, 240), 0.9)
    over(selection, frame_shape.alpha(), (242, 240, 234))
    save_smooth(selection, *HUD, "hotbar_selection.png")


# --------------------------------------------------------------------------- screen effects

def vignette():
    size = 256
    y, x = np.mgrid[0:size, 0:size].astype(np.float64)
    nx = (x + 0.5) / size * 2 - 1
    ny = (y + 0.5) / size * 2 - 1
    r = np.sqrt(nx * nx + ny * ny) / math.sqrt(2)
    alpha = np.clip((r - 0.35) / 0.65, 0, 1) ** 1.4
    data = np.zeros((size, size, 4), dtype=np.uint8)
    data[..., :3] = 255
    data[..., 3] = (alpha * 255).astype(np.uint8)
    save_smooth(Image.fromarray(data, "RGBA"), *HUD, "vignette.png")


def frost_edges():
    """Ice ferns growing in from the edges of the screen."""
    size = 256
    rng = random.Random(21)
    alpha = np.zeros((size, size), dtype=np.float64)

    def dot(px, py, value):
        ix, iy = int(px), int(py)
        if 0 <= ix < size and 0 <= iy < size:
            alpha[iy, ix] = max(alpha[iy, ix], value)

    def fern(px, py, angle, length, value, depth):
        for step in range(int(length)):
            angle += rng.uniform(-0.18, 0.18)
            px += math.cos(angle)
            py += math.sin(angle)
            strength = value * (1 - step / length * 0.7)
            dot(px, py, strength)
            dot(px + 1, py, strength * 0.6)
            if depth < 2 and step % 5 == 4:
                for side in (-1, 1):
                    fern(px, py, angle + side * 1.0, length * 0.35, strength * 0.85, depth + 1)

    for _ in range(90):
        side = rng.randrange(4)
        t = rng.uniform(0, size)
        start = {0: (t, 0, math.pi / 2), 1: (t, size - 1, -math.pi / 2), 2: (0, t, 0), 3: (size - 1, t, math.pi)}[side]
        fern(start[0], start[1], start[2] + rng.uniform(-0.7, 0.7), rng.uniform(10, 46), rng.uniform(0.55, 1.0), 0)

    y, x = np.mgrid[0:size, 0:size]
    edge = np.minimum(np.minimum(x, size - 1 - x), np.minimum(y, size - 1 - y)).astype(np.float64)
    haze = np.clip(1 - edge / 34.0, 0, 1) ** 2 * 0.55
    alpha = np.clip(np.maximum(alpha, haze), 0, 1)

    data = np.zeros((size, size, 4), dtype=np.uint8)
    data[..., 0] = 215
    data[..., 1] = 236
    data[..., 2] = 255
    data[..., 3] = (alpha * 255).astype(np.uint8)
    save_smooth(Image.fromarray(data, "RGBA"), *HUD, "frost.png")


# --------------------------------------------------------------------------- items

ITEMS = {
    "bandage": [
        "................", "................", "................", ".....wwwww......",
        "...wwwwwwwww....", "..wweeeeeeewww..", "..weewwwwweew...", "..wewwrrwwwew...",
        "..wewrrrrwwew...", "..weewrrwweew...", "..wwweeeeewwwee.", "..ewwwwwwwwwwwe.",
        "...eewwwwwee.ew.", ".....eeeee....e.", "................", "................"],
    "antiseptic": [
        "................", "......LLL.......", "......MMM.......", "......zzz.......",
        ".....zzazz......", "....zaaazzz.....", "...zaazzzzzz....", "...zawwwwwwz....",
        "...zawwrrwwz....", "...zawrrrrwz....", "...zawwrrwwz....", "...zawwwwwwz....",
        "...zazzzzzzz....", "...zzzzzzzzz....", "....bbbbbbb.....", "................"],
    "herbal_tea": [
        "................", "................", "................", "................",
        "................", "...ssssssssss...", "...sznGzzGzst...", "...uUUUUUUUutss.",
        "...uUwwUUUUut.s.", "...uUwUUUUUut.s.", "...uUUUUUUUutss.", "...uUUUUUUUut...",
        "...uuUUUUUuut...", "....tttttttt....", "................", "................"],
    "fever_pills": [
        "................", "................", "..ssssssssssss..", "..sesssssssses..",
        "..srRssssrRsss..", "..srrssssrrsss..", "..ssssssssssss..", "..ssssssssssss..",
        "..srRssssrRsss..", "..srrssssrrsss..", "..ssssssssssss..", "..sesssssssses..",
        "..tttttttttttt..", "................", "................", "................"],
    "antibiotics": [
        "................", "................", ".....YYYYYY.....", ".....yyyyyy.....",
        "....ffffffff....", "...fFffffffff...", "...fFffffffff...", "...fFwwwwwwwf...",
        "...fFwrwwgwwf...", "...fFwwwwwwwf...", "...fFrrwffffff..", "...ffrrwwfwwff..",
        "...fffffffrrff..", "....ffffffff....", "................", "................"],
    "activated_charcoal": [
        "................", "................", "................", "......kkkk......",
        ".....khhkkk.....", ".....kkkkkk.....", "......kkkk......", "..kkkk....kkkk..",
        ".khhkkk..khhkkk.", ".kkkkkk..kkkkkk.", "..kkkk....kkkk..", "......kkkk......",
        ".....khhkkk.....", ".....kkkkkk.....", "......kkkk......", "................"],
    "frostbite_salve": [
        "................", "................", "................", "................",
        "....ssssssss....", "..ssUUUFUUUUss..", "..sUUUFFFUUUUs..", "..ssUUUFUUUUss..",
        "..tsssssssssst..", "..tYYYYYYYYYYt..", "..tYZYYYYYYYyt..", "..tyyyyyyyyyyt..",
        "...tsssssssst...", "....tttttttt....", "................", "................"],
}


# Underwear and clothing, worn under the armor.
CLOTHES = {
    "balaclava": [
        "................", "................", ".....tttttt.....", "....tsttttst....",
        "...tttttttttt...", "...thhhhhhhht...", "...txxxxxxxxt...", "...txkxxxxkxt...",
        "...thhhhhhhht...", "...tttttttttt...", "....tttttttt....", "....tsthhtst....",
        "...tttttttttt...", "..tttttttttttt..", "................", "................"],
    "striped_shirt": [
        "................", "................", "....www..www....", "..VVVwwwwwwVVV..",
        ".wwwwVVVVVVwwww.", ".VVVwwwwwwwwVVV.", ".www.VVVVVV.www.", ".VVV.wwwwww.VVV.",
        ".www.VVVVVV.www.", ".VVV.wwwwww.VVV.", ".eee.VVVVVV.eee.", ".....wwwwww.....",
        ".....VVVVVV.....", ".....eeeeee.....", "................", "................"],
    "long_johns": [
        "................", "................", "....EEEEEEEE....", "....WWWWWWWW....",
        "....WWWWWWWW....", "....WWWEWWWW....", "....WWWEEWWW....", "....WWW..WWW....",
        "....WWW..WWW....", "....WWW..WWW....", "....WWW..WWW....", "....WWW..WWW....",
        "....EEE..EEE....", "....WEW..WEW....", "................", "................"],
    "wool_socks": [
        "................", "................", "...rrr....rrr...", "...WWW....WWW...",
        "...rrr....rrr...", "...WWW....WWW...", "...WEW....WEW...", "...WWW....WWW...",
        "...WEW....WEW...", "...WWW....WWW...", "...WWWE...WWWE..", "...EWWWW..EWWWW.",
        "....EEEE...EEEE.", "................", "................", "................"],
    "ushanka": [
        "................", "................", ".....NNNNNN.....", "....NNJNNJNN....",
        "...NNNNNNNNNN...", "..JJJJJJJJJJJJ..", "..JNJJJrrJJJNJ..", "..JJJJJrrJJJJJ..",
        "..JJNNNNNNNNJJ..", "..JNJ......JNJ..", "..JJJ......JJJ..", "..NJN......NJN..",
        "...N........N...", "................", "................", "................"],
    "sweater": [
        "................", "................", ".....qqqqqq.....", "....qrrqqrrq....",
        "..rrrrrrrrrrrr..", ".rrrwrrwwrrwrrr.", ".rrr.wrwrwr.rrr.", ".rwr.rrrrrr.rwr.",
        ".rrr.wrwrwr.rrr.", ".rrr.rwwrww.rrr.", ".rrr.rrrrrr.rrr.", ".qqq.rrrrrr.qqq.",
        ".....rrrrrr.....", ".....qqqqqq.....", "................", "................"],
    "padded_trousers": [
        "................", "................", "....dddddddd....", "....TTTTTTTT....",
        "....dddddddd....", "....TTTdTTTT....", "....ddddTddd....", "....TTT..TTT....",
        "....ddd..ddd....", "....TTT..TTT....", "....ddd..ddd....", "....TTT..TTT....",
        "....ddd..ddd....", "....ddd..ddd....", "................", "................"],
    "felt_boots": [
        "................", "................", "...HHH....HHH...", "...III....III...",
        "...HHH....HHH...", "...III....III...", "...III....III...", "...IIH....IIH...",
        "...III....III...", "...III....III...", "..IIII...IIII...", ".IIIII..IIIII...",
        ".IIIII..IIIII...", ".kkkkk..kkkkk...", "................", "................"],
}


def silhouette(source, color=(104, 108, 116, 255)):
    """The edge of a shape, as the icon of an empty slot."""
    w, h = source.size

    def filled(x, y):
        return 0 <= x < w and 0 <= y < h and source.getpixel((x, y))[3] > 0

    out = img(w, h)
    for y in range(h):
        for x in range(w):
            if filled(x, y) and not all(filled(x + dx, y + dy) for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                out.putpixel((x, y), color)
    return out


def items():
    for name, rows in ITEMS.items():
        save(outline(art(rows)), "textures", "item", name + ".png")
    for name, rows in CLOTHES.items():
        assert len(rows) == 16 and all(len(row) == 16 for row in rows), name
        save(outline(art(rows)), "textures", "item", name + ".png")
        save(silhouette(art(rows)), "textures", "item", "empty_slot_" + name + ".png")


# --------------------------------------------------------------------------- worn clothes
#
# The garments on the body use the layout of armor textures: 64x32, one head, body, arm and leg;
# the left arm and leg mirror the right ones. Slim arms are a pixel narrower and have a sleeve of
# their own where the hat would be (the clothes have none).

HEAD = {"top": (8, 0, 8, 8), "bottom": (16, 0, 8, 8), "sides": (0, 8, 32, 8), "right": (0, 8, 8, 8),
        "front": (8, 8, 8, 8), "left": (16, 8, 8, 8), "back": (24, 8, 8, 8)}
BODY = {"top": (20, 16, 8, 4), "bottom": (28, 16, 8, 4), "sides": (16, 20, 24, 12), "front": (20, 20, 8, 12)}
ARM = {"top": (44, 16, 4, 4), "sides": (40, 20, 16, 12)}
LEG = {"bottom": (8, 16, 4, 4), "sides": (0, 20, 16, 12)}


def cloth(target, area, colors, rng, rows=None):
    """Fills an area, or the given rows of it, with a speckled weave of two or three colors."""
    x0, y0, w, h = area
    for y in range(h):
        if rows is not None and y not in rows:
            continue
        for x in range(w):
            roll = rng.random()
            color = colors[0] if roll < 0.78 or len(colors) == 1 else colors[1 + int((roll - 0.78) / 0.23 * (len(colors) - 1))]
            target.putpixel((x0 + x, y0 + y), color)


def band(target, area, row, color, step=1, phase=0):
    """A line of pixels across a row of an area, every step-th one."""
    x0, y0, w, _ = area
    for x in range(phase, w, step):
        target.putpixel((x0 + x, y0 + row), color)


def worn_balaclava(out, rng):
    knit = [P["t"], shade(P["t"], 0.85), shade(P["t"], 1.15)]
    for face in ("top", "bottom", "sides"):
        cloth(out, HEAD[face], knit, rng)
    for row in (1, 6):
        band(out, HEAD["sides"], row, shade(P["t"], 0.72), 2)
    # The slit for the eyes.
    x0, y0, _, _ = HEAD["front"]
    rect(out, x0 + 1, y0 + 3, x0 + 7, y0 + 5, (0, 0, 0, 0))
    band(out, HEAD["front"], 2, P["h"])
    band(out, HEAD["front"], 5, P["h"])


def worn_striped_shirt(out, rng):
    white = [P["w"], shade(P["w"], 0.93)]
    navy = [P["V"], shade(P["V"], 0.88)]
    for y in range(12):
        cloth(out, BODY["sides"], navy if y % 2 else white, rng, rows={y})
    for y in range(10):
        cloth(out, ARM["sides"], navy if y % 2 else white, rng, rows={y})
    cloth(out, BODY["top"], white, rng)
    cloth(out, ARM["top"], white, rng)
    cloth(out, BODY["bottom"], white, rng)


def worn_long_johns(out, rng):
    wool = [P["W"], shade(P["W"], 0.93), shade(P["W"], 1.05)]
    cloth(out, LEG["sides"], wool, rng, rows=set(range(10)))
    band(out, LEG["sides"], 8, P["E"])
    band(out, LEG["sides"], 9, P["E"], 2)
    cloth(out, BODY["sides"], wool, rng, rows={9, 10, 11})
    band(out, BODY["sides"], 9, P["E"])
    cloth(out, BODY["bottom"], wool, rng)


def worn_wool_socks(out, rng):
    wool = [P["W"], P["E"]]
    cloth(out, LEG["sides"], wool, rng, rows=set(range(7, 12)))
    band(out, LEG["sides"], 7, P["r"])
    band(out, LEG["sides"], 8, P["w"])
    band(out, LEG["sides"], 9, P["r"])
    cloth(out, LEG["bottom"], wool, rng)


def worn_ushanka(out, rng):
    fur = [P["J"], P["N"], shade(P["J"], 1.15)]
    crown = [P["N"], shade(P["N"], 0.85), P["J"]]
    cloth(out, HEAD["top"], crown, rng)
    cloth(out, HEAD["sides"], fur, rng, rows={0, 1, 2})
    # Flaps over the ears, and the back.
    for face in ("right", "left"):
        cloth(out, HEAD[face], fur, rng, rows=set(range(3, 7)))
        band(out, HEAD[face], 6, P["N"])
    cloth(out, HEAD["back"], fur, rng, rows={3, 4, 5})
    band(out, HEAD["sides"], 2, P["N"])
    x0, y0, _, _ = HEAD["front"]
    rect(out, x0 + 3, y0 + 0, x0 + 5, y0 + 2, P["r"])
    out.putpixel((x0 + 3, y0), P["Z"])


def worn_sweater(out, rng):
    red = [P["r"], shade(P["r"], 0.88), shade(P["r"], 1.1)]
    white = P["W"]
    cloth(out, BODY["sides"], red, rng)
    cloth(out, ARM["sides"], red, rng, rows=set(range(10)))
    for area in (BODY["sides"], ARM["sides"]):
        band(out, area, 2, white, 2)
        band(out, area, 3, white, 4, 1)
        band(out, area, 3, white, 4, 3)
        band(out, area, 4, white, 2, 1)
    band(out, BODY["sides"], 0, P["q"])
    band(out, BODY["sides"], 10, P["q"])
    band(out, BODY["sides"], 11, P["q"], 2)
    band(out, ARM["sides"], 9, P["q"])
    cloth(out, BODY["top"], [P["q"]], rng)
    cloth(out, ARM["top"], red, rng)
    cloth(out, BODY["bottom"], [P["q"]], rng)


def worn_padded_trousers(out, rng):
    quilt = [P["T"], shade(P["T"], 0.9), shade(P["T"], 1.08)]
    cloth(out, LEG["sides"], quilt, rng, rows=set(range(11)))
    for row in (2, 5, 8):
        band(out, LEG["sides"], row, P["d"])
    band(out, LEG["sides"], 10, P["d"])
    cloth(out, BODY["sides"], quilt, rng, rows={8, 9, 10, 11})
    band(out, BODY["sides"], 8, P["d"])
    band(out, BODY["sides"], 9, P["y"], 6, 2)
    cloth(out, BODY["bottom"], quilt, rng)


def worn_felt_boots(out, rng):
    felt = [P["I"], shade(P["I"], 0.9), shade(P["I"], 1.1)]
    cloth(out, LEG["sides"], felt, rng, rows=set(range(5, 12)))
    band(out, LEG["sides"], 5, P["H"])
    band(out, LEG["sides"], 11, P["k"])
    cloth(out, LEG["bottom"], [P["H"], P["k"]], rng)


def slim_sleeve(out):
    """The sleeve again for slim arms: the same cloth, a column less on the front and the back."""
    out.paste(out.crop((44, 16, 47, 20)), (36, 0))
    for source, target, width in ((40, 32, 4), (44, 36, 3), (48, 39, 4), (52, 43, 3)):
        out.paste(out.crop((source, 20, source + width, 32)), (target, 4))


def clothes():
    for index, (name, paint) in enumerate((
            ("balaclava", worn_balaclava), ("striped_shirt", worn_striped_shirt), ("long_johns", worn_long_johns),
            ("wool_socks", worn_wool_socks), ("ushanka", worn_ushanka), ("sweater", worn_sweater),
            ("padded_trousers", worn_padded_trousers), ("felt_boots", worn_felt_boots))):
        out = img(64, 32)
        paint(out, random.Random(80 + index))
        slim_sleeve(out)
        save(out, "textures", "models", "clothing", name + ".png")


# --------------------------------------------------------------------------- logo

def logo():
    rng = random.Random(4)
    out = img(64, 64)
    leather(out, 0, 0, 64, 64, rng)
    frame(out, 0, 0, 64, 64, P["O"])
    for k in range(3, 61, 4):
        rect(out, k, 3, k + 2, 4, P["S"])
        rect(out, k, 60, k + 2, 61, P["S"])
        rect(out, 3, k, 4, k + 2, P["S"])
        rect(out, 60, k, 61, k + 2, P["S"])
    canvas(out, 8, 8, 56, 56, rng, "c")
    frame(out, 7, 7, 57, 57, P["O"])
    flake = art([
        "......F......", "....F.F.F....", ".F...FFF...F.", "..F...F...F..", ".FFF..F..FFF.",
        "....FfFfF....", "FFFFFFfFFFFFF", "....FfFfF....", ".FFF..F..FFF.", "..F...F...F..",
        ".F...FFF...F.", "....F.F.F....", "......F......"]).resize((39, 39), Image.NEAREST)
    out.alpha_composite(flake, (13, 13))
    snow_cap(out, 2, 62, 0, rng)
    out.resize((256, 256), Image.NEAREST).save(os.path.join(ROOT, "zimovka.png"), optimize=True)


# --------------------------------------------------------------------------- sound

def bandpass(signal, rate, freq, q):
    """A plain biquad band-pass, enough to give noise a throat-like resonance."""
    w0 = 2 * math.pi * freq / rate
    alpha = math.sin(w0) / (2 * q)
    b0, b2 = alpha, -alpha
    a0, a1, a2 = 1 + alpha, -2 * math.cos(w0), 1 - alpha
    out = np.zeros_like(signal)
    x1 = x2 = y1 = y2 = 0.0
    for i, x in enumerate(signal):
        y = (b0 * x + b2 * x2 - a1 * y1 - a2 * y2) / a0
        x2, x1 = x1, x
        y2, y1 = y1, y
        out[i] = y
    return out


def one_cough(rate, seconds, pitch, seed):
    """An explosive noise burst followed by a short voiced tail."""
    rng = np.random.default_rng(seed)
    n = int(rate * seconds)
    t = np.arange(n) / rate
    noise = rng.uniform(-1, 1, n)
    burst = np.minimum(t / 0.006, 1.0) * np.exp(-t / 0.055)
    f0 = pitch * (1.0 - 0.35 * t / seconds)
    phase = np.cumsum(f0) / rate
    voice = 2 * (phase % 1.0) - 1
    voice *= np.clip((t - 0.03) / 0.02, 0, 1) * np.exp(-np.maximum(t - 0.05, 0) / 0.075)
    source = noise * burst + voice * 0.55 + noise * 0.25 * np.exp(-t / 0.12)
    shaped = (bandpass(source, rate, 520, 2.2) * 1.0
              + bandpass(source, rate, 1350, 2.8) * 0.75
              + bandpass(source, rate, 2700, 3.0) * 0.45
              + source * 0.06)
    fade = np.minimum((seconds - t) / 0.03, 1.0)
    return shaped * np.clip(fade, 0, 1)


def cough():
    rate = 44100
    gap = np.zeros(int(rate * 0.05))
    parts = [one_cough(rate, 0.24, 210, 1), gap, one_cough(rate, 0.28, 180, 2) * 0.82]
    sound = np.concatenate(parts)
    sound = sound / np.max(np.abs(sound)) * 0.85
    folder = os.path.join(ASSETS, "sounds")
    os.makedirs(folder, exist_ok=True)
    soundfile.write(os.path.join(folder, "cough.ogg"), sound, rate, format="OGG", subtype="VORBIS")


def main():
    icons()
    ring_and_disc()
    tile()
    smudge()
    hotbar()
    inventory()
    disassembly()
    clothing()
    panel()
    journal()
    vignette()
    frost_edges()
    items()
    clothes()
    logo()
    cough()
    print("assets written to", os.path.normpath(ASSETS))


if __name__ == "__main__":
    main()
