#!/usr/bin/env python3
"""Draws every texture and synthesises the cough sound of Zimovka.

All art is generated here, so nothing is taken from other mods or games.
Run from the mod folder:  python3 tools/gen_assets.py
Needs pillow, numpy and soundfile.
"""
import json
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
    "W": (222, 212, 190, 255),   # wool
    "E": (180, 168, 144, 255),   # wool shade
    "V": (44, 66, 112, 255),     # navy
    "I": (138, 134, 126, 255),   # felt
    "H": (100, 96, 90, 255),     # felt dark
    "J": (158, 112, 70, 255),    # fur
    "N": (110, 76, 46, 255),     # fur dark
    "T": (98, 104, 76, 255),     # quilting
    "d": (66, 72, 52, 255),      # quilting seam
    "1": (30, 44, 82, 255),      # snow pants navy dark
    "2": (74, 98, 148, 255),     # snow pants navy light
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


# --------------------------------------------------------------------------- icons
#
# Pixel art in the style of items and status effects. The sheet holds the large icons of conditions
# (16x16, eight a row), the small ones of the screens (9x9) and the trend arrows (7x5); the positions
# are those of com.zimovka.client.hud.Icon.

LARGE_ICONS = {
    "sneeze": [
        "................",
        "....OOOOO.......",
        "...OzzzzzOO.....",
        "..OzzzzzzzzO....",
        "..OzzxxxxxxxO...",
        "..OzxxxxkxxxO...",
        "..OzxxxxxxxxRO..",
        "..OzxxxxxxxRRO.u",
        "...OXxxxxxXOO.u.",
        "....OXxxkkO..u.u",
        "....OXxxkO....u.",
        "...OOXxxOO...u..",
        "..OVVVVVVVOO....",
        ".OVVVVVVVVVVO...",
        ".OOOOOOOOOOOO...",
        "................"],
    "virus": [
        "................",
        ".......OO.......",
        "...OO..OGO.OO...",
        "..OGGO.OgOOGGO..",
        "...OOgOOgOgOO...",
        ".....OgGGggO....",
        ".OOOOgGwwggnOOO.",
        "OGGgOgGwgggnOggO",
        ".OOOOggggggnOOO.",
        ".....OggkgnnO...",
        "...OOnOgnnOnOO..",
        "..OGGO.OnO.OGgO.",
        "...OO..OgO..OO..",
        ".......OO.......",
        "................",
        "................"],
    "sick_lungs": [
        "................",
        ".......OO.......",
        "......OeeO......",
        "......OesO......",
        "...OOOOesOOOO...",
        "..OPPpOesOPppO..",
        ".OPPpppOOPpppqO.",
        ".OPpkppOOppppqO.",
        "OPppppqOOpkkpqO.",
        "OPppkpqOOppkpqO.",
        "OPppppqOOppppqO.",
        "OpkpppqOOpkppqO.",
        "OqpppqqOOqqppqO.",
        ".OqqqOO..OOqqO..",
        "..OOO......OO...",
        "................"],
    "frostbite": [
        "................",
        "......OO........",
        "...OOOiFOOO.....",
        "..OFiOiiOiFO....",
        "..OiiOiiOiiOOO..",
        "..OiiOiiOiiOiFO.",
        "..OiiOiiOiiOiiO.",
        "OOOiiiiiiiiOiiO.",
        "OFiOiiiiiiiiiiO.",
        "OiiOiiiwiiiijjO.",
        ".OiiiiwwwiiijjO.",
        "..OiiiiwiiijjO..",
        "...OiiiiiijjjO..",
        "....OjjjjjjjO...",
        "....OOOOOOOOO...",
        "................"],
    "heatstroke": [
        "................",
        ".a...a....a...a.",
        "..a..OOOOOO..a..",
        "....OrrrrrrO....",
        "...OrRRrrrrrO...",
        "a.OrRrrrrrrrrO.a",
        "..OrOrOrrOrOrO..",
        "..OrrOrrrrOrrO..",
        "..OrOrOrrOrOrO..",
        "a.OrrrrrrrrrrOu.",
        "..OqrrkkkkrrqOuU",
        "...OqrkrrkrqO.u.",
        "..a.OqqrrqqO....",
        ".a...OOOOOO..a..",
        "....a..a...a....",
        "................"],
    "skull": [
        "................",
        ".....OOOOOO.....",
        "...OOwwwwwwOO...",
        "..OwwwwwwwwwwO..",
        "..OwwwwwwwwweO..",
        ".OwwwwwwwwwwweO.",
        ".OwOOOwwwwOOOeO.",
        ".OwOkOOwwOOkOeO.",
        ".OwwOOwwwwOOeeO.",
        ".OewwwwOOwwweeO.",
        "..OeewwOOwweeO..",
        "...OOwwwwwwOO...",
        "....OwOwOwOeO...",
        "....OeOeOeOsO...",
        ".....OOOOOOO....",
        "................"],
    "wound": [
        "................",
        "..........OOO...",
        ".........OxxxO..",
        "........OxxrxxO.",
        ".......OxxrqxxO.",
        "......OxxrqxxO..",
        ".....OxxrqxxO...",
        "....OxxrqxxO....",
        "...OxxrqxxO..O..",
        "..OxxrqxxO..OrO.",
        ".OxxrrxxO...OrO.",
        ".OxxxxxO...OrRrO",
        "..OOOOO....OrrrO",
        "............OOO.",
        "................",
        "................"],
    "flame": [
        "................",
        ".......O........",
        "......OoO.......",
        "......OooO......",
        ".....OooooO.....",
        "....OooQooO..O..",
        "..O.OoQQQooOOoO.",
        ".OoOOoQQQQoooO..",
        ".OooooQQZQQooO..",
        "OooooQQZZZQQooO.",
        "OooQQQZZZZZQooO.",
        "OooQQZZwwZZQoqO.",
        ".OoQQZwwwwZQqO..",
        "..OqQQZwwZQqO...",
        "...OOOOOOOOO....",
        "................"],
    "snowflake": [
        "................",
        ".......OO.......",
        "....O.OFFO.O....",
        "...OFOOffOOFO...",
        "..O.OfOffOfO.O..",
        ".OFOOfOffOfOOFO.",
        "..OffOffffOffO..",
        "...OOOfwwfOOO...",
        "...OOOfwwfOOO...",
        "..OffOffffOffO..",
        ".OFOOfOffOfOOFO.",
        "..O.OfOffOfO.O..",
        "...OFOOffOOFO...",
        "....O.OFFO.O....",
        ".......OO.......",
        "................"],
    "droplet": [
        "................",
        ".......O........",
        "......OUO.......",
        "......OUO.......",
        ".....OUuuO......",
        "....OUuuuuO.....",
        "....OUuuuuuO....",
        "...OUwuuuuuuO...",
        "...OUwuuuuuuO...",
        "..OUwuuuuuuuBO..",
        "..OUuuuuuuuuBO..",
        "..OuuuuuuuuBBO..",
        "...OuuuuuuBBO...",
        "....OOuuBBOO....",
        "......OOOO......",
        "................"],
    "sun": [
        "................",
        ".......aa.......",
        "..a....aa....a..",
        "...a........a...",
        ".....OOOOOO.....",
        "....OQQQQQQO....",
        "...OQZZQQQQQO...",
        "aa.OQZQQQQQQO.aa",
        "aa.OQQQQQQQaO.aa",
        "...OQQQQQQaaO...",
        "....OQQQQaaO....",
        ".....OOOOOO.....",
        "...a........a...",
        "..a....aa....a..",
        ".......aa.......",
        "................"],
}

