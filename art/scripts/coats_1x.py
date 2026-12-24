"""The coats of vanilla's animals for the 1.x builds, whose models are laid out differently. Babies wear the grown coat there.

Needs one 1.21.1 build first, for the game jars. Run: python art/scripts/coats_1x.py
"""
import io
import json
import subprocess
import tempfile
import zipfile
from pathlib import Path

from PIL import Image

import animals
import coats
import vanilla_shapes

ROOT = vanilla_shapes.ROOT
OUT = ROOT / "version-1/src/main/resources/assets/heirloompastures/textures/entity/v1"
SOURCES = {"cattle": "cow/cow", "sheep": "sheep/sheep", "sheep_fleece": "sheep/sheep_fur", "pig": "pig/pig", "chicken": "chicken",
           "rabbit": "rabbit/brown", "goat": "goat/goat", "horse": "horse/horse_brown", "bee": "bee/bee", "carp": "fish/salmon",
           "trout": "fish/cod", "mooshroom": "cow/red_mooshroom"}


def shapes_121():
    artifacts = ROOT / "neoforge-1.21.1/build/moddev/artifacts"
    # the game's own libraries, as a 1.21.1 server run lists them
    libraries = (ROOT / "neoforge-1.21.1/build/moddev/serverLegacyClasspath.txt").read_text(encoding="utf-8").split("\n")
    libraries = [Path(line.strip()).as_posix() for line in libraries if line.strip().endswith(".jar")]
    with tempfile.TemporaryDirectory() as folder:
        args, raw = Path(folder) / "args.txt", Path(folder) / "shapes.json"
        game = next(artifacts.glob("*-merged.jar")).as_posix()
        args.write_text('-cp\n"' + ";".join([game, *libraries]) + '"\n', encoding="utf-8")
        subprocess.run(["java", f"@{args}", str(ROOT / "art/tools/VanillaShapes121.java"), str(raw)], check=True)
        faces = json.loads(raw.read_text(encoding="utf-8"))
    return {k: [[f["part"].strip("/"), f["cube"], f["n"], f["v"]] for f in v] for k, v in faces.items()}


def main():
    coats.VANILLA_SHAPES = shapes_121()
    jar = zipfile.ZipFile(Path.home() / ".gradle/caches/fabric-loom/1.21.1/minecraft-client.jar")
    OUT.mkdir(parents=True, exist_ok=True)
    for order, (animal, (_, breeds)) in enumerate(animals.VANILLA.items()):
        source = Image.open(io.BytesIO(jar.read(f"assets/minecraft/textures/entity/{SOURCES[animal]}.png"))).convert("RGBA")
        for i, breed in enumerate(breeds):
            pixels = coats.vanilla(animal, breed, source, order * 10 + i).image()
            Image.fromarray(pixels, "RGBA").save(OUT / f"{animal}_{breed}.png")
    print("painted", len(list(OUT.glob("*.png"))))


if __name__ == "__main__":
    main()
