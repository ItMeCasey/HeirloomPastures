"""Builds Heirloom Pastures' resources and data from art/. Run after changing art: python scripts/gen_assets.py

Care blocks and items, the breed coats (with baby coats painted the same way from vanilla's baby textures), the new animals'
models and spawn eggs, lang, loot, recipes, tags and spawns.
"""
import json
import shutil
import sys

from PIL import Image

from assetlib import ART, ROOT, Mod

sys.path.insert(0, str(ART / "scripts"))
import animals  # noqa: E402  (art/scripts/animals.py, which paints the coats)

DATA = ROOT / "common/src/main/resources/data"
m = Mod("heirloompastures", "Heirloom Pastures")
if DATA.exists():
    shutil.rmtree(DATA)
ID = m.id
P = ID + ":"


def data(path, value):
    target = DATA / path
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text(json.dumps(value, indent=1) + "\n", encoding="utf-8")


# --- care blocks

def station(ident, names):
    models = []
    for n in names:
        model = json.loads((ART / f"models/blocks/{n}.json").read_text(encoding="utf-8"))
        m.write(f"models/block/{n}.json", model)
        models.append(f"{ID}:block/{n}")
    m.staged(ident, models)


# one model for both stages: CareRenderer draws what is actually inside
for n in ("feed_trough", "water_trough", "nesting_box", "incubator"):
    station(n, [f"{n}_empty", f"{n}_empty"])
for n in ("milking_stool", "lead_post", "salt_lick", "animal_crate"):
    station(n, [n])
# a crate with an animal inside shows the animal between its posts
m.write("models/block/animal_crate_filled.json", json.loads((ART / "models/blocks/animal_crate_filled.json").read_text(encoding="utf-8")))
crate = {"type": "minecraft:model", "model": f"{ID}:block/animal_crate"}
m.write("items/animal_crate.json", {"model": {
    "type": "minecraft:condition", "property": "minecraft:has_component", "component": f"{ID}:crate",
    "on_false": crate,
    "on_true": {"type": "minecraft:composite", "models": [
        {"type": "minecraft:model", "model": f"{ID}:block/animal_crate_filled"},
        {"type": "minecraft:special", "base": f"{ID}:block/animal_crate", "model": {"type": f"{ID}:crated_animal"}}]}}})

for folder in ("items/produce", "items/filled", "items/empty"):
    for png in sorted((ART / folder).glob("*.png")):
        m.item(png.stem, f"{folder}/{png.name}")

# --- coats, models and spawn eggs

for png in sorted((ART / "entity").glob("*.png")):
    m.texture(f"entity/{png.name}", f"entity/{png.stem}")
for seed, (animal, (source, breeds)) in enumerate(animals.VANILLA.items()):
    if source.startswith("fish/"):
        continue
    for i, (breed, coat, mark, pattern, accent) in enumerate(breeds):
        baby = animals.recolor(source + "_baby", coat, mark, pattern, seed * 10 + i, accent)
        baby.save(m.out / f"textures/entity/{animal}_{breed}_baby.png")

EGG = animals.JAR.read("assets/minecraft/textures/item/egg.png")
for model in sorted((ART / "models").glob("*.json")):
    animal = model.stem
    m.write(f"geo/{animal}.json", json.loads(model.read_text(encoding="utf-8")))
    boxes, breeds, *_ = animals.NEW[animal]
    _, coat, mark, _ = breeds[0]
    import io
    egg = Image.open(io.BytesIO(EGG)).convert("RGBA")
    px = egg.load()
    for x in range(egg.width):
        for y in range(egg.height):
            if px[x, y][3]:
                light = animals.lum(px[x, y]) / 200
                base = animals.rgb(mark) if (x * 7 + y * 5) % 11 < 2 else animals.rgb(coat)
                if animals.lum(animals.rgb(coat)) > 200 and (x * 7 + y * 5) % 11 < 2:
                    base = animals.shade(animals.rgb(mark), .7)
                px[x, y] = animals.shade(base, light) + (px[x, y][3],)
    ident = f"{animal}_spawn_egg"
    (m.out / "textures/item").mkdir(parents=True, exist_ok=True)
    egg.save(m.out / f"textures/item/{ident}.png")
    m.write(f"models/item/{ident}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{ID}:item/{ident}"}})
    m.item_model(ident, f"{ID}:item/{ident}")
    name = animal.replace("_", " ").title()
    m.lang[f"item.{ID}.{ident}"] = name + " Spawn Egg"
    m.lang[f"entity.{ID}.{animal}"] = name

