#!/usr/bin/env python3
"""Builds the HUD fonts from Oswald, which is under the SIL Open Font License.

Get Oswald[wght].ttf and OFL.txt from https://github.com/google/fonts/tree/main/ofl/oswald, then run
from the mod folder:  python3 tools/make_fonts.py path/to/Oswald[wght].ttf path/to/OFL.txt
Needs fonttools.
"""
import json
import math
import os
import shutil
import sys

from fontTools import subset
from fontTools.pens.recordingPen import DecomposingRecordingPen
from fontTools.pens.transformPen import TransformPen
from fontTools.pens.ttGlyphPen import TTGlyphPen
from fontTools.ttLib import TTFont
from fontTools.varLib import instancer

FONT_DIR = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "zimovka", "font")

# Latin, Cyrillic and the punctuation the texts use; anything else falls back to the Minecraft font.
UNICODES = [*range(0x20, 0x7F), *range(0xA0, 0x100), *range(0x400, 0x460), 0x490, 0x491,
            *range(0x2010, 0x2028), 0x2030, 0x2039, 0x203A, 0x2116, 0x2212]

# File -> weight and slant in degrees.
FILES = {"oswald_medium": (500, 0), "oswald_slant": (400, 10)}

# Name of the font in code -> file and size (the height from ascender to descender in GUI pixels).
FONTS = {"hud": ("oswald_medium", 11.0), "title": ("oswald_medium", 15.0), "voice": ("oswald_slant", 14.0)}

# One definition per GUI scale, so that each glyph pixel lands on one screen pixel.
SCALES = range(1, 7)


def lean(font, degrees):
    """Leans the glyphs themselves, which rasterise far cleaner than Minecraft's italic."""
    shear = math.tan(math.radians(degrees))
    glyphs = font.getGlyphSet()
    drawn = {}
    for name in font.getGlyphOrder():
        drawn[name] = DecomposingRecordingPen(glyphs)
        glyphs[name].draw(drawn[name])
    table = font["glyf"]
    for name, recording in drawn.items():
        pen = TTGlyphPen(None)
        recording.replay(TransformPen(pen, (1, 0, shear, 1, 0, 0)))
        table[name] = pen.glyph()


def build(source, weight, slant, target):
    font = instancer.instantiateVariableFont(TTFont(source), {"wght": weight})
    options = subset.Options()
    options.hinting = False
    options.name_IDs = ["*"]
    options.layout_features = []
    subsetter = subset.Subsetter(options)
    subsetter.populate(unicodes=UNICODES)
    subsetter.subset(font)
    if slant:
        lean(font, slant)
    # Minecraft 1.20.1 adds the left side bearing to the glyph's box, which already includes it, and
    # so tears words apart. Without the bearing in the metrics every letter lands where it belongs.
    for name, (advance, _) in list(font["hmtx"].metrics.items()):
        font["hmtx"][name] = (advance, 0)
    font.save(target)


def main(source, license_file):
    os.makedirs(FONT_DIR, exist_ok=True)
    metrics = {}
    for name, (weight, slant) in FILES.items():
        path = os.path.join(FONT_DIR, name + ".ttf")
        build(source, weight, slant, path)
        hhea = TTFont(path)["hhea"]
        metrics[name] = (hhea.ascent, hhea.descent)
    for family, (name, size) in FONTS.items():
        ascent, descent = metrics[name]
        # Puts the baseline where the Minecraft font has it (Minecraft applies the shift twice).
        shift = round((10 - size * ascent / (ascent - descent)) / 2, 2)
        for scale in SCALES:
            definition = {"providers": [
                # A whole number of screen pixels, so that the glyphs are not resampled.
                {"type": "ttf", "file": "zimovka:" + name + ".ttf", "size": size, "oversample": scale,
                 "shift": [0.0, round(round(shift * scale) / scale, 4)], "skip": ""},
                {"type": "reference", "id": "minecraft:default"}]}
            with open(os.path.join(FONT_DIR, f"{family}_{scale}.json"), "w", encoding="utf-8") as out:
                json.dump(definition, out, indent=2)
                out.write("\n")
    shutil.copyfile(license_file, os.path.join(FONT_DIR, "ofl.txt"))
    print("fonts written to", os.path.normpath(FONT_DIR))


if __name__ == "__main__":
    if len(sys.argv) != 3:
        sys.exit(__doc__)
    main(sys.argv[1], sys.argv[2])
