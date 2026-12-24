#!/usr/bin/env python3
"""Converts the PNG screenshots of a folder to smaller JPEG files next to them."""
import pathlib
import sys

from PIL import Image

for path in sorted(pathlib.Path(sys.argv[1]).glob("*.png")):
    Image.open(path).convert("RGB").save(path.with_suffix(".jpg"), quality=88, optimize=True)
