# Heirloom Pastures

Animal breeds with inherited traits and new farm animals.

- Mod id: `heirloompastures`
- First target: NeoForge 26.3, on Barely Core. Other loaders and versions are ported after the first release, when asked.
- License: MIT

## What it does
Animal breeds with inherited traits, and new farm animals.

## Content
Vanilla animal breed groups and 10 new animals with 3 breeds and a rare coat each, care blocks, handling tools, meat and hides, milk, eggs, fiber. One item per meat and no separate cuts (2026-12-22): vanilla's beef, pork, chicken, mutton and rabbit, plus goat, venison, buffalo, duck, goose, turkey and quail.

## How it plays
Inheritance and care mechanics are not designed yet; the scaffold registers content only.

Decided 2026-12-22:
- Vanilla animals gain the breed coats and traits; only the new species are new animals.
- Traits are 1 to 5 stars, inherited by breeding with a chance to improve; the lineage ledger shows ancestry.
- Care rewards and does not punish: fed, happy animals give more and better; neglect stops production but never kills.
- Milk, shearing and eggs are collected by hand, each refilling after a while.

## First iteration
Tonight: project scaffold with blocks and items registered with their art. No mechanics.

## Later
All mechanics, recipes, recipe viewers, ModJS and KubeJS, wiki, listing and release.

## Dependencies
Barely Core (required). Arc Effects, Kitted, addon of another mod and guide book: not asked before tonight's scaffold; none assumed, Casey to confirm.

Arc Effects (optional): when it is installed, vanilla particle effects (fire, smoke, steam, sparks, crumbs and the like) and the mod's own animations can be replaced with Arc Effects ones, with a config option to turn this off. This applies only to the Heirloom mods' own blocks, tools and animals; vanilla effects elsewhere in the world are never changed. Without it, everything works as before.

Every number (food values, buffs and their lengths, spoil times and storage rates, station times, growth, breeding, soil, production and trade prices) is a config option; the values in the series numbers table are only defaults.

Config screen: every option is editable in game from the mod list's Config button, through Barely Core's config screen. The mod list shows the mod's icon and banner (`iconFile` and `bannerFile`).

## Look
Detailed 32px textures on normal blocks; vanilla shapes for anything vanilla already has; empty versions of new containers. See art/.

## Questions asked
- Q: What should playing the Heirloom mods feel like? A: Cozy but deep.
- Q: Which mod is built first? A: Orchards, then Fields, Pastures and Kitchen.
- Q: How are traits shown? A: Visible grades.
- Q: Public or private repositories? A: Public.
- Q: How far should each build go tonight? A: Scaffold with art.
- Q: New biomes for the trees? A: No, vanilla biomes and rare ancient trees.
- Q: Minecraft versions newer than NeoForge 26.3? A: Not asked; 26.4 exists and can be a later port.

## Decided while building NeoForge 26.3 (2026-12-22)

- Raw meats smelt into vanilla cooked meats; no new cooked items (those belong to the Kitchen mod).
- Vanilla bucket milking, egg laying and shearing stay as they are; the mod's timed bottles, pails, fleeces and feathers are extra.
- Fish breed by feeding two of a kind in water; the fishing net catches catfish, perch and tilapia.
- Animal data is a NeoForge data attachment and coats use NeoForge's render state modifiers (Core has neither; marked `core-bypass`).
- Young vanilla animals wear the breed coat made for their young shape; young new animals are half size.
- Not built, for lack of art or a design: pigs finding truffles, illness, grazing, herding, contests and working dogs.
- Recipe viewers: BEI, JEI and REI. EMI has no NeoForge 26.3 build. KubeJS has no 26.3 build; its helper script is untried.
- In-world info: SMWTI and Jade (26.3.5 for NeoForge) show the same lines, worked out in `compat/LookAt`. They leave out what both overlays already say: growing time, breeding rest, stored eggs and the water level.
- A water trough keeps its bucket of water in its tank while it is full, so pipes and overlays read its real level. A pump can take the water out again, which empties the trough.

## Compatibility (required for the first release)

- [x] BEI, JEI, REI, EMI (whatever this Minecraft version and loader has), or "adds no items, blocks, fluids or recipes"
- [x] SMWTI or Jade, or "adds no blocks or entities"
- [x] ModJS global, then the KubeJS bridge and datapack JSON

## Playtest changes (2026-12-22)

- Every farm animal with a breed is named by it everywhere the entity name shows ("Hereford Cow", "Koi Carp"), young and saved animals included; a name tag still wins. The ear tag and champion names use the same full name.
- Block item icons: checked, all eight already show their block model at an angle.
- Sinking into farmland: this mod has no farmland-like block.
