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


def ragged(cells, w, h, seed):
    """Markings drawn on the coarse grid, with their edges broken up at the fine one."""
    r = random.Random(seed + 7)
    return {(x, y) for x in range(w) for y in range(h)
            if ((x + r.choice((-1, 0, 0, 1))) // 2, (y + r.choice((-1, 0, 0, 1))) // 2) in cells}


def strands(w, h, seed):
    """Short vertical hairs: each column changes tone every few pixels."""
    r = random.Random(seed + 11)
    out = {}
    for x in range(w):
        y = -r.randrange(4)
        while y < h:
            length, tone = r.randint(2, 4), r.choice((-.075, -.035, 0, 0, .035, .075))
            for j in range(max(0, y), min(h, y + length)):
                out[x, j] = tone
            y += length
    return out


def recolor(source, coat, mark, pattern, seed, accent=None):
    """coat/mark are hex colors. accent repaints the pink or colored features (udder, snout, comb)."""
    small = vanilla(source)
    im = small.resize((small.width * 2, small.height * 2), Image.NEAREST)
    w, h = im.size
    px = im.load()
    solid = [(x, y) for y in range(h) for x in range(w) if px[x, y][3]]
    median = sorted(lum(px[p]) for p in solid)[len(solid) // 2]
    spots = ragged(marks(pattern, small.width, small.height, seed), w, h, seed)
    r = random.Random(seed + 1)
    species = source.split("/")[0]
    strand = strands(w, h, seed)
    for x, y in solid:
        p = px[x, y]
        hue, sat, val = colorsys.rgb_to_hsv(*[c / 255 for c in p[:3]])
        light = lum(p)
        if light < 28 or (light > 245 and species in ("pig", "horse")):
            continue  # eyes, nostrils and the darkest hoof pixels stay
        if species == "chicken" and sat > .3:
            if hue < .03 or hue > .9:  # comb and wattle, at vanilla's own brightness
                if accent:
                    px[x, y] = shade(rgb(accent), val) + (p[3],)
                continue
            # beak and legs keep vanilla's colors; a chick's body is yellow too, and that is what takes the coat
            # the chick's two legs are the same yellow as its body, so they are named by where they sit
            if not source.endswith("_baby") or hue < .095 or x // 2 in (6, 8) and y // 2 in (8, 9):
                continue
        feature = ((hue > .9 or hue < .03) and sat > .2 and light > 110) and species not in ("pig", "cow")
        if species == "cow" and (hue > .9 or hue < .03) and light > 140 and .2 < sat < .5:
            feature = True
        if feature:
            if accent:
                px[x, y] = shade(rgb(accent), light / 170) + (p[3],)
            continue
        if species in ("cow",) and sat < .2 and 90 < light < 215:
            light = median  # flatten vanilla's own patches so only the new markings show
        grain = 1 + (light - median) / 420 + strand[x, y] + r.choice((-.02, 0, 0, .02))
        base = rgb(mark) if (x, y) in spots else rgb(coat)
        px[x, y] = shade(base, grain) + (p[3],)
    old = small.load()
    def dark(x, y):
        return 0 <= x < small.width and 0 <= y < small.height and old[x, y][3] and lum(old[x, y]) < 45
    for x in range(small.width):
        for y in range(small.height):
            if dark(x, y) and sum(dark(x + i, y + j) for i, j in ((1, 0), (-1, 0), (0, 1), (0, -1))) <= 1 and not dark(x, y - 1):
                if species not in ("fish",):
                    px[x * 2, y * 2] = (230, 236, 244, 255)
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
    # the legs stand a hair off the feet's sole and heel, or those faces would share a plane and flicker; the same nudge
    # is used wherever two boxes would otherwise (scripts/check_zfight.py)
    lx = max(bw / 4, 1.5)  # far enough apart that the two feet never overlap
    boxes = [("leg_left", 1, leg_h, 1, -lx - .5, .05, -.05, "leg"), ("leg_right", 1, leg_h, 1, lx - .5, .05, -.05, "leg"),
             ("body", bw, bh, bd, -bw / 2, leg_h, -bd / 2, "coat"), ("tail", max(2, bw - 3), 2, 2, -max(2, bw - 3) / 2, top - 2, bd / 2, "mark"),
             ("wing_left", 1, bh - 2, bd - 2, -bw / 2 - 1, leg_h + 1, -bd / 2 + 1, "wing"), ("wing_right", 1, bh - 2, bd - 2, bw / 2, leg_h + 1, -bd / 2 + 1, "wing")]
    if neck_h:
        boxes.append(("neck", 2, neck_h, 2, -1, top - 2, -bd / 2 - 1, "head"))
    hy = top - 2 + neck_h if neck_h else top - 1
    boxes += [("foot_left", 3, 1, 3, -lx - 1.5, 0, -2, "foot"), ("foot_right", 3, 1, 3, lx - 1.5, 0, -2, "foot")]
    boxes += [("head", hw, hh, hd, -hw / 2, hy, -bd / 2 - hd + 2, "head"), ("beak", 2, 1, 2, -1, hy + 1, -bd / 2 - hd, "beak")]
    return boxes


def quadruped(body, head, leg, neck_h=0):
    bw, bh, bd = body
    hw, hh, hd = head
    lw, lh = leg
    boxes = [(f"leg_{n}", lw, lh, lw, x, 0, z, "leg") for n, x, z in (("front_left", -bw / 2 + .05, -bd / 2), ("front_right", bw / 2 - lw - .05, -bd / 2),
                                                                     ("back_left", -bw / 2 + .05, bd / 2 - lw), ("back_right", bw / 2 - lw - .05, bd / 2 - lw))]
    boxes.append(("body", bw, bh, bd, -bw / 2, lh, -bd / 2, "coat"))
    top = lh + bh
    if neck_h:
        boxes.append(("neck", 4, neck_h, 4, -2, top - 3, -bd / 2 - 1, "coat"))
    hy = top - 3 + neck_h
    boxes.append(("head", hw, hh, hd, -hw / 2, hy, -bd / 2 - hd + 2, "head"))
    boxes.append(("tail", 2, 3, 1, -1, top - 4, bd / 2, "mark"))
    return boxes, (hw, hh, hd, hy, -bd / 2 - hd + 2)


def with_extras(made, horns=False, antlers=False, ears=False, udder=False, topknot=False):
    boxes, (hw, hh, hd, hy, hz) = made
    z = hz + hd - 2
    boxes.append(("muzzle", hw - 2, 3, 2, -(hw - 2) / 2, hy, hz - 2, "muzzle"))
    body = next(b for b in boxes if b[0] == "body")
    boxes.append(("tuft", 2, 2, 2, -1, body[5] + body[2] - 6, body[6] + body[3], "coat"))
    if udder:
        boxes.append(("udder", 5, 2, 5, -2.5, body[5] - 1.95, 1, "udder"))
    if topknot:
        boxes.append(("topknot", hw - 1, 2, hd - 2, -(hw - 1) / 2, hy + hh - .05, hz + 1, "coat"))
    if horns:
        boxes += [("horn_left", 4, 2, 2, -hw / 2 - 4, hy + hh - 2, z, "horn"), ("horn_right", 4, 2, 2, hw / 2, hy + hh - 2, z, "horn")]
    if antlers:
        for name, x in (("antler_left", -hw / 2 + 1), ("antler_right", hw / 2 - 2)):
            side = -1 if name == "antler_left" else 1
            boxes += [(name, 1, 6, 1, x, hy + hh, z, "horn"), (name + "_tine", 1, 1, 3, x, hy + hh + 3, z - 3, "horn"),
                      (name + "_spur", 1, 3, 1, x + side, hy + hh + 4, z, "horn")]
    if ears:
        boxes += [("ear_left", 1, 3, 2, -hw / 2, hy + hh, z, "coat"), ("ear_right", 1, 3, 2, hw / 2 - 1, hy + hh, z, "coat")]
    return boxes


SNAIL = [("foot", 4, 2, 10, -2, .05, -5, "head"), ("shell", 6, 7, 6, -3, 2, -2, "coat"), ("whorl", 7, 3, 3, -3.5, 4, -.5, "mark"),
         ("neck", 4, 3, 3, -2, 2.05, -5, "head"), ("stalk_left", 1, 3, 1, -2, 5.05, -5, "head"), ("stalk_right", 1, 3, 1, 1, 5.05, -5, "head"),
         ("eye_left", 1, 1, 1, -2, 8.05, -5, "dark"), ("eye_right", 1, 1, 1, 1, 8.05, -5, "dark"), ("skirt", 5, 1, 11, -2.5, 0, -5.5, "head")]
CRAYFISH = [("body", 6, 3, 7, -3, 1, -3, "coat"), ("tail", 4, 2, 4, -2, 1, 4, "mark"), ("fan", 6, 1, 2, -3, 1, 8, "coat"),
            ("claw_left", 3, 2, 4, -6, 1, -7, "coat"), ("claw_right", 3, 2, 4, 3, 1, -7, "coat"),
            ("eye_left", 1, 2, 1, -2, 4, -3, "head"), ("eye_right", 1, 2, 1, 1, 4, -3, "head")] + [
    (f"leg_{i}_{s}", 2, 1, 1, x, 0, -2 + i * 2, "leg") for i in range(3) for s, x in (("l", -5), ("r", 3))] + [
    ("antenna_left", 1, 1, 6, -3, 3, -9, "leg"), ("antenna_right", 1, 1, 6, 2, 3, -9, "leg")] + [
    (f"pincer_{n}", 1, 1, 3, x, 2, -10, "mark") for n, x in (("a", -6), ("b", -4), ("c", 3), ("d", 5))]
SILKWORM = [(f"segment_{i}", 4 - (i % 2), 3 - (i % 2), 3, -(4 - (i % 2)) / 2, .05, -6 + i * 3, "coat" if i % 2 == 0 else "mark") for i in range(4)] + [
    ("head", 3, 3, 2, -1.5, 0, -8, "head"), ("horn", 1, 2, 1, -.5, 2, 4, "horn")] + [
    (f"foot_{i}_{s}", 1, 1, 1, x, 0, -5 + i * 3, "head") for i in range(4) for s, x in (("l", -2.5), ("r", 1.5))]

NEW = {
    "duck": (biped((6, 5, 8), (4, 4, 4), None, 2), [("pekin", "f8f6ee", "e8e4d8", "speckle"), ("khaki", "a8865c", "6e5436", "speckle"),
                                                      ("rouen", "8a6a4a", "d8c8a8", "patches"), ("mandarin", "d8702c", "2c5c78", "patches")],
             "f0a018", "e89020", "1f6a3c"),
    "goose": (biped((8, 6, 10), (4, 4, 4), None, 3, neck_h=5), [("embden", "f8f8f4", "e4e4dc", "speckle"), ("toulouse", "8c8a84", "d8d6d0", "belly"),
                                                                  ("sebastopol", "f4f0e4", "d8d0bc", "stripes"), ("golden_goose", "f4c430", "fff098", "speckle")],
              "f08a18", "e87c10", None),
    "turkey": (biped((8, 8, 9), (3, 4, 3), None, 4, neck_h=3) + [("fan", 14, 11, 1, -7, 7, 5, "fan"), ("wattle", 1, 3, 1, -.5, 9, -8, "wattle")], [("bronze", "5a3a20", "c08838", "stripes"), ("bourbon_red", "8c3416", "f0e8dc", "belly"),
                                                                  ("narragansett", "4c4a48", "d0ccc4", "stripes"), ("royal_palm", "f4f2ec", "26242a", "stripes")],
               "c8a050", "b08868", "c02c24"),
    "quail": (biped((5, 4, 5), (3, 3, 3), None, 1) + [("topknot", 1, 3, 1, -.5, 7, -3, "mark")], [("coturnix", "a07c4c", "4a3418", "stripes"), ("bobwhite", "8a5430", "f0e4cc", "spots"),
                                                       ("button", "5c6478", "2c2c38", "speckle"), ("snowy", "f0f0f4", "c8cce0", "spots")],
              "70604c", "b89878", None),
    "water_buffalo": (with_extras(quadruped((12, 10, 16), (7, 7, 6), (4, 8)), horns=True, udder=True),
                      [("murrah", "26242a", "3c3a40", "speckle"), ("swamp", "6a6660", "8c8880", "speckle"), ("carabao", "7c5c48", "c8b098", "belly"),
                       ("white_buffalo", "e8e0d4", "d4c8b8", "speckle")], "2a2420", "d8c8a0", None),
    "alpaca": (with_extras(quadruped((8, 9, 11), (5, 5, 5), (3, 7), neck_h=8), ears=True, topknot=True),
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


BIRDS = ("duck", "goose", "turkey", "quail")
FURRY = ("water_buffalo", "alpaca", "deer")


def paint_model(boxes, breed, leg, beak, head, seed, animal):
    _, coat, mark, pattern = breed
    im = Image.new("RGBA", (256, 256))
    px = im.load()
    spots = ragged(marks(pattern, 128, 128, seed), 256, 256, seed)
    hair = strands(256, 256, seed)
    r = random.Random(seed + 2)
    for box in boxes:
        kind, part = box["paint"], box["part"]
        for face, rect in faces(box).items():
            x0, y0, w, h = (v * 2 for v in rect)
            side = face in ("north", "south", "left", "right")
            f = {"up": 1.07, "down": .76, "north": 1.0, "south": .92, "left": .9, "right": .9}[face]
            for y in range(y0, y0 + h):
                for x in range(x0, x0 + w):
                    i, j = x - x0, y - y0
                    tone = f * ((1.09 - .2 * j / max(1, h - 1)) if side and h > 4 else 1) * (1 + r.choice((-.025, 0, 0, .025)))
                    spot = (x, y) in spots
                    base = rgb(mark) if spot else rgb(coat)
                    if kind == "leg":
                        base = rgb(leg)
                        if animal in BIRDS and j % 3 == 2:
                            tone *= .82
                        if animal in FURRY and side and j >= h - 4:
                            base, tone = (38, 30, 28), 1.25 if j == h - 4 else 1
                            if i == w // 2:
                                tone *= .6
                    elif kind == "foot":
                        base = rgb(leg)
                        if face == "up" and i % 2 == 1 and j < h // 2 + 1:
                            tone *= .72
                    elif kind in ("beak", "horn"):
                        base = rgb(beak or "d8c8a0")
                        if kind == "horn" and (i + j) % 4 == 0:
                            tone *= .84
                        if kind == "beak" and side and j == h // 2:
                            tone *= .7
                    elif kind == "muzzle":
                        base = shade(rgb(head or mark), 1.12) if animal != "water_buffalo" else (84, 76, 78)
                    elif kind == "udder":
                        base = (216, 150, 148)
                    elif kind == "dark":
                        base, tone = (24, 18, 18), 1
                    elif kind == "wattle":
                        base = (196, 36, 34)
                        tone *= 1 + (.12 if (i + j) % 3 == 0 else 0)
                    elif kind == "fan":
                        d = ((i - w / 2) ** 2 + (j - h) ** 2) ** .5
                        reach = d / h
                        base = rgb(mark) if .62 < reach < .76 or reach > 1.02 else shade(rgb(coat), .75 if reach < .45 else 1)
                        if int((i - w / 2) / (j - h - 1) * 9) % 2:
                            tone *= .84
                    elif kind == "head" and head:
                        base = rgb(head)
                    elif kind == "mark":
                        base = rgb(mark)
                    elif kind == "wing":
                        base = rgb(mark) if spot else shade(rgb(coat), .88)
                    # surface: feathers, fleece, hair or shell
                    if animal in BIRDS and kind in ("coat", "wing", "mark"):
                        row, off = j // 4, (i + (j // 4 % 2) * 3) % 6
                        if (j % 4 == 3 and 0 < off < 5) or (j % 4 == 2 and off in (0, 5)):
                            tone *= .84
                        elif j % 4 == 1 and off in (2, 3):
                            tone *= 1.08
                        if kind == "wing" and side and j > h * .6 and i % 3 == 0:
                            tone *= .72
                    elif animal == "alpaca" and kind in ("coat", "head"):
                        curl = (i % 4 - 1.5) ** 2 + ((j + (i // 4 % 2) * 2) % 4 - 1.5) ** 2
                        tone *= 1.09 if curl < 1 else .88 if curl > 4 else 1
                    elif animal in FURRY and kind in ("coat", "head", "mark"):
                        tone *= 1 + hair[x, y] * 1.3
                        if animal == "deer" and part == "body" and face == "south":
                            base = (236, 226, 204) if (i - w / 2) ** 2 + (j - h / 2) ** 2 < (w / 2.6) ** 2 else base
                    elif animal == "snail" and part in ("shell", "whorl") and face in ("left", "right", "south"):
                        dx, dy = i - w * .55, j - h * .55
                        turn = (dx * dx + dy * dy) ** .5 + __import__("math").atan2(dy, dx) * .8
                        tone *= .68 if int(turn / 1.6) % 2 else 1.06
                    elif animal == "snail" and kind == "head" and (i + j * 2) % 5 == 0:
                        tone *= .86
                    elif animal == "crayfish" and kind in ("coat", "mark"):
                        if j % 4 == 3 and face in ("up", "left", "right"):
                            tone *= .7
                        elif j % 4 == 0 and face == "up":
                            tone *= 1.16
                    elif animal == "silkworm" and kind in ("coat", "mark"):
                        tone *= .76 if i % 6 == 5 and face in ("up", "down") or j == h - 1 else 1
                        if side and face in ("left", "right") and i == w // 2 and j == h // 2:
                            tone *= .45
                    if side and h > 3 and j == h - 1:
                        tone *= .86
                    px[x, y] = shade(base, tone) + (255,)
        if part == "head" and animal not in ("snail",):
            eyes = [("north", 0), ("north", 1), ("left", 0), ("right", 1)]
            for face, at in eyes:
                x0, y0, w, h = (v * 2 for v in faces(box)[face])
                ex = x0 + (0 if at == 0 else w - 2) if face == "north" else x0 + (2 if at == 0 else w - 4)
                ey = y0 + max(0, h // 2 - 2)
                for dx in (0, 1):
                    for dy in (0, 1):
                        px[ex + dx, ey + dy] = (18, 14, 16, 255)
                px[ex, ey] = (240, 244, 250, 255)
        if part == "muzzle":
            x0, y0, w, h = (v * 2 for v in faces(box)["north"])
            for nx in (x0 + 1, x0 + w - 3):
                for dx in (0, 1):
                    px[nx + dx, y0 + 1] = px[nx + dx, y0 + 2] = (34, 24, 24, 255)
            for x in range(x0 + 2, x0 + w - 2):
                px[x, y0 + h - 2] = (60, 40, 40, 255)
        if part.startswith("ear_"):
            x0, y0, w, h = (v * 2 for v in faces(box)["north"])
            for x in range(x0, x0 + w):
                for y in range(y0 + 1, y0 + h - 1):
                    px[x, y] = (214, 148, 140, 255)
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
            for j in range(fh * 2):
                for i in range(fw * 2):
                    quad = [project(*at((i + a) / 2, (j + b) / 2, fw, fh)) for a, b in ((0, 0), (1, 0), (1, 1), (0, 1))]
                    draw.polygon(quad, fill=px[x0 * 2 + i, y0 * 2 + j])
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
            tex = paint_model(placed, breed, leg, beak, own, 500 + seed * 10 + i, animal)
            tex.save(ART / "entity" / f"{animal}_{breed[0]}.png")
            tiles.append((breed[0], render(placed, tex, 9 if max(b["size"][2] for b in placed) < 11 else 5.5)))
        rows.append((animal, tiles))
    sheet("animals_new", rows)


if __name__ == "__main__":
    main()