# --- names

for animal, (_, breeds) in animals.VANILLA.items():
    for breed, *_ in breeds:
        m.lang[f"breed.{ID}.{breed}"] = breed.replace("_", " ").title()
for animal, (_, breeds, *_) in animals.NEW.items():
    for breed, *_ in breeds:
        m.lang[f"breed.{ID}.{breed}"] = breed.replace("_", " ").title()
# what each animal is called in the world: its breed, then what it is
NOUNS = {"cattle": "Cow", "carp": "Carp", "trout": "Trout"}
FULL = {"koi": "Koi Carp", "swamp": "Swamp Water Buffalo", "white_buffalo": "White Water Buffalo", "white_hart": "White Hart Deer"}
for animal, breeds in [(a, v[1]) for a, v in animals.VANILLA.items()] + [(a, v[1]) for a, v in animals.NEW.items()]:
    if animal == "sheep_fleece":  # a texture group, not an animal
        continue
    animal = {"salmon": "carp", "cod": "trout", "cow": "cattle"}.get(animal, animal)
    noun = NOUNS.get(animal, animal.replace("_", " ").title())
    for breed, *_ in breeds:
        title = m.lang[f"breed.{ID}.{breed}"]
        m.lang[f"animal.{ID}.{animal}.{breed}"] = FULL.get(breed, title if title.endswith(noun) else f"{title} {noun}")
m.lang[f"breed.{ID}.rose_grey"] = "Rose Gray"
m.lang[f"animal.{ID}.alpaca.rose_grey"] = "Rose Gray Alpaca"
for trait in ("size", "yield", "fertility", "temperament", "grade"):
    m.lang[f"trait.{ID}.{trait}"] = ("Grade" if trait == "grade" else trait.title()) + " %s"
m.lang[f"entity.{ID}.champion"] = "Champion %s"
for key, text in {
    "breed": "Breed: %s", "champion": "Champion %s", "young": "Young", "hungry": "Hungry", "happiness": "Happiness: %s",
    "ready": "ready", "waiting": "not yet", "ancestry": "Ancestry (size, yield, fertility, temperament)",
    "kind.milk": "Milk", "kind.egg": "Eggs", "kind.fiber": "Fiber", "kind.feather": "Feathers", "kind.silk": "Silk",
    "kind.antler": "Antlers", "kind.honey": "Honey",
}.items():
    m.lang[f"ledger.{ID}.{key}"] = text

for key, text in {"husbandry": "Husbandry", "every": "Every %s days", "every_one": "Every day", "incubate": "Hatches in %s days",
                  "incubate_one": "Hatches in 1 day", "drops": "Dropped",
                  "net": "Cast into water", "manure": "Sometimes, when animals eat"}.items():
    m.lang[f"gui.{ID}.{key}"] = text

for key, text in {"breeding": "Breeding", "feed": "Feed: %s / %s", "eggs": "Eggs: %s / %s", "egg": "%s: %s%%",
                  "water_left": "Days left: %s"}.items():
    m.lang[f"look.{ID}.{key}"] = text
# the names of our lines in Jade's own settings
for key, text in {"": "Heirloom Pastures", ".animal": "Farm animals", ".care_block": "Care blocks"}.items():
    m.lang[f"config.jade.plugin_{ID}{key}"] = text

# --- sounds: our own events, each one of Minecraft's sounds pitched; no audio files

VOICES = ("ambient", "hurt", "death", "step")
# animal: the vanilla sound behind each voice, as (event, pitch, volume). The game multiplies these by its own random pitch.


def same(vanilla, pitch, volume=1.0, step_volume=1.0):
    return {v: (f"entity.{vanilla}.{v}", pitch, step_volume if v == "step" else volume) for v in VOICES}


def small_slime(pitch, volume):
    return {"ambient": ("entity.slime.squish_small", pitch, volume / 2), "hurt": ("entity.slime.hurt_small", pitch, volume),
            "death": ("entity.slime.death_small", pitch, volume), "step": ("entity.slime.squish_small", pitch, volume / 2)}


