# Second Moon Implementation Plan

**Goal:** Gravity Tomb seals the Ascended Pale Empress into a second moon.

**Spec:** `docs/superpowers/specs/2026-12-30-second-moon-design.md`

- [x] Server test: bound and unhurt while lifted, sealed with drops and XP at the caster, bystander left on the ground, moon saved, no stray blocks; a normal Empress gets a normal tomb.
- [x] `SecondMoon` attachment, grand mode in `GravityTombEntity`, `bind`/`entomb` in `PaleEmpressEntity`.
- [x] `TombMoon` mesh, rise in `GravityTombRenderer`, `SecondMoonMixin`.
- [x] Client part `moon2`: screenshots of the rise and the night sky, attachment synced and written to disk.
- [x] README; server tests and the `eye` client part.
