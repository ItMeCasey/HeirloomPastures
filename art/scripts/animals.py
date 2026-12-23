"""Paints every Pastures coat. Run from anywhere: python art/scripts/animals.py

The coats are in coats.py. Vanilla animals keep vanilla's model; new animals and the mushrooms on a mooshroom get their own
box models (shapes.py, written to art/models). art/sheets/animals_*.png show them all, front and back.
"""
import io
import json
import zipfile
from concurrent.futures import ProcessPoolExecutor
from pathlib import Path

from PIL import Image

import coats
import shapes
import view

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


# animal: (vanilla texture, breeds); the last breed is the rare coat. How each looks: coats.py
VANILLA = {
    "cattle": ("cow/cow_temperate", ["holstein", "hereford", "highland", "blue_roan"]),
    "sheep": ("sheep/sheep", ["merino", "suffolk", "jacob", "golden"]),
    "sheep_fleece": ("sheep/sheep_wool", ["merino", "suffolk", "jacob", "golden"]),
    "pig": ("pig/pig_temperate", ["berkshire", "tamworth", "saddleback", "golden_truffler"]),
    "chicken": ("chicken/chicken_temperate", ["leghorn", "rhode_red", "barred_rock", "silver_crest"]),
    "rabbit": ("rabbit/rabbit_brown", ["flemish", "rex", "angora", "harlequin"]),
    "goat": ("goat/goat", ["saanen", "toggenburg", "nubian", "moonlit"]),
    "horse": ("horse/horse_brown", ["draft", "appaloosa", "palomino", "pearl"]),
    "bee": ("bee/bee", ["italian", "carniolan", "buckfast", "frost"]),
    "carp": ("fish/salmon", ["common_carp", "mirror_carp", "grass_carp", "koi"]),
    "trout": ("fish/cod", ["brook", "rainbow", "brown", "golden_trout"]),
    "mooshroom": ("cow/mooshroom_red", ["crimson", "chanterelle", "morel", "glowcap"]),
}

# the new animals: (breed, coat, mark) for each; the two colors also paint its spawn egg. Models: shapes.py, coats: coats.py
NEW = {
    "duck": [("pekin", "f8f6ee", "e8e4d8"), ("khaki", "a8865c", "6e5436"), ("rouen", "8a6a4a", "d8c8a8"), ("mandarin", "d8702c", "2c5c78")],
    "goose": [("embden", "f8f8f4", "e4e4dc"), ("toulouse", "8c8a84", "d8d6d0"), ("sebastopol", "f4f0e4", "d8d0bc"), ("golden_goose", "f4c430", "fff098")],
    "turkey": [("bronze", "5a3a20", "c08838"), ("bourbon_red", "8c3416", "f0e8dc"), ("narragansett", "4c4a48", "d0ccc4"), ("royal_palm", "f4f2ec", "26242a")],
    "quail": [("coturnix", "a07c4c", "4a3418"), ("bobwhite", "8a5430", "f0e4cc"), ("button", "5c6478", "2c2c38"), ("snowy", "f0f0f4", "c8cce0")],
    "water_buffalo": [("murrah", "26242a", "3c3a40"), ("swamp", "6a6660", "8c8880"), ("carabao", "7c5c48", "c8b098"), ("white_buffalo", "e8e0d4", "d4c8b8")],
    "alpaca": [("huacaya", "f0e6d2", "dccfb4"), ("fawn", "c89458", "a87840"), ("black_alpaca", "34282a", "4a3c3c"), ("rose_grey", "c8a8ac", "e8d8d8")],
    "deer": [("red_deer", "9a5028", "d8b890"), ("fallow", "b87c40", "f4ead8"), ("sika", "5c4030", "d8ccb8"), ("white_hart", "f4f2ec", "dcd8cc")],
    "snail": [("garden", "9a6a34", "5c3c1c"), ("roman", "d8c094", "a08858"), ("grove", "e8d040", "4c2c14"), ("opal", "98d8d0", "e0a8e8")],
    "crayfish": [("signal", "8a3a24", "5c2414"), ("marron", "3c4a2c", "26301c"), ("yabby", "4a6478", "2c4052"), ("blue_crayfish", "2458d8", "78a8f8")],
    "silkworm": [("white_silkworm", "f4f0e4", "dcd4c0"), ("zebra", "e8e4d8", "38343c"), ("tiger_silkworm", "e8b848", "6a3c14"), ("jade", "b0e0a0", "f8d868")],
}