SOUNDS = {
    "duck": same("chicken", 1.25),
    "goose": same("chicken", 0.6),
    "turkey": same("chicken", 0.8),
    "quail": same("chicken", 1.7, 0.7, 0.7),
    "water_buffalo": same("cow", 0.65),
    "alpaca": same("llama", 1.35),
    "deer": same("goat", 1.2, 0.45, 0.6),
    "snail": small_slime(1.45, 0.5),
    "silkworm": small_slime(1.75, 0.3),
    # spider footsteps make the idle clicking; silverfish does the rest
    "crayfish": {"ambient": ("entity.spider.step", 1.6, 0.5), "hurt": ("entity.silverfish.hurt", 1.4, 0.6),
                 "death": ("entity.silverfish.death", 1.4, 0.6), "step": ("entity.silverfish.step", 1.5, 0.5)},
}
SAID = {"duck": "quacks", "goose": "honks", "turkey": "gobbles", "quail": "chirps", "water_buffalo": "bellows", "alpaca": "hums",
        "deer": "calls", "snail": "squishes", "silkworm": "squishes", "crayfish": "clicks"}
sounds = {}


def sound(event, vanilla, pitch, volume, subtitle):
    sounds[event] = {"subtitle": subtitle,
                     "sounds": [{"name": "minecraft:" + vanilla, "type": "event", "pitch": pitch, "volume": volume}]}


for animal, voices in SOUNDS.items():
    name = animal.replace("_", " ").title()
    for voice, text in (("ambient", SAID[animal]), ("hurt", "hurts"), ("death", "dies")):
        m.lang[f"subtitles.{ID}.entity.{animal}.{voice}"] = f"{name} {text}"
    for voice, (vanilla, pitch, volume) in voices.items():
        key = "subtitles.block.generic.footsteps" if voice == "step" else f"subtitles.{ID}.entity.{animal}.{voice}"
        sound(f"entity.{animal}.{voice}", vanilla, pitch, volume, key)
m.lang[f"subtitles.{ID}.item.hoof_clippers.clip"] = "Hoof clippers snip"
sound("item.hoof_clippers.clip", "item.shears.snip", 0.8, 1.0, f"subtitles.{ID}.item.hoof_clippers.clip")
m.write("sounds.json", sounds)

m.finish()

# --- tags


def tag(kind, ident, values):
    ns, path = ident.split(":")
    data(f"{ns}/tags/{kind}/{path}.json", {"values": values})


def optional(ident):
    return {"id": ident, "required": False}


tag("item", f"{ID}:feed", [P + "animal_feed", P + "hay_bundle"])
FOODS = {
    "duck": ["minecraft:wheat_seeds", "minecraft:beetroot_seeds", P + "animal_feed"],
    "goose": ["minecraft:wheat_seeds", "minecraft:short_grass", P + "animal_feed"],
    "turkey": ["minecraft:wheat_seeds", "minecraft:pumpkin_seeds", "minecraft:melon_seeds", P + "animal_feed"],
    "quail": ["minecraft:wheat_seeds", "minecraft:beetroot_seeds", P + "animal_feed"],
    "water_buffalo": ["minecraft:wheat", P + "hay_bundle", P + "animal_feed"],
    "alpaca": ["minecraft:wheat", "minecraft:carrot", P + "hay_bundle", P + "animal_feed"],
    "deer": ["minecraft:apple", "minecraft:wheat", "minecraft:sweet_berries", P + "animal_feed"],
    "snail": ["minecraft:short_grass", "minecraft:beetroot", "minecraft:brown_mushroom", P + "animal_feed"],
    "crayfish": ["minecraft:kelp", "minecraft:seagrass", P + "animal_feed"],
    "silkworm": ["#minecraft:leaves", optional("heirloomorchards:mulberry_leaves"), P + "animal_feed"],
}
for animal, values in FOODS.items():
    tag("item", f"{ID}:food/{animal}", values)
