# Dusk Lance Implementation Plan

**Goal:** Add the `dusk_lance` skill item.

**Spec:** `docs/superpowers/specs/2026-12-30-dusk-lance-design.md`

- [x] Server tests (`DuskLanceGameTest`): pierces, hits once for 45, early release is weaker, tap and item switch cancel, bedrock stops it, own pets are safe, kunai arrival.
- [x] `DuskLanceEntity`, `DuskLanceItem`, registration, `SwordServer.canAct`.
- [x] `DuskLanceShapes`, `DuskLanceRenderer`; pose, hands and shake in `KiVfx`.
- [x] Icon, item model, name, README row.
- [x] `DuskLanceClientTest` as part `lance` of the single client sequence; check its screenshots.
