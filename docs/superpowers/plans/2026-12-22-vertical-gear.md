# Vertical Gear Revamp Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Replace the held single-cable grapple with worn, two-cable, momentum-based gear that locks a blade into each hand.

**Architecture:** Blades are virtual: a mixin on `LivingEntity.getItemBySlot` returns a blade for a wearer's hand slots, and the real inventory is never touched. The server owns the cables (a synced Fabric attachment) and damage. The wearer's client simulates movement from the synced cables.

**Tech Stack:** Minecraft 26.3, Fabric API 0.163.0+26.3, Mixin, Java 25, JUnit 5, Fabric GameTest.

**Spec:** `docs/superpowers/specs/2026-12-22-vertical-gear-design.md`

## Global Constraints

- Mojang names; no client classes outside `client/` packages.
- Item id stays `vertical_gear`; max stack 1; chest slot.
- Cable range 40 blocks; at most 2 cables; damage 6 to 20.
- Real items must never be lost, changed or duplicated by wearing the gear.
- `GRADLE` below means `~/.gradle/wrapper/dists/gradle-9.6.1-bin/*/gradle-9.6.1/bin/gradle` with `JAVA_HOME` set to `~/.jdks/ms-25.0.4.1` (the repo has no `gradlew`).
- Run commit steps only if the user has approved commits, and on a `vertical-gear` branch.

## Review Focus

1. Right-clicking an armor stand, item frame, shelf or decorated pot must not store a blade (Task 2).
2. Q, Ctrl+Q and F must not drop or move the hidden real item (Task 2).
3. Dying, relogging or changing dimension mid-swing must leave no cable behind (Task 3).
4. Standing exactly on an anchor must not produce NaN velocity (Task 1).
5. Holding right-click must fire one cable, not one every few ticks (Task 4).

## File Structure

Under `src/main/java/com/leonard/animecraft/`:

| File | Responsibility |
|---|---|
| `gear/GearPhysics.java` | Pure movement and damage maths |
| `gear/Cable.java`, `gear/GearState.java` | Immutable synced cable data |
| `gear/GearHands.java` | "Is it worn?" and the virtual blades |
| `gear/GearServer.java` | Fire, cancel, validation, damage, fall safety |
| `gear/ReleaseCablePayload.java` | Client-to-server cancel request |
| `item/OdmBladeItem.java` | Blade; `use` fires a cable |
| `mixin/*` | Hand reads, swap/drop blocks, floating counter |
| `client/gear/GearFlight.java`, `GearInput.java`, `CableRenderer.java` | Movement, keys, visuals |
| `client/mixin/*` | Right-click and travel hooks |

Delete `item/GrappleEffects.java` and its call in `Animecraft.java`.

---

### Task 1: Physics and damage maths

**Files:** Create `gear/GearPhysics.java`, `src/test/java/com/leonard/animecraft/gear/GearPhysicsTest.java`; modify `build.gradle` (JUnit 5 and `useJUnitPlatform()`).

**Interfaces produced:**
- `static Vec3 step(Vec3 velocity, Vec3 pos, List<Vec3> anchors, Vec3 look, boolean boost)`
- `static float damageFor(double speed)`
- `static boolean crosses(Vec3 from, Vec3 to, AABB box)`
- `static final double MAX_SPEED = 2.4, MIN_HIT_SPEED = 0.4`

- [ ] **Step 1: Write failing tests**
  - `noCablesKeepsMomentum`: from `(1,0,0)`, one step keeps x above 0.95 and makes y negative.
  - `cablePullsTowardAnchor`: from rest, anchor `(20,10,0)` gives x > 0 and y > 0.
  - `twoCablesPullBetween`: anchors `(20,10,10)` and `(20,10,-10)` give x > 0 and |z| < 1e-9.
  - `tautCableRemovesOutwardSpeedOnly`: anchor `(0,20,0)`, velocity `(1,-1,0)` gives y >= 0 and x > 0.9.
  - `boostAddsLookDirection`: boost with look `(0,0,1)` gives greater z than without.
  - `speedIsCapped`: velocity `(9,9,9)` gives length <= 2.4 + 1e-9.
  - `anchorAtPlayerIsFinite`: an anchor equal to `pos` gives finite components.
  - `damageScales`: 0.39 gives 0, 0.4 gives 6, 1.4 gives 13, 2.4 gives 20, 5 gives 20.
  - `crossesUsesPathNotItsBoundingBox`: path `(0,0,0)` to `(10,0,10)` crosses a unit box centred on `(5,0,5)` and misses one centred on `(9,0,1)`.
