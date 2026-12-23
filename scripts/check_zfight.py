"""Finds faces that lie in the same plane, face the same way and overlap: the cause of z-fighting.

Checks every generated block and item model and every animal model. Run: python scripts/check_zfight.py
"""
import itertools
import json
import sys
from pathlib import Path

ASSETS = Path(__file__).resolve().parent.parent / "common/src/main/resources/assets/heirloompastures"
NAMES = {(0, -1): "west", (0, 1): "east", (1, -1): "down", (1, 1): "up", (2, -1): "north", (2, 1): "south"}


def block_boxes(model):
    for i, e in enumerate(model.get("elements", [])):
        assert "rotation" not in e, "rotated elements are not checked; extend this script"
        yield f"element {i} {e['from']}-{e['to']}", e["from"], e["to"], set(e["faces"])


def geo_boxes(model):
    for b in model["boxes"]:
        lo = b["origin"]
        hi = [a + s for a, s in zip(lo, b["size"])]
        yield b["part"], lo, hi, set(NAMES.values())
        # a leg swings about its top, which carries its upper end into the body; only its side faces stay in their planes
        if b["part"].startswith("leg_") and b["size"][1] > 1:
            yield b["part"] + " swinging", lo, [hi[0], hi[1] + b["size"][2], hi[2]], {"east", "west"}


def clashes(boxes):
    for (name, lo, hi, faces), (name2, lo2, hi2, faces2) in itertools.combinations(boxes, 2):
        if name.split()[0] == name2.split()[0] and "swinging" in name + name2:
            continue
        for (axis, sign), face in NAMES.items():
            if face not in faces or face not in faces2:
                continue
            plane = (hi if sign > 0 else lo)[axis]
            if abs(plane - (hi2 if sign > 0 else lo2)[axis]) > 1e-4:
                continue
            area = 1.0
            for other in {0, 1, 2} - {axis}:
                area *= max(0.0, min(hi[other], hi2[other]) - max(lo[other], lo2[other]))
            if area > 1e-4:
                yield f"{face} at {plane}: {name}  vs  {name2}  ({area:.2f})"


def main():
    bad = checked = 0
    files = [(p, block_boxes) for p in sorted((ASSETS / "models").rglob("*.json"))]
    files += [(p, geo_boxes) for p in sorted((ASSETS / "geo").rglob("*.json"))]
    for path, boxes in files:
        found = list(clashes(list(boxes(json.loads(path.read_text(encoding="utf-8"))))))
        checked += 1
        if found:
            print(f"{path.relative_to(ASSETS).as_posix()}: {len(found)} overlapping coplanar faces")
            for line in found:
                print("  " + line)
        bad += len(found)
    print(f"{checked} models checked, {bad} overlapping coplanar faces")
    return 1 if bad else 0


if __name__ == "__main__":
    sys.exit(main())