EGGS = [P + e for e in ("brown_egg", "speckled_egg", "blue_egg", "duck_egg", "goose_egg", "turkey_egg", "quail_egg")]
tag("item", "minecraft:eggs", EGGS)
tag("item", "c:eggs", EGGS)
MEATS = [P + f"raw_{n}" for n in ("buffalo", "duck", "goat", "goose", "quail", "turkey", "venison")]
FISH = [P + f"raw_{n}" for n in ("carp", "catfish", "perch", "tilapia", "trout", "crayfish")]
tag("item", "minecraft:meat", MEATS)
tag("item", "c:foods/raw_meat", MEATS)
tag("item", "c:foods/raw_fish", FISH)
MILKS = [P + f"{n}_milk_bottle" for n in ("cow", "goat", "sheep", "buffalo")]
tag("item", "c:drinks/milk", MILKS)
tag("item", "c:feathers", [P + "duck_feather", P + "turkey_feather"])
for kind, values in {
    "orchard": ["minecraft:cherry_leaves", "minecraft:flowering_azalea", "minecraft:flowering_azalea_leaves"]
               + [optional(f"heirloomorchards:hanging_{f}") for f in ("apple_crab", "apple_green", "apple_red", "apple_russet", "apple_yellow", "pear", "plum",
                                                                "peach", "apricot", "sour_cherry", "sweet_cherry", "orange", "lemon")],
    "lavender": ["minecraft:lilac", "minecraft:allium"],
    "clover": ["minecraft:azure_bluet", "minecraft:pink_petals", "minecraft:wildflowers"],
    "buckwheat": ["minecraft:oxeye_daisy", "minecraft:cornflower"],
}.items():
    tag("block", f"{ID}:honey/{kind}", values)
tag("block", "minecraft:fences", [P + "lead_post"])
tag("block", "minecraft:mineable/axe", [P + b["id"] for b in m.blocks if b["id"] != "salt_lick"])
tag("block", "minecraft:mineable/pickaxe", [P + "salt_lick"])

# --- loot

for block in m.blocks:
    data(f"{ID}/loot_table/blocks/{block['id']}.json", {"type": "minecraft:block", "pools": [{
        "rolls": 1, "condition": {"type": "minecraft:survives_explosion"},
        "entries": [{"type": "minecraft:item", "name": P + block["id"]}]}]})

ON_FIRE = {"type": "minecraft:entity_properties", "entity": "this", "predicate": {"minecraft:flags": {"is_on_fire": True}}}


