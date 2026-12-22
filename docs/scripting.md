# Scripting

ModJS scripts get a `HeirloomPastures` global in server and startup scripts. With KubeJS installed, the mod writes
`heirloompastures.js` into `kubejs/startup_scripts` and `kubejs/server_scripts`, which puts the same API in
`global.HeirloomPastures`. Listeners added by a script are dropped when its scripts reload. Both are optional.

| Call | Result |
|---|---|
| `species(entity)`, `breed(entity)` | ids, or null for anything that is not a farm animal |
| `traits(entity)` | `size`, `yield`, `fertility`, `temperament`, 1 to 5 |
| `hungry(entity)`, `happiness(entity)` | feed state; happiness 0 to 100, server side |
| `feed(entity)`, `setBreed(entity, breed)`, `setTraits(entity, size, yield, fertility, temperament)` | change an animal, server side |
| `on('collect', fn)` | `species`, `kind`, `item`, `count`, `animal` (read with `e.get('item')`) |
| `on('born', fn)` | `species`, `breed`, `animal`; bred young, twins, incubator hatchlings and fish |

Recipes, drop tables, spawns and tags are datapack JSON, so scripts and datapacks change them the usual way.