SMALL_ICONS = {
    "thermometer": [
        "...OOO...", "...OwO...", "...OwO...", "...OrO...", "...OrO...", "..OrrrO..",
        ".OrRrrqO.", "..OrrqO..", "...OOO..."],
    "droplet": [
        "....O....", "...OUO...", "...OuO...", "..OUuuO..", ".OUwuuuO.", ".OUuuuuO.",
        ".OuuuuBO.", "..OuuBO..", "...OOO..."],
    "shield": [
        ".OOOOOOO.", "OwwwgwwwO", "OwwgGgwsO", "OwgGGGgsO", "OwwgGgwsO", ".OwwgwsO.",
        "..OwwsO..", "...OsO...", "....O...."],
    "snowflake": [
        "....O....", ".O.OFO.O.", "OFOOfOOFO", ".OfFfFfO.", "OOOfFfOOO", ".OfFfFfO.",
        "OFOOfOOFO", ".O.OFO.O.", "....O...."],
    "sun": [
        "....a....", ".a.OOO.a.", "..OQQQO..", ".OQZZQQO.", "aOQZQQQOa", ".OQQQQaO.",
        "..OQQaO..", ".a.OOO.a.", "....a...."],
    "flame": [
        "....O....", "...OoO...", "...OooO..", "..OoQoO..", ".OoQQooO.", ".OoQZQQoO",
        ".OoQZZQoO", "..OoQQoO.", "...OOOO.."],
    "pill": [
        ".....OOO.", "....OwwwO", "...OwwweO", "..OwwweO.", ".OROweO..", "OrRrOO...",
        "OrrrqO...", "OrrqO....", ".OOO....."],
    "check": [
        ".......OO", "......OGO", ".....OGgO", "OO...OgO.", "OGO.OGgO.", "OgGOGgO..",
        ".OgGgO...", "..OgO....", "...O....."],
    "bandage": [
        ".........", ".OOOOOOO.", "OwwwrwwwO", "OwwrrrwwO", "OwwwrwwwO", "OeeeeeeeO",
        ".OOOOOOO.", ".........", "........."],
    "frostbite": [
        "..O.O....", ".OiOiOO..", ".OiOiOiO.", ".OiOiOiO.", "OOiiiiiO.", "OiOiFiiO.",
        ".OiiijjO.", "..OijjO..", "...OOOO.."],
    "cross": [
        ".OO...OO.", "OrrO.OrrO", "OrrrOrrrO", ".OrrrrrO.", "..OrrrO..",
        ".OrrrrrO.", "OrrrOrrrO", "OrrO.OrrO", ".OO...OO."],
}

