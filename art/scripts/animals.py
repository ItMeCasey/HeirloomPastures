"""Paints every Pastures coat. Run from anywhere: python art/scripts/animals.py

Vanilla animals keep vanilla's model: only the texture's outline (where the faces sit) and its features (eyes, snout,
hooves) come from the vanilla file; the coat colors, markings and grain are painted here. New animals get their own
box models (art/models/<animal>.json) and textures. art/sheets/animals_*.png show them all.
"""
import colorsys
import io
import json
import random
import zipfile
from pathlib import Path

from PIL import Image, ImageDraw

ART = Path(__file__).resolve().parent.parent
JAR = zipfile.ZipFile(Path.home() / ".gradle/caches/fabric-loom/26.3/minecraft-client.jar")


def rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def shade(color, f):
    return tuple(max(0, min(255, int(c * f))) for c in color)


def lum(p):
    return .3 * p[0] + .6 * p[1] + .1 * p[2]


def vanilla(path):
    return Image.open(io.BytesIO(JAR.read(f"assets/minecraft/textures/entity/{path}.png"))).convert("RGBA")


def marks(pattern, w, h, seed):
    """The set of pixels that take the second color."""
    r = random.Random(seed)
    out = set()
    if pattern == "patches":
        for _ in range(w * h // 110):
            cx, cy = r.randrange(w), r.randrange(h)
            for _ in range(r.randint(8, 34)):
                out.add((cx % w, cy % h))
                cx, cy = cx + r.choice((-1, 0, 1)), cy + r.choice((-1, 0, 1))
    elif pattern == "spots":
        for _ in range(w * h // 45):
            x, y = r.randrange(w), r.randrange(h)
            out |= {(x, y), (x + 1, y), (x, y + 1)} if r.random() < .5 else {(x, y)}
    elif pattern == "speckle":
        out = {(x, y) for x in range(w) for y in range(h) if r.random() < .2}
    elif pattern == "stripes":
        out = {(x, y) for x in range(w) for y in range(h) if (y + (x // 3) % 2) % 5 < 2}
    elif pattern == "belt":
        out = {(x, y) for x in range(w) for y in range(h) if 26 <= x % 64 < 38}
    elif pattern == "belly":
        out = {(x, y) for x in range(w) for y in range(h) if (y % 16) > 10}
    return out


def recolor(source, coat, mark, pattern, seed, accent=None):
    """coat/mark are hex colors. accent repaints the pink or colored features (udder, snout, comb)."""
    im = vanilla(source)
    w, h = im.size
    px = im.load()
    solid = [(x, y) for y in range(h) for x in range(w) if px[x, y][3]]
    median = sorted(lum(px[p]) for p in solid)[len(solid) // 2]
    spots = marks(pattern, w, h, seed)
    r = random.Random(seed + 1)
    species = source.split("/")[0]
    for x, y in solid:
        p = px[x, y]
        hue, sat, val = colorsys.rgb_to_hsv(*[c / 255 for c in p[:3]])
        light = lum(p)
        if light < 28 or (light > 245 and species in ("pig", "horse")):
            continue  # eyes, nostrils and the darkest hoof pixels stay
        feature = ((hue > .9 or hue < .03) and sat > .2 and light > 110) and species not in ("pig", "cow")
        if species == "cow" and (hue > .9 or hue < .03) and light > 140 and sat < .5:
            feature = True
        if species == "chicken" and sat > .45:
            feature = True
        if feature:
            if accent:
                px[x, y] = shade(rgb(accent), light / 170) + (p[3],)
            continue
        if species in ("cow",) and sat < .2 and 90 < light < 215:
            light = median  # flatten vanilla's own patches so only the new markings show
        grain = 1 + (light - median) / 420 + r.choice((-.045, 0, 0, .045))
        base = rgb(mark) if (x, y) in spots else rgb(coat)
        px[x, y] = shade(base, grain) + (p[3],)
    return im


# animal: (vanilla texture, [(breed, coat, mark, pattern, accent)]); the last breed is the rare coat
VANILLA = {
    "cattle": ("cow/cow_temperate", [("holstein", "f2efe8", "1f1d1d", "patches", None), ("hereford", "9a3a20", "f0e6d6", "belly", None),
                                     ("highland", "b5651d", "8c4a14", "stripes", None), ("blue_roan", "7d8694", "d6dbe2", "speckle", None)]),
    "sheep": ("sheep/sheep", [("merino", "e8d2b8", "caa98a", "speckle", None), ("suffolk", "3a2e28", "e8e0d4", "none", None),
                              ("jacob", "e6dccc", "4a3628", "patches", None), ("golden", "f2c84a", "fff0b0", "speckle", None)]),
    "sheep_fleece": ("sheep/sheep_wool", [("merino", "f6efdf", "e4d8c0", "speckle", None), ("suffolk", "d8d4cc", "c2beb6", "speckle", None),
                                          ("jacob", "ece4d4", "55402f", "patches", None), ("golden", "f7d35a", "fff2b8", "speckle", None)]),
    "pig": ("pig/pig_temperate", [("berkshire", "34282c", "e8ded8", "patches", None), ("tamworth", "c06530", "a34f20", "speckle", None),
                                  ("saddleback", "2e2628", "eca8a4", "belt", None), ("golden_truffler", "e8b83c", "8a5a18", "spots", None)]),
    "chicken": ("chicken/chicken_temperate", [("leghorn", "f6f4ee", "e2ded4", "speckle", "d8261c"),
                                              ("rhode_red", "8e3018", "5c1c0e", "speckle", "d8261c"),
                                              ("barred_rock", "d8d8d8", "303034", "stripes", "d8261c"),
                                              ("silver_crest", "b8c8e0", "f4f8ff", "spots", "8a3ab0")]),
    "rabbit": ("rabbit/rabbit_brown", [("flemish", "8a8078", "6e645c", "speckle", None), ("rex", "a0502c", "7c3a1c", "speckle", None),
                                       ("angora", "eee8e0", "d4ccc2", "patches", None), ("harlequin", "e89030", "2c2420", "patches", None)]),
    "goat": ("goat/goat", [("saanen", "f4f1ea", "ddd8cc", "speckle", None), ("toggenburg", "8c6b4e", "e8e0d2", "belly", None),
                           ("nubian", "4a2c1c", "c89868", "patches", None), ("moonlit", "56618c", "cfd8ff", "spots", None)]),
    "horse": ("horse/horse_brown", [("draft", "7a4a26", "e8dcc8", "belly", None), ("appaloosa", "d8d0c4", "4a342a", "spots", None),
                                    ("palomino", "d8a050", "f4e4b8", "speckle", None), ("pearl", "d8dcea", "f6d8ec", "patches", None)]),
    "bee": ("bee/bee", [("italian", "f0b428", "4a2a12", "none", None), ("carniolan", "9a8060", "34261c", "speckle", None),
                        ("buckfast", "d8742c", "4a2010", "none", None), ("frost", "a8d8f0", "3a5a80", "speckle", None)]),
    "carp": ("fish/salmon", [("common_carp", "8a7438", "5e4c22", "speckle", None), ("mirror_carp", "a89c78", "e0d8b8", "patches", None),
                             ("grass_carp", "6c8050", "48582e", "speckle", None), ("koi", "f4f0e8", "e85a14", "patches", None)]),
    "trout": ("fish/cod", [("brook", "5c6a3c", "e8b060", "spots", None), ("rainbow", "8aa0a8", "d8586c", "stripes", None),
                           ("brown", "96743c", "3c2c18", "spots", None), ("golden_trout", "f0c040", "fff0a0", "spots", None)]),
    "mooshroom": ("cow/mooshroom_red", [("crimson", "9a1428", "e8e0e0", "patches", "d0a0a0"), ("chanterelle", "d8901c", "f8d880", "patches", None),
                                        ("morel", "6a4c34", "c8b090", "speckle", None), ("glowcap", "1c7a78", "8cf4d8", "spots", None)]),
}

# new animals: boxes are (part, width, height, depth, x, y, z, paint). y is up, the animal faces -z.
def biped(body, head, beak, leg_h, neck_h=0):
    bw, bh, bd = body
    hw, hh, hd = head
    top = leg_h + bh
    boxes = [("leg_left", 1, leg_h, 1, -bw / 4 - .5, 0, 0, "leg"), ("leg_right", 1, leg_h, 1, bw / 4 - .5, 0, 0, "leg"),
             ("body", bw, bh, bd, -bw / 2, leg_h, -bd / 2, "coat"), ("tail", max(2, bw - 3), 2, 2, -max(2, bw - 3) / 2, top - 2, bd / 2, "mark"),
             ("wing_left", 1, bh - 2, bd - 2, -bw / 2 - 1, leg_h + 1, -bd / 2 + 1, "wing"), ("wing_right", 1, bh - 2, bd - 2, bw / 2, leg_h + 1, -bd / 2 + 1, "wing")]
    if neck_h:
        boxes.append(("neck", 2, neck_h, 2, -1, top - 2, -bd / 2 - 1, "head"))
    hy = top - 2 + neck_h if neck_h else top - 1
    boxes += [("head", hw, hh, hd, -hw / 2, hy, -bd / 2 - hd + 2, "head"), ("beak", 2, 1, 2, -1, hy + 1, -bd / 2 - hd, "beak")]
    return boxes


def quadruped(body, head, leg, neck_h=0):
    bw, bh, bd = body
    hw, hh, hd = head
    lw, lh = leg
    boxes = [(f"leg_{n}", lw, lh, lw, x, 0, z, "leg") for n, x, z in (("front_left", -bw / 2, -bd / 2), ("front_right", bw / 2 - lw, -bd / 2),
                                                                     ("back_left", -bw / 2, bd / 2 - lw), ("back_right", bw / 2 - lw, bd / 2 - lw))]
    boxes.append(("body", bw, bh, bd, -bw / 2, lh, -bd / 2, "coat"))
    top = lh + bh
    if neck_h:
        boxes.append(("neck", 4, neck_h, 4, -2, top - 3, -bd / 2 - 1, "coat"))
    hy = top - 3 + neck_h
    boxes.append(("head", hw, hh, hd, -hw / 2, hy, -bd / 2 - hd + 2, "head"))
    boxes.append(("tail", 2, 3, 1, -1, top - 4, bd / 2, "mark"))
    return boxes, (hw, hh, hd, hy, -bd / 2 - hd + 2)


def with_extras(made, horns=False, antlers=False, ears=False):
    boxes, (hw, hh, hd, hy, hz) = made
    z = hz + hd - 2
    if horns:
        boxes += [("horn_left", 4, 2, 2, -hw / 2 - 4, hy + hh - 2, z, "horn"), ("horn_right", 4, 2, 2, hw / 2, hy + hh - 2, z, "horn")]
    if antlers:
        for name, x in (("antler_left", -hw / 2), ("antler_right", hw / 2 - 1)):
            boxes += [(name, 1, 5, 1, x, hy + hh, z, "horn"), (name + "_tine", 1, 1, 3, x, hy + hh + 3, z - 3, "horn")]
    if ears:
        boxes += [("ear_left", 1, 3, 2, -hw / 2, hy + hh, z, "coat"), ("ear_right", 1, 3, 2, hw / 2 - 1, hy + hh, z, "coat")]
    return boxes


SNAIL = [("foot", 4, 2, 10, -2, 0, -5, "head"), ("shell", 6, 7, 6, -3, 2, -2, "coat"), ("whorl", 7, 3, 3, -3.5, 4, -.5, "mark"),
         ("neck", 4, 3, 3, -2, 2, -5, "head"), ("stalk_left", 1, 3, 1, -2, 5, -5, "head"), ("stalk_right", 1, 3, 1, 1, 5, -5, "head")]
CRAYFISH = [("body", 6, 3, 7, -3, 1, -3, "coat"), ("tail", 4, 2, 4, -2, 1, 4, "mark"), ("fan", 6, 1, 2, -3, 1, 8, "coat"),
            ("claw_left", 3, 2, 4, -6, 1, -7, "coat"), ("claw_right", 3, 2, 4, 3, 1, -7, "coat"),
            ("eye_left", 1, 2, 1, -2, 4, -3, "head"), ("eye_right", 1, 2, 1, 1, 4, -3, "head")] + [
    (f"leg_{i}_{s}", 2, 1, 1, x, 0, -2 + i * 2, "leg") for i in range(3) for s, x in (("l", -5), ("r", 3))]
SILKWORM = [(f"segment_{i}", 4 - (i % 2), 3 - (i % 2), 3, -(4 - (i % 2)) / 2, 0, -6 + i * 3, "coat" if i % 2 == 0 else "mark") for i in range(4)] + [
    ("head", 3, 3, 2, -1.5, 0, -8, "head")]

NEW = {
    "duck": (biped((6, 5, 8), (4, 4, 4), None, 2), [("pekin", "f8f6ee", "e8e4d8", "speckle"), ("khaki", "a8865c", "6e5436", "speckle"),
                                                      ("rouen", "8a6a4a", "d8c8a8", "patches"), ("mandarin", "d8702c", "2c5c78", "patches")],
             "f0a018", "e89020", "1f6a3c"),
    "goose": (biped((8, 6, 10), (4, 4, 4), None, 3, neck_h=5), [("embden", "f8f8f4", "e4e4dc", "speckle"), ("toulouse", "8c8a84", "d8d6d0", "belly"),
                                                                  ("sebastopol", "f4f0e4", "d8d0bc", "stripes"), ("golden_goose", "f4c430", "fff098", "speckle")],
              "f08a18", "e87c10", None),
    "turkey": (biped((8, 8, 9), (3, 4, 3), None, 4, neck_h=3), [("bronze", "5a3a20", "c08838", "stripes"), ("bourbon_red", "8c3416", "f0e8dc", "belly"),
                                                                  ("narragansett", "4c4a48", "d0ccc4", "stripes"), ("royal_palm", "f4f2ec", "26242a", "stripes")],
               "c8a050", "b08868", "c02c24"),
    "quail": (biped((5, 4, 5), (3, 3, 3), None, 1), [("coturnix", "a07c4c", "4a3418", "stripes"), ("bobwhite", "8a5430", "f0e4cc", "spots"),
                                                       ("button", "5c6478", "2c2c38", "speckle"), ("snowy", "f0f0f4", "c8cce0", "spots")],
              "70604c", "b89878", None),
    "water_buffalo": (with_extras(quadruped((12, 10, 16), (7, 7, 6), (4, 8)), horns=True),
                      [("murrah", "26242a", "3c3a40", "speckle"), ("swamp", "6a6660", "8c8880", "speckle"), ("carabao", "7c5c48", "c8b098", "belly"),
                       ("white_buffalo", "e8e0d4", "d4c8b8", "speckle")], "2a2420", "d8c8a0", None),
    "alpaca": (with_extras(quadruped((8, 9, 11), (5, 5, 5), (3, 7), neck_h=8), ears=True),
               [("huacaya", "f0e6d2", "dccfb4", "speckle"), ("fawn", "c89458", "a87840", "speckle"), ("black_alpaca", "34282a", "4a3c3c", "speckle"),
                ("rose_grey", "c8a8ac", "e8d8d8", "patches")], "8c7058", None, None),
    "deer": (with_extras(quadruped((7, 8, 13), (5, 5, 6), (2, 9), neck_h=5), antlers=True, ears=True),
             [("red_deer", "9a5028", "d8b890", "belly"), ("fallow", "b87c40", "f4ead8", "spots"), ("sika", "5c4030", "d8ccb8", "spots"),
              ("white_hart", "f4f2ec", "dcd8cc", "speckle")], "3c2c20", "cbb894", None),
    "snail": (SNAIL, [("garden", "9a6a34", "5c3c1c", "stripes"), ("roman", "d8c094", "a08858", "stripes"), ("grove", "e8d040", "4c2c14", "stripes"),
                      ("opal", "98d8d0", "e0a8e8", "patches")], "a89c80", None, "c8bca0"),
    "crayfish": (CRAYFISH, [("signal", "8a3a24", "5c2414", "speckle"), ("marron", "3c4a2c", "26301c", "speckle"), ("yabby", "4a6478", "2c4052", "speckle"),
                            ("blue_crayfish", "2458d8", "78a8f8", "spots")], "8a3a24", None, "181418"),
    "silkworm": (SILKWORM, [("white_silkworm", "f4f0e4", "dcd4c0", "speckle"), ("zebra", "e8e4d8", "38343c", "stripes"), ("tiger_silkworm", "e8b848", "6a3c14", "stripes"),
                            ("jade", "b0e0a0", "f8d868", "spots")], "6c5c48", None, "8a7860"),
}


def unwrap(boxes, size=128):
    """Vanilla box UV layout, packed in shelves."""
    placed, x, y, shelf = [], 0, 0, 0
    for name, w, h, d, px_, py, pz, paint in boxes:
        uw, uh = 2 * (d + w), d + h
        if x + uw > size:
            x, y, shelf = 0, y + shelf, 0
        placed.append({"part": name, "size": [w, h, d], "origin": [px_, py, pz], "uv": [x, y], "paint": paint})
        x, shelf = x + uw, max(shelf, uh)
    assert y + shelf <= size, "texture too small"
    return placed


def faces(box):
    """name -> (x, y, width, height) in the texture."""
    w, h, d = box["size"]
    u, v = box["uv"]
    return {"up": (u + d, v, w, d), "down": (u + d + w, v, w, d), "right": (u, v + d, d, h), "north": (u + d, v + d, w, h),
            "left": (u + d + w, v + d, d, h), "south": (u + d + w + d, v + d, w, h)}


def paint_model(boxes, breed, leg, beak, head, seed):
    _, coat, mark, pattern = breed
    im = Image.new("RGBA", (128, 128))
    px = im.load()
    spots = marks(pattern, 128, 128, seed)
    r = random.Random(seed + 2)
    for box in boxes:
        kind = box["paint"]
        for face, (x0, y0, w, h) in faces(box).items():
            f = {"up": 1.06, "down": .8, "north": 1.0, "south": .92, "left": .9, "right": .9}[face]
            for y in range(y0, y0 + h):
                for x in range(x0, x0 + w):
                    if kind == "leg":
                        color = rgb(leg)
                    elif kind in ("beak", "horn"):
                        color = rgb(beak or "d8c8a0")
                    elif kind == "mark":
                        color = rgb(mark)
                    elif kind == "wing":
                        color = shade(rgb(coat), .86) if (x, y) not in spots else rgb(mark)
                    elif kind == "head" and head:
                        color = rgb(head)
                    else:
                        color = rgb(mark) if (x, y) in spots else rgb(coat)
                    edge = .9 if (y == y0 + h - 1 and h > 2) else 1
                    px[x, y] = shade(color, f * edge * (1 + r.choice((-.05, 0, 0, .05)))) + (255,)
        if box["part"] == "head":
            x0, y0, w, h = faces(box)["north"]
            row = y0 + max(0, h // 2 - 1)
            for x in (x0, x0 + w - 1):
                px[x, row] = (20, 16, 16, 255)
            for face, at in (("left", 0), ("right", -1)):
                fx, fy, fw, _ = faces(box)[face]
                px[fx + (1 if at == 0 else fw - 2), fy + max(0, h // 2 - 1)] = (20, 16, 16, 255)
    return im


def render(boxes, tex, scale=7):
    """A three-quarter preview: front, left side and top of every box, back to front."""
    out = Image.new("RGBA", (240, 240))
    def project(x, y, z):
        return (120 + (-x * .8 + z * .6) * scale, 190 - (y + (x * .6 + z * .8) * .42) * scale)
    px = tex.load()
    def nearness(b):
        cx, cy, cz = (o + s / 2 for o, s in zip(b["origin"], b["size"]))
        return cy * .42 - (cx * .6 + cz * .8)
    for box in sorted(boxes, key=nearness):
        (w, h, d), (ox, oy, oz) = box["size"], box["origin"]
        f = faces(box)
        layout = {"north": lambda i, j, fw, fh: (ox + i, oy + fh - j, oz),
                  "right": lambda i, j, fw, fh: (ox, oy + fh - j, oz + d - i),
                  "up": lambda i, j, fw, fh: (ox + i, oy + h, oz + j)}
        draw = ImageDraw.Draw(out)
        for face, at in layout.items():
            x0, y0, fw, fh = f[face]
            for j in range(fh):
                for i in range(fw):
                    quad = [project(*at(i + a, j + b, fw, fh)) for a, b in ((0, 0), (1, 0), (1, 1), (0, 1))]
                    draw.polygon(quad, fill=px[x0 + i, y0 + j])
    return out


def sheet(name, rows):
    """rows: [(label, [images])]"""
    cell = 260
    im = Image.new("RGBA", (130 + cell * 4, cell * len(rows)), (86, 88, 108, 255))
    draw = ImageDraw.Draw(im)
    for j, (label, images) in enumerate(rows):
        draw.text((8, j * cell + cell // 2), label, fill="white")
        for i, (breed, tile) in enumerate(images):
            im.alpha_composite(tile, (130 + i * cell, j * cell))
            draw.text((134 + i * cell, j * cell + cell - 14), breed + (" (rare)" if i == 3 else ""), fill="white")
    (ART / "sheets").mkdir(exist_ok=True)
    im.save(ART / "sheets" / f"{name}.png")


def main():
    (ART / "entity").mkdir(exist_ok=True)
    (ART / "models").mkdir(exist_ok=True)
    rows = []
    for seed, (animal, (source, breeds)) in enumerate(VANILLA.items()):
        tiles = []
        for i, (breed, coat, mark, pattern, accent) in enumerate(breeds):
            tex = recolor(source, coat, mark, pattern, seed * 10 + i, accent)
            tex.save(ART / "entity" / f"{animal}_{breed}.png")
            k = 240 // max(tex.size)
            tiles.append((breed, tex.resize((tex.width * k, tex.height * k), Image.NEAREST)))
        rows.append((animal, tiles))
    sheet("animals_vanilla", rows)
    rows = []
    for seed, (animal, (boxes, breeds, leg, beak, head)) in enumerate(NEW.items()):
        placed = unwrap(boxes)
        (ART / "models" / f"{animal}.json").write_text(json.dumps({"texture_size": [128, 128], "boxes": placed}, indent=1) + "\n", encoding="utf-8")
        tiles = []
        for i, breed in enumerate(breeds):
            own = {"pekin": "f8f6ee", "khaki": "7c5c38", "mandarin": "e8d8b8"}.get(breed[0], head)
            tex = paint_model(placed, breed, leg, beak, own, 500 + seed * 10 + i)
            tex.save(ART / "entity" / f"{animal}_{breed[0]}.png")
            tiles.append((breed[0], render(placed, tex, 9 if max(b["size"][2] for b in placed) < 11 else 5.5)))
        rows.append((animal, tiles))
    sheet("animals_new", rows)


if __name__ == "__main__":
    main()
