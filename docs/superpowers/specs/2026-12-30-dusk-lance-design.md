# Dusk Lance: design

Approved in conversation on 2026-12-30 ("go na sa Dusk Lance").

## Intent
An original purple laser skill with an anime-level build-up. It has its own name, shapes and colours and does not recreate a technique from a series.

## Behaviour
- Hold right-click for 1.5 s. Two curved crystal blades appear, mint (smooth) and gold (stuttering), and orbit faster and faster with threads of light between them.
- At full charge they snap shut into one long violet prism: brief silence, white flash, three diamond frames in front.
- Release: an instant straight beam, 64 blocks, near-black indigo core, violet body, mint edges. The frames shatter in turn and the camera kicks.
- 45 damage at full charge, once per mob, through everything in line. Released early: thinner and weaker. A tap does nothing and costs nothing.
- Bores a tunnel about 3 blocks wide without drops; stops at unbreakable blocks.
- Crystal shards stay along the path and crumble after about a second.
- 20 s cooldown. Pets, dragons and clones are safe. Works on kunai arrival.

## Non-goals
Replacing Turtle Wave (wide, sustained, pushes) or Spirit Bomb (the execute skill).

## Approaches
1. **Own entity and renderer, sharing the ki pose, hand and shake hooks (picked).** The beam is fixed in the world after release, unlike Turtle Wave.
2. A mode of Turtle Wave: less code, but every phase would branch.
3. Particles only: cheap, but cannot draw solid crystals.
