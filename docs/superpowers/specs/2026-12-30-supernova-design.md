# Supernova: design

Approved in conversation on 2026-12-30 ("yes").

## Intent
A Dragon Ball skill (Frieza's Supernova) that looks like a sun. More destructive than Spirit Bomb, but with much lower damage: it erases terrain, while Spirit Bomb stays the execute skill.

## Behaviour
- Hold right-click for 5 s with one arm raised. A small flame grows into a sun (8 block radius) overhead and the surroundings turn orange, not dark. Letting go early cancels it at no cost.
- Falls slowly and melts what it touches, sinks into the ground, shrinks for a moment, then bursts in a white flash.
- Crater: 100 blocks from the centre (5x Spirit Bomb's 20), about 30 deep, shaped like a bowl. Everything above it goes too. No item drops; unbreakable blocks stay.
- The fire front, the damage and the crater spread together. Magma and fire remain near the rim. Water inside evaporates and the edge is sealed with basalt.
- Damage: 150 at the centre down to 40 at the rim, once per mob.
- The caster and their pets, dragons and clones are safe, including from the fall and the remaining fire.
- 90 s cooldown.

## Non-goals
Changing Spirit Bomb. Restoring the terrain afterwards.

## Approaches
1. **Own entity and renderer, sharing the ki pose, hand and shake hooks (picked).** The two bursts have different shapes, pacing and rules.
2. A mode of Spirit Bomb: less code, but every phase would branch.
3. A full 100 block sphere at Spirit Bomb's pace: 4.2 million blocks, almost 6 minutes. Rejected for the bowl.
