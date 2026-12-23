"""The new animals' box models. A box is (part, (w, h, d), (x, y, z), paint) in pixels: y is up, the animal faces -z.

Sizes may be fractions; the texture area of a box is its size rounded up. A box whose breed leaves it out is painted
transparent (a mandarin's crest and sails, for example).
"""
import math


def mirror(part, size, at, paint):
    """The box and its reflection: part_left and part_right."""
    return [(part.replace("*", "left"), size, at, paint), (part.replace("*", "right"), size, (-at[0] - size[0], at[1], at[2]), paint)]


def middle(part, size, y, z, paint):
    return [(part, size, (-size[0] / 2, y, z), paint)]


def disc(name, radius, thick, center, axis, paint, lowest=-99.0):
    """A round plate built of one-pixel rows, joined where they are equally wide. axis: the way its faces look."""
    rows = []
    for k in range(-math.ceil(radius), math.ceil(radius)):
        half = math.sqrt(max(0.0, radius ** 2 - (k + .5) ** 2))
        width = round(half * 2)
        if width < 2 or k < lowest:
            continue
        if rows and rows[-1][0] == width:
            rows[-1][2] += 1
        else:
            rows.append([width, k, 1])
    out = []
    widest = max(range(len(rows)), key=lambda i: rows[i][0])
    for i, (width, k, tall) in enumerate(rows):
        part = name if i == widest else f"{name}_{i}"
        if axis == "z":
            out.append((part, (width, tall, thick), (center[0] - width / 2, center[1] + k, center[2]), paint))
        else:
            out.append((part, (thick, tall, width), (center[0] - thick / 2, center[1] + k, center[2] - width / 2), paint))
    return out


def feet(spread, leg_h, thick, foot, back=0.0):
    """Two legs standing on two feet; the legs stop a hair above the soles, or the faces would share a plane."""
    fw, fh, fd = foot
    return (mirror("leg_*", (thick, leg_h - .05, thick), (-spread - thick / 2, .05, back - thick / 2), "leg")
            + mirror("foot_*", (fw, fh, fd), (-spread - fw / 2, 0, back + thick / 2 + .1 - fd), "foot"))


def legs(body_w, body_d, thick, tall):
    x, z = -body_w / 2 + .05, body_d / 2
    return mirror("leg_front_*", (thick, tall, thick), (x, 0, -z + .05), "leg") + mirror("leg_back_*", (thick, tall, thick), (x, 0, z - thick - .05), "leg")


DUCK = (feet(1.5, 2, .8, (2.4, .5, 2.6)) + middle("body", (6, 5, 8), 2, -4, "body") + middle("back", (4.6, .7, 6.4), 7, -2.6, "body")
        + middle("tail", (4, 1.6, 1.8), 5.6, 4, "tail") + middle("tail_tip", (2.6, 1.2, 1.2), 6.7, 4.9, "tail")
        + mirror("wing_*", (.8, 3.2, 6), (-3.8, 3.1, -2.6), "wing") + mirror("sail_*", (.7, 2.6, 2.4), (-2.6, 7.2, .6), "sail")
        + middle("head", (4, 4, 4), 6.2, -6.2, "head") + middle("beak", (2.6, .9, 2.2), 7.2, -8.4, "beak")
        + middle("topknot", (2.2, 1.4, 3), 9.3, -3.6, "crest"))
GOOSE = (feet(2, 3, 1, (2.8, .6, 3)) + middle("body", (8, 6, 10), 3, -5, "body") + middle("back", (6.4, .8, 8), 9, -3.4, "body")
         + middle("tail", (5, 2, 2), 7, 5, "tail") + mirror("wing_*", (.8, 4.2, 8), (-4.8, 4.1, -3.4), "wing")
         + middle("neck", (2.4, 6, 2.4), 7.4, -6.2, "head") + middle("head", (3.4, 3.4, 4.4), 12.4, -8, "head")
         + middle("beak", (2, 1.4, 2), 12.9, -10, "beak"))
