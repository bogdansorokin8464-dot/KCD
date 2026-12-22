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
from PIL import Image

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


def stitches(target, x0, x1, y, step=4, length=2, color=P["S"]):
    for x in range(x0, x1, step):
        rect(target, x, y, min(x + length, x1), y + 1, color)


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


# --------------------------------------------------------------------------- hotbar

def pocket(target, x, y, size, rng):
    """A sewn canvas pocket, the inside of one inventory slot."""
    canvas(target, x, y, x + size, y + size, rng, "c")
    rect(target, x, y, x + size, y + 1, P["K"])
    rect(target, x, y, x + 1, y + size, P["K"])
    rect(target, x + 1, y + size - 1, x + size, y + size, P["v"])
    rect(target, x + size - 1, y + 1, x + size, y + size, P["v"])


def hotbar():
    rng = random.Random(11)
    bar = img(182, 22)
    leather(bar, 0, 0, 182, 22, rng)
    frame(bar, 0, 0, 182, 22, P["O"])
    rect(bar, 1, 1, 181, 2, P["L"])
    rect(bar, 1, 20, 181, 21, P["K"])
    for slot in range(9):
        pocket(bar, 2 + slot * 20, 2, 18, rng)
    for slot in range(1, 9):
        for y in (4, 8, 12, 16):
            rect(bar, slot * 20 + 1, y, slot * 20 + 2, y + 2, P["S"])
    for x in (0, 181):
        for y in (0, 21):
            bar.putpixel((x, y), (0, 0, 0, 0))
    snow_cap(bar, 2, 180, 0, rng)
    save(bar, "textures", "gui", "hud", "hotbar.png")


def hotbar_selection():
    buckle = img(24, 23)
    frame(buckle, 0, 0, 24, 23, P["O"])
    frame(buckle, 1, 1, 23, 22, P["Z"])
    frame(buckle, 2, 2, 22, 21, P["Y"])
    frame(buckle, 3, 3, 21, 20, P["O"])
    rect(buckle, 1, 21, 23, 22, P["y"])
    rect(buckle, 22, 2, 23, 22, P["y"])
    # Buckle corners.
    for cx, cy in ((0, 0), (19, 0), (0, 18), (19, 18)):
        frame(buckle, cx, cy, cx + 5, cy + 5, P["O"])
        rect(buckle, cx + 1, cy + 1, cx + 4, cy + 4, P["Y"])
        buckle.putpixel((cx + 1, cy + 1), P["F"])
        buckle.putpixel((cx + 3, cy + 3), P["y"])
    save(buckle, "textures", "gui", "hud", "hotbar_selection.png")


def hotbar_offhand():
    rng = random.Random(12)
    bag = img(29, 23)
    leather(bag, 0, 0, 22, 23, rng)
    frame(bag, 0, 0, 22, 23, P["O"])
    rect(bag, 1, 1, 21, 2, P["L"])
    pocket(bag, 2, 3, 18, rng)
    stitches(bag, 2, 20, 21, 3, 1)
    for x, y in ((0, 0), (21, 0), (0, 22), (21, 22)):
        bag.putpixel((x, y), (0, 0, 0, 0))
    snow_cap(bag, 2, 20, 0, rng)
    # A short strap that ties the pouch to the hotbar.
    rect(bag, 22, 10, 29, 15, P["D"])
    rect(bag, 22, 9, 29, 10, P["O"])
    rect(bag, 22, 15, 29, 16, P["O"])
    stitches(bag, 23, 29, 12, 2, 1)
    save(bag, "textures", "gui", "hud", "offhand_left.png")
    save(bag.transpose(Image.FLIP_LEFT_RIGHT), "textures", "gui", "hud", "offhand_right.png")


# --------------------------------------------------------------------------- status bars

