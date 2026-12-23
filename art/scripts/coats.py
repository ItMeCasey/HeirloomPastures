"""Paints the coats. Every texel knows where it sits on the animal, so a blaze runs down the face, a belt goes round the
body and a patch continues across the edge of a box.
"""
import math

import numpy as np

import shapes
import vanilla_shapes

VANILLA_SHAPES = vanilla_shapes.load()


def rgb(h):
    return np.array([int(h[i:i + 2], 16) for i in (0, 2, 4)], float)


# --- noise in body space

def _hash(ix, iy, iz, seed):
    n = (ix * 374761393 + iy * 668265263 + iz * 1274126177 + seed * 974634777) & 0xFFFFFFFF
    n = ((n ^ (n >> 13)) * 1103515245) & 0xFFFFFFFF
    n = ((n ^ (n >> 16)) * 2246822519) & 0xFFFFFFFF
    return ((n ^ (n >> 15)) & 0xFFFF) / 65535.0


def noise(p, size, seed):
    """Smooth noise from -1 to 1; size is the width of a blob in pixels, one number or one for each axis."""
    q = p / np.asarray(size, float) + 100.37
    i = np.floor(q).astype(np.int64)
    f = q - i
    f = f * f * (3 - 2 * f)
    total = 0
    for dx in (0, 1):
        for dy in (0, 1):
            for dz in (0, 1):
                w = (f[:, 0] if dx else 1 - f[:, 0]) * (f[:, 1] if dy else 1 - f[:, 1]) * (f[:, 2] if dz else 1 - f[:, 2])
                total = total + w * _hash(i[:, 0] + dx, i[:, 1] + dy, i[:, 2] + dz, seed)
    return total * 2 - 1


def cells(p, size, seed):
    """Distance to the nearest scattered point and to the second nearest, in pixels, and that point's own number (0 to 1)."""
    q = p / size + 50.2
    base = np.floor(q).astype(np.int64)
    near = np.full(len(p), 9.0)
    second = np.full(len(p), 9.0)
    who = np.zeros(len(p))
    for dx in (-1, 0, 1):
        for dy in (-1, 0, 1):
            for dz in (-1, 0, 1):
                c = base + (dx, dy, dz)
                at = c + np.stack([.15 + .7 * _hash(c[:, 0], c[:, 1], c[:, 2], seed + k) for k in range(3)], 1)
                d = np.sqrt(((q - at) ** 2).sum(1))
                closer = d < near
                second = np.where(closer, near, np.minimum(second, d))
                who = np.where(closer, _hash(c[:, 0], c[:, 1], c[:, 2], seed + 9), who)
                near = np.where(closer, d, near)
    return near * size, second * size, who