TURKEY = (feet(2, 4, 1, (3, .6, 3)) + middle("body", (8, 8, 9), 4, -4.5, "body") + middle("back", (6.4, .8, 7.2), 12, -3.2, "body")
          + middle("breast", (6, 5.4, 1.2), 5.6, -5.7, "body") + mirror("wing_*", (.9, 5.4, 7), (-4.9, 5.4, -2.6), "wing")
          + middle("neck", (1.9, 4.6, 1.9), 10.6, -6.46, "bare") + middle("head", (2.8, 2.8, 3), 14.2, -8, "bare")
          + middle("beak", (1.1, .9, 1.3), 14.9, -9.3, "beak") + [("wattle", (.7, 2, .7), (.3, 13.3, -9), "wattle")]
          + middle("wattle_throat", (.9, 2.4, .9), 12.2, -7.4, "wattle")
          + disc("fan", 9, .8, (0, 11.5, 4.9), "z", "fan", lowest=-6) + disc("coverts", 5.6, .7, (0, 11.4, 4.3), "z", "coverts", lowest=-4))
QUAIL = (feet(1.2, 1.4, .5, (1.5, .35, 1.9)) + middle("body", (4.6, 4, 5.6), 1.2, -2.6, "body") + middle("back", (3.4, .6, 4.4), 5.2, -1.8, "body")
         + middle("breast", (3.4, 2.8, .7), 1.8, -3.3, "body") + middle("tail", (2.6, 1.3, 1.4), 3.6, 3, "tail")
         + mirror("wing_*", (.6, 2.6, 4), (-2.9, 2.2, -1.6), "wing") + middle("head", (3, 3, 3), 4.4, -4.4, "head")
         + middle("beak", (.9, .8, 1), 5.2, -5.4, "beak") + middle("topknot", (.4, 1.1, .4), 7.4, -3.6, "plume")
         + middle("topknot_tip", (.8, .9, 1.3), 8.1, -4.6, "plume"))


def horned():
    out = []
    # a crescent: out from the poll, then up, with the tips turned in
    for i, (size, at) in enumerate((((2.9, 1.9, 1.9), (-6.3, 13.8, -9.6)), ((2.2, 1.9, 1.8), (-8.2, 14.5, -9.4)), ((1.7, 2.4, 1.6), (-8.9, 15.9, -9.14)),
                                    ((1.3, 2, 1.3), (-8.6, 18, -8.78)), ((.9, 1.4, .9), (-7.9, 19.6, -8.6)))):
        out += mirror(f"horn_*_{i}", size, at, "horn")
    return out


BUFFALO = (legs(12, 16, 4, 8) + middle("body", (12, 10, 16), 8, -8, "body") + middle("withers", (8, 1, 7), 18, -7.4, "body")
           + middle("head", (7, 7, 6), 9, -13, "head") + middle("muzzle", (5.4, 3.6, 2.2), 8.9, -15.2, "muzzle") + horned()
           + mirror("ear_*", (2.8, 1.4, .8), (-6.2, 11.8, -9.6), "ear") + middle("tail", (1.4, 7, 1), 9.6, 8, "body")
           + middle("tuft", (1.8, 2.6, 1.4), 7.2, 7.85, "tuft") + middle("udder", (5, 1.6, 5), 6.5, 1, "udder"))
ALPACA = (legs(8, 11, 3, 7) + middle("body", (8, 9, 11), 7, -5.5, "body") + middle("back", (6.4, .8, 9.4), 16, -4.6, "body")
          + middle("neck", (4, 9, 4), 13, -6.5, "neck") + middle("head", (5, 5, 5), 21, -8.5, "head") + middle("muzzle", (3, 2.8, 2), 21.05, -10.5, "muzzle")
          + mirror("ear_*", (1, 3, 1.2), (-2.4, 26, -5.6), "ear") + middle("topknot", (4.4, 2, 3.6), 25.95, -8.7, "body")
          + middle("tail", (2.4, 3.4, 1.4), 12, 5.5, "body"))


