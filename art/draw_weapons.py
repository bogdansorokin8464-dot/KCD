"""Original 32x32 and 16x16 item textures for KCD: Bohemia (claymore, morning star).

The weapons are drawn procedurally in a 32-unit design space:
    a = along the weapon (0 at the butt/pommel, grows to the tip)
    c = across it (negative is the upper-left side, i.e. the lit side)
A shape function is sampled with 8x supersampling and reduced by coverage,
so the same design renders both an HD 32x32 texture and a crisp 16x16 one
(the 16 px version uses wider lines and a bigger head so it reads at that size).
"""
import math
from PIL import Image

OUT = "/home/user/KCD/art"
SQ = 2 ** 0.5
AX, AY = 2.2, 29.0          # anchor of the weapon (butt) in the 32-unit space

STEEL = [(250, 252, 255), (208, 216, 224), (163, 173, 184), (113, 123, 134), (72, 79, 89)]
GOLD = [(249, 227, 166), (210, 174, 108), (159, 121, 65), (103, 77, 41)]
LEATHER = [(152, 104, 66), (114, 74, 44), (78, 49, 29), (52, 32, 19)]
WOOD = [(171, 129, 80), (132, 94, 55), (96, 65, 38), (63, 42, 23)]
IRON = [(196, 202, 211), (146, 154, 164), (104, 111, 120), (70, 75, 83), (46, 49, 55)]


def bar(pal, c, hw):
    """Shaded cylinder: bright upper-left edge, dark lower-right."""
    t = max(0.0, min(0.999, (c + hw) / (2.0 * hw)))
    return pal[min(int(t * len(pal)), len(pal) - 1)]


def sphere(pal, da, dc, r):
    """Lit ball, light coming from the upper-left of the picture."""
    d = math.hypot(da, dc)
    if d > r:
        return None
    nz = math.sqrt(max(0.0, 1.0 - (d / r) ** 2))
    lam = -0.46 * (da / r) - 0.56 * (dc / r) + 0.72 * nz
    if lam > 0.86:
        return pal[0]
    if lam > 0.55:
        return pal[1]
    if lam > 0.22:
        return pal[2]
    return pal[3]


def claymore(a, c, p):
    ac = abs(c)

    col = sphere(GOLD, a - 2.6, c, p["pommel"])
    if col is not None:
        return col

    # Leather-wrapped grip, slightly tapered towards the pommel.
    if 4.4 <= a <= 12.7:
        hw = p["grip"]
        if ac <= hw:
            if (a - 4.4) % 2.8 < 0.75:
                return LEATHER[3] if c > -0.15 else LEATHER[0]
            return bar(LEATHER, c, hw)

    # Crossguard: quillons slope towards the blade, knob ends, centre boss.
    line = 13.6 + 0.22 * ac
    half = p["guard_t"] - 0.055 * ac
    if ac <= p["guard_w"] and abs(a - line) <= half:
        return bar(GOLD, (a - line) / half, 1.0)
    for side in (-1.0, 1.0):
        col = sphere(GOLD, a - (13.6 + 0.22 * p["guard_w"]), c - side * p["guard_w"], p["knob"])
        if col is not None:
            return col
    col = sphere(GOLD, a - 13.6, c, p["boss"])
    if col is not None:
        return col

    # Blade: straight for most of its length, then a long tapered point.
    start, end = 14.6, 38.9
    if start <= a <= end:
        hw = p["blade"]
        if a > 33.6:
            hw = max(0.30, p["blade"] * (end - a) / 5.3)
        if ac <= hw:
            if a < 15.6:
                return STEEL[3]
            return bar(STEEL, c, hw)
    return None


