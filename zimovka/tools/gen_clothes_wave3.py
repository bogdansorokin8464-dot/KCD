#!/usr/bin/env python3
"""Third wave of clothes: 90 more garments for the wardrobe (104 in total with the first two waves).

The worn textures follow the painters of gen_assets.py: 64x32 armor layout, cloth() speckle,
band() trims, slim sleeve copied at the end. Patterns (plain, stripes, check, quilt, ribbed, fur,
leather, canvas, net) recolor the fill; styles add the part-specific trims: ear flaps, face openings,
peaks, pom-poms, goggles, buttons, belts, buckles, bibs, laces, fur cuffs. Icons are masks per part
filled by the same pattern logic and outlined like the hand-drawn ones.

Also writes the game data every garment needs: the item model, the shaped recipe and its advancement
(crafts_advancement in the misc group, like the other clothes), and the Cold Sweat insulator JSON.
Run from the zimovka/ directory:  python3 tools/gen_clothes_wave3.py
"""

import json
import os
import random
import re
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from gen_assets import ASSETS, BODY, HEAD, LEG, ARM, P, band, cloth, img, outline, rect, save, shade, slim_sleeve

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources")
DATA = os.path.join(ROOT, "data", "zimovka")

# id, layer, part, EN name, RU name, style, pattern, base, accent, trim, cold, recipe main, recipe accent, accent slot
CATALOG = [
    # --- underwear, head (12) ---
    ("nightcap", "UNDERWEAR", "HEAD", "Nightcap", "Ночной колпак", "nightcap", "ribbed", "r", "w", "q", 1, "red_wool", "white_wool", 1),
    ("fisherman_beanie", "UNDERWEAR", "HEAD", "Fisherman Beanie", "Шапка рыбака", "beanie", "ribbed", "g", "n", "G", 2, "green_wool", "brown_wool", 3),
    ("train_conductor_cap", "UNDERWEAR", "HEAD", "Conductor Cap", "Фуражка машиниста", "peakcap", "plain", "V", "2", "k", 2, "blue_wool", "black_wool", 3),
    ("cossack_hat", "UNDERWEAR", "HEAD", "Cossack Hat", "Кубанка", "furcap", "fur", "J", "N", "D", 3, "rabbit_hide", "leather", 1),
    ("sailor_cap", "UNDERWEAR", "HEAD", "Sailor Cap", "Бескозырка", "flatcap", "plain", "w", "V", "e", 1, "white_wool", "blue_wool", 3),
    ("baklava_light", "UNDERWEAR", "HEAD", "Light Balaclava", "Лёгкая балаклава", "balaclava", "ribbed", "t", "s", "h", 2, "gray_wool", "string", 1),
    ("fur_trapper_hat", "UNDERWEAR", "HEAD", "Trapper Hat", "Шапка траппера", "earflaps", "fur", "N", "J", "D", 3, "rabbit_hide", "string", 3),
    ("wool_helmet_liner", "UNDERWEAR", "HEAD", "Wool Helmet Liner", "Подшлемник", "liner", "plain", "e", "t", "s", 2, "light_gray_wool", "gray_wool", 4),
    ("ski_mask_knit", "UNDERWEAR", "HEAD", "Knit Ski Mask", "Вязаная маска", "mask", "ribbed", "k", "h", "t", 2, "black_wool", "gray_wool", 1),
    ("pilot_cap", "UNDERWEAR", "HEAD", "Pilot Cap", "Пилотка с очками", "pilot", "leather", "M", "D", "k", 2, "leather", "string", 1),
    ("flat_cap_warm", "UNDERWEAR", "HEAD", "Warm Flat Cap", "Тёплый картуз", "flatcap", "check", "T", "d", "c", 1, "brown_wool", "string", 3),
    ("bandana_winter", "UNDERWEAR", "HEAD", "Winter Bandana", "Тёплая бандана", "bandana", "plain", "r", "q", "R", 1, "red_wool", "string", 1),
    # --- underwear, chest (12) ---
    ("thermal_undershirt", "UNDERWEAR", "CHEST", "Thermal Undershirt", "Терморубаха", "shirt", "ribbed", "w", "e", "s", 4, "white_wool", "string", 3),
    ("henley_shirt", "UNDERWEAR", "CHEST", "Henley Shirt", "Рубаха с планкой", "henley", "plain", "u", "U", "V", 3, "blue_wool", "light_blue_wool", 6),
    ("wool_vest", "UNDERWEAR", "CHEST", "Wool Vest", "Шерстяной жилет", "vest", "plain", "T", "d", "c", 3, "green_wool", "leather", 3),
    ("bathrobe", "UNDERWEAR", "CHEST", "Bathrobe", "Халат", "robe", "plain", "U", "w", "u", 3, "light_blue_wool", "white_wool", 6),
    ("towel_robe", "UNDERWEAR", "CHEST", "Towel Robe", "Халат-полотенце", "robe", "ribbed", "e", "w", "s", 3, "white_wool", "light_gray_wool", 6),
    ("flannel_vest", "UNDERWEAR", "CHEST", "Flannel Vest", "Фланелевый жилет", "vest", "check", "r", "q", "R", 3, "red_wool", "black_wool", 6),
    ("quilted_vest_liner", "UNDERWEAR", "CHEST", "Quilted Vest Liner", "Утеплённый жилет-подкладка", "vest", "quilt", "C", "c", "v", 4, "brown_wool", "green_wool", 6),
    ("cotton_turtleneck", "UNDERWEAR", "CHEST", "Cotton Turtleneck", "Хлопчатобумажная водолазка", "turtleneck", "ribbed", "k", "h", "t", 4, "black_wool", "gray_wool", 6),
    ("summer_undershirt", "UNDERWEAR", "CHEST", "Light Undershirt", "Лёгкая майка", "vest", "plain", "w", "e", "s", 1, "string", "white_wool", 3),
    ("fishnet_thermal", "UNDERWEAR", "CHEST", "Fishnet Thermal", "Термобельё-сетка", "shirt", "net", "W", "E", "e", 3, "yellow_wool", "white_wool", 3),
    ("long_sleeve_tee", "UNDERWEAR", "CHEST", "Long-Sleeve Tee", "Лонгслив", "shirt", "plain", "g", "n", "G", 2, "green_wool", "lime_wool", 6),
    ("wool_cardigan_light", "UNDERWEAR", "CHEST", "Light Wool Cardigan", "Лёгкий шерстяной кардиган", "cardigan", "plain", "p", "P", "q", 3, "pink_wool", "purple_wool", 6),
    # --- underwear, legs (12) ---
    ("thermal_leggings", "UNDERWEAR", "LEGS", "Thermal Leggings", "Термолосины", "longjohns", "ribbed", "k", "h", "t", 3, "black_wool", "string", 5),
    ("fleece_pants_liner", "UNDERWEAR", "LEGS", "Fleece Liner Pants", "Флисовые штаны", "trousers", "plain", "t", "s", "h", 3, "gray_wool", "light_gray_wool", 5),
    ("silk_long_johns", "UNDERWEAR", "LEGS", "Silk Long Johns", "Шёлковые кальсоны", "longjohns", "plain", "W", "Z", "E", 2, "white_wool", "string", 6),
    ("wool_tights", "UNDERWEAR", "LEGS", "Wool Tights", "Шерстяные колготки", "trousers", "ribbed", "q", "r", "R", 3, "red_wool", "pink_wool", 5),
    ("bicycle_shorts_thermal", "UNDERWEAR", "LEGS", "Thermal Bike Shorts", "Термовелошорты", "shorts", "plain", "k", "h", "t", 1, "black_wool", "red_wool", 6),
    ("long_evening_pants", "UNDERWEAR", "LEGS", "Warm Lounge Pants", "Домашние штаны", "trousers", "plain", "V", "2", "1", 2, "blue_wool", "light_blue_wool", 6),
    ("fisherman_waders_liner", "UNDERWEAR", "LEGS", "Wader Liner", "Подкладка для вейдерсов", "trousers", "quilt", "T", "d", "c", 3, "brown_wool", "leather", 1),
    ("knitted_leggings", "UNDERWEAR", "LEGS", "Knitted Leggings", "Вязаные леггинсы", "longjohns", "ribbed", "A", "a", "b", 3, "yellow_wool", "orange_wool", 5),
    ("winter_pajama_pants", "UNDERWEAR", "LEGS", "Winter Pajama Pants", "Пижамные штаны", "trousers", "check", "u", "U", "V", 2, "light_blue_wool", "white_wool", 1),
    ("shepherd_wrap_legs", "UNDERWEAR", "LEGS", "Shepherd's Wrap", "Пастушьи обмотки", "trousers", "plain", "W", "M", "E", 2, "white_wool", "leather", 5),
    ("oversized_sweatpants", "UNDERWEAR", "LEGS", "Baggy Sweatpants", "Широкие спортивные штаны", "trousers", "plain", "e", "t", "s", 2, "light_gray_wool", "gray_wool", 1),
    ("hunting_thermal_pants", "UNDERWEAR", "LEGS", "Hunting Thermals", "Охотничьи термобрюки", "trousers", "quilt", "C", "c", "v", 4, "green_wool", "brown_wool", 1),
    # --- underwear, feet (10) ---
    ("wool_socks_long", "UNDERWEAR", "FEET", "Long Wool Socks", "Длинные шерстяные носки", "stockings", "plain", "W", "r", "E", 3, "white_wool", "red_wool", 0),
    ("silk_socks", "UNDERWEAR", "FEET", "Silk Socks", "Шёлковые носки", "socks", "plain", "Z", "Y", "y", 1, "string", "yellow_wool", 0),
    ("thick_socks_liner", "UNDERWEAR", "FEET", "Thick Sock Liners", "Плотные носки-вкладыши", "socks", "ribbed", "e", "t", "s", 2, "light_gray_wool", "gray_wool", 0),
    ("sheep_wool_stockings", "UNDERWEAR", "FEET", "Sheep Wool Stockings", "Овечьи чулки", "stockings", "ribbed", "E", "W", "e", 3, "gray_wool", "white_wool", 0),
    ("knitted_socks_pink", "UNDERWEAR", "FEET", "Pink Knit Socks", "Розовые вязаные носки", "socks", "stripes", "p", "P", "q", 2, "pink_wool", "white_wool", 0),
    ("felt_insoles_socks", "UNDERWEAR", "FEET", "Felt-Lined Socks", "Носки с войлочной подошвой", "socks", "plain", "I", "H", "k", 2, "brown_wool", "gray_wool", 0),
    ("terry_socks", "UNDERWEAR", "FEET", "Terry Socks", "Махровые носки", "socks", "plain", "w", "e", "s", 2, "white_wool", "string", 0),
    ("tight_socks", "UNDERWEAR", "FEET", "Snug Socks", "Плотные носки", "socks", "ribbed", "V", "2", "1", 2, "blue_wool", "light_blue_wool", 0),
    ("warm_slippers", "UNDERWEAR", "FEET", "Warm Slippers", "Тёплые тапочки", "slippers", "plain", "r", "q", "R", 1, "red_wool", "brown_wool", 0),
    ("thermal_boot_covers", "UNDERWEAR", "FEET", "Boot Insulation Covers", "Чехлы-утеплители на обувь", "covers", "plain", "o", "k", "a", 2, "orange_wool", "black_wool", 0),
    # --- clothing, head (12) ---
    ("canadian_hat", "CLOTHING", "HEAD", "Canadian Hat", "Канадская шапка", "earflaps", "canvas", "C", "c", "J", 4, "green_wool", "leather", 3),
    ("deer_fur_hat", "CLOTHING", "HEAD", "Deer Fur Hat", "Шапка из оленьей шкуры", "furcap", "fur", "J", "N", "D", 5, "rabbit_hide", "string", 4),
    ("mountaineer_helmet_liner", "CLOTHING", "HEAD", "Mountaineer Liner", "Подшлемник альпиниста", "liner", "ribbed", "r", "q", "R", 3, "red_wool", "black_wool", 1),
    ("siberian_fur_hat", "CLOTHING", "HEAD", "Siberian Fur Hat", "Сибирская шапка", "earflaps", "fur", "N", "J", "D", 6, "rabbit_hide", "leather", 4),
    ("leather_flight_helmet", "CLOTHING", "HEAD", "Leather Flight Helmet", "Кожаный лётный шлем", "pilot", "leather", "D", "M", "k", 4, "leather", "string", 4),
    ("arctic_shapka", "CLOTHING", "HEAD", "Arctic Shapka", "Арктическая шапка", "earflaps", "fur", "J", "W", "N", 6, "rabbit_hide", "white_wool", 3),
    ("wolf_fur_ushanka", "CLOTHING", "HEAD", "Wolf Fur Ushanka", "Волчья ушанка", "earflaps", "fur", "t", "e", "s", 6, "gray_wool", "leather", 3),
    ("duck_hunter_cap", "CLOTHING", "HEAD", "Duck Hunter Cap", "Шапка охотника на уток", "peakcap", "canvas", "v", "C", "c", 3, "green_wool", "brown_wool", 4),
    ("winter_sports_helmet", "CLOTHING", "HEAD", "Winter Sports Helmet", "Зимний спортивный шлем", "liner", "plain", "u", "U", "V", 3, "blue_wool", "string", 4),
    ("hare_fur_earflaps", "CLOTHING", "HEAD", "Hare Fur Earflaps", "Меховая шапка с ушами", "earflaps", "fur", "W", "E", "e", 4, "white_wool", "leather", 1),
    ("goat_wool_hat", "CLOTHING", "HEAD", "Goat Wool Hat", "Шапка из козьей шерсти", "furcap", "fur", "E", "W", "e", 4, "light_gray_wool", "white_wool", 3),
    ("sheep_fur_balaclava", "CLOTHING", "HEAD", "Sheep Fur Balaclava", "Балаклава из овчины", "balaclava", "fur", "W", "E", "J", 5, "white_wool", "rabbit_hide", 1),
    # --- clothing, chest (12) ---
    ("parka", "CLOTHING", "CHEST", "Parka", "Парка", "parka", "plain", "C", "J", "c", 8, "green_wool", "rabbit_hide", 6),
    ("down_jacket", "CLOTHING", "CHEST", "Down Jacket", "Пуховик", "jacket", "quilt", "u", "U", "V", 8, "blue_wool", "white_wool", 6),
    ("leather_coat", "CLOTHING", "CHEST", "Leather Coat", "Кожаное пальто", "coat", "leather", "M", "D", "K", 7, "leather", "rabbit_hide", 6),
    ("sheepskin_coat", "CLOTHING", "CHEST", "Sheepskin Coat", "Шуба из овчины", "coat", "fur", "W", "E", "e", 9, "white_wool", "rabbit_hide", 3),
    ("quilted_jacket", "CLOTHING", "CHEST", "Quilted Jacket", "Стеганая куртка", "jacket", "quilt", "T", "d", "c", 7, "brown_wool", "leather", 6),
    ("fur_coat", "CLOTHING", "CHEST", "Fur Coat", "Шуба", "coat", "fur", "N", "J", "D", 9, "rabbit_hide", "leather", 6),
    ("wool_greatcoat", "CLOTHING", "CHEST", "Wool Greatcoat", "Шинель", "coat", "plain", "c", "k", "C", 8, "gray_wool", "black_wool", 3),
    ("mountain_jacket", "CLOTHING", "CHEST", "Mountain Jacket", "Горная куртка", "jacket", "plain", "r", "q", "R", 7, "red_wool", "leather", 6),
    ("fisherman_jacket", "CLOTHING", "CHEST", "Fisherman Jacket", "Куртка рыбака", "jacket", "canvas", "Q", "a", "b", 6, "yellow_wool", "orange_wool", 6),
    ("hunting_jacket", "CLOTHING", "CHEST", "Hunting Jacket", "Охотничья куртка", "jacket", "plain", "b", "D", "a", 7, "brown_wool", "leather", 0),
    ("swedish_parka", "CLOTHING", "CHEST", "Swedish Parka", "Шведская парка", "parka", "plain", "g", "n", "G", 8, "green_wool", "leather", 6),
    ("arctic_shell_jacket", "CLOTHING", "CHEST", "Arctic Shell Jacket", "Арктическая куртка", "jacket", "plain", "o", "k", "a", 8, "orange_wool", "black_wool", 3),
    # --- clothing, legs (10) ---
    ("fur_trousers", "CLOTHING", "LEGS", "Fur Trousers", "Меховые штаны", "trousers", "fur", "J", "N", "D", 7, "rabbit_hide", "leather", 5),
    ("leather_trousers", "CLOTHING", "LEGS", "Leather Trousers", "Кожаные штаны", "trousers", "leather", "D", "M", "K", 7, "leather", "white_wool", 5),
    ("winter_jeans_lined", "CLOTHING", "LEGS", "Lined Winter Jeans", "Зимние джинсы с подкладкой", "trousers", "plain", "V", "2", "1", 5, "blue_wool", "white_wool", 6),
    ("mountain_pants", "CLOTHING", "LEGS", "Mountain Pants", "Горные штаны", "trousers", "canvas", "c", "C", "v", 6, "black_wool", "leather", 1),
    ("fisherman_waders", "CLOTHING", "LEGS", "Fisherman Waders", "Вейдерсы рыбака", "waders", "plain", "n", "k", "g", 5, "green_wool", "black_wool", 1),
    ("ski_pants", "CLOTHING", "LEGS", "Ski Pants", "Лыжные штаны", "ski", "plain", "k", "r", "h", 6, "black_wool", "red_wool", 5),
    ("sailor_trousers_warm", "CLOTHING", "LEGS", "Sailor Trousers", "Матросские штаны", "trousers", "plain", "1", "w", "V", 5, "blue_wool", "white_wool", 5),
    ("hunter_leather_pants", "CLOTHING", "LEGS", "Hunter Leather Pants", "Охотничьи кожаные штаны", "trousers", "leather", "M", "D", "K", 7, "leather", "string", 1),
    ("shepherd_felt_pants", "CLOTHING", "LEGS", "Felt Shepherd Pants", "Войлочные штаны пастуха", "trousers", "quilt", "I", "H", "e", 6, "gray_wool", "brown_wool", 1),
    ("arctic_bib_overalls", "CLOTHING", "LEGS", "Arctic Bib Overalls", "Арктический комбинезон", "bib", "plain", "r", "Y", "q", 8, "red_wool", "leather", 5),
    # --- clothing, feet (10) ---
    ("arctic_boots", "CLOTHING", "FEET", "Arctic Boots", "Арктические ботинки", "boots_fur", "plain", "k", "W", "h", 6, "leather", "rabbit_hide", 0),
    ("deer_leather_boots", "CLOTHING", "FEET", "Deer Leather Boots", "Оленьи кожаные сапоги", "boots", "leather", "M", "D", "K", 5, "leather", "brown_wool", 3),
    ("rubber_winter_boots", "CLOTHING", "FEET", "Rubber Winter Boots", "Резиновые зимние сапоги", "waders_boots", "plain", "n", "k", "g", 4, "leather", "string", 3),
    ("mountain_boots", "CLOTHING", "FEET", "Mountain Boots", "Горные ботинки", "boots_short", "leather", "D", "M", "K", 5, "leather", "brown_wool", 0),
    ("fisherman_boots", "CLOTHING", "FEET", "Fisherman Boots", "Рыбацкие сапоги", "waders_boots", "plain", "g", "n", "G", 4, "leather", "green_wool", 0),
    ("ski_boots", "CLOTHING", "FEET", "Ski Boots", "Лыжные ботинки", "boots_short", "plain", "U", "V", "u", 4, "blue_wool", "black_wool", 0),
    ("fur_boots", "CLOTHING", "FEET", "Fur Boots", "Меховые сапоги", "boots_fur", "fur", "J", "N", "D", 6, "rabbit_hide", "brown_wool", 3),
    ("hunting_boots_warm", "CLOTHING", "FEET", "Warm Hunting Boots", "Охотничьи сапоги", "boots", "leather", "b", "D", "a", 5, "leather", "rabbit_hide", 3),
    ("sheepskin_boots", "CLOTHING", "FEET", "Sheepskin Boots", "Сапоги из овчины", "boots_fur", "fur", "W", "E", "e", 6, "white_wool", "gray_wool", 3),
    ("winter_sneakers", "CLOTHING", "FEET", "Winter Sneakers", "Зимние кроссовки", "sneakers", "plain", "r", "w", "q", 3, "red_wool", "white_wool", 3),
]