def bar_frame():
    """A 72x9 stitched strap with brass end caps; the inside (x 3..69, y 1..8) stays open."""
    strap = img(72, 9)
    frame(strap, 0, 0, 72, 9, P["O"])
    for x0 in (1, 69):
        rect(strap, x0, 1, x0 + 2, 8, P["Y"])
        rect(strap, x0, 1, x0 + 2, 2, P["Z"])
        rect(strap, x0, 7, x0 + 2, 8, P["y"])
    for x, y in ((0, 0), (71, 0), (0, 8), (71, 8)):
        strap.putpixel((x, y), (0, 0, 0, 0))
    save(strap, "textures", "gui", "hud", "bar_frame.png")

    rng = random.Random(5)
    ice = img(72, 9)
    snow_cap(ice, 2, 70, 0, rng)
    for x in range(3, 69):
        if rng.random() < 0.20:
            ice.putpixel((x, 1), (228, 242, 252, 190))
        if rng.random() < 0.10:
            ice.putpixel((x, rng.randint(2, 6)), (228, 242, 252, 130))
        if rng.random() < 0.15:
            ice.putpixel((x, 7), (170, 204, 228, 170))
    save(ice, "textures", "gui", "hud", "bar_frost.png")


ICONS = [
    # 0 heart
    [".........", ".rr...rr.", "rRRr.rrrr", "rRrrrrrrr", "rrrrrrrrr", ".rrrrrrq.", "..rrrrq..", "...rrq...", "....q...."],
    # 1 frozen heart
    [".........", ".uu...uu.", "uFUu.uFuu", "uUuuFuuuu", "uuuFFFuuu", ".uuuFuuB.", "..uFuuB..", "...uuB...", "....B...."],
    # 2 poisoned heart
    [".........", ".gg...gg.", "gGGg.gggg", "gGgggnggg", "ggngggggg", ".ggggggn.", "..ggngn..", "...ggn...", "....n...."],
    # 3 withered heart
    [".........", ".kk...kk.", "khhk.kkkk", "khkkkkkkk", "kkkkhkkkk", ".kkkkkkk.", "..kkkkk..", "...kkk...", "....k...."],
    # 4 food: drumstick
    [".........", "....aaaa.", "...aAAaaa", "...aAaaaa", "...aaaaab", "..waaabb.", ".ww.bbb..", "www......", ".w......."],
    # 5 food while hungry (effect)
    [".........", "....nnnn.", "...nGGnnn", "...nGnnnn", "...nnnnnk", "..ennnkk.", ".ee.kkk..", "eee......", ".e......."],
    # 6 armour: shield
    [".........", ".sssssss.", ".swwssst.", ".swssstt.", ".sssssst.", "..sssst..", "...sst...", "....t....", "........."],
    # 7 air bubble
    [".........", "..uuuu...", ".uwwUUu..", "uwUUUUUu.", "uwUUUUUu.", "uUUUUUUu.", ".uUUUUu..", "..uuuu...", "........."],
    # 8 immunity: shield with a cross
    [".........", ".ggggggg.", ".gggwggg.", ".gggwggg.", ".gwwwwwg.", "..ggwgg..", "...gwg...", "....g....", "........."],
    # 9 thermometer
    ["...ww....", "...wr....", "...wr....", "...wr....", "...wr....", "..wrrw...", "..wrRr...", "..wrrr...", "...ww...."],
    # 10 snowflake
    [".........", "..F.F.F..", "...FFF...", ".F.FfF.F.", ".FFfFfFF.", ".F.FfF.F.", "...FFF...", "..F.F.F..", "........."],
    # 11 sun
    ["....o....", ".o.....o.", "...QQQ...", "..QQQQQ..", "o.QQQQQ.o", "..QQQQQ..", "...QQQ...", ".o.....o.", "....o...."],
    # 12 comfort: campfire
    ["....r....", "...rr....", "...ror...", "..roor...", "..roQor..", "..rooor..", "...rrr...", ".MM...MM.", "...MMM..."],
    # 13 pill: medicine is working
    [".........", ".....www.", "....wwwwe", "....wwwee", "...rwwee.", "..rRrre..", ".rRrrr...", ".rrrr....", "..rr....."],
    # 14 mount heart
    [".........", ".aa...aa.", "aAAa.aaaa", "aAaaaaaaa", "aaaaaaaaa", ".aaaaaab.", "..aaaab..", "...aab...", "....b...."],
    # 15 warning
    ["....Q....", "...QQQ...", "...QOQ...", "..QQOQQ..", "..QQOQQ..", ".QQQQQQQ.", ".QQQOQQQ.", "QQQQQQQQQ", "........."],
]


