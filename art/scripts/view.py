"""Draws painted animals from any side: python art/scripts/view.py <out.png> <animal> [animal...]"""
import math
import sys
from concurrent.futures import ProcessPoolExecutor

import numpy as np
from PIL import Image, ImageDraw


def draw(coats, size=300, yaw=-35, pitch=22):
    """coats: Coat objects drawn together. yaw 0 looks the animal in the face."""
    a, b = math.radians(yaw), math.radians(pitch)
    right = np.array([-math.cos(a), 0, math.sin(a)])
    toward = np.array([-math.sin(a) * math.cos(b), math.sin(b), -math.cos(a) * math.cos(b)])
    up = np.cross(toward, right) * -1
    if up[1] < 0:
        up = -up
    quads, colors, depth = [], [], []
    for c in coats:
        im = c.image()
        rgb = im[c.ty, c.tx, :3].astype(float)
        on = (im[c.ty, c.tx, 3] > 0) & ((c.n @ toward) > .001)
        light = .62 + .38 * np.clip(c.ny, 0, 1) + .22 * np.abs(c.nz) + .08 * np.abs(c.nx)
        light = np.where(c.ny < -.5, .5, light)
        quads.append(c.quad[on])
        colors.append(np.clip(rgb * light[:, None], 0, 255)[on])
        depth.append((c.p @ toward)[on])
    q, col, d = np.concatenate(quads), np.concatenate(colors).astype(int), np.concatenate(depth)
    sx, sy = q @ right, -(q @ up)
    k = min((size - 16) / (sx.max() - sx.min()), (size - 16) / (sy.max() - sy.min()))
    sx = (sx - (sx.max() + sx.min()) / 2) * k + size / 2
    sy = (sy - (sy.max() + sy.min()) / 2) * k + size / 2
    out = Image.new("RGB", (size, size), (104, 128, 92))
    pen = ImageDraw.Draw(out)
    for i in np.argsort(d):
        pen.polygon([(sx[i, m], sy[i, m]) for m in range(4)], fill=tuple(col[i]))
    return out


def sheet(path, names):
    """Every breed of each animal in a row, from the front and then from behind."""
    import animals
    jobs = [(a, i, v) for a in names for v in ((-35, 22), (145, 28)) for i in range(4)]
    with ProcessPoolExecutor(6) as pool:
        tiles = list(pool.map(animals.tile, jobs))
    out = Image.new("RGB", (300 * 8, 300 * len(names)))
    for k, tile in enumerate(tiles):
        out.paste(tile, (k % 8 * 300, k // 8 * 300))
    out.save(path)


if __name__ == "__main__":
    sheet(sys.argv[1], sys.argv[2:])
