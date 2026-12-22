"""Downloads the PixelLab item sprites and names them. Run once per batch."""
import io
import urllib.request
from pathlib import Path

from PIL import Image, ImageDraw

ART = Path(__file__).resolve().parent.parent
URL = ("https://backblaze.pixellab.ai/file/pixellab-characters/objects/36262a20-cef9-4b5c-9383-e88225a38f12/"
       "b34a7933-7333-4b84-843a-e14d7863c2f3/rotations/frame_{}.png")
NAMES = ("beef_loin beef_ribs beef_brisket beef_shank pork_loin pork_ribs pork_belly ham mutton_leg lamb_rack chicken_breast "
         "chicken_drumstick rabbit_saddle goat_leg venison_haunch venison_loin buffalo_steak duck_breast goose_leg turkey_breast "
         "turkey_drumstick plucked_quail raw_trout raw_carp raw_catfish raw_perch raw_tilapia raw_crayfish snail lard tallow "
         "marrow_bones animal_hide sheepskin rabbit_pelt antlers alpaca_fleece fine_wool long_fleece silk_cocoons raw_silk down "
         "duck_feather turkey_feather manure duck_egg goose_egg turkey_egg quail_egg brown_egg blue_egg speckled_egg "
         "grooming_brush hoof_clippers lead_rope ear_tag prize_ribbon animal_feed lineage_ledger fishing_net empty_milk_pail "
         "milk_pail salt_block hay_bundle").split()

# one item per meat: beef, pork, chicken, mutton and rabbit are vanilla's own, and no animal has separate cuts
RENAME = {"venison_haunch": "raw_venison", "goat_leg": "raw_goat", "buffalo_steak": "raw_buffalo", "duck_breast": "raw_duck",
          "goose_leg": "raw_goose", "turkey_breast": "raw_turkey", "plucked_quail": "raw_quail"}
DROP = set(("beef_loin beef_ribs beef_brisket beef_shank pork_loin pork_ribs pork_belly ham mutton_leg lamb_rack chicken_breast "
            "chicken_drumstick rabbit_saddle venison_loin turkey_drumstick").split())
KEPT = [(i, RENAME.get(n, n)) for i, n in enumerate(NAMES) if n not in DROP]

sheet = Image.new("RGBA", (8 * 110, 8 * 120), (86, 88, 108, 255))
draw = ImageDraw.Draw(sheet)
for slot, (i, name) in enumerate(KEPT):
    data = urllib.request.urlopen(urllib.request.Request(URL.format(i), headers={"User-Agent": "Mozilla/5.0"})).read()
    im = Image.open(io.BytesIO(data)).convert("RGBA")
    folder = "empty" if name.startswith("empty_") else "filled" if name == "milk_pail" else "produce"
    im.save(ART / "items" / folder / f"{name}.png")
    x, y = slot % 8 * 110, slot // 8 * 120
    sheet.alpha_composite(im.resize((96, 96), Image.NEAREST), (x + 7, y + 4))
    draw.text((x + 4, y + 104), name, fill="white")
sheet.save(ART / "sheets" / "items.png")