def icons():
    sheet = img(16 * 9, 9)
    for index, rows in enumerate(ICONS):
        sheet.paste(outline(art(rows)), (index * 9, 0))
    save(sheet, "textures", "gui", "hud", "icons.png")


# --------------------------------------------------------------------------- diseases

DISEASE_ICONS = {
    # Order must match the Disease enum.
    "cold": [
        "................", ".....XXXXXX.....", "...XXxxxxxxXX...", "..XxxxxxxxxxxX..",
        "..XxOOxxxxOOxX..", "..XxxxxxxxxxxX..", "..XxxxxRRxxxxX..", "..XxxxRrrRxxxX..",
        "..XxxxxrrxwwwX..", "..XxxxxxxwwwwwX.", "..XXxxxxwwwwwe..", "...XXxxxwwwwe...",
        "....XXXxxeee.u..", "......XXXXX.uUu.", ".............u..", "................"],
    "flu": [
        "................", "..........ww....", ".........wwww...", "........wwrww...",
        ".......wwrrww...", "......wwrrww....", ".....wwrrww.....", "....wwrrww..o...",
        "...wwrrww...o...", "..wrrrww.......o", "..rrRrw.....oo..", "..rRrrr.........",
        "..rrrr....o.....", "...rr......o....", "................", "................"],
    "pneumonia": [
        "................", ".......ee.......", ".......ee.......", ".......ee.......",
        "....p..ee..p....", "...ppp.ee.ppp...", "..pPPppeeppPPp..", "..pPpppeepppPp..",
        ".pPpppp..ppppPp.", ".pppppp..pppppp.", ".ppkpppppppkppp.", ".pppppp..pppppp.",
        ".ppppp....ppppp.", "..ppp......ppp..", "................", "................"],
    "frostbite": [
        "................", "....ii.ii.......", "....ij.ij.ii....", ".ii.ij.ij.ij....",
        ".ij.ij.ij.ij....", ".ij.ij.ij.ij...", ".iiiiiiiiiij..F.", "..iiiiiiiiij.FfF",
        "..iiFiiiiiij..F.", "ii.iFFFiiiij....", "iiiiiFiiiiij....", ".iiiiiiiiiij....",
        "..iiiiiiiij.....", "...jjjjjjj......", "...jjjjjjj......", "................"],
    "heatstroke": [
        "................", ".......o........", "..o....o....o...", "...o.......o....",
        ".....QQQQQ......", "....QQQQQQQ.....", "...QQQQQQQQQ....", ".oo.QrrQrrQQ.oo.",
        "...QQQQQQQQQ....", "...QQQrrrQQQ....", "....QrQQQrQ.....", ".....QQQQQ......",
        "...o.......o....", "..o....o....o...", ".......o........", "................"],
    "poisoning": [
        "................", "................", ".....gggg.......", "...gggGGgggg....",
        "..gGGGGGGGGgg...", "..gGgOOgggOOg...", ".ggggOOgggOOgg..", ".gggggggOggggg..",
        ".ggggggOOOgggg..", "..ggggggggggg...", "...ggOgOgOgg....", "....gOgOgOg.....",
        "....ggggggg..G..", "..G.........GGG.", ".GGG.........G..", "..G............."],
    "infection": [
        "................", "................", "..........nn....", "......n..nGGn...",
        ".....nGn.nGGn...", "......n...nn....", "..xxxxxxxxxxx...", ".xxxqxxxxxxxxx..",
        ".xxxqqxxxqxxxx..", ".xxxxqrxqqxxxx..", ".xxxxxrrqxxxxx..", ".xxxxqqrxxxxxx..",
        ".XxxqqxxqqxxxX..", "..XXXXXXXXXXX...", "................", "................"],
}


def disease_icons():
    sheet = img(16 * len(DISEASE_ICONS), 16)
    for index, rows in enumerate(DISEASE_ICONS.values()):
        sheet.paste(outline(art(rows)), (index * 16, 0))
    save(sheet, "textures", "gui", "hud", "disease_icons.png")