def morning_star(a, c, p):
    ac = abs(c)
    r = p["head"]

    if a <= 1.9:
        col = sphere(IRON, a - 1.4, c, 2.0)
        if col is not None:
            return col

    if 1.2 <= a <= 23.4 and ac <= p["shaft"]:
        if 8.5 <= a <= 9.7 or 16.4 <= a <= 17.6:
            return bar(IRON, c, p["shaft"])
        return bar(WOOD, c, p["shaft"])

    if 23.3 <= a <= 26.6 and ac <= p["shaft"] + 0.65:
        return bar(IRON, c, p["shaft"] + 0.65)

    a0 = 30.2
    da, dc = a - a0, c
    dist = math.hypot(da, dc)
    if dist <= r:
        return sphere(IRON, da, dc, r)

    # Cone spikes; the rear one would sit inside the shaft, so it is skipped.
    length = p["spike"]
    for k in range(8):
        ang = math.radians(-45) + k * math.pi / 4.0
        dx, dy = math.cos(ang), math.sin(ang)
        if dx < -0.9:                       # points back down the shaft
            continue
        t = da * dx + dc * dy
        s = -da * dy + dc * dx
        base = r - 1.0
        tip = r + length
        if base <= t <= tip:
            f = (t - base) / (tip - base)
            half = p["spike_base"] * (1.0 - f) + 0.34 * f
            if abs(s) <= half:
                if f > 0.88:
                    return STEEL[0]
                if s < 0:                   # side facing the light
                    return IRON[1] if f > 0.45 else IRON[0]
                if abs(s) < 0.5 * half:
                    return IRON[3]
                return IRON[2]
    return None


# Design parameters per output resolution: the 16 px sprite needs fatter
# strokes and a bigger head, otherwise the silhouette turns into mush.
PARAMS = {
    32: {"pommel": 2.2, "grip": 1.35, "guard_t": 1.25, "guard_w": 5.4, "knob": 1.45, "boss": 1.9,
         "blade": 2.05, "head": 3.3, "spike": 3.6, "spike_base": 1.05, "shaft": 1.5},
    16: {"pommel": 2.15, "grip": 1.7, "guard_t": 1.5, "guard_w": 5.2, "knob": 1.7, "boss": 2.1,
         "blade": 2.35, "head": 4.0, "spike": 3.4, "spike_base": 1.55, "shaft": 1.8},
}


def render(shape, size, params, ss=8):
    scale = 32.0 / size
    px = Image.new("RGBA", (size * ss, size * ss), (0, 0, 0, 0)).load()
    for sy in range(size * ss):
        Y = (sy + 0.5) * scale / ss
        for sx in range(size * ss):
            X = (sx + 0.5) * scale / ss
            dx, dy = X - AX, Y - AY
            col = shape((dx - dy) / SQ, (dx + dy) / SQ, params)
            if col is not None:
                px[sx, sy] = (col[0], col[1], col[2], 255)

    out = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    op = out.load()
    need = ss * ss / 2.0
    for oy in range(size):
        for ox in range(size):
            r = g = b = 0
            n = 0
            for sy in range(oy * ss, oy * ss + ss):
                for sx in range(ox * ss, ox * ss + ss):
                    q = px[sx, sy]
                    if q[3]:
                        r += q[0]
                        g += q[1]
                        b += q[2]
                        n += 1
            if n >= need:
                op[ox, oy] = (r // n, g // n, b // n, 255)
    return out


def zoom(img, factor, bg):
    t = Image.new("RGBA", (img.width * factor, img.height * factor), bg)
    t.alpha_composite(img.resize(t.size, Image.NEAREST))
    return t


def slot(img, size=96):
    t = Image.new("RGBA", (size, size), (28, 28, 28, 255))
    inner = 16 if img.width == 16 else 16          # both are shown at GUI size
    small = img if img.width == 16 else img.resize((16, 16), Image.LANCZOS)
    small = small.resize((size - 16, size - 16), Image.NEAREST)
    t.alpha_composite(small, (8, 8))
    return t


if __name__ == "__main__":
    for shape, name in ((claymore, "claymore"), (morning_star, "morning_star")):
        for size in (16, 32):
            render(shape, size, PARAMS[size]).save(f"{OUT}/{name}_{size}.png")
    print("textures written to", OUT)
