#!/usr/bin/env python3
"""Mittens and gloves: item icons, worn textures and empty-slot silhouettes.

The worn gloves paint only the hand end of the arm boxes (the bottom rows of the arm
sides and the end face); the rest of the sleeve stays transparent, so a chest garment's
sleeve can show above them. Run from the tools folder: python3 gen_gloves.py
"""
import os
import random
import sys

sys.path.insert(0, os.path.dirname(__file__))
from gen_assets import P, art, band, cloth, img, outline, rect, save, shade, silhouette, slim_sleeve

# A pair of mittens: cuff at the top, a thumb bump on the inner side, a round end.
MITTENS = [
    "................",
    "................",
    "...CCC....CCC...",
    "..CCCCC..CCCCC..",
    "..CXXXX..CXXXX..",
    "..XXXXX..XXXXX..",
    "..XXXXXX.XXXXX..",
    "..XXXXXX.XXXXXX.",
    "..XXXXXX.XXXXXX.",
    "..XXXXX..XXXXX..",
    "..XXXXX..XXXXX..",
    "..XXXXX..XXXXX..",
    "..XsXXX..XsXXX..",
    "..XXXXX..XXXXX..",
    "................",
    "................",
]

# A pair of gloves: fingers at the bottom, parted by dark seams.
GLOVES = [
    "................",
    "................",
    "...CCC....CCC...",
    "..CCCCC..CCCCC..",
    "..CXXXX..CXXXX..",
    "..XXXXX..XXXXX..",
    "..XXXXXX.XXXXX..",
    "..XXXXXX.XXXXXX.",
    "..XXXXXX.XXXXXX.",
    "..XXXXX..XXXXX..",
    "..XDXXD..XDXXD..",
    "..XDXXD..XDXXD..",
    "..XDXXD..XDXXD..",
    "..XDXXD..XDXXD..",
    "................",
    "................",
]

# name -> (icon rows, icon palette roles, worn body colors, worn cuff color)
GLOVES_DATA = {
    "knitted_mittens": (MITTENS, "W", "r", "E", "w"),
    "wool_gloves": (GLOVES, "W", "E", "E", "e"),
    "fleece_gloves": (GLOVES, "e", "s", "t", "s"),
    "thermal_gloves": (GLOVES, "V", "2", "1", "1"),
    "silk_gloves": (GLOVES, "w", "e", "e", "s"),
    "cotton_gloves": (GLOVES, "W", "W", "E", "E"),
    "leather_gloves": (GLOVES, "M", "D", "K", "D"),
    "winter_gloves": (GLOVES, "D", "W", "K", "K"),
    "ski_gloves": (GLOVES, "r", "q", "q", "q"),
    "fur_mittens": (MITTENS, "J", "N", "N", "N"),
    "shepherd_mittens": (MITTENS, "N", "J", "K", "K"),
    "hunter_gloves": (GLOVES, "C", "D", "c", "D"),
}

ARM_SIDES = (40, 20, 16, 12)


def worn_gloves(out, body, dark, cuff, rng):
    cloth(out, ARM_SIDES, [P[body], shade(P[body], 0.9)], rng, rows={8, 9, 10, 11})
    band(out, ARM_SIDES, 7, P[cuff])
    cloth(out, ARM_SIDES, [P[cuff]], rng, rows={7})
    # The end face of the wide arm, and its slim counterpart after the copy.
    rect(out, 48, 16, 52, 20, P[body])
    slim_sleeve(out)
    rect(out, 39, 0, 42, 4, P[body])


def main():
    for index, (name, (rows, body, cuff, dark, _)) in enumerate(GLOVES_DATA.items()):
        palette = dict(P)
        palette.update({"X": P[body], "x": shade(P[body], 0.9), "C": P[cuff], "D": P[dark], "s": P["S"]})
        # 's' stitch row in the templates is the seam color of the set.
        picture = art(rows, palette)
        save(outline(picture), "textures", "item", name + ".png")
        if name in ("knitted_mittens", "leather_gloves"):
            save(silhouette(picture), "textures", "item", "empty_slot_" + name + ".png")
        out = img(64, 32)
        worn_gloves(out, body, dark, cuff, random.Random(300 + index))
        save(out, "textures", "models", "clothing", name + ".png")
    print("gloves written:", len(GLOVES_DATA))


if __name__ == "__main__":
    main()