- [ ] **Step 2:** Run `GRADLE test`. Expected: compile failure, `GearPhysics` missing.
- [ ] **Step 3: Implement.** Order in `step`:
  1. Subtract gravity 0.06 from y.
  2. For each anchor farther than 2.5 blocks, add its unit direction times 0.09.
  3. Add look times 0.07 when boosting.
  4. For each anchor farther than 2.5 blocks, remove the velocity component pointing away from it.
  5. Multiply by drag 0.985, then cap at `MAX_SPEED`.

  `damageFor` is 0 below `MIN_HIT_SPEED`, otherwise linear from 6 to 20 and clamped. `crosses` clips the segment against the box inflated by 1.0 and also accepts a start inside it.
- [ ] **Step 4:** Run `GRADLE test`. Expected: 9 tests pass.
- [ ] **Step 5:** Commit `Add vertical gear physics`.

### Task 2: Wearable gear and locked blades

**Files:** Create `gear/GearHands.java`, `item/OdmBladeItem.java`, `mixin/LivingEntityHandsMixin.java`, `mixin/ServerPlayerDropMixin.java`, `mixin/ServerGamePacketListenerMixin.java`, `src/main/resources/animecraft.mixins.json`, equipment asset `assets/animecraft/equipment/vertical_gear.json`, blade item and model JSON, blade and worn-gear textures; modify `ModItems.java`, `Animecraft.java`, `fabric.mod.json`, `en_us.json`, `build.gradle` (GameTest); test `src/gametest/java/com/leonard/animecraft/gametest/GearHandsGameTest.java`.

**Interfaces produced:**
- `GearHands.isWearing(Player player): boolean` (chest slot holds `ModItems.VERTICAL_GEAR`)
- `GearHands.bladeFor(Player player, EquipmentSlot slot): ItemStack` (one cached stack per player and hand)
- `ModItems.ODM_BLADE: Item`, absent from every creative tab

- [ ] **Step 1: Write failing GameTests**, each with a mock player holding 5 diamonds in the main hand and a shield in the offhand:
  - `wearingShowsBlades`: with gear on, both hand reads are `ODM_BLADE`, while the inventory still holds the 5 diamonds and the shield.
  - `removingRestoresHands`: with gear off, hands read diamonds and shield.
  - `dropAndSwapAreBlocked`: after `drop(false)`, `drop(true)` and a swap action, the inventory is unchanged and no item entity exists.
  - `worldCannotStoreBlade`: interacting with an armor stand, item frame, shelf and decorated pot leaves all of them empty.
  - `deathDropsNoBlade`: on death, drops include the diamonds, shield and gear, and no blade.
- [ ] **Step 2:** Run `GRADLE runGameTest`. Expected: failures.
- [ ] **Step 3: Implement.**
  - Gear properties: `stacksTo(1)` with an `Equippable` for `CHEST` using the new asset. Remove the old `use` override so vanilla right-click equips it.
  - Blade: `sword(ToolMaterial.IRON, 3.0F, -2.0F)`, `stacksTo(1)`, no durability. Its `inventoryTick` deletes it from any real slot.
  - Inject at the head of `LivingEntity.getItemBySlot`: only for a `Player` that is wearing, and only `MAINHAND` or `OFFHAND`. Never patch `PlayerEquipment`, because inventory slots read it.
  - Cancel `ServerPlayer.drop(boolean)` and the `SWAP_ITEM_WITH_OFFHAND` action while wearing.
  - `UseEntityCallback` returns `FAIL` while wearing. `UseBlockCallback` runs only `BlockState.useWithoutItem`, so doors and chests work but item-storing blocks do not; when that does not consume the click, it returns `PASS` for blocks with no item interaction and `FAIL` otherwise.
- [ ] **Step 4:** Run `GRADLE runGameTest`. Expected: 5 pass.
- [ ] **Step 5:** Commit `Make vertical gear wearable with locked blades`.

### Task 3: Server cables, damage and safety

**Files:** Create `gear/Cable.java`, `gear/GearState.java`, `gear/GearServer.java`, `gear/ReleaseCablePayload.java`, `mixin/FloatingCountAccessor.java`; modify `OdmBladeItem.java`, `Animecraft.java`; delete `GrappleEffects.java`; test `GearServerGameTest.java` and `GearStateTest.java`.

**Interfaces:**
- Consumes: everything produced by Tasks 1 and 2.
- Produces:
  - `record Cable(boolean left, Vec3 anchor, BlockPos block)`
  - `record GearState(List<Cable> cables, boolean nextLeft)`, oldest first, with `EMPTY`, `fire(Vec3, BlockPos)`, `releaseOldest()`, `releaseAll()` and `STREAM_CODEC`
  - `GearServer.STATE: AttachmentType<GearState>`, synced to everyone, not persistent, not copied on death
  - `GearServer.fire(ServerPlayer): boolean`
  - `record ReleaseCablePayload(boolean all)`