ARROW_ICONS = {
    "up": ["...O...", "..OrO..", ".OrRrO.", "OrrrrqO", "OOOOOOO"],
    "down": ["OOOOOOO", "OGGGGgO", ".OGggO.", "..OgO..", "...O..."],
}

LARGE_ORDER = ["sneeze", "virus", "sick_lungs", "frostbite", "heatstroke", "skull", "wound", "flame", "snowflake",
               "droplet", "sun"]
SMALL_ORDER = ["thermometer", "droplet", "shield", "snowflake", "sun", "flame", "pill", "check", "cross", "bandage",
               "frostbite"]
ARROW_ORDER = ["up", "down"]


def icons():
    sheet = img(128, 64)
    for names, rows, width, height, columns, top in (
            (LARGE_ORDER, LARGE_ICONS, 16, 16, 8, 0),
            (SMALL_ORDER, SMALL_ICONS, 9, 9, 14, 32),
            (ARROW_ORDER, ARROW_ICONS, 7, 5, 18, 48)):
        for index, name in enumerate(names):
            picture = rows[name]
            assert len(picture) == height and all(len(row) == width for row in picture), name
            sheet.paste(art(picture), ((index % columns) * width, top + (index // columns) * height))
    save(sheet, "textures", "gui", "icons.png")


HUD = ("textures", "gui", "hud")


def save_smooth(image, *parts):
    """Saves a texture that Minecraft should filter smoothly instead of as pixel art."""
    save(image, *parts)
    with open(os.path.join(ASSETS, *parts) + ".mcmeta", "w", encoding="utf-8") as meta:
        meta.write('{"texture": {"blur": true, "clamp": true}}\n')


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
    "cooling_gel": [
        "................", "................", "................", ".....ssssss.....",
        "....sUUUUUUss...", "...sUufFfUUUs...", "..siUfFffFUUis..", "..siUfFffFUUis..",
        "..siUfFffUUUis..", "..siuFffUUUis...", "...suUUUUUs.....", "....ssssssss....",
        "...tssFFFFFFt...", "..ttZZZZZZZZtt..", "...tttttttttt...", "................"],
    "cough_drops": [
        "................", "................", "................", "......LLL.......",
        "......MMM.......", "......zzz.......", ".....zzazz......", "....zaaazzz.....",
        "....zaazzzzz....", "....zaawwwwwz...", "....zawwrrwwz...", "....zwwrrrrwz...",
        "....zwwrrwwz....", "....zaaaaaz.....", "....zzzzzzzz....", "................"],
    "vitamins": [
        "................", "................", "....YYYYYYYY....", "....yyyyyyyy....",
        "....yyyyyyyy....", "...ffFFffFFFFf..", "...fFffFFxxxxf..", "...fFxxFFFFFff..",
        "...fFxxxxxxFFF..", "...fFFxxxxxxxF..", "...ffFFFFFFff...", "...ffffffffff...", 
        "....ffffffffff..", "................", "................", "................"],
    "painkillers": [
        "................", "................", ".....wwwww......", "....wwwwwww.....",
        "....wwrrwww.....", "....wrrrrww.....", "...wwrwrrww.....", "...wwwrrrrw.....",
        "...wwrrwrrw.....", "...wrrrrwww.....", "....wwwwww......", "....eqqqqeq.....",
        "....eqqqqeq.....", ".....qqqqq......", "................", "................"],
    "honey_tea": [
        "................", "................", "................", "................",
        "................", "....ssssssssss..", "....sznQzzQzst..", "....sQQQQQQQts..",
        "....sQQQQQQQts..", "....sQQWWQQQts..", "....sQQQQQQtss..", "....sQQQQQQts...",
        "....uuUUUUUUu...", ".....tttttttt...", "................", "................"],
    "plantain_compress": [
        "................", "...nnnnnnnnn....", "..nGGGnnGGGn....", ".nGGnnnGGnGn....",
        ".GnnnGGGnnnG....", ".GnnnGGnnnGG....", ".GnnGGGGnGnG....", "..nnGGGGnnG.....",
        "..nGGGnnGGGn....", "..nnGGGnnnGn....", "..nGGnnnGGGn....", "...nn.nnn.n.....",
        "...n..n...n.....", "...n..n..n......", "................", "................"],
    "flu_vaccine": [
        "................", "................", "......ss........", "......ss........",
        "......ss........", "....ssssssss....", "..ssuuuuuuuss...", "..suuUuuUUUus...",
        "..suUUUuuuUus...", "..suuUUuuuUus...", "...suUUUUUus....", "....suuuuus.....",
        ".....ssssss.....", "................", "................", "................"],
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
    "sun_glass": [
        "................", "................", ".kkkkkkkkkkkkkk.", ".kkkkkkkkkkkkkk.", 
        "..kkkkkkkkkkkk..", "..khhhhhhhhhhk..", "..khkkkkkkkhhk..", "..khhhhhhhhhhk..",
        "..kkkhkkkkhkkk..", "...kkkkkkkkkk...", "................", "................",
        "................", "................", "................", "................"],
    "filter_mask": [
        "................", "................", "................", ".....eeeeee.....",
        "....ewwwwwwe....", "...ewwwrwwwe....", "...ewwwwwwe..e..", "..ewwwwttweee...",
        "..ewwwtttewe....", "...ewwttwe......", "....eewwee......", ".....eeee.......",
        "...ee....ee.....", "..eee....eee....", "................", "................"],
    "waterproof_cloak": [
        "................", "................", ".....uuuuuu.....", "....uuUUUUuu....",
        "...uuuuuuuuuu...", "..uuuuuuuuuuuu..", "..uUUuUuUuUUuU..", "..uuuuuuuuuuuu..",
        "..uUUuUuUuUUuU..", "..uuuuuuuuuuuu..", "..uUUuUuUuUUuU..", "...uuuuuuuuuu...",
        "...uUUuUuUuUu...", "...uuuuuuuuu....", "....uuuuuuuu....", "...uuuuuuuuuu..."],
    "felt_boots": [
        "................", "................", "...HHH....HHH...", "...III....III...",
        "...HHH....HHH...", "...III....III...", "...III....III...", "...IIH....IIH...",
        "...III....III...", "...III....III...", "..IIII...IIII...", ".IIIII..IIIII...",
        ".IIIII..IIIII...", ".kkkkk..kkkkk...", "................", "................"],
    # Second wave of clothes: a knit cap and a flannel shirt under, a fur hood, a long coat,
    # snow pants and tall boots over them. Same cells of the wardrobe as the first set.
    "knit_cap": [
        "................", ".......ee.......", "......eWWe......", ".....AAAAAA.....",
        "....AaAaAaAa....", "....AaAaAaAa....", "....AaAaAaAa....", "....AaAaAaAa....",
        "...bbbbbbbbbb...", "...aaaaaaaaaa...", "...bbbbbbbbbb...", "....bbbbbbbb....",
        "................", "................", "................", "................"],
    "flannel_shirt": [
        "................", "................", ".....kkkkkk.....", "....kRrrRrrk....",
        "..RrRqRrRqRrRq..", ".RqRrRqRrRqRrRq.", ".RqR.rRYRrq.qRr.", ".qRr.qRrRqR.rRq.",
        ".rRq.RqYrRq.qRr.", ".Rrq.rRqRrR.qRr.", ".qRr.RrRYRq.rRq.", "..RR.RRRRRR.RR..",
        ".....kkkkkk.....", "................", "................", "................"],
    "fur_hood": [
        "................", "................", ".....NNNNNN.....", "....NNJJJJNN....",
        "...NJNNNNNNJN...", "...JNNWWWWNNJ...", "..JNWWKKKKWWNJ..", "..JNWeKKKKeWNJ..",
        "..JNWWKKKKWWNJ..", "..JNWWKKKKWWNJ..", "..JNNWWKKWWNNJ..", ".JNNNNNNNNNNJ...",
        "................", "................", "................", "................"],
    "winter_coat": [
        "................", "................", "....JJNNNNJJ....", "...JNNCCCCNNJ...",
        "..CCCCCCCCCCCC..", ".CCvCCCCCCCCvCC.", ".CcC.CCCCCC.CcC.", ".CCC.CCYCCC.CCC.",
        ".CcC.cCCCCc.CcC.", ".CCC.ccYYcc.CCC.", ".EEE.CCCCCC.EEE.", ".....ccCCcc.....",
        ".....CCYCCC.....", ".....EEEEEE.....", ".....EEkEEE.....", "................"],
    "snow_pants": [
        "................", "................", "....11111111....", "....111YY111....",
        "....VVVVVVVV....", "....V2VVVV2V....", "....VVV..VVV....", "....2VV..VV2....",
        "....2V1..1V2....", "....111..111....", "....2VV..VV2....", "....VVV..VVV....",
        "....222..222....", "....111..111....", "................", "................"],
    "winter_boots": [
        "................", "................", "...WWW....WWW...", "...MMM....MMM...",
        "...MLM....MLM...", "...MSM....MSM...", "...SMS....SMS...", "...MSM....MSM...",
        "...MMM....MMM...", "...MMM....MMM...", "..MMMM...MMMM...", ".MMMMM..MMMMM...",
        ".DDDDD..DDDDD...", ".kkkkk..kkkkk...", "................", "................"],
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
    slots = ("balaclava", "striped_shirt", "long_johns", "wool_socks", "ushanka", "sweater", "padded_trousers", "felt_boots")
    for name, rows in CLOTHES.items():
        assert len(rows) == 16 and all(len(row) == 16 for row in rows), name
        save(outline(art(rows)), "textures", "item", name + ".png")
        if name in slots:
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


def worn_knit_cap(out, rng):
    # Ochre wool with a ribbed crown; the darker brim band sits across the forehead,
    # and the face below it stays open.
    wool = [P["A"], shade(P["a"], 0.92), shade(P["A"], 1.08)]
    cloth(out, HEAD["top"], wool, rng)
    cloth(out, HEAD["sides"], wool, rng, rows=set(range(6)))
    brim = [P["b"], shade(P["b"], 0.85), P["a"]]
    cloth(out, HEAD["sides"], brim, rng, rows={6, 7})
    band(out, HEAD["sides"], 6, shade(P["b"], 0.65))
    fx, fy, _, _ = HEAD["front"]
    rect(out, fx, fy + 4, fx + 7, fy + 7, (0, 0, 0, 0))
    cloth(out, HEAD["front"], brim, rng, rows={3})
    # A cream pom-pom is only a few pixels on the crown.
    rect(out, 11, 3, 13, 5, P["E"])
    out.putpixel((12, 4), P["W"])


def worn_flannel_shirt(out, rng):
    # Two-row checks of bright and dark red, crossed by softer shaded columns; brass buttons.
    for y in range(11):
        dark = (y // 2) % 2 == 1
        colors = [P["q"], shade(P["q"], 1.25)] if dark else [P["r"], shade(P["r"], 0.92)]
        cloth(out, BODY["sides"], colors, rng, rows={y})
        cloth(out, ARM["sides"], colors, rng, rows={y})
    for area in (BODY["sides"], ARM["sides"]):
        x0, y0, w, _ = area
        for gx in range(3, w, 6):
            for gy in range(11):
                px = out.getpixel((x0 + gx, y0 + gy))
                if px[3] > 0:
                    out.putpixel((x0 + gx, y0 + gy), shade(px, 0.72))
    cloth(out, BODY["sides"], [P["q"], shade(P["q"], 1.2)], rng, rows={11})
    band(out, BODY["sides"], 0, P["k"])
    band(out, ARM["sides"], 10, P["k"])
    cloth(out, BODY["top"], [P["q"]], rng)
    cloth(out, ARM["top"], [P["q"]], rng)
    cloth(out, BODY["bottom"], [P["q"]], rng)
    fx, fy, _, _ = BODY["front"]
    for row in (2, 5, 8):
        out.putpixel((fx + 4, fy + row), P["Y"])


def worn_fur_hood(out, rng):
    # Fur over the crown and ears; the face opening is ringed with pale trim.
    fur = [P["J"], P["N"], shade(P["J"], 1.12)]
    cloth(out, HEAD["top"], [P["N"], P["J"]], rng)
    cloth(out, HEAD["sides"], fur, rng, rows=set(range(7)))
    band(out, HEAD["sides"], 6, P["N"])
    fx, fy, _, _ = HEAD["front"]
    rect(out, fx + 2, fy + 3, fx + 5, fy + 7, (0, 0, 0, 0))
    # Pale trim around the opening: the inner columns of the front, and a band above the eyes.
    for gy in range(2, 8):
        for gx in (0, 1, 6, 7):
            out.putpixel((fx + gx, fy + gy), P["W"] if gy % 2 else P["E"])
    band(out, HEAD["front"], 2, P["W"])
    # Chin fur below the opening, and the brass tips of the drawstrings on the back.
    band(out, HEAD["front"], 7, P["J"])


def worn_winter_coat(out, rng):
    # Long olive coat: fur collar and hem, a belt with a brass buckle, buttons and pockets.
    olive = [P["C"], shade(P["C"], 0.9), shade(P["C"], 1.08), shade(P["C"], 0.82)]
    cloth(out, BODY["sides"], olive, rng, rows=set(range(10)))
    cloth(out, ARM["sides"], olive, rng, rows=set(range(10)))
    fur = [P["J"], P["N"], shade(P["J"], 0.88)]
    cloth(out, BODY["sides"], fur, rng, rows={0, 1})
    cloth(out, BODY["sides"], [P["E"], P["W"], shade(P["E"], 1.1)], rng, rows={10, 11})
    cloth(out, ARM["sides"], [P["E"], P["W"]], rng, rows={9})
    band(out, BODY["sides"], 2, shade(P["C"], 0.7))
    band(out, BODY["sides"], 7, shade(P["C"], 0.65))
    band(out, ARM["sides"], 9, shade(P["E"], 0.8))
    cloth(out, BODY["top"], olive, rng)
    cloth(out, ARM["top"], olive, rng)
    cloth(out, BODY["bottom"], [P["E"]], rng)
    fx, fy, _, _ = BODY["front"]
    for row in (3, 5, 8, 9):
        out.putpixel((fx + 4, fy + row), P["Y"])
    # The buckle of the belt, and the two lower pockets.
    out.putpixel((fx + 3, fy + 7), P["Y"])
    out.putpixel((fx + 4, fy + 7), P["Z"])
    rect(out, fx + 1, fy + 9, fx + 2, fy + 10, shade(P["C"], 0.72))
    rect(out, fx + 5, fy + 9, fx + 6, fy + 10, shade(P["C"], 0.72))


def worn_snow_pants(out, rng):
    # Dark navy shell trousers: a pale stripe down each face, a knee seam and dark cuffs.
    navy = [P["V"], P["1"], shade(P["V"], 1.18)]
    cloth(out, LEG["sides"], navy, rng, rows=set(range(10)))
    cloth(out, LEG["sides"], [P["1"], P["V"]], rng, rows={10, 11})
    band(out, LEG["sides"], 6, P["1"])
    # The pale stripe runs down two faces only; the front face stays clean navy.
    x0, y0, _, _ = LEG["sides"]
    for gx in (0, 8):
        for gy in range(1, 9):
            out.putpixel((x0 + gx, y0 + gy), P["e"])
    cloth(out, BODY["sides"], [P["1"], P["V"]], rng, rows={9, 10, 11})
    band(out, BODY["sides"], 9, shade(P["V"], 0.7))
    cloth(out, BODY["bottom"], [P["1"]], rng)


def worn_winter_boots(out, rng):
    # Tall leather boots: a fur cuff at the top, laces up the front, a thick dark sole.
    leather = [P["M"], P["D"], shade(P["M"], 1.12), shade(P["M"], 0.88)]
    cloth(out, LEG["sides"], leather, rng, rows=set(range(3, 12)))
    cloth(out, LEG["sides"], [P["W"], P["E"]], rng, rows={3})
    band(out, LEG["sides"], 4, P["E"])
    band(out, LEG["sides"], 11, P["k"])
    cloth(out, LEG["bottom"], [P["k"], P["D"]], rng)
    # A zigzag of laces on the front face.
    fx, fy, _, _ = LEG["sides"]
    fx += 4
    for row in range(5, 10):
        out.putpixel((fx + 1 + row % 2, fy + row), P["e"])
    # Darker toe caps.
    rect(out, fx + 1, fy + 10, fx + 2, fy + 11, P["D"])


def slim_sleeve(out):
    """The sleeve again for slim arms: the same cloth, a column less on the front and the back."""
    out.paste(out.crop((44, 16, 47, 20)), (36, 0))
    for source, target, width in ((40, 32, 4), (44, 36, 3), (48, 39, 4), (52, 43, 3)):
        out.paste(out.crop((source, 20, source + width, 32)), (target, 4))


def clothes():
    for index, (name, paint) in enumerate((
            ("balaclava", worn_balaclava), ("striped_shirt", worn_striped_shirt), ("long_johns", worn_long_johns),
            ("wool_socks", worn_wool_socks), ("ushanka", worn_ushanka), ("sweater", worn_sweater),
            ("padded_trousers", worn_padded_trousers), ("felt_boots", worn_felt_boots),
            ("knit_cap", worn_knit_cap), ("flannel_shirt", worn_flannel_shirt), ("fur_hood", worn_fur_hood),
            ("winter_coat", worn_winter_coat), ("snow_pants", worn_snow_pants), ("winter_boots", worn_winter_boots))):
        out = img(64, 32)
        paint(out, random.Random(80 + index))
        slim_sleeve(out)
        save(out, "textures", "models", "clothing", name + ".png")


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
    vignette()
    frost_edges()
    items()
    clothes()
    logo()
    cough()
    print("assets written to", os.path.normpath(ASSETS))


if __name__ == "__main__":
    main()
