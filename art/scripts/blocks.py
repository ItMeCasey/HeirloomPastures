"""Care-block models and the bottled goods. Run from anywhere: python art/scripts/blocks.py"""
import io
import json
import zipfile
from pathlib import Path

from PIL import Image

ART = Path(__file__).resolve().parent.parent
JAR = zipfile.ZipFile(Path.home() / ".gradle/caches/fabric-loom/26.3/minecraft-client.jar")


def box(x0, y0, z0, x1, y1, z1, tex):
    faces = {f: {"texture": "#" + tex} for f in ("north", "south", "east", "west", "up", "down")}
    return {"from": [x0, y0, z0], "to": [x1, y1, z1], "faces": faces}


def model(name, textures, elements):
    textures = {k: f"minecraft:block/{v}" for k, v in textures.items()}
    textures["particle"] = textures[next(iter(textures))]
    (ART / "models" / "blocks").mkdir(parents=True, exist_ok=True)
    (ART / "models" / "blocks" / f"{name}.json").write_text(
        json.dumps({"parent": "minecraft:block/block", "textures": textures, "elements": elements}, indent=1) + "\n", encoding="utf-8")


def trough(fill, level):
    parts = [box(1, 0, 4, 3, 3, 12, "frame"), box(13, 0, 4, 15, 3, 12, "frame"), box(0, 3, 3, 16, 5, 13, "wood"),
             box(0, 5, 3, 16, 9, 5, "wood"), box(0, 5, 11, 16, 9, 13, "wood"), box(0, 5, 5, 2, 9, 11, "wood"), box(14, 5, 5, 16, 9, 11, "wood")]
    if level:
        parts.append(box(2, 5, 5, 14, 5 + level, 11, fill))
    return parts


WOOD = {"wood": "spruce_planks", "frame": "stripped_spruce_log"}
model("feed_trough_empty", WOOD, trough("fill", 0))
model("feed_trough_full", {**WOOD, "fill": "hay_block_top"}, trough("fill", 3))
model("water_trough_empty", WOOD, trough("fill", 0))
model("water_trough_full", {**WOOD, "fill": "blue_stained_glass"}, trough("fill", 3))
nest = [box(1, 0, 1, 15, 2, 15, "wood"), box(1, 2, 1, 15, 7, 3, "wood"), box(1, 2, 13, 15, 7, 15, "wood"), box(1, 2, 3, 3, 7, 13, "wood"),
        box(13, 2, 3, 15, 7, 13, "wood"), box(3, 2, 3, 13, 4, 13, "straw")]
eggs = [box(5, 4, 5, 8, 7, 8, "egg"), box(9, 4, 7, 12, 7, 10, "egg"), box(6, 4, 9, 9, 7, 12, "egg")]
NEST = {"wood": "oak_planks", "straw": "hay_block_side", "egg": "mushroom_stem"}
model("nesting_box_empty", NEST, nest)
model("nesting_box_eggs", NEST, nest + eggs)
model("milking_stool", {"wood": "oak_planks", "leg": "stripped_oak_log"},
      [box(3, 7, 3, 13, 9, 13, "wood"), box(4, 0, 4, 6, 7, 6, "leg"), box(10, 0, 4, 12, 7, 6, "leg"), box(7, 0, 10, 9, 7, 12, "leg")])
inc = [box(1, 0, 1, 15, 5, 15, "base"), box(2, 5, 2, 14, 6, 14, "straw"), box(1, 5, 1, 2, 13, 2, "base"), box(14, 5, 1, 15, 13, 2, "base"),
       box(1, 5, 14, 2, 13, 15, "base"), box(14, 5, 14, 15, 13, 15, "base"), box(1, 13, 1, 15, 15, 15, "base"), box(6, 11, 6, 10, 13, 10, "lamp")]
INC = {"base": "cut_copper", "straw": "hay_block_side", "lamp": "redstone_lamp_on", "egg": "mushroom_stem"}
model("incubator_empty", INC, inc)
model("incubator_eggs", INC, inc + [box(4, 6, 4, 7, 9, 7, "egg"), box(9, 6, 8, 12, 9, 11, "egg")])
model("lead_post", {"post": "stripped_spruce_log", "iron": "iron_block"},
      [box(6, 0, 6, 10, 14, 10, "post"), box(5, 11, 5, 11, 13, 11, "iron"), box(7, 14, 7, 9, 16, 9, "iron")])
model("butcher_block", {"top": "stripped_birch_log_top", "side": "stripped_oak_log", "iron": "iron_block"},
      [box(1, 0, 1, 4, 6, 4, "side"), box(12, 0, 1, 15, 6, 4, "side"), box(1, 0, 12, 4, 6, 15, "side"), box(12, 0, 12, 15, 6, 15, "side"),
       box(0, 6, 0, 16, 12, 16, "top"), box(9, 12, 4, 14, 13, 8, "iron"), box(10, 12, 8, 11, 13, 13, "side")])
model("salt_lick", {"salt": "calcite", "pink": "pink_terracotta", "wood": "oak_planks"},
      [box(3, 0, 3, 13, 2, 13, "wood"), box(4, 2, 4, 12, 9, 12, "pink"), box(5, 9, 5, 11, 10, 11, "salt")])
crate = [box(1, 0, 1, 15, 2, 15, "wood"), box(1, 12, 1, 15, 14, 15, "wood")]
crate += [box(x, 2, z, x + 2, 12, z + 2, "frame") for x in (1, 13) for z in (1, 13)]
crate += [box(x, 2, 1, x + 1, 12, 2, "frame") for x in (5, 10)] + [box(x, 2, 14, x + 1, 12, 15, "frame") for x in (5, 10)]
crate += [box(1, 2, z, 2, 12, z + 1, "frame") for z in (5, 10)] + [box(14, 2, z, 15, 12, z + 1, "frame") for z in (5, 10)]
model("animal_crate", {"wood": "oak_planks", "frame": "stripped_dark_oak_log"}, crate)


def vanilla(path):
    return Image.open(io.BytesIO(JAR.read(f"assets/minecraft/textures/{path}.png"))).convert("RGBA")


def bottle(name, color):
    """Vanilla potion shape at 32px with a new liquid."""
    liquid = vanilla("item/potion_overlay")
    px = liquid.load()
    rgb = [int(color[i:i + 2], 16) for i in (0, 2, 4)]
    for y in range(16):
        for x in range(16):
            r, _, _, a = px[x, y]
            if a:
                px[x, y] = tuple(int(c * r / 255) for c in rgb) + (a,)
    liquid.alpha_composite(vanilla("item/potion"))
    liquid.resize((32, 32), Image.NEAREST).save(ART / "items" / "filled" / f"{name}.png")


for name, color in {"cow_milk_bottle": "fbfaf4", "goat_milk_bottle": "f2eedc", "sheep_milk_bottle": "f6ecd0", "buffalo_milk_bottle": "f8f4ea",
                    "clover_honey": "f4c43c", "wildflower_honey": "d8901c", "orchard_honey": "eca828", "lavender_honey": "c88ac0",
                    "buckwheat_honey": "7a3c10"}.items():
    bottle(name, color)