- [ ] **Step 1: Write failing tests**
  - Unit: `firesAlternateSides`; `thirdShotReplacesOldest` (A, B, C leaves B, C, with C on A's side); `releaseOldestKeepsNewest`; `releaseOnEmptyIsEmpty`.
  - GameTest: `fireAttachesWithinRange` (a block 39 away attaches, 41 away does not); `cableBreaksWithBlock`; `removingGearClearsCables`; `deathClearsCables`; `passDamagesOnce` (staying inside hits once, leaving and returning hits again); `ownCloneAndSusanooAreSafe`; `attachedPlayerTakesNoFallDamage`.
- [ ] **Step 2:** Run `GRADLE test runGameTest`. Expected: failures.
- [ ] **Step 3: Implement.** `OdmBladeItem.use` calls `GearServer.fire` on the server. At the end of each server tick, for each wearer:
  - Drop cables whose block is air or whose anchor is more than 48 blocks away. Clear all when the gear is off, the player is dead, or the dimension changed.
  - While airborne, compute speed from the position change since last tick. A change over 10 blocks is a teleport and deals nothing. Damage each living entity newly crossed, using `playerAttack`, with sweep particles and sound.
  - Reset fall distance while attached and for 40 ticks after release.
  - Reset `aboveGroundTickCount` through the accessor while attached.
  - Per-player tracking (last position, entities inside, safe ticks) is removed on disconnect and cleared on server stop.
- [ ] **Step 4:** Run `GRADLE test runGameTest`. Expected: all pass.
- [ ] **Step 5:** Commit `Add server-side cables and pass-through damage`.

### Task 4: Client flight and controls

**Files:** Create `client/gear/GearFlight.java`, `client/gear/GearInput.java`, `client/mixin/MinecraftUseMixin.java`, `client/mixin/LocalPlayerTravelMixin.java`; modify `AnimecraftClient.java`, `animecraft.mixins.json` (client list), `en_us.json`.

**Interfaces:** Consumes `GearPhysics.step`, `GearServer.STATE`, `GearHands.isWearing`, `ReleaseCablePayload`. Produces `GearFlight.isBoosting(): boolean`.

- [ ] **Step 1: Travel hook.** For the local player only, while wearing, not in creative flight, water, lava or a vehicle: take over `travel` when a cable is attached, and keep it after release until landing. Call `GearPhysics.step`, set the velocity, `move(MoverType.SELF, ...)`, and cancel vanilla travel. Boost is Space held while airborne.
- [ ] **Step 2: Right-click hook** on `Minecraft.startUseItem`. While wearing, act only on a new press, never on key repeat. On the ground, let vanilla run. In the air, call `gameMode.useItem(player, MAIN_HAND)` and cancel vanilla.
- [ ] **Step 3: Keys.** Register R as `key.animecraft.release_cable`, which sends `ReleaseCablePayload(false)`. A new sneak press with cables attached sends `ReleaseCablePayload(true)`. Skip the client's drop and swap keys while wearing.
- [ ] **Step 4:** Run `GRADLE build`. Expected: success, with all tests passing.
- [ ] **Step 5:** Run `GRADLE runServer` until "Done", then stop it. Expected: no mixin or client-class errors. This needs `run/eula.txt` accepted; ask the user rather than accepting it for them.
- [ ] **Step 6:** Commit `Add vertical gear flight and controls`.

### Task 5: Visuals and final check

**Files:** Create `client/gear/CableRenderer.java`; modify `AnimecraftClient.java`, `GearServer.java` (attach sound), `README.md`.

- [ ] **Step 1: Cables.** On `LevelRenderEvents.COLLECT_SUBMITS`, for every loaded player with cables, draw a dark grey line about 0.04 blocks thick from the left or right hip to the anchor through `submitCustomGeometry`. Use the interpolated player position, relative to the camera.
- [ ] **Step 2: Gas.** Emit `CLOUD` particles behind any player with attached cables who moves faster than 0.6, and behind the local player while boosting.
- [ ] **Step 3: README.** Replace the Vertical Gear entry with the new controls and remove `GrappleEffects` from the structure list.
- [ ] **Step 4:** Run `GRADLE build runGameTest`. Expected: success.
- [ ] **Step 5: In-game check with the user** through `GRADLE runClient`: equip and remove; swing with one cable; reposition with two; R and sneak; boost; pass-through hits; landing; F and Q; death; relog; third-person view. Record which were seen working and which were not checked, including the second-player view.
- [ ] **Step 6:** Commit `Add vertical gear visuals and docs`.
