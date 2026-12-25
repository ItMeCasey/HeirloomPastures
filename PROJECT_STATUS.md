# Project Status
<!-- status-format: 1 -->
Updated: 2026-12-25
Summary: Every loader and version from 1.20.1 to 26.x is built and passes the self test; the new builds are not pushed, not seen on a real client and not released.
Spend: none

## Artwork
- [x] Coats for all 84 breeds redrawn to follow the body, grown and young; approved by Casey (w:3)
- [x] Models for the 10 new animals rebuilt (round turkey fan, snail shell, quail, silkworm, horns), approved by Casey, and mushrooms for each mooshroom (w:3)
- [~] Item sprites and care-block models, unapproved (w:3)

## Foundation
- [x] Repository, pinned scaffold and Command Center entry (w:1)
- [x] Care blocks and items in game with their art (w:3)
- [x] Animal breeds and new animal entities in game, checked in a hidden client (w:5)

## First iteration
- [x] Feature code: traits, breeding, ledger, care, produce, drops, spawning, recipes, config (w:5)
- [x] Unit tests and headless self test pass locally (w:2)
- [x] Code review fixes: orchard honey, bottles, ledger scroll, script events and reloads (w:2)
- [x] Hoppers and pipes reach troughs, nesting box and incubator, tested with real hoppers (w:2)
- [x] Playtest todo: breed in every animal name, block icons and farmland checked (w:2)
- [x] Casey has played it and approved it (w:1)
- [x] One box per care block state around its model, animal hitboxes and eye heights follow the models, with no coplanar faces (self test) (w:2)
- [x] Troughs, nesting box, incubator and filled animal crates show what is inside them, checked in rendered frames (w:2)
- [x] Sounds for the new animals and hoof clippers: our own clips, picked by Casey; the snail, crayfish and silkworm are mostly silent (w:2)

## Branding and listing
- [x] Banners, CurseForge description and listing kit (w:2)
- [x] Gallery pictures rendered with Diorama and captured in game (w:2)
- [x] Gallery pictures uploaded to CurseForge and the first ones featured (w:1)
- [x] CurseForge project created and id recorded (w:1)
- [x] Wiki built (w:2)
- [x] Wiki live (w:1)

## Ports
- [x] NeoForge, Forge and Fabric on 26.1.2, 26.2, 26.3 and 26.4: all 12 pass the self test, on Barely Core 2026.12.29 (w:5)
- [ ] The new builds seen on a real client (w:3)
- [ ] CI green for all 12 (w:1)
- [ ] Ports released (w:2)
- [x] 1.21.1 and 1.20.1 on NeoForge, Forge and Fabric (w:5)
- [~] Recipe viewers, Jade, SMWTI and scripting on 1.20.1 and 1.21.1: compiled, server side run; viewer pages not seen in game (w:3)

## Testing and release
- [x] Shared CI installed and green (w:1)
- [x] Recipe viewer pages in BEI, JEI and REI checked (w:2)
- [x] SMWTI and Jade lines for animals and care blocks, self tested with and without them and checked in rendered frames (w:2)
- [x] ModJS global tested with ModJS; KubeJS helper written, never run as there is no 26.3 build (w:3)
- [~] First release on CurseForge: uploaded, waiting for approval (w:1)
- [x] Jade lines and a KubeJS bridge, checked with and without Jade; KubeJS has no 26.3 build (w:2)
- [ ] Release 2026.12.2 with Jade and KubeJS, with its description and wiki updates (w:1)
- [x] Released as 2026.12.3 on GitHub, Maven and CurseForge (w:1)