def paint_new(animal, i):
    seed = 500 + list(NEW).index(animal) * 10 + i
    return coats.new(animal, NEW[animal][i][0], shapes.unwrap(shapes.SHAPES[animal]), seed)


def paint_mushroom(breed):
    return coats.new("mushroom", breed, shapes.unwrap(shapes.MUSHROOMS[breed]), 900)


def paint_vanilla(animal, i, baby=False):
    source, breeds = VANILLA[animal]
    seed = list(VANILLA).index(animal) * 10 + i
    return coats.vanilla(animal, breeds[i], vanilla(source + ("_baby" if baby else "")), seed, baby)


def tile(job):
    """One picture for a contact sheet; the name may end in _baby."""
    animal, i, (yaw, pitch) = job
    baby = animal.endswith("_baby")
    animal = animal.removesuffix("_baby")
    if animal == "mushroom":
        layers = [paint_mushroom(list(shapes.MUSHROOMS)[i])]
    elif animal in NEW:
        layers = [paint_new(animal, i)]
    else:
        layers = [paint_vanilla(animal, i, baby)]
        if animal == "sheep" and not baby:
            layers.append(paint_vanilla("sheep_fleece", i))
    return view.draw(layers, 300, yaw, pitch)


def picture(job):
    kind, animal, i = job
    if kind == "new":
        return paint_new(animal, i).image()
    if kind == "mushroom":
        return paint_mushroom(animal).image()
    return paint_vanilla(animal, i, kind == "young").image()


def main():
    (ART / "entity").mkdir(exist_ok=True)
    jobs = {f"{animal}_{breed}": ("grown", animal, i) for animal, (_, breeds) in VANILLA.items() for i, breed in enumerate(breeds)}
    jobs |= {f"{animal}_{breed}_baby": ("young", animal, i) for animal, (source, breeds) in VANILLA.items() if not source.startswith("fish/")
             for i, breed in enumerate(breeds)}
    jobs |= {f"{animal}_{breed}": ("new", animal, i) for animal, breeds in NEW.items() for i, (breed, _, _) in enumerate(breeds)}
    jobs |= {f"mushroom_{breed}": ("mushroom", breed, 0) for breed in shapes.MUSHROOMS}
    with ProcessPoolExecutor(6) as pool:
        for name, pixels in zip(jobs, pool.map(picture, jobs.values())):
            Image.fromarray(pixels, "RGBA").save(ART / "entity" / f"{name}.png")
    for folder, group in (("models", shapes.SHAPES), ("models/mushroom", shapes.MUSHROOMS)):
        (ART / folder).mkdir(parents=True, exist_ok=True)
        for name, boxes in group.items():
            model = {"texture_size": [128, 128], "boxes": shapes.unwrap(boxes)}
            (ART / folder / f"{name}.json").write_text(json.dumps(model, indent=1) + "\n", encoding="utf-8")
    (ART / "sheets").mkdir(exist_ok=True)
    view.sheet(ART / "sheets/animals_vanilla.png", [a for a in VANILLA if a != "sheep_fleece"])
    view.sheet(ART / "sheets/animals_young.png", [a + "_baby" for a, (source, _) in VANILLA.items() if a != "sheep_fleece" and not source.startswith("fish/")])
    view.sheet(ART / "sheets/animals_new.png", list(NEW))


if __name__ == "__main__":
    main()
