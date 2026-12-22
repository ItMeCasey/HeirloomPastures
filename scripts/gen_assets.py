"""Builds Heirloom Pastures' resources from art/. Run after changing art: python scripts/gen_assets.py

Registers the care blocks and the items. Animal coats and models stay in art/ until breeds exist in code.
"""
import json

from assetlib import ART, Mod

m = Mod("heirloompastures", "Heirloom Pastures")


def station(ident, names):
    models = []
    for n in names:
        data = json.loads((ART / f"models/blocks/{n}.json").read_text(encoding="utf-8"))
        m.write(f"models/block/{n}.json", data)
        models.append(f"{m.id}:block/{n}")
    m.staged(ident, models)


station("feed_trough", ["feed_trough_empty", "feed_trough_full"])
station("water_trough", ["water_trough_empty", "water_trough_full"])
station("nesting_box", ["nesting_box_empty", "nesting_box_eggs"])
station("incubator", ["incubator_empty", "incubator_eggs"])
for n in ("milking_stool", "lead_post", "butcher_block", "salt_lick", "animal_crate"):
    station(n, [n])

for folder in ("items/produce", "items/filled", "items/empty"):
    for png in sorted((ART / folder).glob("*.png")):
        m.item(png.stem, f"{folder}/{png.name}")
m.finish()
