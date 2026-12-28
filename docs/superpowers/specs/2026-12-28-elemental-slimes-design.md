# Elemental Slimes: design

Approved in conversation on 2026-12-28 ("sige ituloy mo na, kalaban lang sila").

## Intent
Elemental versions of the vanilla slime: common, early-game enemies for the mod's existing six-element system.

## Behaviour
- Six mobs: `fire_slime`, `ice_slime`, `wind_slime`, `water_slime`, `earth_slime`, `lightning_slime`.
- Built on the vanilla slime: same hopping, sizes 1/2/4, and splitting into the same element.
- Own colour, translucent shell, glowing core, element particles when they land.

| Slime | On hit | Biomes |
|---|---|---|
| Fire | ignites; immune to fire | desert, savanna, badlands |
| Ice | slowness and freezing | snowy biomes |
| Wind | launches the victim; jumps higher | windswept hills, meadow |
| Water | pushes the victim; fast in water | swamp, beach, river |
| Earth | more damage and health; slow | plains, forest |
| Lightning | arcs to a target beside the victim | stony and jagged peaks |

- Spawn on the surface in the dark, rarer than zombies.
- Small ones drop slimeballs and sometimes an elemental jelly, an alternative ingredient for that element's amulet.
- One spawn egg each. The vanilla slime is unchanged.

## Non-goals
Taming or allied slimes, a slime boss, changes to vanilla slimes.

## Approaches
1. **Six entity types sharing one class that extends the vanilla slime (picked).** Splitting keeps the element for free, and each has its own egg, loot and spawns, like the dragons.
2. One entity type with a synced element: fewer registrations, but eggs, loot and biome spawns all need special cases.
3. Converting vanilla slimes by biome: changes the vanilla slime, which was ruled out.

## Left to the builder
Exact numbers, texture art, particle counts.
