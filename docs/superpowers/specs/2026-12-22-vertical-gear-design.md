# Vertical Gear revamp: design

Status: approved in conversation on 2026-12-22, with option B (hands locked) chosen.
Items marked (call) are builder decisions, not requests.

## Intent

Turn the Vertical Gear from a held, single-cable grapple into worn gear that feels like
Attack on Titan: continuous swinging, mid-air repositioning, and slashing at speed.

## Goals

- **Worn:** goes in the chest slot, like an elytra. It cannot be combined with a chestplate or elytra.
- **Blades:** wearing it puts a blade in both hands at once. Removing it removes them.
- **Hands locked (chosen by user):** while the gear is worn, no other item can be held or used.
  Hotbar and offhand items stay safe in the inventory and are usable again once the gear is off.
- **Two cables**, up to 40 blocks:
  - Right-click fires, alternating left and right.
  - With both attached, the player is pulled between the anchors.
  - A third shot replaces the oldest cable.
  - R cancels the oldest cable. The key can be rebound.
  - Sneak releases everything and keeps momentum.
- **Gas boost:** holding Space in the air pushes toward the look direction. No gas limit yet.
- **Physics:** gravity, swing, inertia and a speed cap. No fall damage while attached or for a
  short time after release.
- **Pass-through damage:** scales with speed, about 6 to 20. One hit per entity per pass; an
  entity can be hit again after the player leaves and returns.
- **Looks:** two solid cables from the hips, gas smoke, and gear visible on the body.
  Other players see all of it.

## Non-goals

Gas meter, blade durability, titan enemies, nape hits, crafting recipe.

## Must not happen

- Blades dropped, stored, duplicated, or left behind after death, logout or removal.
- Any real item lost or changed because the gear was worn.
- Momentum erased when a cable attaches, is cancelled, or is replaced.

## Approaches

**Hands**
1. **Virtual blades (picked):** reading a wearer's hands returns a blade; the real inventory is
   never modified. All vanilla hand reads go through `LivingEntity.getItemBySlot`, so one mixin
   covers rendering, attacks and attributes. Needs the project's first mixin config.
2. Move real items aside and insert blade items: no mixin, but every drop, death, click and
   crash path can lose or duplicate items.

**Movement**
1. **Client simulates, server owns the cables and damage (picked):** Minecraft already trusts
   the client for player movement, so swinging stays smooth under latency.
2. Server sets velocity every tick, as today: simpler, but it stutters and fights player input.

## Behaviour details

- The server does the cable raycast, checks range and that the gear is worn, then syncs cables
  to the wearer and nearby players. Damage is computed only on the server.
- Swap-hands (F) and drop (Q) are blocked on client and server while the gear is worn, because
  they would act on the hidden real items or insert a blade into the inventory.
- On the ground, right-clicking a door or chest still opens it. In the air, right-click always
  fires a cable. (call)
- Cables break if the anchor block disappears, the player exceeds the range by a margin,
  changes dimension, dies, logs out, or removes the gear. (call)
- Cables attach to blocks only, not entities. (call)
- Landing keeps cables attached; sneaking or R releases them. (call)
- Entities owned by the wearer (Shadow Clone, Susanoo) are not damaged. (call)
- The old held right-click grapple is removed. The item id stays `vertical_gear`, so existing
  items keep working. Max stack becomes 1.

## Constraints

- Minecraft 26.3, Fabric API 0.163.0, Java 25, Mojang names.
- Must work on a dedicated server: no client classes in common code, and hanging on a cable
  must not trigger the "flying is not enabled" kick.
- State is cleared on disconnect and server stop.

## Verification

- Unit tests for the pure physics and damage maths, with no Minecraft world needed.
- Compile, then start a dedicated server and a client to confirm the mixins apply.
- In-game checks: equip and remove, F and Q, death, relog, one and two cables, cancel,
  pass-through damage, fall damage, and a second player's view.

## Left to the builder

Tuning numbers, textures, sounds, packet format, and class layout.