def pool(item, low, high, cooks=False, chance=None):
    modifiers = [{"type": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": low, "max": high}}]
    if cooks:
        modifiers.append({"type": "minecraft:furnace_smelt", "condition": ON_FIRE})
    modifiers.append({"type": "minecraft:enchanted_count_increase", "enchantment": "minecraft:looting",
                      "count": {"type": "minecraft:uniform", "min": 0.0, "max": 1.0}})
    out = {"rolls": 1, "entries": [{"type": "minecraft:item", "name": item if ":" in item else P + item, "modifier": modifiers}]}
    if chance is not None:
        out["condition"] = {"type": "minecraft:random_chance", "chance": chance}
    return out


def table(path, *pools):
    data(f"{ID}/loot_table/{path}.json", {"type": "minecraft:entity", "pools": list(pools)})


DROPS = {
    "duck": [pool("raw_duck", 1, 1, True), pool("duck_feather", 0, 2)],
    "goose": [pool("raw_goose", 1, 1, True), pool("down", 0, 2)],
    "turkey": [pool("raw_turkey", 1, 2, True), pool("turkey_feather", 0, 2)],
    "quail": [pool("raw_quail", 1, 1, True), pool("minecraft:feather", 0, 1)],
    "water_buffalo": [pool("raw_buffalo", 1, 3, True), pool("animal_hide", 0, 2), pool("marrow_bones", 0, 1)],
    "alpaca": [pool("animal_hide", 0, 1), pool("alpaca_fleece", 0, 1)],
    "deer": [pool("raw_venison", 1, 3, True), pool("animal_hide", 0, 1), pool("antlers", 0, 1)],
    "snail": [pool("snail", 1, 1)],
    "crayfish": [pool("raw_crayfish", 1, 1, True)],
    "silkworm": [pool("minecraft:string", 0, 1)],
}
for animal, pools in DROPS.items():
    table(f"entities/{animal}", *pools)
EXTRA = {
    "cattle": [pool("tallow", 0, 1), pool("marrow_bones", 0, 1)],
    "mooshroom": [pool("tallow", 0, 1), pool("marrow_bones", 0, 1)],
    "sheep": [pool("sheepskin", 0, 1), pool("tallow", 0, 1, chance=0.25)],
    "pig": [pool("lard", 0, 2)],
    "rabbit": [pool("rabbit_pelt", 1, 1, chance=0.5)],
    "goat": [pool("raw_goat", 1, 2, True), pool("animal_hide", 0, 1)],
    "horse": [pool("animal_hide", 0, 1)],
    "carp": [pool("raw_carp", 1, 1, True)],
    "trout": [pool("raw_trout", 1, 1, True)],
}
for animal, pools in EXTRA.items():
    table(f"extra/{animal}", *pools)
data(f"{ID}/loot_table/gameplay/fishing_net.json", {"type": "minecraft:empty", "pools": [{"rolls": 1, "entries": [
    {"type": "minecraft:item", "name": P + name, "weight": weight}
    for name, weight in (("raw_carp", 4), ("raw_catfish", 2), ("raw_perch", 3), ("raw_tilapia", 3), ("raw_trout", 2),
                         ("raw_crayfish", 1), ("snail", 1))]}]})

# --- recipes


def recipe(name, value):
    data(f"{ID}/recipe/{name}.json", value)


def result(item, count=1):
    out = {"id": item if ":" in item else P + item}
    if count > 1:
        out["count"] = count
    return out


def full(item):
    return item if ":" in item else P + item


def shaped(name, pattern, key, out, count=1):
    recipe(name, {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": pattern,
                  "key": {k: v if v.startswith("#") else full(v) for k, v in key.items()}, "result": result(out, count)})


def shapeless(name, ingredients, out, count=1):
    recipe(name, {"type": "minecraft:crafting_shapeless", "category": "misc",
                  "ingredients": [i if i.startswith("#") else full(i) for i in ingredients], "result": result(out, count)})


W, S = "#minecraft:planks", "minecraft:stick"
shaped("feed_trough", ["W W", "WWW", "S S"], {"W": W, "S": S}, "feed_trough")
shaped("water_trough", ["W W", "WIW", "WWW"], {"W": W, "I": "minecraft:iron_ingot"}, "water_trough")
shaped("nesting_box", ["WHW", "WWW"], {"W": W, "H": "minecraft:wheat"}, "nesting_box")
shaped("incubator", ["WGW", "WTW", "WWW"], {"W": W, "G": "minecraft:glass", "T": "minecraft:torch"}, "incubator")
shaped("milking_stool", ["WW", "SS"], {"W": W, "S": S}, "milking_stool")
shaped("lead_post", ["S", "L", "L"], {"S": S, "L": "#minecraft:logs"}, "lead_post")
shaped("salt_block", ["CB", "BC"], {"C": "minecraft:calcite", "B": "minecraft:bone_meal"}, "salt_block")
shaped("salt_lick", ["T", "S"], {"T": "salt_block", "S": "#minecraft:wooden_slabs"}, "salt_lick")
shaped("animal_crate", ["WSW", "S S", "WSW"], {"W": W, "S": S}, "animal_crate")
shapeless("animal_feed", ["minecraft:wheat", "minecraft:wheat_seeds", "minecraft:carrot"], "animal_feed", 4)
shapeless("hay_bundle", ["minecraft:wheat", "minecraft:wheat", "minecraft:wheat", "minecraft:string"], "hay_bundle", 2)
shapeless("ear_tag", ["minecraft:iron_nugget", "minecraft:paper"], "ear_tag", 2)
shaped("fishing_net", ["T T", "TTT", " S "], {"T": "minecraft:string", "S": S}, "fishing_net")
shaped("grooming_brush", ["HHH", "WWW"], {"H": "minecraft:wheat", "W": W}, "grooming_brush")
shaped("hoof_clippers", ["I I", " S "], {"I": "minecraft:iron_ingot", "S": S}, "hoof_clippers")
shaped("lead_rope", ["SS ", "S  ", "  S"], {"S": "minecraft:string"}, "lead_rope", 2)
shapeless("lineage_ledger", ["minecraft:book", "minecraft:wheat"], "lineage_ledger")
shaped("empty_milk_pail", ["I I", "I I", " I "], {"I": "minecraft:iron_nugget"}, "empty_milk_pail")
shapeless("prize_ribbon", ["minecraft:paper", "minecraft:red_dye", "minecraft:gold_nugget"], "prize_ribbon")
shapeless("milk_bucket_from_pail", ["milk_pail", "minecraft:bucket"], "minecraft:milk_bucket")
shapeless("raw_silk", ["silk_cocoons"], "raw_silk", 2)
shapeless("string_from_raw_silk", ["raw_silk"], "minecraft:string", 3)
shapeless("leather_from_animal_hide", ["animal_hide"], "minecraft:leather")
shaped("white_wool_from_fine_wool", ["FF", "FF"], {"F": "fine_wool"}, "minecraft:white_wool")
shaped("white_wool_from_long_fleece", ["FF", "FF"], {"F": "long_fleece"}, "minecraft:white_wool")
shaped("white_wool_from_alpaca_fleece", ["FF", "FF"], {"F": "alpaca_fleece"}, "minecraft:white_wool")
shaped("white_wool_from_down", ["FF", "FF"], {"F": "down"}, "minecraft:white_wool")
shapeless("white_wool_from_sheepskin", ["sheepskin", "sheepskin"], "minecraft:white_wool")
shapeless("candle_from_tallow", ["tallow", "minecraft:string"], "minecraft:candle")
shapeless("candle_from_lard", ["lard", "minecraft:string"], "minecraft:candle")
shapeless("bone_meal_from_marrow_bones", ["marrow_bones"], "minecraft:bone_meal", 4)
shapeless("bone_meal_from_antlers", ["antlers"], "minecraft:bone_meal", 4)
shapeless("bone_meal_from_manure", ["manure", "manure"], "minecraft:bone_meal")
shapeless("feather_from_duck_feather", ["duck_feather"], "minecraft:feather")
shapeless("feather_from_turkey_feather", ["turkey_feather"], "minecraft:feather")
shapeless("rabbit_hide_from_pelt", ["rabbit_pelt"], "minecraft:rabbit_hide", 2)
for honey in ("buckwheat", "clover", "lavender", "orchard", "wildflower"):
    shapeless(f"sugar_from_{honey}_honey", [f"{honey}_honey"], "minecraft:sugar", 3)

COOKED = {"raw_buffalo": "cooked_beef", "raw_venison": "cooked_mutton", "raw_goat": "cooked_mutton", "raw_duck": "cooked_chicken",
          "raw_goose": "cooked_chicken", "raw_turkey": "cooked_chicken", "raw_quail": "cooked_chicken", "raw_carp": "cooked_cod",
          "raw_catfish": "cooked_cod", "raw_perch": "cooked_cod", "raw_tilapia": "cooked_cod", "raw_trout": "cooked_salmon",
          "raw_crayfish": "cooked_cod"}
for raw, cooked in COOKED.items():
    for kind, time in (("smelting", 200), ("smoking", 100), ("campfire_cooking", 600)):
        recipe(f"{cooked}_from_{raw}_{kind}", {"type": f"minecraft:{kind}", "category": "food", "cookingtime": time, "experience": 0.35,
                                               "ingredient": P + raw, "result": {"id": "minecraft:" + cooked}})

# --- where the new animals live

SPAWNS = {
    "duck": (["swamp", "river", "mangrove_swamp"], 8, 2, 4),
    "goose": (["plains", "sunflower_plains", "meadow"], 5, 2, 4),
    "turkey": (["forest", "birch_forest", "dark_forest"], 6, 2, 4),
    "quail": (["plains", "savanna", "savanna_plateau"], 6, 3, 5),
    "water_buffalo": (["swamp", "mangrove_swamp", "savanna"], 4, 2, 3),
    "alpaca": (["meadow", "windswept_hills", "savanna_plateau"], 6, 2, 4),
    "deer": (["forest", "birch_forest", "taiga", "flower_forest"], 7, 2, 4),
    "snail": (["swamp", "forest", "dark_forest", "flower_forest"], 4, 1, 3),
    "crayfish": (["river", "swamp", "mangrove_swamp"], 6, 2, 4),
    "silkworm": (["forest", "flower_forest", "bamboo_jungle", "cherry_grove"], 4, 2, 4),
}
for animal, (biomes, weight, low, high) in SPAWNS.items():
    data(f"{ID}/neoforge/biome_modifier/{animal}.json", {
        "type": "neoforge:add_spawns", "biomes": ["minecraft:" + b for b in biomes],
        "spawners": [{"type": P + animal, "count": {"type": "minecraft:uniform", "min_inclusive": low, "max_inclusive": high},
                      "weight": weight}]})

# --- what each animal drops, for the recipe viewers

content = json.loads((m.out / "content.json").read_text(encoding="utf-8"))
content["drops"] = {animal: [p["entries"][0]["name"] for p in pools] for animal, pools in {**DROPS, **EXTRA}.items()}
content["catch"] = [e["name"] for e in json.loads((DATA / ID / "loot_table/gameplay/fishing_net.json").read_text())["pools"][0]["entries"]]
m.write("content.json", content)