def patch():
    """A 22x22 sewn leather patch that sits behind a disease icon."""
    rng = random.Random(3)
    cloth = img(22, 22)
    leather(cloth, 0, 0, 22, 22, rng)
    frame(cloth, 0, 0, 22, 22, P["O"])
    for k in range(2, 20, 3):
        for x, y in ((k, 1), (k, 20), (1, k), (20, k)):
            cloth.putpixel((x, y), P["S"])
    rect(cloth, 3, 3, 19, 19, P["D"])
    speckle(cloth, 3, 3, 19, 19, P["K"], 0.2, rng)
    for x, y in ((0, 0), (21, 0), (0, 21), (21, 21)):
        cloth.putpixel((x, y), (0, 0, 0, 0))
    save(cloth, "textures", "gui", "hud", "patch.png")


def thermometer():
    """A 9x22 glass thermometer. The tube inside is x 3..6, y 2..15; the bulb is x 2..7, y 16..20."""
    glass = img(9, 22)
    rect(glass, 2, 1, 7, 15, (228, 242, 252, 255))
    rect(glass, 1, 15, 8, 21, (228, 242, 252, 255))
    glass = outline(glass)
    rect(glass, 3, 2, 6, 16, (24, 20, 18, 255))
    rect(glass, 2, 16, 7, 20, (24, 20, 18, 255))
    for y in (4, 7, 10, 13):
        glass.putpixel((6, y), P["f"])
    save(glass, "textures", "gui", "hud", "thermometer.png")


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
    save(Image.fromarray(data, "RGBA"), "textures", "gui", "hud", "vignette.png")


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
    save(Image.fromarray(data, "RGBA"), "textures", "gui", "hud", "frost.png")


# --------------------------------------------------------------------------- health journal

def journal():
    """The 256x220 background of the health diary: a leather notebook with a canvas-backed page."""
    rng = random.Random(8)
    book = img(256, 220)
    leather(book, 0, 0, 256, 220, rng)
    frame(book, 0, 0, 256, 220, P["O"])
    frame(book, 1, 1, 255, 219, P["L"])
    frame(book, 2, 2, 254, 218, P["D"])
    stitches(book, 8, 248, 4, 5, 3)
    stitches(book, 8, 248, 215, 5, 3)
    for y in range(8, 212, 5):
        rect(book, 4, y, 5, y + 3, P["S"])
        rect(book, 251, y, 252, y + 3, P["S"])
    # The page.
    rect(book, 8, 8, 248, 212, P["O"])
    canvas(book, 9, 9, 247, 211, rng, "c")
    rect(book, 9, 9, 247, 10, P["K"])
    # Brass corners.
    for cx, cy in ((0, 0), (244, 0), (0, 208), (244, 208)):
        frame(book, cx, cy, cx + 12, cy + 12, P["O"])
        rect(book, cx + 1, cy + 1, cx + 11, cy + 11, P["Y"])
        rect(book, cx + 1, cy + 1, cx + 11, cy + 2, P["Z"])
        rect(book, cx + 1, cy + 10, cx + 11, cy + 11, P["y"])
        rect(book, cx + 5, cy + 5, cx + 7, cy + 7, P["y"])
        book.putpixel((cx + 5, cy + 5), P["Z"])
    snow_cap(book, 13, 243, 0, rng)
    for x, y in ((0, 0), (255, 0), (0, 219), (255, 219)):
        book.putpixel((x, y), (0, 0, 0, 0))
    out = img(256, 256)
    out.paste(book, (0, 0))
    save(out, "textures", "gui", "journal.png")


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


def items():
    for name, rows in ITEMS.items():
        picture = outline(art(rows))
        if name == "herbal_tea":
            for x, y in ((5, 1), (6, 2), (5, 3), (9, 1), (10, 2), (9, 3)):
                picture.putpixel((x, y), (235, 240, 245, 200))
        save(picture, "textures", "item", name + ".png")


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
    hotbar()
    hotbar_selection()
    hotbar_offhand()
    bar_frame()
    icons()
    disease_icons()
    patch()
    thermometer()
    vignette()
    frost_edges()
    journal()
    items()
    logo()
    cough()
    print("assets written to", os.path.normpath(ASSETS))


if __name__ == "__main__":
    main()
