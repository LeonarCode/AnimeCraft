# Elemental Slimes Implementation Plan

**Goal:** Six hostile elemental slimes built on the vanilla slime.

**Architecture:** One `ElementalSlimeEntity extends Slime` class registered as six entity types, keyed by the existing `MagicElement`. One renderer class takes the element and picks its textures.

**Tech Stack:** Minecraft 26.3, Fabric, Java 25, Fabric game tests.

**Spec:** `docs/superpowers/specs/2026-12-28-elemental-slimes-design.md`

## Global Constraints
- Code comments are in Tagalog. IDs: `<element>_slime`, `<element>_slime_spawn_egg`, `<element>_jelly`.
- Vanilla slimes stay unchanged. Client tests join the existing single sequence.

## Review Focus
- Splitting must keep the element (test: `slimesSplitIntoTheSameElement`).
- A blocked or ineffective hit must not apply the element (test: `noEffectWithoutDamage`).
- Lightning must not hurt other monsters (test: `lightningArcsPastMonsters`).
- Wind slimes must survive their own jumps (test: `elementsAreImmuneToThemselves`).
- The old amulet ingredients must still work (test: `jellyAndOldIngredientBothMakeAmulets`).

## Task 1: Mob, spawns, items and data
**Files:** create `entity/ElementalSlimeEntity.java`, `gametest/SlimeGameTest.java`, loot tables, tags; modify `ModEntityTypes`, `ModItems`, `MagicSpellEntity` (share `launch`), amulet recipes and unlock advancements, `en_us.json`.

**Produces:** `ModEntityTypes.SLIMES: Map<MagicElement, EntityType<ElementalSlimeEntity>>`, `ModItems.JELLIES` and `ModItems.SLIME_SPAWN_EGGS: Map<MagicElement, Item>`.

- [ ] Write `SlimeGameTest`, see it fail
- [ ] Implement until it passes

## Task 2: Looks
**Files:** create `client/monster/ElementalSlimeRenderer.java`, `gametest/SlimeClientTest.java`, entity, egg and jelly textures; modify `AnimecraftClient`, `ClientSequenceTest`.

- [ ] Add the `slime` part to the client sequence and check its screenshots

## Task 3: Finish
- [ ] README section
- [ ] Full server and client test suites