class Coat:
    """All the texels of one animal: positions p, normals n, part names, and the color being painted."""

    def __init__(self, sides, width, height, seed):
        self.seed, self.width, self.height = seed, width, height
        cols = {k: [] for k in ("p", "n", "part", "cube", "i", "j", "fw", "fh", "tx", "ty", "quad")}
        for part, cube, normal, (u, v, w, h), corner, du, dv in sides:
            if w < .01 or h < .01:
                continue
            w, h, u, v = (int(round(a)) for a in (w, h, u, v))
            jj, ii = np.mgrid[0:h, 0:w]
            ii, jj = ii.ravel(), jj.ravel()
            a, b = (ii + .5) / w, (jj + .5) / h
            corner, du, dv = (np.asarray(k, float) for k in (corner, du, dv))
            cols["p"].append(corner + a[:, None] * du + b[:, None] * dv)
            cols["quad"].append(np.stack([corner + ((ii + x) / w)[:, None] * du + ((jj + y) / h)[:, None] * dv for x, y in ((0, 0), (1, 0), (1, 1), (0, 1))], 1))
            n = len(ii)
            cols["n"].append(np.tile(np.asarray(normal, float), (n, 1)))
            cols["part"].append(np.full(n, part, dtype=object))
            for key, val in (("cube", cube), ("fw", w), ("fh", h)):
                cols[key].append(np.full(n, val))
            cols["i"].append(ii)
            cols["j"].append(jj)
            cols["tx"].append(u + ii)
            cols["ty"].append(v + jj)
        for k, v in cols.items():
            setattr(self, k, np.concatenate(v))
        self.x, self.y, self.z = self.p.T
        self.nx, self.ny, self.nz = self.n.T
        self.side = np.abs(self.ny) < .5
        self.front = self.nz < -.6
        self.col = np.zeros((len(self.p), 3))
        self.tone = np.ones(len(self.p))
        self.alpha = np.ones(len(self.p), bool)
        self.fixed = np.zeros(len(self.p), bool)  # eyes and noses: later paint and shading leave them alone
        names = [str(p) for p in np.unique(self.part.astype(str))]
        self.names = names
        main = self.part_is("body", "bone/body", "shell") if any(n in ("body", "bone/body") for n in names) else np.ones(len(self.p), bool)
        if "segment_0" in names:
            main = self.part_is("segment_")
        b = self.p[main]
        lo, hi = b.min(0), b.max(0)
        self.t = (self.z - lo[2]) / (hi[2] - lo[2])  # 0 at the chest, 1 at the rump
        self.h = (self.y - lo[1]) / (hi[1] - lo[1])  # 0 at the belly, 1 at the back
        self.s = np.abs(self.x) / ((hi[0] - lo[0]) / 2)
        self.unit = (hi[2] - lo[2]) / 16

    def part_is(self, *starts):
        text = self.part.astype(str)
        return np.any([np.char.startswith(text, s) for s in starts], 0)

    def part_has(self, *bits):
        text = self.part.astype(str)
        return np.any([np.char.find(text, s) >= 0 for s in bits], 0)

    def span(self, mask):
        """Where texels sit within a part: x from -1 to 1, y and z from 0 to 1 (z 0 is the front)."""
        lo, hi = self.p[mask].min(0), self.p[mask].max(0)
        size = np.maximum(hi - lo, .01)
        q = (self.p - lo) / size
        return q[:, 0] * 2 - 1, q[:, 1], q[:, 2]

    def fill(self, mask, color):
        mask = np.ones(len(self.p), bool) if mask is None else mask
        self.col[mask & ~self.fixed] = rgb(color) if isinstance(color, str) else color

    def fix(self, mask, color):
        self.col[mask] = rgb(color)
        self.tone[mask] = 1
        self.fixed |= mask

    def blobs(self, size, level, seed, rough=.18):
        """Rounded patches with a slightly ragged edge."""
        return noise(self.p, size, self.seed * 31 + seed) + rough * noise(self.p, 1.1, self.seed * 17 + seed) > level

    def wave(self, size, seed, amount):
        return amount * noise(self.p, size, self.seed * 13 + seed)

    def dots(self, size, radius, seed, share=1.0):
        near, _, who = cells(self.p, size, self.seed * 7 + seed)
        return (near < radius * (.75 + .5 * ((who * 7) % 1))) & (who <= share)

    def blend(self, mask, a, b, f):
        """From a to b in four steps."""
        f = np.clip(np.round(f * 4) / 4, 0, 1)[:, None]
        self.fill(mask, (rgb(a) * (1 - f) + rgb(b) * f)[mask & ~self.fixed])

    # --- surfaces: small, clustered changes of tone

    def _steps(self, value, step):
        self.tone = self.tone * (1 + step * np.clip(np.round(value * 2.2), -1, 1))

    def hair(self, mask, step=.045, length=3.5, width=.8):
        flow = np.where(self.side[:, None], np.array([[1 / width, 1 / length, 1 / width]]), np.array([[1 / width, 1 / width, 1 / length]]))
        self._steps(np.where(mask, noise(self.p * flow, 1, self.seed + 5), 0), step)

    def wool(self, mask, step=.05, size=2.0):
        near, _, _ = cells(self.p, size, self.seed + 3)
        near = near / size
        self.tone = self.tone * np.where(mask, np.where(near < .32, 1 + step, np.where(near > .62, 1 - step * 1.3, 1)), 1)

    def feathers(self, mask, step=.07):
        """Rows of rounded tips, lying down the sides and back along the top."""
        row, off = self.j // 4, (self.i + (self.j // 4 % 2) * 2) % 4
        edge = (self.j % 4 == 3) & (off > 0) | (self.j % 4 == 2) & (off == 0)
        self.tone = self.tone * np.where(mask & edge, 1 - step, 1)
        self._steps(np.where(mask, noise(np.stack([row * 1.7, off * 0 + (self.i + (self.j // 4 % 2) * 2) // 4 * 1.3, self.nx * 9 + self.ny * 5], 1), 1, self.seed), 0), step * .5)

    def flight(self, mask, color=None, start=.55, step=.2):
        """The long feathers along the end of a wing."""
        if not mask.any():
            return
        _, y, z = self.span(mask)
        low = mask & (y < 1 - start) & (np.abs(self.nx) > .5)
        if color is not None:
            self.fill(low, color)
        self.tone = self.tone * np.where(low & (self.j % 3 == 2), 1 - step, 1)

    def grain(self, step=.025):
        self._steps(noise(self.p, 1.3, self.seed + 77), step)

    def round_off(self, mask=None, amount=.13):
        """Lighter along the back, darker towards the belly."""
        mask = self.part_is("body") if mask is None else mask
        self.tone = self.tone * np.where(mask, 1 + amount * (np.clip(self.h, 0, 1) - .6), 1)

    def eyes(self, head, y, white="f4f6fa", dark="16121a", tall=1.0, deep=1.0, front=.5):
        """One eye on each side of a head, wrapped round its front corner."""
        lo, hi = self.p[head].min(0), self.p[head].max(0)
        row = head & (self.y > y) & (self.y < y + tall)
        side = row & (np.abs(self.nx) > .6) & (self.z < lo[2] + deep)
        ahead = row & self.front & (np.abs(self.x) > (hi[0] - lo[0]) / 2 - front)
        self.fix(side | ahead, dark)
        self.fix(side & (self.y > y + tall - .5) & (self.z > lo[2] + deep - .5), white)

    def image(self):
        out = np.zeros((self.height, self.width, 4), np.uint8)
        lit = np.clip(np.round((self.tone - 1) / .035) * .035, -.5, .35)
        shadow = np.clip(-lit, 0, 1)[:, None] * np.array([[-6., 0, 16.]])  # shadows lean cool
        color = np.clip(self.col * (1 + lit[:, None]) + shadow, 0, 255)
        out[self.ty, self.tx, :3] = color
        out[self.ty, self.tx, 3] = np.where(self.alpha, 255, 0)
        return out


def vanilla_sides(model, width, height):
    """The faces of a vanilla model on a texture of the given size."""
    for part, cube, normal, corners in VANILLA_SHAPES[model]:
        q = [(np.array([c[0], 24 - c[1], c[2]]), c[3] * width, c[4] * height) for c in corners]
        u0, u1 = min(c[1] for c in q), max(c[1] for c in q)
        v0, v1 = min(c[2] for c in q), max(c[2] for c in q)

        def at(u, v):
            return min(q, key=lambda c: abs(c[1] - u) + abs(c[2] - v))[0]
        yield part, cube, (normal[0], -normal[1], normal[2]), (u0, v0, u1 - u0, v1 - v0), at(u0, v0), at(u1, v0) - at(u0, v0), at(u0, v1) - at(u0, v0)


def model_sides(boxes):
    for box in boxes:
        for _, normal, rect, corner, du, dv in shapes.faces(box):
            yield box["part"], 0, normal, tuple(v * 2 for v in rect), corner, du, dv


# --- the animals of ours

def birds(c, skin, foot, beak):
    c.fill(None, skin)
    c.fill(c.part_is("leg_", "foot_"), foot)
    c.tone[c.part_is("leg_") & (c.j % 3 == 2)] *= .85
    toes = c.part_is("foot_") & (c.ny > .5)
    c.tone[toes & (c.i % 2 == 1) & (c.z < c.p[c.part_is("foot_")][:, 2].min() + 1)] *= .75
    c.fill(c.part_is("beak"), beak)
    b = c.part_is("beak")
    c.tone[b & c.side & (c.j == c.fh - 1)] *= .8


def plumage(c, wing=None, flight=None):
    if wing:
        c.fill(c.part_is("wing_"), wing)
    c.flight(c.part_is("wing_"), flight)
    c.feathers(c.part_is("body", "back", "breast", "tail", "coverts", "sail", "topknot"))
    c.feathers(c.part_is("wing_") & (c.h > .55), .06)
    c.round_off(c.part_is("body", "breast"))
    c.grain(.02)


def duck(c, breed):
    head = c.part_is("head")
    x, y, z = c.span(head)
    hide = c.part_is("sail_", "topknot")
    if breed == "pekin":
        birds(c, "fbf8ee", "f39a1e", "f6a62a")
        plumage(c, "f3eee0", "e9e2d0")
    elif breed == "khaki":
        birds(c, "b08d5e", "c9822c", "6f6a4a")
        c.fill(c.blobs((2.2, 1.6, 2.2), .25, 1) & c.part_is("body", "back"), "9c7a4d")
        c.fill(head, "7a5a36")
        c.fill(c.part_is("tail"), "8a693f")
        plumage(c, "9b794c", "6f5434")
    elif breed == "rouen":
        birds(c, "a8a49a", "f08c1c", "d8c23c")
        c.fill(c.part_is("body") & (c.t < .22) & (c.h > .12), "6e3a22")  # claret bib
        c.fill(c.part_is("back"), "7c7468")
        c.fill(head, "1f6b3f")
        c.blend(head & (y > .55), "1f6b3f", "2f9160", (y - .55) * 2.2)
        c.fill(head & (y < .13), "f3f0e6")  # white collar
        c.fill(c.part_is("tail"), "2c2a2c")
        plumage(c, "8b8272", "5d5448")
        w = c.part_is("wing_")
        _, wy, wz = c.span(w)
        c.fill(w & (np.abs(c.nx) > .5) & (wz > .45) & (wz < .85) & (wy > .28) & (wy < .5), "3558b8")  # blue speculum
        c.fill(w & (np.abs(c.nx) > .5) & (wz > .45) & (wz < .85) & (wy >= .5) & (wy < .62), "f0ede4")
    else:  # mandarin
        birds(c, "e9d9b4", "e8932a", "c8322a")
        body = c.part_is("body")
        c.fill(body & (c.t < .3), "5b2a5e")  # purple breast
        c.fill(body & (np.abs(c.t - .32) < .035), "f6f1e4")
        c.fill(body & (np.abs(c.t - .4) < .035), "231f2c")
        c.fill(c.part_is("back"), "3d5a4a")
        c.fill(c.part_is("tail"), "4a4038")
        c.fill(c.part_is("sail_"), "f08a24")
        sx, sy, sz = c.span(c.part_is("sail_"))
        c.fill(c.part_is("sail_") & (sy > .82), "f8ead0")
        c.fill(c.part_is("sail_") & (sy < .2), "b8541a")
        c.fill(c.part_is("topknot"), "1f7a5a")
        tx, ty, tz = c.span(c.part_is("topknot"))
        c.fill(c.part_is("topknot") & (tz < .4), "b5381f")
        c.fill(head, "f7efdc")
        c.fill(head & (z > .3) & (y < .45), "d9702a")  # orange whiskers
        c.fill(head & (y > .86) & (np.abs(x) < .7), "b5381f")
        plumage(c, "c98a4a", "33507c")
        hide = np.zeros(len(c.p), bool)
        c.eyes(head, 8.4)
    c.alpha &= ~hide
    if breed != "mandarin":
        c.eyes(head, 8.4)


def goose(c, breed):
    head = c.part_is("head")
    neck = c.part_is("neck")
    if breed == "embden":
        birds(c, "fbfaf6", "f0851e", "f28a22")
        plumage(c, "f2f0ea", "e6e3da")
    elif breed == "toulouse":
        birds(c, "8d8b86", "e8853a", "ee8a3a")
        c.fill(c.part_is("body") & (c.h < .34 + c.wave(3, 1, .05)), "ece9e2")
        c.fill(c.part_is("tail"), "f1eee8")
        c.fill(c.part_is("back"), "76746f")
        c.fill(head | neck, "7f7c77")
        c.tone[neck & (c.i % 3 == 2)] *= .9
        plumage(c, "716f6a", "565450")
    elif breed == "sebastopol":
        birds(c, "fdfbf4", "f0903a", "f09a4a")
        c.fill(c.part_is("wing_"), "f1ede1")
        curl = noise(c.p * np.array([[.9, .45, .9]]), 1.15, c.seed)  # long curled plumes
        loose = c.part_is("body", "back", "wing_", "tail")
        c.fill(loose & (curl < -.05), "ece8de")
        c.fill(loose & (curl < -.32), "d6d1c4")
        c.round_off(c.part_is("body"))
    else:
        birds(c, "f2bd2c", "d98a1a", "e07818")
        c.blend(c.part_is("body", "back"), "d99a1c", "ffd95a", c.h * .85)
        c.fill(c.part_is("tail"), "ffe48a")
        c.fill(head, "f8cb3e")
        c.blend(neck, "e3a522", "f8cb3e", (c.y - 8) / 5)
        plumage(c, "e8ae26", "c4821a")
    c.eyes(head, 14.2)


def turkey(c, breed):
    body, band, tip, wing, flight = {
        "bronze": ("5a3b22", "2c1d14", "c98a3a", "6e4a2a", "e2d6c0"), "bourbon_red": ("8a3216", "6c2410", "f3ebdc", "93381a", "f3ebdc"),
        "narragansett": ("55534f", "2b2a2a", "d9d4c8", "7d7a74", "ece8de"), "royal_palm": ("f7f5ef", "26242a", "f7f5ef", "f1eee6", "26242a")}[breed]
    birds(c, body, "c79a62" if breed != "royal_palm" else "d8a48a", "d9b98a")
    torso = c.part_is("body", "back", "breast")
    if breed == "bronze":  # a copper sheen across the shoulders, dark edges behind
        c.blend(torso, "a8662c", "3f2a1b", c.t * 1.1 + c.wave(2, 3, .15))
    elif breed == "bourbon_red":
        c.blend(torso, "a5421e", "7a2a12", c.t)
    elif breed == "narragansett":
        c.blend(torso, "8b8780", "45433f", c.t * 1.1 + c.wave(2, 3, .15))
    row = (c.z * .9 + (1 - c.h) * 3.5 + 40) % 2.4  # each feather ends in a dark line and a pale tip
    lace = torso & (c.t > .3)
    c.fill(lace & (row < .5), band)
    if breed in ("bronze", "narragansett", "royal_palm"):
        c.fill(lace & (c.t > .62) & (row >= .5) & (row < .95), tip if breed != "royal_palm" else body)
    c.feathers(torso, .05)
    c.round_off(torso)
    wings = c.part_is("wing_")
    c.fill(wings, wing)
    _, wy, wz = c.span(wings)
    out = wings & (np.abs(c.nx) > .5)
    c.fill(out & (wy < .42), flight if breed != "royal_palm" else "f1eee6")
    c.fill(out & (wy < .42) & ((c.z * 2 + 40).astype(int) % 3 == 0), band)
    c.fill(out & (wy > .42) & (wy < .52), band)
    # the fan: feathers spread from the tail, with a dark band and a pale tip that follow the curve
    for name, reach in (("fan", 9.0), ("coverts", 5.6)):
        f = c.part_is(name)
        dy, dx = c.y - 7.5, c.x
        r = np.hypot(dx, c.y - 11.5) / reach
        ray = (np.arctan2(dx, np.maximum(dy, .01)) / math.pi * 26 + 60)
        c.fill(f, body if breed != "royal_palm" else "f7f5ef")
        if name == "fan":
            if breed in ("bronze", "narragansett"):  # fine barring towards the middle
                c.tone[f & (r < .7) & (np.hypot(dx, dy) % 1.5 < .5)] *= .82
            c.fill(f & (r > .7) & (r < .86), band if breed != "bourbon_red" else "a5421e")
            if breed == "bourbon_red":
                c.fill(f & (r > .66) & (r < .8), "f3ebdc")
            c.fill(f & (r > .86), tip)
        else:
            c.fill(f & (r > .62) & (r < .82), band)
            c.fill(f & (r >= .82), tip)
        c.tone[f & (np.abs(c.nz) > .5) & (np.abs(ray % 1 - .5) > .36)] *= .82
    bare = c.part_is("bare", "head", "neck")
    c.fill(bare, "c8463f")
    c.blend(c.part_is("head"), "c8584e", "7fa3c4", (c.y - 14.6) / 2.6)  # a blue crown over a red neck
    c.fill(c.part_is("neck") & (c.dots(1.5, .55, 4)), "dd6a5c")
    c.fill(c.part_is("wattle"), "c4231f")
    c.grain(.02)
    c.eyes(c.part_is("head"), 15.3)


def quail(c, breed):
    base, dark, pale, wing = {"coturnix": ("a9824f", "5a3f22", "e6cf9c", "8f6b3e"), "bobwhite": ("96562e", "4a2816", "f3ead6", "84492a"),
                              "button": ("5f7090", "343d54", "8fa0bc", "51607e"), "snowy": ("f8f8fa", "cfd6e6", "ffffff", "eceff6")}[breed]
    birds(c, base, "b58a5c" if breed != "button" else "e08a3a", "6b5a48" if breed != "snowy" else "c9a27c")
    torso, head = c.part_is("body", "back", "breast"), c.part_is("head")
    x, y, z = c.span(head)
    belly = torso & (c.h < .4)
    if breed == "coturnix":
        c.fill(belly | c.part_is("breast"), "d9b87e")
        c.fill(c.part_is("breast") & c.dots(1.3, .42, 2), dark)
        for at in (-1.25, 0, 1.25):  # pale streaks down the back
            c.fill(c.part_is("back", "body") & (c.ny > .5) & (np.abs(c.x - at) < .27), pale)
        c.fill(torso & ~belly & c.side & (np.abs(c.nx) > .5) & ((c.z * 2 + 40).astype(int) % 4 == 0), dark)
        c.fill(head & (y > .84), dark)
        c.fill(head & (y > .84) & (np.abs(x) < .2), pale)
        c.fill(head & (y > .62) & (y <= .84) & c.side, pale)
        c.fill(c.part_is("topknot"), dark)
    elif breed == "bobwhite":
        c.fill(belly | c.part_is("breast"), "ead9b8")
        c.fill((belly | c.part_is("breast")) & ((c.y * 2 + 40).astype(int) % 3 == 0) & c.side, "6b3a20")
        c.fill(c.part_is("body") & (c.t < .2) & (c.h >= .4), "5c3018")
        c.fill(head, "4a2816")
        c.fill(head & c.side & (y > .66) & (y < .87), "fbf6ea")  # white brow and white throat
        c.fill(head & (y < .34) & (z < .8), "fbf6ea")
        c.fill(c.part_is("topknot"), "4a2816")
    elif breed == "button":
        c.fill(belly & (c.t > .45), "a8512c")  # rusty vent
        c.fill(head & (y < .4) & (z < .7), "20222c")  # black throat with a white half moon
        c.fill(head & (y < .4) & (z < .7) & (np.abs(x) > .45) & c.front, "f6f4ee")
        c.fill(head & (np.abs(c.nx) > .5) & (y > .12) & (y < .36) & (z < .55), "f6f4ee")
        c.fill(c.part_is("topknot"), dark)
    else:
        c.fill(c.part_is("topknot", "tail"), "c3cce2")
        c.fill(c.part_is("back") & c.dots(1.7, .42, 2), "c3cce2")
    plumage(c, wing, None)
    w = c.part_is("wing_") & (np.abs(c.nx) > .5)
    c.fill(w & ((c.j % 4) == 3) & (c.i % 4 != 0), dark)
    if breed == "coturnix":
        c.fill(w & ((c.j % 4) == 1) & (c.i % 4 == 2), pale)
    c.eyes(head, 5.9, tall=1.0)


def hooves(c, color, height=1.5):
    h = c.part_is("leg_") & (c.y < height)
    c.fill(h, color)
    c.tone[h & c.front & (np.abs(c.i - (c.fw - 1) / 2) < .6)] *= .7


def snout(c, color, nose, mouth=None, wide=.62):
    m = c.part_is("muzzle")
    x, y, z = c.span(m)
    c.fill(m, color)
    c.fix(m & c.front & (y > .55) & (y < .85) & (np.abs(x) > wide - .28) & (np.abs(x) < wide), nose)
    if mouth:
        c.fix(m & c.front & (y > .08) & (y < .24) & (np.abs(x) < .7), mouth)


def buffalo(c, breed):
    coat, dark, legs, nose, horn, tip = {
        "murrah": ("2b282e", "1c1a1f", "232026", "4a4449", "57504e", "2b2827"), "swamp": ("77726c", "5d5852", "6a645e", "4b4644", "8a8174", "3f3a36"),
        "carabao": ("8a6248", "664531", "5b3d2c", "4a3830", "9c8f7c", "453a32"), "white_buffalo": ("efe6da", "d9ccbc", "e2d6c6", "d79f94", "d9c9a6", "8c7a5e")}[breed]
    c.fill(None, coat)
    body, head = c.part_is("body", "withers"), c.part_is("head")
    x, y, z = c.span(head)
    if breed == "swamp":  # pale chevrons on the throat, pale stockings
        c.fill(body & (c.nz < -.5) & (np.abs(c.h - .55 + np.abs(c.x) * .05) < .05), "b9b2a6")
        c.fill(body & (c.nz < -.5) & (np.abs(c.h - .3 + np.abs(c.x) * .05) < .05), "b9b2a6")
        c.fill(c.part_is("leg_") & (c.y < 5.5), "a39b90")
    elif breed == "carabao":
        c.fill(body & (c.h > .9 + c.wave(3, 2, .06)), "9d7556")
        c.fill(c.part_is("leg_") & (c.y < 5), "3f2c22")
    elif breed == "murrah":
        c.fill(head & c.front & (np.abs(x) < .3) & (y > .72), "e9e4dc")  # a star
    if breed != "swamp" and breed != "carabao":
        c.fill(c.part_is("leg_"), legs)
    hooves(c, "2a2422" if breed != "white_buffalo" else "8b7565")
    c.fill(c.part_is("tuft"), dark if breed != "white_buffalo" else "cdbda8")
    c.fill(c.part_is("ear"), coat)
    ears = c.part_is("ear")
    c.fill(ears & c.front, "c58f86" if breed == "white_buffalo" else "6f5450")
    c.fill(c.part_is("udder"), "d89a94" if breed == "white_buffalo" else "8d6a66")
    snout(c, nose, "191517" if breed != "white_buffalo" else "8a4f4a", "2a2223" if breed != "white_buffalo" else "a8665f")
    horns = c.part_is("horn_")
    c.fill(horns, horn)
    c.fill(c.part_has("_3", "_4") & horns, tip)
    c.tone[horns & ((c.x * 1.5 + c.z * 1.5 + 60).astype(int) % 3 == 0)] *= .85
    c.hair(body | head | c.part_is("leg_", "neck", "tuft"), .05, 3, 1)
    c.hair(body & (c.h > .8), .04, 2, .7)
    c.round_off(body, .16)
    c.grain(.015)
    c.eyes(head, 12.4)


def alpaca(c, breed):
    coat, shade_, face, leg = {"huacaya": ("f3ead8", "e4d6bb", "e8d8ba", "e6d8bd"), "fawn": ("c9925a", "b07b45", "a87444", "b98650"),
                               "black_alpaca": ("3a2f32", "2a2226", "2c2427", "2f2629"), "rose_grey": ("c3a3a2", "a98a8a", "f2e8e2", "f0e6e0")}[breed]
    c.fill(None, coat)
    head, neck, body = c.part_is("head"), c.part_is("neck"), c.part_is("body", "back", "topknot", "tail")
    x, y, z = c.span(head)
    if breed == "rose_grey":  # white face, throat and stockings under a rose blanket
        c.fill(neck & c.front, "eadfd9")
        c.fill(c.part_is("body") & (c.t < .06), "eadfd9")
        c.fill(c.part_is("body") & c.blobs((4, 3, 4), .42, 2), "b39190")
    elif breed == "fawn":
        c.fill(neck & c.front, "d8a870")
    c.fill(head & c.front, face)
    c.fill(c.part_is("leg_"), leg)
    c.fill(c.part_is("leg_") & (c.y > 4.5), coat)  # woolly thighs
    hooves(c, "2e2624", 1)
    c.wool(body | neck | (head & ~c.front) | (c.part_is("leg_") & (c.y > 4.5)), .055, 2.0)
    c.hair(c.part_is("leg_") & (c.y <= 4.5), .04)
    c.round_off(c.part_is("body"), .14)
    c.fill(c.part_is("ear_"), coat)
    c.fill(c.part_is("ear_") & c.front, "d59a92" if breed != "black_alpaca" else "7c5458")
    snout(c, face, "3a2a2a" if breed != "black_alpaca" else "120e10", "6a4a46" if breed != "black_alpaca" else "151012", .7)
    c.eyes(head, 23.2)


def deer(c, breed):
    coat, back, belly, leg = {"red_deer": ("a5552c", "7d3d1e", "dcb88c", "8a4826"), "fallow": ("c08548", "5a3a22", "f3e8d4", "c99560"),
                              "sika": ("6b4630", "33211a", "cdb79a", "5a3a2a"), "white_hart": ("f6f3ec", "e8e3d8", "ffffff", "ebe5da")}[breed]
    c.fill(None, coat)
    body, neck, head = c.part_is("body"), c.part_is("neck"), c.part_is("head")
    x, y, z = c.span(head)
    c.fill(body & (c.h < .17 + c.wave(3, 1, .1)), belly)
    c.fill(body & (c.nz > .5) & (np.hypot(c.x, c.y - 13.6) < 2.9), belly)  # rump patch
    c.fill(neck & c.front & (c.y > 14.4), belly)
    c.fill(c.part_is("tail"), belly)
    c.fill(c.part_is("tail") & (c.nz > .5), back)
    if breed != "white_hart":
        c.fill((body | neck) & (c.ny > .5) & (np.abs(c.x) < .8), back)  # a dark line down the back
        c.fill(head & (y > .8) & (np.abs(x) < .5), back)
    if breed in ("fallow", "sika"):  # rows of spots along the flanks
        row = (c.y - 11.2) / 1.75
        k = np.round(row)
        along = (c.z + k * 1.5 + 40) / 3
        near = np.hypot((along - np.round(along)) * 3, (row - k) * 1.75)
        c.fill(body & (np.abs(c.nx) > .5) & (k >= 0) & (k <= 2) & (near < .62), "fbf4e6" if breed == "fallow" else "e6d6bc")
        over = np.hypot((along - np.round(along)) * 3, np.abs(np.abs(c.x) - 2.3))
        c.fill(body & (c.ny > .5) & (over < .62), "fbf4e6" if breed == "fallow" else "e6d6bc")
    c.fill(c.part_is("leg_"), leg)
    c.fill(c.part_is("leg_") & (np.abs(c.nx) > .5) & (c.x * c.nx < 0) | c.part_is("leg_") & (c.nz > .5) & (c.y > 5), belly if breed != "white_hart" else leg)
    hooves(c, "2c221f" if breed != "white_hart" else "8a7a70", 1)
    c.fill(head & c.side & (y < .22), belly)
    ears = c.part_is("ear_")
    c.fill(ears, coat)
    c.fill(ears & c.front, "e6c4ae" if breed != "white_hart" else "eebfb6")
    snout(c, belly if breed != "white_hart" else "f3ece4", "1d1617" if breed != "white_hart" else "c4776e", None, .55)
    m = c.part_is("muzzle")
    mx, my, mz = c.span(m)
    c.fix(m & c.front & (my > .62) & (np.abs(mx) < .75), "1d1617" if breed != "white_hart" else "d98f86")
    c.fill(m & (c.ny > .5), coat)
    a = c.part_is("antler_")
    c.fill(a, "b79a72" if breed != "white_hart" else "e3d3b4")
    c.fill(a & (c.y > 25.2), "efe0c0" if breed != "white_hart" else "fff8e6")
    c.hair(body | neck | head | c.part_is("leg_"), .04, 2.5, .8)
    c.round_off(body, .12)
    c.grain(.015)
    c.eyes(head, 17)


def snail(c, breed):
    skin, shell, band, lip = {"garden": ("a8977a", "b98a4a", "5f3d1e", "e8d2a0"), "roman": ("cdbd9c", "ead8b2", "c09c68", "fff3d8"),
                              "grove": ("9d9a7c", "f2cc34", "3c2214", "3c2214"), "opal": ("d9d3e6", "bfeee6", "e6b8f2", "ffffff")}[breed]
    c.fill(None, skin)
    s = c.part_is("shell", "whorl")
    dy, dz = c.y - 4.9, c.z - .9
    r = np.hypot(dy, dz)
    a = (np.arctan2(dy, dz) / (2 * math.pi)) % 1
    coil = (r / 2 - a) % 1  # one turn out for every 2 pixels
    c.fill(s, shell)
    face = s & (np.abs(c.nx) > .5)
    rim = s & ~face
    across = np.abs(c.x) / 1.5
    if breed == "opal":
        hue = (a * 2 + r * .1) % 1
        for k, tint in enumerate(("b5ece0", "bcd8f8", "d4bef4", "f4bfe0", "f6d6c0", "d8f0c0")):
            c.fill(s & (hue >= k / 6) & (hue < (k + 1) / 6), tint)
    elif breed == "garden":
        c.fill(rim & (np.abs(across - .55) < .2), band)
        c.fill(s & ((a * 13) % 1 < .3) & ~(face & (r < 1.2)), "a0743a")
    elif breed == "roman":
        c.fill(s & ((a * 11) % 1 < .3) & ~(face & (r < 1.2)), "dcc08c")
    else:
        c.fill(rim & (np.abs(across - .5) < .2), band)
    groove = face & (coil < (.3 if breed != "grove" else .42)) & (r > .3) | face & (r <= .55)
    c.fill(groove, band if breed != "opal" else "ffffff")
    c.fill(face & (coil > .8) & ~groove, np.minimum(c.col[face & (coil > .8) & ~groove & ~c.fixed] * 1.08, 255))
    body = c.part_is("foot", "neck", "stalk")
    c.fill(c.part_is("foot") & (c.y < .4), np.minimum(rgb(skin) * 1.12, 255))
    near, second, _ = cells(c.p, 1.0, c.seed)
    c.tone[body & ~c.part_is("stalk") & (second - near < .17)] *= .88  # pebbled skin
    c.tone[c.part_is("neck") & (c.ny > .5) & (np.abs(c.x) < .3)] *= .85
    eye = c.part_is("eye_")
    c.fix(eye, "1a151c")
    c.fix(eye & (c.ny > .5) & (c.i == 0) & (c.j == 1) | eye & c.front & (c.i == 0) & (c.j == 0), "f4f6fa")


def crayfish(c, breed):
    shell, dark, light, claw, tip = {
        "signal": ("8c4a2c", "5e2c1a", "b5703f", "8c4a2c", "d9402c"), "marron": ("4a4630", "2c2a1e", "6f6840", "423e2c", "8a7a3c"),
        "yabby": ("6f8f9c", "455f6e", "9cb8bc", "5d86a8", "e8d8b4"), "blue_crayfish": ("2f6fe0", "1d459c", "6fb0ff", "2f6fe0", "f28a3c")}[breed]
    c.fill(None, shell)
    back = c.part_is("body", "back", "rostrum")
    c.fill(back & (c.y > 3.4) & (np.abs(c.x) < .55), light)
    c.fill(c.part_is("body") & (c.h < .2), light)
    groove = c.part_is("body", "back") & (np.abs(c.z + .7 + np.abs(c.x) * .35) < .27) & (c.y > 1.8)  # the line across the shell
    c.fill(groove, dark)
    c.fill(back & c.dots(2.2, .42, 5, .6) & ~groove, light)
    tail = c.part_is("tail_")
    _, _, tz = c.span(tail)
    c.fill(tail & (((c.z - 2.2) % 1.3) > .85), dark)
    c.fill(tail & (np.abs(c.x) < .5) & (((c.z - 2.2) % 1.3) <= .85), light)
    fan = c.part_is("fan")
    c.fill(fan & (c.z > 8.3), light)
    c.tone[fan & (c.i % 2 == 1)] *= .88
    claws = c.part_is("claw", "pincer")
    c.fill(claws, claw)
    c.fill(c.part_is("claw") & c.dots(1.5, .42, 6, .7), light)
    c.fill(c.part_is("pincer") & (c.z < -8.9), tip)
    if breed == "signal":  # the white signal mark at the joint
        c.fill(c.part_is("claw") & (c.ny > .5) & (np.hypot(np.abs(c.x) - 3, c.z + 6.7) < .75), "f3f0e6")
    limbs = c.part_is("leg_", "shin_", "arm_")
    c.fill(limbs, shell)
    c.fill(c.part_is("shin_"), light)
    c.tone[limbs] *= .93
    c.fill(c.part_is("antenna_"), light)
    c.tone[c.part_is("antenna_") & ((c.z * 2 + 40).astype(int) % 3 == 0)] *= .8
    c.fix(c.part_is("eye_"), "15121a")
    c.fix(c.part_is("eye_") & (c.ny > .5) & (c.i == 0) & (c.j == 1), "f4f6fa")
    c.round_off(c.part_is("body"), .14)
    c.grain(.03)


def silkworm(c, breed):
    base, joint, mark, face = {"white_silkworm": ("f7f2e6", "e4dac6", "b9a88c", "c9ad84"), "zebra": ("f4f0e6", "cfc8ba", "2b2730", "6a5548"),
                               "tiger_silkworm": ("f0b43c", "d8962a", "6a3414", "7a4a26"), "jade": ("a9e0a4", "7cc588", "f6d85a", "e8c46a")}[breed]
    c.fill(None, base)
    seg = c.part_is("segment_")
    c.fill(c.part_is("joint_"), joint)
    c.tone[c.part_is("joint_")] *= .9
    along = (c.z + 4.6) % 1.8
    c.fill(seg & (c.y < 1.1), np.minimum(rgb(base) * .94, 255))
    if breed in ("zebra", "tiger_silkworm"):
        c.fill(seg & (along > .55) & (along < (1.15 if breed == "zebra" else 1.05)) & (c.y > .9), mark)
        if breed == "tiger_silkworm":
            c.fill(seg & (c.ny > .5) & (np.abs(c.x) < .3), mark)
    elif breed == "jade":
        c.fill(seg & (np.abs(c.nx) > .5) & (np.abs(c.y - 1.5) < .28), mark)
        c.fill(seg & (c.ny > .5) & (np.hypot(np.abs(c.x) - .9, along - .85) < .42), mark)
    # breathing holes along each side, and the pair of crescents behind the head
    c.fill(seg & (np.abs(c.nx) > .5) & (np.abs(c.y - 1.5) < .27) & (np.abs(along - .85) < .27), "4a3a34" if breed != "jade" else "3f7a4c")
    if breed in ("white_silkworm", "jade"):
        two = c.part_is("segment_1") & (c.ny > .5)
        ring = np.hypot(np.abs(c.x) - .85, c.z + 1.95)
        c.fill(two & (ring < .62) & (c.z > -2.2), mark if breed != "jade" else "3f7a4c")
    c.round_off(seg, .16)
    head = c.part_is("head")
    c.fill(head, face)
    c.fill(head & (c.y < .8), np.minimum(rgb(face) * .85, 255))
    c.fill(c.part_is("horn"), mark if breed != "white_silkworm" else "d8b98c")
    c.fill(c.part_is("foot_"), joint)
    c.tone[c.part_is("foot_")] *= .88
    c.grain(.02)
    row = head & (c.y > 1.15) & (c.y < 1.95)
    c.fix(row & c.front & (np.abs(c.x) > .55), "16121a")
    c.fix(row & (np.abs(c.nx) > .5) & (c.z < -5.6), "16121a")
    c.fix(row & c.front & (np.abs(c.x) > .55) & (c.y > 1.55) & (np.abs(c.x) < .9), "f4f6fa")


# --- Minecraft's animals. Their young are painted by the same rules, so everything is measured against the body.

HORN = "horn"


def legs_below(c, share):
    """The lower part of the legs, as a share of the leg's length."""
    legs = c.part_has("leg")
    return legs & (c.y < c.y[legs].max() * share)


def face(c, name="head"):
    """The main head box, with the place of each texel on it."""
    head = (c.part == name) & (c.cube == c.main_head)
    return (head, *c.span(head))


def hoof(c, color):
    legs = c.part_has("leg")
    c.fill(legs & (c.y < max(1.05, c.y[legs].max() * .12)), color)


def cow(c, breed):
    head, x, y, z = face(c)
    body, legs = c.part == "body", c.part_has("leg")
    horn = c.small_head
    nose = c.nose
    udder = body & (c.cube == 1)
    paint = {"holstein": ("f7f5ef", "25232a"), "hereford": ("8c3a1c", "f6eddd"), "highland": ("b9652a", "8a431a"), "blue_roan": ("7f8ca0", "3a4252"),
             "crimson": ("a3142c", "f4e6e2"), "chanterelle": ("e29a26", "b66d12"), "morel": ("b08a5c", "54381f"), "glowcap": ("1b6a70", "8ff8dc")}[breed]
    coat, mark = paint
    c.fill(None, coat)
    muzzle, hooves_ = "d8a49a", "2e2829"
    if breed == "holstein":
        patch = c.blobs((6.5 * c.unit, 7 * c.unit, 7 * c.unit), .06, 5, .12)
        c.fill(patch & body & (c.h > .08), mark)
        c.fill(legs & (c.y > c.y[legs].max() * .84), mark)
        c.fill(head, mark)
        c.fill(head & (np.abs(x) < .3 - .12 * (y > .5)) & (c.front | (c.ny > .5)), coat)
        muzzle = "e8b4ac"
    elif breed == "hereford":
        c.fill(head & (z < .75), mark)
        c.fill(head & (np.abs(c.nx) > .5) & (z > .55 - .1 * y), coat)
        c.fill(body & (c.h < .17 + c.wave(4, 1, .07)), mark)
        c.fill(body & (c.nz < -.5) & (np.abs(c.x) < 2.6 * c.unit + c.wave(2, 3, .5)), mark)
        c.fill(body & (c.ny > .5) & (c.t < .5 + c.wave(1.2, 6, .12)) & (np.abs(c.x) < 1.3 * c.unit + c.wave(2, 5, .5)), mark)
        c.fill(legs_below(c, .42), mark)
        muzzle = "eab8a8"
    elif breed == "highland":
        c.blend(body, "8f4517", "d98743", c.h * .8 + .1 + c.wave((1.1, 9, 1.1), 2, .45))
        c.fill(legs, "a5551f")
        c.fill(head, "c06f2f")
        lock = noise(c.p, (.9, 30, .9), c.seed) * .22  # the long fringe, in uneven locks over the eyes
        c.fill(head & (c.front | (c.nx != 0) & (z < .5)) & (y > .52 + lock), "eda65c")
        c.fill(head & (c.ny > .5), "eda65c")
        c.fill(head & c.front & (y > .52 + lock) & (noise(c.p, (.7, 30, 30), c.seed + 3) > .2), "c67c36")
        muzzle = "caa08c"
    elif breed == "blue_roan":
        roan = noise(c.p, (1.3, 2.2, 1.3), c.seed)
        c.fill(body & (roan > .32), "929fb2")
        c.fill(body & (roan < -.38), "6c798e")
        c.fill(head | legs, mark)
        c.fill(body & (c.nz < -.5) & (c.h > .5 + c.wave(2, 3, .2)), "566076")
        c.fill(legs & (c.y > c.y[legs].max() * (.72 + c.wave(1.5, 4, .1))), "66738a")
        muzzle = "4d4a55"
    elif breed == "crimson":  # a red cap with white warts
        c.fill((body | head) & (c.h > -9) & c.dots(4.2 * c.unit, 1.25 * c.unit, 3, .8), mark)
        c.fill(legs, "eddcd2")
        c.fill(legs & (c.y > c.y[legs].max() * .72), coat)
        muzzle = "e3b9b0"
    elif breed == "chanterelle":  # gills run up the sides and fork
        c.blend(body, "c67f18", "f4b845", c.h)
        fork = c.z + np.where(c.h > .5, .9, 0) * np.sin(c.z)
        c.fill(body & (np.abs(c.nx) > .5) & (c.h < .82 + c.wave(3, 2, .1)) & (np.abs((fork / (1.8 * c.unit)) % 1 - .5) < .17), mark)
        c.fill(body & (np.abs(c.nz) > .5) & (c.h < .8) & (np.abs((c.x / (1.8 * c.unit)) % 1 - .5) < .17), mark)
        c.fill(legs, "f3cf7a")
        c.fill(head, "eaa734")
        muzzle = "f3cf7a"
    elif breed == "morel":  # honeycombed
        near, second, _ = cells(c.p * np.array([[1, .72, 1]]), 3.1 * c.unit, c.seed + 2)
        pit = second - near > .75 * c.unit
        c.fill((body | head) & pit, "6b4a2c")
        c.fill((body | head) & (second - near > 1.5 * c.unit), mark)
        c.fill(legs, "e4d2b0")
        muzzle = "e4d2b0"
    elif breed == "glowcap":
        c.blend(body, "11444e", "23858a", c.h)
        c.fill(legs, "a7dcd2")
        c.fill(legs & (c.y > c.y[legs].max() * .75), "165660")
        near, _, who = cells(c.p, 3.8 * c.unit, c.seed * 7 + 3)
        c.fill((body | head) & (near < 1.25 * c.unit) & (who < .75), "3fc8b4")
        c.fix((body | head) & (near < .75 * c.unit) & (who < .75), "c8fff0")
        muzzle = "a7dcd2"
    if breed == "highland":
        c.hair(body | head | legs, .1, 6, .8)
    elif breed != "morel":
        c.hair(body | head | legs, .04, 2.5, .9)
    c.round_off(body & (c.cube == 0), .14)
    c.fill(udder, "e2a49e" if breed not in ("blue_roan", "glowcap") else "b98a92")
    c.fill(horn, "e2d6bc" if breed not in ("blue_roan", "holstein") else "b9ad9a")
    if horn.any():
        top = c.y > c.y[horn].max() - 1.2 * c.unit
        c.fill(horn & top, "4a3d36")
    hoof(c, hooves_)
    c.fill(nose, muzzle)
    nx, ny, _ = c.span(nose)
    c.fix(nose & c.front & (np.abs(np.abs(nx) - .52) < .19) & (ny > .5) & (ny < .85), "3a2a2c")
    c.eyes(head, c.eye[0], tall=1, deep=1, front=1)


def sheep(c, breed):
    head, x, y, z = face(c)
    legs = c.part_has("leg")
    skin, wool = {"merino": ("ecd3b8", "f5ecd8"), "suffolk": ("2c282b", "e9e4d8"), "jacob": ("4c352a", "eee6d6"), "golden": ("e8c06a", "f6cf52")}[breed]
    c.fill(None, wool)
    c.fill(head | legs, skin)
    if breed == "jacob":  # a badger face: white blaze, dark cheeks
        c.fill(head & (np.abs(x) < .34) & (c.front | (c.ny > .5)), "f1eadc")
        c.fill(legs_below(c, .3), "f1eadc")
    if breed == "merino":
        c.fill(legs_below(c, 1) & (c.y > c.y[legs].max() * .5), wool)
    if breed == "golden":
        c.fill(legs & (c.y > c.y[legs].max() * .5), wool)
    c.hair(head | legs, .035, 2.5, .9)
    c.wool(c.part == "body", .05, 1.8)
    hoof(c, "3a2f2c" if breed != "suffolk" else "17151a")
    c.fix(head & c.front & (y < .24) & (np.abs(x) < .34), "d9908a" if breed != "suffolk" else "4a4247")
    c.fix(head & c.front & (y > .12) & (y < .24) & (np.abs(np.abs(x) - .25) < .09), "6a3a38" if breed != "suffolk" else "0f0d10")
    c.eyes(head, c.eye[0], tall=1, deep=1, front=1)


def fleece(c, breed):
    base = {"merino": "f8f1e0", "suffolk": "e9e5da", "jacob": "f0e9da", "golden": "f4c944"}[breed]
    c.fill(None, base)
    if breed == "jacob":
        c.fill(c.blobs((6 * c.unit, 6 * c.unit, 6 * c.unit), .1, 5, .12), "57402f")
    if breed == "golden":
        c.blend(c.part == "body", "d99f22", "ffe27a", c.h * .9 + .1)
    if breed == "merino":  # deep folds
        c.tone[(c.part == "body") & (np.abs((c.z / 3.2 + noise(c.p, 4, 3) * .25) % 1 - .5) < .09)] *= .87
    c.wool(np.ones(len(c.p), bool), .055, 2.2)
    c.round_off(c.part == "body", .12)


def pig(c, breed):
    head, x, y, z = face(c)
    body, legs, nose = c.part == "body", c.part_has("leg"), c.nose
    coat, mark, snout_, hole = {"berkshire": ("2f2a30", "f1e9e2", "e2b3ac", "7a4c4c"), "tamworth": ("c8692f", "e09a5c", "e3a184", "7a3a28"),
                                "saddleback": ("2d282d", "ecaca6", "8a6a6e", "2a1e22"), "golden_truffler": ("e2aa34", "7a4a1c", "8a5a34", "3a2214")}[breed]
    c.fill(None, coat)
    if breed == "berkshire":
        c.fill(legs_below(c, .55), mark)
        c.fill(head & c.front & (y < .62) & (np.abs(x) < .62 - .35 * y), mark)
        c.fill(body & (c.nz > .5) & (c.h > .55) & (np.abs(c.x) < 1.2 * c.unit), mark)
    elif breed == "tamworth":
        c.fill(body & (c.h < .26 + c.wave(3, 1, .1)), mark)
        c.fill(body & (c.ny > .5) & (np.abs(c.x) < 1.2 * c.unit + c.wave(1.5, 2, .5)), "93421a")
        c.fill(head & (y > .84), "a9521f")
        c.fill(legs_below(c, .5), "a9521f")
        c.fill(head & c.front & (y < .4), mark)
    elif breed == "saddleback":
        belt = body & (c.t > .07 + c.wave(2, 1, .02)) & (c.t < .36 + c.wave(2, 2, .03))
        c.fill(belt, mark)
        c.fill(c.part_is("left_front", "right_front"), mark)
    else:
        c.blend(body, "c98a20", "f3c654", c.h)
        c.fill(body & (c.ny > .5) & (np.abs(c.x) < 1.1 * c.unit + c.wave(1.5, 2, .5)), mark)
        c.fill((body | head) & (c.h > .1) & c.dots(4.6 * c.unit, 1.5 * c.unit, 3, .7), mark)
        c.fill(legs_below(c, .6), mark)
        c.fill(head & c.front & (y < .42), "a8702c")
    c.hair(body | head | legs, .04, 2.2, .8)
    c.round_off(body, .16)
    hoof(c, "3b2c2c" if breed != "berkshire" else "8d7a74")
    ear = head & (y > .72) & (y < .97) & (np.abs(x) > .72) & c.front
    c.fill(ear, {"berkshire": "221e24", "tamworth": "93421a", "saddleback": "1f1b20", "golden_truffler": "8a5a1e"}[breed])
    c.fill(nose, snout_)
    nx, ny, _ = c.span(nose)
    c.tone[nose & (c.ny > .5)] *= 1.08
    c.fix(nose & c.front & (np.abs(np.abs(nx) - .5) < .2) & (ny > .3) & (ny < .72), hole)
    c.eyes(head, c.eye[0], tall=1, deep=1, front=1)


def chicken(c, breed):
    body, head = c.part == "body", c.part == "head"
    if not head.any():
        return chick(c, breed)
    wings = c.part_has("wing")
    x, y, z = c.span(head)
    c.fill(None, {"leghorn": "fbfaf5", "rhode_red": "8a2f18", "barred_rock": "e4e4e6", "silver_crest": "dfe6f2"}[breed])
    if breed == "leghorn":
        c.fill(body & (c.t > .8), "eceae2")
    elif breed == "rhode_red":
        c.blend(body, "7a2814", "a33d1f", c.h)
        c.fill(head, "a8441f")
        c.fill(body & (c.t > .78 + c.wave(1.5, 1, .06)), "1d2a24")  # beetle-green tail
    elif breed == "barred_rock":
        bar = np.where(c.side, c.y, c.z)
        c.fill((body | head | wings) & (bar % 1.5 < .75), "34343c")
    else:
        c.fill(body & (c.t > .8), "39466e")
        c.fill(head & (y > .78), "f6f8ff")
        c.fill(head & (y < .3), "aebad4")
    c.feathers(body, .07 if breed != "barred_rock" else .02)
    if breed == "silver_crest":  # every feather edged in blue
        row = (c.j % 4 == 3) & ((c.i + (c.j // 4 % 2) * 2) % 4 > 0)
        c.fill((body & (c.t <= .8) | wings) & row, "5a6ea6")
    wy = c.span(wings)[1]
    c.fill(wings & (np.abs(c.nx) > .5) & (wy < .3), {"leghorn": "e6e3d8", "rhode_red": "3a1a14", "barred_rock": "34343c", "silver_crest": "39466e"}[breed])
    c.round_off(body, .12)
    c.grain(.02)
    comb = "d62a22" if breed != "silver_crest" else "7d4ac0"
    c.fill(c.part_has("red_thing"), comb)
    c.fill(head & (c.ny > .5) & (np.abs(x) < .3), comb)
    c.fill(head & (np.abs(c.nx) > .5) & (y < .32) & (y > .12) & (z > .3) & (z < .7), comb if breed != "silver_crest" else "a78be0")  # ear lobe
    beak = c.part_has("beak")
    c.fill(beak, "e8a83a" if breed != "silver_crest" else "8f97b4")
    c.tone[beak & c.side & (c.j == c.fh - 1)] *= .75
    legs = c.part_has("leg")
    c.fill(legs, "efc04a" if breed != "silver_crest" else "9aa3c0")
    c.tone[legs & (c.j % 3 == 2)] *= .85
    c.eyes(head, c.eye[0], tall=1, deep=1, front=.5)


def chick(c, breed):
    c.fill(None, {"leghorn": "ffe884", "rhode_red": "d08a4a", "barred_rock": "4c4a52", "silver_crest": "dfe4f2"}[breed])
    body = c.part == "body"
    x, y, z = c.span(body & (c.cube == 0))
    if breed == "barred_rock":
        c.fill(body & (y < .35), "f2ecc8")
        c.fill(body & (c.ny > .5) & (np.hypot(c.x, c.z + .8) < .75), "f2ecc8")
    if breed == "rhode_red":
        c.fill(body & (np.abs(c.x) < .55) & ((c.ny > .5) | (c.nz > .5)), "9a5226")
    if breed == "silver_crest":
        c.fill(body & (np.abs(c.x) < .55) & ((c.ny > .5) | (c.nz > .5)), "8c9cc4")
    c.wool(body, .035, 1.4)
    c.fill(body & (c.cube == 1) | c.part_has("leg"), "f0a23a")
    c.eyes(body & (c.cube == 0), c.eye[0], tall=1, deep=1, front=.5)


def rabbit(c, breed):
    body, head, ears = c.part_is("body") & ~c.part_has("head", "leg", "tail"), c.part_has("head") & ~c.part_has("ear"), c.part_has("ear")
    legs, tail = c.part_has("leg"), c.part_has("tail")
    x, y, z = c.span(head)
    coat, belly, tip = {"flemish": ("8b8a8c", "d9d6d0", "4a484c"), "rex": ("9a5a34", "e3b98c", "5e3018"), "angora": ("fbf8f1", "ffffff", "c4bcb4"),
                        "harlequin": ("e8963a", "e8963a", "2d2626")}[breed]
    c.fill(None, coat)
    low = c.y < (6.5 if c.y.max() > 14 else 3)
    if breed == "harlequin":  # split down the face, banded round the body, one ear of each
        bands = np.floor((c.z + 40) / (2.6 * c.unit_y)).astype(int) % 2 == 0
        c.fill(body & (bands ^ (c.x > 0)), tip)
        c.fill(head & (c.x > 0), tip)
        c.fill(ears & (c.x < 0), tip)
        c.fill(legs & (c.x > 0), tip)
        c.fill(tail, tip)
    else:
        c.fill(body & (c.ny < -.3) | body & low & c.side, belly)
        c.fill(tail & (c.ny < .3), belly)
        c.fill(head & (y < .2), belly)
        ey = c.span(ears)[1]
        c.fill(ears & (ey > .82), tip)
        if breed == "angora":
            c.fill(head & c.front & (y < .42) & (np.abs(x) < .5), "ddd6cd")
    inner = ears & (c.nz < -.2) & (c.i > 0) & (c.i < c.fw - 1) & (c.j > 0)
    c.fill(inner, "dba49c" if breed != "harlequin" else "c08a80")
    fur = body | head | legs | tail
    if breed == "angora":
        c.wool(body | tail | head & ~c.front, .07, 1.7)
        c.hair(fur, .04, 3.5, .8)
    else:
        c.hair(fur, .05 if breed != "rex" else .025, 1.8, .8)
    c.fix(head & c.front & (y > .3) & (y < .42) & (np.abs(x) < .21), "d98a8a")
    c.eyes(head, c.eye[0], tall=1, deep=1, front=.5)


def goat(c, breed):
    body, legs, horns = c.part == "body", c.part_has("leg"), c.part_has(HORN)
    head = c.part_has("nose", "HeadMain") | (c.part == "head") & c.is_baby
    ears = c.part_has("ear") & ~c.part_has("beard") | (c.part == "head") & (c.cube < 2) & ~c.is_baby
    beard = (c.part == "head") & (c.cube == 2)
    ax = np.abs(c.x - (0 if c.is_baby else .5))
    lo, hi = c.p[head].min(0), c.p[head].max(0)
    y, z = (c.y - lo[1]) / (hi[1] - lo[1]), (c.z - lo[2]) / (hi[2] - lo[2])
    coat, mark, leg = {"saanen": ("fbf8f0", "efe9dc", "f1ebde"), "toggenburg": ("8a6444", "f5eee0", "f5eee0"), "nubian": ("3a2620", "c98f58", "2b1c18"),
                       "moonlit": ("4a5688", "dfe6ff", "363f6c")}[breed]
    c.fill(None, coat)
    c.fill(beard, mark)
    wide = (hi[0] - lo[0]) / 2
    if breed == "toggenburg":
        c.fill(legs, mark)
        c.fill(legs & (c.y > c.y[legs].max() * .8), coat)
        c.fill(head & (ax > wide * .5) & (c.ny > .3) | head & (np.abs(c.nx) > .5) & (np.abs(y - .55) < .13), mark)  # stripes from eye to muzzle
        c.fill(ears, mark)
        c.fill(body & (c.nz > .5) & (np.abs(c.x - .5) < 1.3) & (c.h < .75), mark)
    elif breed == "nubian":
        c.fill(legs, leg)
        c.fill(head & (ax > wide * .5) & (c.ny > .3) | head & (np.abs(c.nx) > .5) & (np.abs(y - .55) < .13), mark)
        c.fill(ears, "f0e4d2")
        c.fill(body & (c.h < .2 + c.wave(2.5, 2, .1)), mark)
        c.fill(body & c.blobs((4, 4, 4), .5, 6), "f0e4d2")
    elif breed == "moonlit":
        c.blend(body | head, "343d6c", "6674ac", np.clip(c.h, 0, 1))
        c.fill(legs, leg)
        c.fill(legs_below(c, .35), "b9c4ec")
        c.fill((body | head) & c.dots(3.6 * c.unit, .45, 3, .8), "f2f5ff")  # stars, and a crescent moon on each flank
        cy, cz = c.p[body][:, 1].mean() + .5, c.p[body][:, 2].max() - 4.2 * c.unit
        big = np.hypot(c.y - cy, c.z - cz) < 2.7 * c.unit
        cut = np.hypot(c.y - cy - .8 * c.unit, c.z - cz - 1.2 * c.unit) < 2.3 * c.unit
        c.fill(body & (np.abs(c.nx) > .5) & big, "4a5688")
        c.fix(body & (np.abs(c.nx) > .5) & big & ~cut, "fbf6d8")
        c.fill(ears, "8b98cc")
        c.fill(beard, "dfe6ff")
    else:
        c.fill(ears, "f3dcd2")
    c.hair(body | head | legs | beard, .05, 4, .8)
    c.round_off(body, .14)
    hoof(c, "3a3230")
    c.fill(horns, {"saanen": "a89a86", "toggenburg": "8a7a68", "nubian": "5a4c42", "moonlit": "f2e6b0"}[breed])
    c.tone[horns & ((c.y * 2 + 60).astype(int) % 3 == 0)] *= .82
    tip = head & (z < .1) & (c.nz < -.3)
    c.fill(tip & (y < .75), {"saanen": "f0cfc6", "toggenburg": "6a4a34", "nubian": "2b1c18", "moonlit": "343d6c"}[breed])
    c.fix(tip & c.side & (np.abs(ax - wide * .5) < .3) & (c.j >= 2) & (c.j < 4), "2a1c1e")
    band = head & (np.abs(c.nx) > .5)
    ez = lo[2] + (hi[2] - lo[2]) * .5
    eye = band & (np.abs(c.i - c.fw * .5 + .5) < 1.1) & (c.j >= c.fh // 3 - 1) & (c.j < c.fh // 3 + 1)
    c.fix(eye, "e0a83a" if breed != "moonlit" else "fff2a8")
    c.fix(eye & (c.j == c.fh // 3), "17131a")


def horse(c, breed):
    body, legs = c.part == "body", c.part_has("leg")
    mane, tail = c.part_has("mane"), c.part_has("tail")
    skull, muzzle, neck = (c.part == "head_parts/head"), c.part_has("upper_mouth"), c.part == "head_parts"
    ears = c.part_has("ear")
    if not muzzle.any():
        muzzle = skull & (c.z < c.z[skull].min() + 3.2)
    coat, hair_, leg = {"draft": ("7c4324", "1f1816", "3a241b"), "appaloosa": ("7f6a60", "3b2f2e", "5a4a45"), "palomino": ("d9a04a", "fbf3dc", "d09443"),
                        "pearl": ("ece6ee", "cfd6ea", "e0dbe8")}[breed]
    c.fill(None, coat)
    c.fill(legs, leg)
    blaze = (skull | muzzle) & ((c.nz < -.3) | (c.ny > .3)) & (np.abs(c.x) < 1.05)
    if breed == "draft":  # a white face and long white feather over the hooves
        c.fill(body & (c.h < .2), "6a371c")
        c.fill(legs_below(c, .58), "f5efe2")
        c.fill(blaze, "f5efe2")
    elif breed == "appaloosa":
        c.fill(body & (c.t > .5 + c.wave(3, 1, .1)), "f4eee6")  # the blanket and its spots
        c.fill(body & (c.t > .56) & c.dots(2.4 * c.unit, .62 * c.unit, 2, .9), "4a3630")
        c.fill(c.part_is("left_hind", "right_hind") & (c.y > c.y[legs].max() * .8), "f4eee6")
        c.fill(muzzle, "a78f86")
    elif breed == "palomino":
        c.blend(body, "c98d38", "e8b765", c.h)
        c.fill(legs_below(c, .38), "fbf3dc")
        c.fill(blaze, "fbf3dc")
    else:
        sheen = (c.z * .09 + c.y * .13 + noise(c.p, 7, 3) * .22) % 1
        for k, tint in enumerate(("f3eaf0", "e6e4f6", "dde9f5", "e4f2ec", "f6eee2")):
            c.fill((body | neck | skull) & (sheen >= k / 5) & (sheen < (k + 1) / 5), tint)
        c.fill(muzzle, "e9c6cc")
    if breed == "draft":
        c.fill(muzzle & ~blaze, "4a2a1c")
    c.fill(ears, coat if breed != "draft" else "5a2f18")
    c.fill(mane | tail, hair_)
    c.hair(body | neck | skull | legs | muzzle, .035, 2.5, 1)
    c.hair(mane | tail, .09, 6, .7)
    c.round_off(body, .13)
    hoof(c, {"draft": "4a3a32", "appaloosa": "6a5a4e", "palomino": "8a7258", "pearl": "a9a4b8"}[breed])
    front = c.z[muzzle].min()
    c.fix(muzzle & (np.abs(c.nx) > .5) & (c.z < front + 1.6) & (c.j > 1) & (c.j < 4), "2a1d1c" if breed != "pearl" else "9a6a74")
    lo = c.z[skull].min()
    if c.is_baby:
        eye = skull & (np.abs(c.nx) > .5) & (np.abs(c.i / c.fw - .5) < .12) & (c.j >= 2) & (c.j < 4)
    else:
        eye = skull & (np.abs(c.nx) > .5) & (np.where(c.nx > 0, c.i, c.fw - 1 - c.i) < 3) & (np.where(c.nx > 0, c.i, c.fw - 1 - c.i) >= 1) & (c.j >= 3) & (c.j < 5)
    c.fix(eye, "17121a" if breed != "pearl" else "3c5a9a")
    c.fix(eye & (c.j == c.j[eye].min()) & (c.i % 2 == 0), "f4f6fa")


def bee(c, breed):
    """Vanilla's face, bands and wings, in the breed's own colors."""
    coat, band, dark, face_ = {"italian": ("f2b632", "5a2f14", "3a1d0e", "ffd76a"), "carniolan": ("a48c68", "4a3a2e", "2b211c", "c9b48c"),
                               "buckfast": ("d97a2a", "4a1f10", "2c120b", "f0a350"), "frost": ("bfe6f8", "4a78ac", "2f5484", "e8f8ff")}[breed]
    old = c.old
    light = old @ np.array([.3, .6, .1])
    yellow = (old[:, 0] > 150) & (old[:, 2] < 140) & (light > 120)
    brown = ~yellow & (light < 110)
    body = c.part_has("body") & ~c.part_has("antenna", "stinger")
    c.col = old.astype(float)
    c.fill(body & ~brown, np.array(rgb(coat) * .86))
    c.fill(body & yellow, coat)
    c.fill(body & yellow & (light > 195), face_)
    c.fill(body & brown, band)
    c.fill(body & brown & (light < 45), dark)
    c.fill(c.part_has("leg", "antenna", "stinger"), dark)
    front = body & c.front
    c.fill(front & yellow, face_)
    eyes = front & (light < 110) | front & (old[:, 2] > old[:, 0] + 15)
    c.col[eyes] = old[eyes]
    c.wool(body & ~c.front, .05, 1.6)
    if breed == "frost":
        c.fill(body & ~c.front & c.dots(2.6, .5, 4, .6), "ffffff")
    c.round_off(body, .1)


def fish(c, breed):
    fins = c.part_has("fin")
    body = ~fins
    head = c.part_is("head", "nose")
    trout = breed in ("brook", "rainbow", "brown", "golden_trout")
    lo, hi = c.y[body].min(), c.y[body].max()
    h = (c.y - lo) / (hi - lo)
    # back, flank, belly, fins
    back, flank, belly, fin = {
        "common_carp": ("6b5526", "a88a42", "e2cf94", "8a5a2c"), "mirror_carp": ("5a4a34", "9a8460", "e0d2ac", "7a6244"),
        "grass_carp": ("4d5c34", "8d9c62", "e0e2c4", "66744a"), "koi": ("fbf7f0", "fbf7f0", "ffffff", "ffe9dc"),
        "brook": ("3f4a2c", "6d7442", "e98a3a", "e0692c"), "rainbow": ("5a7a70", "b9c8c4", "f1f1ec", "8a9c98"),
        "brown": ("5e4420", "b08436", "f0d68c", "a8762e"), "golden_trout": ("b98a22", "f2bd34", "f08a4a", "f0913a")}[breed]
    c.fill(None, flank)
    c.fill(body & (h > .7), back)
    c.fill(body & (h < .26), belly)
    c.fill(fins, fin)
    if not trout and breed != "koi":  # scales in a net
        near, second, who = cells(c.p * np.array([[.4, 1, 1]]), 1.35 if breed != "mirror_carp" else 2.6, 4)
        net = body & ~head & (h > .2) & (second - near < (.28 if breed != "mirror_carp" else 0))
        c.tone[net] *= .84
        if breed == "mirror_carp":  # a few big bright scales
            row = body & ~head & ((np.abs(h - .62) < .17) | (np.abs(h - .28) < .1))
            c.fill(row & (near < 1.05) & (who < .7), "e9dcb4")
            c.fill(row & (near < .5) & (who < .7), "fffbe8")
    elif breed == "koi":
        c.fill(body & (h > .22) & c.blobs((5, 5, 4.6), .02, 6, .12), "ef5a1c")
        c.fill(body & (h > .55) & c.blobs((2.4, 2.4, 2.4), .5, 9), "2a2630")
    elif breed == "brook":
        c.fill(body & (h > .7) & (noise(c.p, (1.2, 1.2, .8), 3) > .25), "9aa05c")  # worm tracks on the back
        c.fill(body & (h > .3) & (h < .74) & c.dots(1.5, .42, 4), "f0dc9c")
        c.fill(body & (h > .3) & (h < .6) & c.dots(2.2, .4, 8, .5), "d8402c")
        c.fill(fins & (c.y < lo + .8), "f8f2e4")
    elif breed == "rainbow":
        c.fill(body & (np.abs(h - .5) < .13), "e0647c")
        c.fill(body & (h > .55) & c.dots(1.2, .33, 4, .8), "2c3a38")
        c.fill(fins & c.dots(1.2, .33, 5, .8), "2c3a38")
    elif breed == "brown":
        c.fill(body & (h > .35) & (h < .7) & c.dots(1.7, .62, 4), "d9b45e")  # dark spots in pale rings
        c.fill(body & (h > .35) & c.dots(1.7, .36, 4), "33231a")
        c.fill(body & (np.abs(h - .45) < .12) & c.dots(2, .4, 6, .6), "c8321e")
    elif breed == "golden_trout":
        c.fill(body & (np.abs(h - .48) < .1), "d8452c")
        c.fill(body & ~head & (np.abs(h - .48) < .2) & (np.abs((c.z / 1.9) % 1 - .5) < .17), "8a6a2a")  # the dark bars of a young fish, kept for life
        c.fill(body & (h > .72) & (c.t > .5) & c.dots(1.2, .36, 7), "3a2a14")
    c.tone[fins & ((c.y * 2 + c.z * 2 + 80).astype(int) % 3 == 0)] *= .87
    gill = body & ~head & (c.z < c.z[body & ~head].min() + .5) & (h > .2) & (h < .8)
    c.tone[gill] *= .78
    c.grain(.02)
    sides = c.part_is("head") & (np.abs(c.nx) > .5)
    ez = c.z[sides].min() + 1
    eye = sides & (np.abs(c.z - ez + .25) < .5) & (h > .5) & (h < .76)
    c.fix(eye, "16121a")
    c.fix(eye & (c.z > ez - .2) & (h > .63), "f6e8a0" if breed != "koi" else "ffffff")


VANILLA = {"cattle": cow, "mooshroom": cow, "sheep": sheep, "sheep_fleece": fleece, "pig": pig, "chicken": chicken, "rabbit": rabbit, "goat": goat,
           "horse": horse, "bee": bee, "carp": fish, "trout": fish}
MODELS = {"cattle": "cow", "mooshroom": "cow", "sheep_fleece": "sheep_wool", "carp": "salmon", "trout": "cod"}
# the height in pixels of the bottom of the eyes, grown and young
EYES = {"cow": (19, 11), "sheep": (18, 10), "pig": (11, 6), "chicken": (12, 4), "rabbit": (9, 7)}


def vanilla(animal, breed, source, seed, baby=False):
    """source: vanilla's own texture, for its outline (fringes and fins) and the bee's face."""
    model = MODELS.get(animal, animal)
    if baby:
        model = {"sheep_wool": "sheep"}.get(model, model) + "_baby"
    c = Coat(vanilla_sides(model, source.width * 2, source.height * 2), source.width * 2, source.height * 2, seed)
    pixels = np.asarray(source.convert("RGBA"))[c.ty // 2, c.tx // 2]
    c.old = pixels[:, :3].astype(float)
    c.alpha = pixels[:, 3] > 0
    c.is_baby = baby
    c.unit_y = .6 if baby else 1
    c.eye = (EYES.get(model.removesuffix("_baby"), (0, 0))[baby],)
    heads = c.part == "head"
    c.main_head, c.nose, c.small_head = 0, np.zeros(len(c.p), bool), np.zeros(len(c.p), bool)
    if heads.any() and model.startswith(("cow", "pig")):
        size = {k: np.prod(np.ptp(c.p[heads & (c.cube == k)], axis=0) + .5) for k in np.unique(c.cube[heads])}
        order = sorted(size, key=size.get)
        c.main_head = order[-1]
        c.nose = heads & (c.cube == order[-2])
        c.small_head = heads & ~np.isin(c.cube, order[-2:])
    VANILLA[animal](c, breed)
    return c


NEW = {"duck": duck, "goose": goose, "turkey": turkey, "quail": quail, "water_buffalo": buffalo, "alpaca": alpaca, "deer": deer,
       "snail": snail, "crayfish": crayfish, "silkworm": silkworm}


# --- the mushrooms that grow on a mooshroom

def mushroom(c, breed):
    cap, stem = c.part_is("cap"), c.part_is("stem")
    if breed == "crimson":
        c.fill(None, "f1e6d8")
        c.fill(cap, "b5162c")
        c.fill(cap & (c.ny < -.5), "ecd9c6")
        c.fill(cap & (c.ny > -.5) & c.dots(2.4, .72, 4, .85), "fbf3ea")
    elif breed == "chanterelle":
        c.fill(None, "f0b03a")
        c.fill((cap | stem) & c.side & (c.i % 2 == 1), "d08a1e")
        c.fill(cap & (c.ny > .5), "f7c24e")
        c.fill(cap & (c.ny > .5) & (np.hypot(c.x, c.z) < 1.3), "c98018")
    elif breed == "morel":
        c.fill(None, "eadbbd")
        near, second, _ = cells(c.p, 1.9, c.seed)
        c.fill(cap, "b48d5e")
        c.fill(cap & (second - near > .5), "4f341d")
    else:
        c.fill(None, "bfeee4")
        c.fill(cap, "1f8f8c")
        c.fill(cap & (c.ny < -.5), "8ff8dc")
        c.fill(cap & (c.ny > -.5) & c.dots(1.9, .6, 4), "c8fff0")
    c.grain(.03)


def new(animal, breed, boxes, seed):
    c = Coat(model_sides(boxes), 256, 256, seed)
    (mushroom if animal == "mushroom" else NEW[animal])(c, breed)
    return c