def antlers():
    out = []
    for i, (size, at) in enumerate((((.9, 3, .9), (-2.3, 19.4, -10)), ((.9, .9, 2.2), (-2.35, 20.2, -12)), ((.8, 1.2, .8), (-2.3, 21, -12.05)),
                                    ((1.8, .9, .9), (-3.7, 22, -9.9)), ((.9, 3, .9), (-4.3, 22.7, -9.6)), ((1.6, .8, .8), (-5.6, 24, -9.56)),
                                    ((.7, 1.6, .7), (-5.8, 24.6, -9.34)), ((.8, 1.6, .8), (-4.2, 25.7, -9.5)), ((.8, .8, 1.8), (-4.25, 24.4, -11.4)), ((.7, 1.3, .7), (-4.2, 25.1, -11.5)))):
        out += mirror(f"antler_*_{i}", size, at, "antler")
    return out


DEER = (legs(7, 13, 2, 9) + middle("body", (7, 8, 13), 9, -6.5, "body") + middle("neck", (3.6, 7, 4), 12.6, -7.6, "neck")
        + middle("head", (4.4, 4.6, 5), 14.9, -11.2, "head") + middle("muzzle", (2.8, 2.6, 2.4), 14.95, -13.6, "muzzle")
        + mirror("ear_*", (2.8, 1.5, .7), (-4.9, 17.8, -7.6), "ear") + middle("tail", (2, 3, 1), 13.2, 6.5, "tail") + antlers())

SNAIL = (middle("foot", (3.6, 1, 8), 0, -4.2, "skin") + middle("foot_tail", (2.6, .8, 2), 0, 3.8, "skin") + middle("foot_tip", (1.4, .5, 1.4), 0, 5.8, "skin")
         + middle("neck", (3, 2.2, 2.4), .9, -5, "skin") + middle("neck_front", (2.6, 1.6, .9), 1.7, -5.8, "skin")
         + mirror("stalk_*", (.5, 2.6, .5), (-1.35, 3, -5.2), "skin") + mirror("eye_*", (.9, .9, .9), (-1.55, 5.5, -5.4), "eye")
         + mirror("stalk_*_low", (.4, .4, 1.2), (-1, 1.9, -6.9), "skin")
         + disc("shell", 4, 3, (0, 4.9, .9), "x", "shell") + disc("whorl", 2.4, 4.6, (0, 4.97, .9), "x", "shell"))
CRAYFISH = (middle("body", (4.4, 2.6, 5.4), .9, -3.2, "shell") + middle("back", (3, .5, 4.6), 3.5, -3, "shell") + middle("rostrum", (1.2, .7, 1.4), 2.7, -4.6, "shell")
            + [b for i in range(4) for b in middle(f"tail_{i}", (3.9 - i * .35, 1.9 - i * .15, 1.3), .95, 2.2 + i * 1.3, "tail")]
            + middle("fan", (2, .5, 2), 1, 7.4, "fan") + mirror("fan_*", (1.7, .4, 1.7), (-2.6, 1.05, 7.1), "fan")
            + mirror("arm_*", (1, .9, 2.4), (-3.25, 1.2, -5.2), "shell") + mirror("claw_*", (2, 1.4, 2.6), (-4.2, 1, -7.6), "claw")
            + mirror("pincer_*_a", (.8, .9, 2.2), (-4.2, 1.2, -9.8), "claw") + mirror("pincer_*_b", (.7, .8, 1.8), (-2.95, 1.2, -9.4), "claw")
            + mirror("eye_*", (.7, .8, .7), (-1.6, 3.3, -4), "eye") + mirror("antenna_*", (.3, .3, 5), (-.95, 2.6, -9), "feeler")
            + [b for i in range(4) for b in mirror(f"leg_{i}_*", (2, .5, .5), (-4.1, .55, -2.23 + i * 1.3), "limb")]
            + [b for i in range(4) for b in mirror(f"shin_{i}_*", (.5, .8, .42), (-4.5, 0, -2.19 + i * 1.3), "limb")])
WIDTHS = ((2.8, 2.7), (3.4, 3.3), (3.7, 3.6), (3.7, 3.6), (3.4, 3.3), (2.8, 2.7))
SILKWORM = ([b for i, (w, h) in enumerate(WIDTHS) for b in middle(f"segment_{i}", (w, h, 1.7), .4, -4.6 + i * 1.8, "skin")]
            + [b for i in range(5) for b in middle(f"joint_{i}", (2.5, 2.4, .3), .5, -3 + i * 1.8, "joint")]
            + middle("head", (2.2, 2.2, 1.6), .3, -6.2, "face") + middle("horn", (.4, 1.2, .4), 3, 5.2, "horn")
            + [b for i in range(6) for b in mirror(f"foot_{i}_*", (.7, .5, .7), (-1.3, 0, -4.1 + i * 1.8), "limb")])