FIELDS = ("id", "layer", "part", "en", "ru", "style", "pattern", "base", "accent", "trim", "cold", "mat", "mat2", "pos")
SPECS = [dict(zip(FIELDS, row)) for row in CATALOG]


def weave(key):
    color = P[key]
    return [color, shade(color, 0.9), shade(color, 1.12)]


def row_colors(spec, y):
    """The cloth colors for one row of an area, by pattern."""
    pattern = spec["pattern"]
    if pattern == "stripes" and (y // 2) % 2:
        return weave(spec["accent"])
    if pattern == "check" and (y // 2) % 2:
        return weave(spec["accent"])
    return weave(spec["base"])


def fill_area(out, area, rows, spec, rng, colors_by_row=None):
    rows = list(rows)
    for y in rows:
        cols = colors_by_row(y) if colors_by_row else row_colors(spec, y)
        cloth(out, area, cols, rng, rows={y})
    x0, y0, w, _ = area
    pattern = spec["pattern"]

    def shade_px(x, y, factor):
        px = out.getpixel((x0 + x, y0 + y))
        if px[3] > 0:
            out.putpixel((x0 + x, y0 + y), shade(px, factor))

    if pattern in ("ribbed", "net"):
        for y in rows:
            for x in range(0, w, 2):
                shade_px(x, y, 0.86)
    if pattern == "check":
        for y in rows:
            for x in range(2, w, 4):
                shade_px(x, y, 0.78)
    if pattern == "quilt":
        for y in rows:
            if y % 3 == 2:
                band(out, area, y, shade(P[spec["base"]], 0.7))
    if pattern == "fur":
        accent = P[spec["accent"]]
        for y in rows:
            for x in range(w):
                roll = rng.random()
                px = out.getpixel((x0 + x, y0 + y))
                if px[3] == 0:
                    continue
                if roll < 0.22:
                    out.putpixel((x0 + x, y0 + y), accent if rng.random() < 0.6 else shade(px, 0.82))
                elif roll < 0.3:
                    out.putpixel((x0 + x, y0 + y), shade(px, 1.18))
    if pattern == "leather":
        for y in rows:
            for x in range(w):
                roll = rng.random()
                if roll < 0.12:
                    shade_px(x, y, 0.8)
                elif roll < 0.18:
                    shade_px(x, y, 1.14)
    if pattern == "canvas":
        for y in rows:
            for x in range(w):
                if (x + y) % 2 == 0 and rng.random() < 0.45:
                    shade_px(x, y, 1.08)


# --------------------------------------------------------------------------- worn painters

def worn_head(out, rng, spec):
    style = spec["style"]
    trim = weave(spec["trim"])
    fill_area(out, HEAD["top"], range(8), spec, rng)
    fill_area(out, HEAD["sides"], range(8), spec, rng)
    fx, fy, _, _ = HEAD["front"]
    if style == "beanie":
        for row in (5, 6, 7):
            cloth(out, HEAD["sides"], trim, rng, rows={row})
        rect(out, 11, 0, 13, 3, P[spec["accent"]])
        out.putpixel((12, 1), shade(P[spec["accent"]], 1.18))
    elif style == "nightcap":
        for row in (6, 7):
            cloth(out, HEAD["sides"], trim, rng, rows={row})
        band(out, HEAD["sides"], 5, shade(P[spec["base"]], 0.75))
        rect(out, 11, 2, 14, 4, P["w"])
        out.putpixel((12, 3), shade(P["w"], 0.9))
        out.putpixel((13, 2), P["w"])
    elif style in ("peakcap", "flatcap"):
        rows = (6, 7) if style == "peakcap" else (5, 6, 7)
        for row in rows:
            cloth(out, HEAD["sides"], trim, rng, rows={row})
        band(out, HEAD["front"], 3, shade(P[spec["trim"]], 0.7))
        if style == "peakcap":
            rect(out, fx, fy + 4, fx + 8, fy + 5, shade(P[spec["trim"]], 0.62))
            rect(out, fx + 1, fy + 5, fx + 7, fy + 6, shade(P[spec["trim"]], 0.8))
        else:
            rect(out, fx, fy + 4, fx + 8, fy + 5, shade(P[spec["trim"]], 0.62))
    elif style == "bandana":
        rect(out, fx, fy + 4, fx + 8, fy + 8, (0, 0, 0, 0))
        band(out, HEAD["sides"], 1, shade(P[spec["base"]], 0.75))
        cloth(out, HEAD["sides"], weave(spec["accent"]), rng, rows={2})
        out.putpixel((fx + 7, fy + 5), P[spec["accent"]])
        out.putpixel((fx + 7, fy + 6), shade(P[spec["accent"]], 0.85))
        out.putpixel((fx + 6, fy + 6), P[spec["accent"]])
    elif style == "earflaps":
        # The flaps hang over the ears and the nape; the face stays open below the crown band.
        rect(out, fx, fy + 4, fx + 8, fy + 8, (0, 0, 0, 0))
        for face in ("right", "left"):
            cloth(out, HEAD[face], weave(spec["accent"]), rng, rows=set(range(2, 8)))
            band(out, HEAD[face], 7, shade(P[spec["accent"]], 0.75))
        cloth(out, HEAD["back"], weave(spec["accent"]), rng, rows={3, 4, 5})
        band(out, HEAD["sides"], 3, shade(P[spec["base"]], 0.8))
    elif style == "furcap":
        # A short fur cap: everything painted, then the lower rows of the cheeks cleared.
        for face in ("right", "front", "left"):
            x0, y0, _, _ = HEAD[face]
            rect(out, x0, y0 + 6, x0 + 8, y0 + 8, (0, 0, 0, 0))
        band(out, HEAD["sides"], 5, shade(P[spec["accent"]], 0.8))
    elif style == "hood":
        rect(out, fx + 2, fy + 3, fx + 6, fy + 7, (0, 0, 0, 0))
        for gy in range(2, 8):
            for gx in (0, 1, 6, 7):
                out.putpixel((fx + gx, fy + gy), P[spec["accent"]] if gy % 2 else shade(P[spec["accent"]], 0.88))
        band(out, HEAD["front"], 2, shade(P[spec["accent"]], 0.9))
        rect(out, fx + 3, fy + 7, fx + 5, fy + 8, shade(P[spec["base"]], 0.85))
    elif style == "mask":
        rect(out, fx + 1, fy + 3, fx + 7, fy + 7, (0, 0, 0, 0))
        for gy in (4, 5):
            for gx in (3, 4):
                out.putpixel((fx + gx, fy + gy), shade(P[spec["base"]], 1.12))
        band(out, HEAD["front"], 2, shade(P[spec["accent"]], 0.9))
        band(out, HEAD["front"], 7, shade(P[spec["base"]], 0.78))
    elif style == "balaclava":
        rect(out, fx + 1, fy + 3, fx + 7, fy + 5, (0, 0, 0, 0))
        band(out, HEAD["front"], 2, shade(P[spec["accent"]], 1.05))
        band(out, HEAD["sides"], 7, shade(P[spec["base"]], 0.82))
    elif style == "pilot":
        for face in ("right", "left"):
            cloth(out, HEAD[face], trim, rng, rows=set(range(3, 7)))
        band(out, HEAD["front"], 3, P["k"])
        for gx in (1, 3, 5):
            out.putpixel((fx + gx, fy + 3), P["e"])
        band(out, HEAD["front"], 2, shade(P[spec["base"]], 0.8), 2)
        for gx in (3, 4):
            out.putpixel((fx + gx, fy + 6), P["k"])
            out.putpixel((fx + gx, fy + 7), P["k"])
    elif style == "liner":
        band(out, HEAD["sides"], 2, shade(P[spec["accent"]], 1.05), 2, 1)
        for gx in (3, 4):
            out.putpixel((fx + gx, fy + 6), shade(P[spec["trim"]], 0.8))
            out.putpixel((fx + gx, fy + 7), shade(P[spec["trim"]], 0.8))


def worn_chest(out, rng, spec):
    style = spec["style"]
    coat = style in ("coat", "parka", "robe")
    body_rows = range(12) if coat else range(10)
    trim = weave(spec["trim"])
    fill_area(out, BODY["sides"], body_rows, spec, rng)
    if style == "vest":
        fill_area(out, ARM["sides"], range(3), spec, rng)
        cloth(out, ARM["sides"], weave(spec["accent"]), rng, rows={2})
    else:
        fill_area(out, ARM["sides"], range(10), spec, rng)
    cloth(out, BODY["top"], trim if style == "turtleneck" else weave(spec["base"]), rng)
    cloth(out, ARM["top"], weave(spec["base"]), rng)
    cloth(out, BODY["bottom"], trim, rng)
    fx, fy, _, _ = BODY["front"]
    # Collar and hem.
    if style == "turtleneck":
        for row in (0, 1):
            cloth(out, BODY["sides"], trim, rng, rows={row})
        band(out, ARM["sides"], 9, shade(P[spec["trim"]], 0.85))
    elif style in ("coat", "parka", "jacket"):
        cloth(out, BODY["sides"], weave(spec["accent"]) if style != "jacket" else trim, rng, rows={0, 1} if style != "jacket" else {0})
    else:
        band(out, BODY["sides"], 0, shade(P[spec["base"]], 0.78))
    band(out, BODY["sides"], max(body_rows), shade(P[spec["base"]], 0.82))
    if style != "vest":
        band(out, ARM["sides"], 9, shade(P[spec["base"]], 0.78))
    if style in ("coat", "parka"):
        # Fur hem and cuffs.
        last = max(body_rows)
        cloth(out, BODY["sides"], weave(spec["accent"]), rng, rows={last - 1, last})
        cloth(out, ARM["sides"], weave(spec["accent"]), rng, rows={9})
    # Buttons, zipper, belt, pockets, robe opening.
    if style in ("cardigan", "coat", "jacket", "parka", "henley"):
        rows = (1, 2) if style == "henley" else (3, 5, 7, 9)
        for row in rows:
            out.putpixel((fx + 4, fy + row), P["Y"])
            if (row // 2) % 2 == 0:
                out.putpixel((fx + 4, fy + row), P["Z"])
    if style == "vest":
        for row in range(1, 10):
            out.putpixel((fx + 4, fy + row), shade(P[spec["trim"]], 0.75))
        out.putpixel((fx + 4, fy + 1), P["Y"])
    if style in ("coat", "jacket", "parka", "robe"):
        band(out, BODY["sides"], 7, shade(P[spec["trim"]], 0.8))
        if style == "robe":
            band(out, BODY["sides"], 7, P[spec["accent"]])
            out.putpixel((fx + 5, fy + 6), P["w"])
            out.putpixel((fx + 5, fy + 7), shade(P["w"], 0.85))
            out.putpixel((fx + 6, fy + 6), P["w"])
        else:
            out.putpixel((fx + 3, fy + 7), P["Y"])
            out.putpixel((fx + 4, fy + 7), P["Z"])
    if style in ("coat", "parka", "jacket"):
        dark = shade(P[spec["base"]], 0.72)
        rect(out, fx + 1, fy + 9, fx + 2, fy + 10, dark)
        rect(out, fx + 6, fy + 9, fx + 7, fy + 10, dark)
    if style == "robe":
        rect(out, fx + 2, fy, fx + 6, fy + 2, (0, 0, 0, 0))
        rect(out, fx + 3, fy + 2, fx + 5, fy + 3, (0, 0, 0, 0))
        out.putpixel((fx + 4, fy + 3), (0, 0, 0, 0))


def worn_legs(out, rng, spec):
    style = spec["style"]
    trim = weave(spec["trim"])
    if style == "shorts":
        fill_area(out, LEG["sides"], range(7), spec, rng)
        band(out, LEG["sides"], 6, shade(P[spec["base"]], 0.78))
        cloth(out, BODY["sides"], weave(spec["base"]), rng, rows={9, 10, 11})
        band(out, BODY["sides"], 9, shade(P[spec["base"]], 0.78))
        cloth(out, BODY["bottom"], weave(spec["base"]), rng)
        return
    if style == "waders":
        fill_area(out, LEG["sides"], range(12), spec, rng)
        fill_area(out, BODY["sides"], range(12), spec, rng)
        band(out, LEG["sides"], 11, P["k"])
        band(out, BODY["sides"], 5, shade(P[spec["trim"]], 0.9))
        cloth(out, BODY["top"], trim, rng)
        cloth(out, BODY["bottom"], trim, rng)
        return
    fill_area(out, LEG["sides"], range(11), spec, rng)
    cloth(out, BODY["sides"], weave(spec["base"]) if spec["pattern"] != "quilt" else row_colors(spec, 9), rng, rows={9, 10, 11})
    band(out, BODY["sides"], 9, shade(P[spec["base"]], 0.78))
    cloth(out, BODY["bottom"], weave(spec["base"]), rng)
    band(out, LEG["sides"], 10, shade(P[spec["base"]], 0.8))
    if style == "longjohns":
        band(out, LEG["sides"], 8, shade(P[spec["base"]], 0.85), 2)
    if style == "ski":
        band(out, LEG["sides"], 5, shade(P[spec["trim"]], 1.0))
        x0, y0, _, _ = LEG["sides"]
        for gx in (0, 8):
            for gy in range(1, 9):
                out.putpixel((x0 + gx, y0 + gy), P["e"])
    if style == "bib":
        fill_area(out, BODY["sides"], range(9), spec, rng)
        fx, fy, _, _ = BODY["front"]
        for gx in (1, 6):
            for gy in range(0, 6):
                out.putpixel((fx + gx, fy + gy), shade(P[spec["trim"]], 0.85))
        out.putpixel((fx + 1, fy + 6), P["Y"])
        out.putpixel((fx + 6, fy + 6), P["Y"])
    if spec["id"] == "shepherd_wrap_legs":
        band(out, BODY["sides"], 9, P["M"])
    if spec["id"] == "fur_trousers":
        cloth(out, LEG["sides"], weave(spec["accent"]), rng, rows={10, 11})
    if spec["id"] == "sailor_trousers_warm":
        band(out, LEG["sides"], 10, P["w"])


def worn_feet(out, rng, spec):
    style = spec["style"]
    x0, y0, _, _ = LEG["sides"]
    fx = x0 + 4
    trim = weave(spec["trim"])
    if style in ("socks", "stockings"):
        start = 8 if style == "socks" else 6
        fill_area(out, LEG["sides"], range(start, 12), spec, rng)
        if spec["pattern"] == "stripes":
            cloth(out, LEG["sides"], weave(spec["accent"]), rng, rows={start + 1, start + 2})
        else:
            band(out, LEG["sides"], start, shade(P[spec["accent"]], 1.0))
            band(out, LEG["sides"], start + 1, shade(P[spec["accent"]], 0.85), 2)
        rect(out, fx, y0 + 10, fx + 4, y0 + 12, shade(P[spec["trim"]], 0.9))
        cloth(out, LEG["bottom"], trim, rng)
        return
    if style == "slippers":
        fill_area(out, LEG["sides"], range(9, 12), spec, rng)
        band(out, LEG["sides"], 11, P[spec["accent"]])
        out.putpixel((fx + 1, y0 + 9), P[spec["accent"]])
        out.putpixel((fx + 2, y0 + 9), shade(P[spec["accent"]], 0.85))
        cloth(out, LEG["bottom"], trim, rng)
        return
    if style == "sneakers":
        fill_area(out, LEG["sides"], range(8, 12), spec, rng)
        band(out, LEG["sides"], 9, P[spec["accent"]])
        band(out, LEG["sides"], 11, P["w"])
        out.putpixel((fx + 1, y0 + 8), P["e"])
        out.putpixel((fx + 2, y0 + 9), P["e"])
        rect(out, fx, y0 + 10, fx + 4, y0 + 11, shade(P[spec["trim"]], 0.9))
        cloth(out, LEG["bottom"], trim, rng)
        return
    # Boots of every cut.
    start = {"boots": 4, "boots_fur": 3, "boots_short": 6, "covers": 7, "waders_boots": 2}[style]
    fill_area(out, LEG["sides"], range(start, 12), spec, rng)
    if style == "boots_fur":
        cloth(out, LEG["sides"], weave(spec["accent"]), rng, rows={start, start + 1})
        band(out, LEG["sides"], start + 1, shade(P[spec["accent"]], 0.82))
    if style == "covers":
        band(out, LEG["sides"], start, shade(P[spec["trim"]], 0.9))
        out.putpixel((fx + 1, y0 + start), P["Y"])
    if style in ("boots", "boots_short", "boots_fur"):
        for row in range(start + 2, 10):
            out.putpixel((fx + 1 + row % 2, y0 + row), P["e"])
        band(out, LEG["sides"], start + 1, shade(P[spec["base"]], 0.78))
        rect(out, fx, y0 + 10, fx + 4, y0 + 12, shade(P[spec["trim"]], 0.85))
    band(out, LEG["sides"], 11, P["k"])
    cloth(out, LEG["bottom"], [P["k"], shade(P["k"], 1.3)], rng)


PAINTERS = {"HEAD": worn_head, "CHEST": worn_chest, "LEGS": worn_legs, "FEET": worn_feet}


# --------------------------------------------------------------------------- icons

def icon_pattern_color(spec, x, y, rng):
    base, accent = P[spec["base"]], P[spec["accent"]]
    pattern = spec["pattern"]
    if pattern == "stripes" and (y // 2) % 2:
        return accent if rng.random() < 0.8 else shade(accent, 0.9)
    if pattern == "check":
        return shade(base, 0.84) if ((x // 2) + (y // 2)) % 2 or rng.random() < 0.08 else shade(base, 1.06)
    if pattern == "quilt":
        return shade(base, 0.7) if y % 3 == 2 else (base if rng.random() < 0.85 else shade(base, 1.1))
    if pattern == "ribbed":
        return shade(base, 0.87) if x % 2 == 0 else base
    if pattern == "fur":
        roll = rng.random()
        return accent if roll < 0.25 else (shade(base, 1.16) if roll < 0.4 else base)
    if pattern == "leather":
        roll = rng.random()
        return shade(base, 0.82) if roll < 0.15 else (shade(base, 1.13) if roll < 0.23 else base)
    if pattern == "canvas":
        return shade(base, 1.07) if (x + y) % 2 == 0 and rng.random() < 0.5 else base
    if pattern == "net":
        return shade(base, 0.78) if (x % 2 == 0 or y % 2 == 0) else base
    roll = rng.random()
    return shade(base, 0.93) if roll < 0.12 else (shade(base, 1.09) if roll < 0.2 else base)


def fill_icon(rows, spec, rng):
    out = img(16, 16)
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch == ".":
                continue
            if ch == "#":
                color = icon_pattern_color(spec, x, y, rng)
            elif ch == "A":
                color = P[spec["accent"]] if rng.random() < 0.85 else shade(P[spec["accent"]], 0.9)
            elif ch == "D":
                color = P[spec["trim"]] if rng.random() < 0.85 else shade(P[spec["trim"]], 0.88)
            elif ch == "L":
                color = shade(P[spec["accent"]], 1.18)
            else:  # Y brass
                color = P["Y"]
            out.putpixel((x, y), color)
    return out


def edit(rows, changes):
    rows = [list(r) for r in rows]
    for (x, y), ch in changes.items():
        rows[y][x] = ch
    return ["".join(r) for r in rows]


def head_mask(spec):
    style = spec["style"]
    cap = [
        "................",
        "................",
        ".....######.....",
        "....########....",
        "...##########...",
        "...##########...",
        "...##########...",
        "...AAAAAAAAAA...",
        "...AAAAAAAAAA...",
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
    ]
    if style == "cap":
        return cap
    if style == "beanie":
        return edit(cap, {(7, 0): "L", (8, 0): "L", (6, 1): "L", (7, 1): "L", (8, 1): "L", (9, 1): "L", (7, 2): "L"})
    if style == "nightcap":
        rows = list(cap)
        rows[1] = "...........LL..."
        rows[2] = "......######L..."
        rows[3] = ".....########..."
        return rows
    if style == "earflaps":
        rows = list(cap)
        for y in (9, 10, 11):
            rows[y] = "..AA........AA.."
        rows[7] = "...##########..."
        rows[8] = "...AAAAAAAAAA..."
        return rows
    if style == "furcap":
        rows = list(cap)
        rows[7] = "...##########..."
        return rows
    if style == "hood":
        return [
            "................",
            "................",
            ".....######.....",
            "....########....",
            "...##########...",
            "..############..",
            "..AA........AA..",
            "..AA........AA..",
            "..AA........AA..",
            "..AA........AA..",
            "..AAAAAAAAAAAA..",
            "................",
            "................",
            "................",
            "................",
            "................",
        ]
    if style == "balaclava":
        rows = list(cap)
        rows[7] = "....##....##...."
        rows[8] = "....##....##...."
        rows[9] = "...##########..."
        rows[10] = "...AAAAAAAAAA..."
        return rows
    if style == "mask":
        rows = list(cap)
        rows[7] = "...##......##..."
        rows[8] = "...##..##..##..."
        rows[9] = "...##..##..##..."
        rows[10] = "...##......##..."
        rows[11] = "...AAAAAAAAAA..."
        return rows
    if style == "peakcap":
        rows = list(cap)
        rows[9] = "....DDDDDDDD...."
        rows[10] = "......DDDD......"
        return rows
    if style == "flatcap":
        rows = list(cap)
        rows[2] = "................"
        rows[3] = "....########...."
        rows[6] = "..AAAAAAAAAAAA.."
        rows[7] = "..AAAAAAAAAAAA.."
        rows[8] = ".....DDDDDDDD..."
        return rows
    if style == "bandana":
        rows = list(cap)
        rows[2] = "................"
        rows[3] = "................"
        rows[6] = "..AAAAAAAAAAAA.."
        rows[7] = "..AAAAAAAAAAAA.."
        rows[8] = "..AAAAAAAAAAAA.."
        rows[9] = ".............L.."
        rows[10] = ".............A.."
        return rows
    if style == "pilot":
        rows = edit(cap, {(5, 5): "L", (8, 5): "L", (2, 6): "D", (3, 6): "D", (12, 6): "D", (13, 6): "D",
                          (2, 7): "D", (13, 7): "D", (7, 9): "D", (8, 9): "D"})
        rows[5] = "...#DDDDDDDD#..."
        return rows
    if style == "liner":
        return edit(cap, {(7, 9): "D", (8, 9): "D", (7, 2): "A", (8, 2): "A", (7, 3): "A", (8, 3): "A"})
    return cap


def chest_mask(spec):
    style = spec["style"]
    rows = [
        "................",
        "................",
        ".....AAAAAA.....",
        "....########....",
        "..############..",
        ".##############.",
        ".##.########.##.",
        ".##.########.##.",
        ".##.########.##.",
        ".##.########.##.",
        ".DDD########DDD.",
        "....########....",
        "....DDDDDDDD....",
        "................",
        "................",
        "................",
    ]
    if style == "turtleneck":
        rows[1] = ".....AAAAAA....."
        rows[2] = ".....AAAAAA....."
    if style == "vest":
        rows = edit(rows, {(x, y): "." for y in range(6, 11) for x in (1, 2, 13, 14)})
        rows[10] = "....########...."
        rows = edit(rows, {(7, y): "D" for y in range(4, 13)})
        rows[4] = rows[4][:7] + "Y" + rows[4][8:]
    if style == "robe":
        rows = edit(rows, {(7, 3): ".", (8, 3): ".", (7, 4): ".", (8, 4): ".", (7, 5): "."})
        rows[9] = ".##.DDDDDDDD.##."
        rows[10] = ".DDD#DDLLDD#DDD."
    if style in ("cardigan", "coat", "jacket", "parka", "henley"):
        btn_rows = (3, 4) if style == "henley" else (4, 6, 8, 10)
        rows = edit(rows, {(8, y): "Y" for y in btn_rows})
    if style in ("coat", "jacket", "parka"):
        rows[9] = ".##.DDDDDDDD.##."
        rows = edit(rows, {(7, 9): "Y", (8, 9): "Y", (5, 10): "D", (10, 10): "D"})
    if style in ("coat", "parka"):
        rows[2] = ".....AAAAAA....."
        rows[13] = "....AAAAAAAA...."
        rows[10] = ".AAA########AAA."
    return rows


def legs_mask(spec):
    style = spec["style"]
    rows = [
        "................",
        "................",
        "....DDDDDDDD....",
        "....########....",
        "....########....",
        "....########....",
        "....########....",
        "....###..###....",
        "....###..###....",
        "....###..###....",
        "....###..###....",
        "....###..###....",
        "....AAA..AAA....",
        "....#D#..#D#....",
        "................",
        "................",
    ]
    if style == "shorts":
        rows[7] = "....AAA..AAA...."
        for y in range(8, 14):
            rows[y] = "................"
    if style == "bib":
        rows[0] = ".....A....A....."
        rows[1] = "....########...."
        rows[2] = "....##Y####Y#..."
        rows[2] = "....#Y######Y#.."[:16].ljust(16, ".")
    if style == "waders":
        for y in range(7, 12):
            rows[y] = "....########...."
        rows[12] = "....DDDDDDDD...."
        rows[13] = "....DDDDDDDD...."
    if style == "ski":
        rows = edit(rows, {(4, y): "A" for y in range(4, 11)} | {(11, y): "A" for y in range(4, 11)} |
                         {(x, 8): "D" for x in (4, 5, 6, 9, 10, 11)})
    if spec["id"] == "shepherd_wrap_legs":
        rows[3] = "....AAAAAAAA...."
    if spec["id"] == "fur_trousers":
        rows[13] = "....AAAA.AAAA..."[:16].ljust(16, ".")
        rows[13] = "....AAA..AAA...."
    return rows


def feet_mask(spec):
    style = spec["style"]
    sock = [
        "................",
        "................",
        "...AAA....AAA...",
        "...###....###...",
        "...AAA....AAA...",
        "...###....###...",
        "...#D#....#D#...",
        "...###....###...",
        "...#D#....#D#...",
        "...###....###...",
        "...####...####..",
        "...D####..D####.",
        "....DDDD...DDDD.",
        "................",
        "................",
        "................",
    ]
    boot = [
        "................",
        "................",
        "...AAA....AAA...",
        "...###....###...",
        "...#L#....#L#...",
        "...#L#....#L#...",
        "...##L....##L...",
        "...#L#....#L#...",
        "...###....###...",
        "...###....###...",
        "..####...####...",
        ".#####..#####...",
        ".DDDDD..DDDDD...",
        ".DDDDD..DDDDD...",
        "................",
        "................",
    ]
    if style in ("socks", "stockings"):
        return sock
    if style == "slippers":
        rows = ["................"] * 16
        rows[10] = "..#####...#####."
        rows[11] = "..#####...#####."
        rows[12] = "..AAAAA...AAAAA."
        rows[13] = "..DDDDD...DDDDD."
        return edit(rows, {(4, 10): "A", (11, 10): "A"})
    if style == "sneakers":
        rows = ["................"] * 16
        rows[8] = "...####....####."
        rows[9] = "...AAAA....AAAA."
        rows[10] = "..#####...#####."
        rows[11] = "..#####...#####."
        rows[12] = "..LLLLL...LLLLL."
        rows[13] = "..LLLLL...LLLLL."
        return edit(rows, {(4, 8): "L", (11, 8): "L", (5, 11): "D", (6, 11): "D", (12, 11): "D", (13, 11): "D"})
    rows = list(boot)
    if style == "boots_short":
        for y in (2, 3, 4):
            rows[y] = "................"
        rows[5] = "...AAA....AAA..."
    if style == "boots_fur":
        rows[3] = "...AAA....AAA..."
        rows[4] = "...AAA....AAA..."
    if style == "waders_boots":
        rows[2] = "...DDD....DDD..."
        rows = [r.replace("L", "#") for r in rows]
    if style == "covers":
        for y in range(2, 8):
            rows[y] = "................"
        rows[8] = "...AAA....AAA..."
        rows = edit(rows, {(4, 8): "Y", (11, 8): "Y"})
        rows = [r.replace("L", "#") for r in rows]
    return rows


ICON_MASKS = {"HEAD": head_mask, "CHEST": chest_mask, "LEGS": legs_mask, "FEET": feet_mask}


# --------------------------------------------------------------------------- game data

SHAPES = {
    "boots": ["M M", "M M"],
    "leggings": ["MMM", "M M", "M M"],
    "chestplate": ["M M", "MMM", "MMM"],
    "helmet": ["MMM", "M M"],
}
SHAPE_SLOTS = {
    "boots": [(0, 0), (0, 2), (1, 0), (1, 2)],
    "leggings": [(0, 0), (0, 1), (0, 2), (1, 0), (1, 2), (2, 0), (2, 2)],
    "chestplate": [(0, 0), (0, 2), (1, 0), (1, 1), (1, 2), (2, 0), (2, 1), (2, 2)],
    "helmet": [(0, 0), (0, 1), (0, 2), (1, 0), (1, 2)],
}
PART_SHAPE = {"HEAD": "helmet", "CHEST": "chestplate", "LEGS": "leggings", "FEET": "boots"}


def write_json(path, payload):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w") as handle:
        json.dump(payload, handle, indent=2)
        handle.write("\n")


def game_data(spec):
    gid = spec["id"]
    model = {"parent": "minecraft:item/generated", "textures": {"layer0": "zimovka:item/" + gid}}
    write_json(os.path.join(ASSETS, "models", "item", gid + ".json"), model)

    insulator = {
        "type": "armor",
        "item": {"items": ["zimovka:" + gid]},
        "insulation": {"cold": spec["cold"], "heat": 0},
    }
    write_json(os.path.join(DATA, "cold_sweat", "item", "insulator", gid + ".json"), insulator)

    shape = PART_SHAPE[spec["part"]]
    pattern = [list(r) for r in SHAPES[shape]]
    key = {"M": {"item": "minecraft:" + spec["mat"]}}
    if spec["mat2"]:
        row, col = SHAPE_SLOTS[shape][spec["pos"]]
        pattern[row][col] = "A"
        key["A"] = {"item": "minecraft:" + spec["mat2"]}
    recipe = {
        "type": "minecraft:crafting_shaped",
        "category": "equipment",
        "pattern": ["".join(r) for r in pattern],
        "key": key,
        "result": {"item": "zimovka:" + gid},
    }
    write_json(os.path.join(DATA, "recipes", gid + ".json"), recipe)

    advancement = {
        "parent": "minecraft:recipes/root",
        "criteria": {
            "has_the_recipe": {
                "trigger": "minecraft:recipe_unlocked",
                "conditions": {"recipe": "zimovka:" + gid},
            },
            "has_ingredient": {
                "trigger": "minecraft:inventory_changed",
                "conditions": {"items": [{"item": "minecraft:" + spec["mat"]}]},
            },
        },
        "requirements": [["has_the_recipe", "has_ingredient"]],
        "rewards": {"recipes": ["zimovka:" + gid]},
    }
    write_json(os.path.join(DATA, "advancements", "recipes", "misc", gid + ".json"), advancement)
    return " ".join("".join(r) for r in pattern), spec["mat"], spec["mat2"], spec["pos"]


def check_recipes(keys):
    """No two recipes (ours, or against the kept first-wave ones) may match the same grid."""
    seen = {}
    for gid, (pattern, mat, mat2, pos) in keys.items():
        signature = (pattern, mat, mat2, pos)
        assert signature not in seen, f"duplicate recipe for {gid} and {seen.get(signature)}"
        seen[signature] = gid
    # Against the kept recipes: same shape and every slot compatible (wool tag covers all wools).
    wool = {c + "_wool" for c in ("white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
                                   "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black")}
    kept = ("balaclava", "striped_shirt", "long_johns", "wool_socks", "ushanka", "sweater", "padded_trousers",
            "felt_boots", "knit_cap", "flannel_shirt", "fur_hood", "winter_coat", "snow_pants", "winter_boots")
    for gid in kept:
        with open(os.path.join(DATA, "recipes", gid + ".json")) as handle:
            recipe = json.load(handle)
        rows = recipe["pattern"]
        width = max(len(r) for r in rows)
        grid = {}
        for y, row in enumerate(rows):
            for x, ch in enumerate(row):
                if ch != " ":
                    grid[(y, x)] = recipe["key"][ch]
        for new_id, (pattern, mat, mat2, pos) in keys.items():
            prows = pattern.split()
            ngrid = {}
            for y, row in enumerate(prows):
                for x, ch in enumerate(row):
                    if ch != " ":
                        ngrid[(y, x)] = mat2 if ch == "A" else mat
            if set(ngrid) != set(grid):
                continue
            def matches(ingredient, item):
                if "item" in ingredient:
                    return ingredient["item"] == "minecraft:" + item
                tag = ingredient["tag"].split(":")[-1]
                return tag == "wool" and item in wool
            if all(matches(grid[cell], ngrid[cell]) for cell in grid):
                print(f"WARNING: recipe {new_id} collides with kept recipe {gid}")


def generate():
    assert len(SPECS) == 90, len(SPECS)
    ids = [s["id"] for s in SPECS]
    assert len(set(ids)) == 90
    garment_java = open(os.path.join(os.path.dirname(os.path.abspath(__file__)),
                                     "..", "src", "main", "java", "com", "zimovka", "clothing", "Garment.java")).read()
    for gid in ids:
        assert gid.upper() + "(" in garment_java, gid

    keys = {}
    for index, spec in enumerate(SPECS):
        rng = random.Random(900 + index)
        worn = img(64, 32)
        PAINTERS[spec["part"]](worn, rng, spec)
        slim_sleeve(worn)
        save(worn, "textures", "models", "clothing", spec["id"] + ".png")
        icon_rows = ICON_MASKS[spec["part"]](spec)
        assert len(icon_rows) == 16 and all(len(r) == 16 for r in icon_rows), (spec["id"], [len(r) for r in icon_rows])
        save(outline(fill_icon(icon_rows, spec, rng)), "textures", "item", spec["id"] + ".png")
        keys[spec["id"]] = game_data(spec)
    check_recipes(keys)
    print("wave 3 done: 90 garments (worn textures, icons, models, recipes, advancements, insulators)")


if __name__ == "__main__":
    generate()
