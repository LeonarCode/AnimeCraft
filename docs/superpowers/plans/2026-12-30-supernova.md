# Supernova Implementation Plan

**Goal:** Add the `supernova` skill item.

**Spec:** `docs/superpowers/specs/2026-12-30-supernova-design.md`

- [x] `SupernovaClientTest` as part `nova` of the single client sequence (the blast is too wide for the server test grid): cancel is free, crater width and depth, damage near and far, caster and pet safe, tint returns to normal, burst finishes in time.
- [x] `SupernovaEntity`, `SupernovaItem`, registration. Columns are cleared outward from the centre under a time budget per tick; chunks are kept loaded with tickets.
- [x] `SupernovaShapes`, `SupernovaRenderer`, `SupernovaGlow`; pose, hands and shake in `KiVfx`.
- [x] Icon, item model, name, README row.
- [x] Check the screenshots; run the server tests and the related client parts.