SHAPES = {"duck": DUCK, "goose": GOOSE, "turkey": TURKEY, "quail": QUAIL, "water_buffalo": BUFFALO, "alpaca": ALPACA, "deer": DEER,
          "snail": SNAIL, "crayfish": CRAYFISH, "silkworm": SILKWORM}


# what grows on each breed of mooshroom, standing on y 0
MUSHROOMS = {
    "crimson": middle("stem", (2.4, 4, 2.4), 0, -1.2, "stem") + middle("cap", (8, 2.6, 8), 3.6, -4, "cap") + middle("cap_top", (5.4, 1.4, 5.4), 6.2, -2.7, "cap"),
    "chanterelle": (middle("stem", (2, 3, 2), 0, -1, "stem") + middle("cap_neck", (3.6, 2, 3.6), 3, -1.8, "cap") + middle("cap", (7, 1.4, 7), 5, -3.5, "cap")
                    + [("stem_small", (1.2, 2, 1.2), (3, 0, 2), "stem"), ("cap_small", (3.4, 1.2, 3.4), (1.9, 2, .9), "cap")]),
    "morel": middle("stem", (2.4, 2.6, 2.4), 0, -1.2, "stem") + middle("cap", (4.8, 5, 4.8), 2.4, -2.4, "cap") + middle("cap_top", (3, 1.6, 3), 7.4, -1.5, "cap"),
    "glowcap": (middle("stem", (1.4, 5, 1.4), 0, -.7, "stem") + middle("cap", (6, 2, 6), 4.6, -3, "cap") + middle("cap_top", (3.8, 1.2, 3.8), 6.6, -1.9, "cap")
                + [("stem_small", (.9, 2.4, .9), (2.8, 0, 1.6), "stem"), ("cap_small", (2.8, 1.4, 2.8), (1.85, 2.2, .65), "cap")])}


def unwrap(boxes, size=128):
    """Vanilla box UV layout, packed in shelves, tallest boxes first."""
    placed, x, y, shelf = {}, 0, 0, 0
    whole = [[math.ceil(v - 1e-6) for v in b[1]] for b in boxes]
    for i in sorted(range(len(boxes)), key=lambda i: -(whole[i][1] + whole[i][2])):
        w, h, d = whole[i]
        if x + 2 * (d + w) > size:
            x, y, shelf = 0, y + shelf, 0
        placed[i] = [x, y]
        x, shelf = x + 2 * (d + w), max(shelf, d + h)
    assert y + shelf <= size, f"texture too small: {y + shelf}"
    return [{"part": b[0], "size": [round(v, 3) for v in b[1]], "origin": [round(v, 3) for v in b[2]], "uv": placed[i], "uv_size": whole[i], "paint": b[3]}
            for i, b in enumerate(boxes)]


def faces(box):
    """(face, normal, texture rectangle, corner, along u, along v) of each side, the way Minecraft wraps a box."""
    w, h, d = box["uv_size"]
    sw, sh, sd = box["size"]
    x, y, z = box["origin"]
    u, v = box["uv"]
    top = y + sh
    return [("up", (0, 1, 0), (u + d, v, w, d), (x, top, z + sd), (sw, 0, 0), (0, 0, -sd)),
            ("down", (0, -1, 0), (u + d + w, v, w, d), (x, y, z + sd), (sw, 0, 0), (0, 0, -sd)),
            ("right", (-1, 0, 0), (u, v + d, d, h), (x, top, z + sd), (0, 0, -sd), (0, -sh, 0)),
            ("north", (0, 0, -1), (u + d, v + d, w, h), (x, top, z), (sw, 0, 0), (0, -sh, 0)),
            ("left", (1, 0, 0), (u + d + w, v + d, d, h), (x + sw, top, z), (0, 0, sd), (0, -sh, 0)),
            ("south", (0, 0, 1), (u + 2 * d + w, v + d, w, h), (x + sw, top, z + sd), (-sw, 0, 0), (0, -sh, 0))]
