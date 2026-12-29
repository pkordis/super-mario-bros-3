# Developer / Agent Notes — Super Mario Bros 3

Conventions that are not obvious from the code alone. Kept short on purpose: it is loaded into every interaction.
Details live in the steering files and `kb/`, loaded only when needed.

---

## Project terminology

Look here first for an unfamiliar word or abbreviation.

### emexit — embedded/emergency-object exit

The state the player enters after sliding (skid-ducking) under a back-to-back array of solid objects and then
standing up while still inside it. The hitbox cannot legally occupy the space, so:

- The player is auto-skidded to the right at a fixed rate, whatever direction is held.
- Left/Right only change the facing and cycle the walk frames; no input means no animation.
- Jumping, firing, axe throwing, tail-wag, flight, crouching and every other action are ignored until it ends.
- **emexit start** is the first object of the array the player entered from; **emexit end** is the last one, and
  clearing it returns normal control.

---

## Where things are

- **Knowledge base:** `kb/`. Start from `kb/INDEX.md` (one line per article and per section) and read only the
  sections the task needs. Large articles are split into one file per section under `kb/<article>/`.
- **Original game research:** the annotated disassembly at `~/Projects/smb3dasm` ("dasm"). Use the ticket's dasm
  findings first; load the `dasm-reference` steering only when they leave a gap. It is mandatory to consult dasm for
  behaviour the ticket does not already pin down.
- **Workflows:** steering `implement-ticket`, `complete-ticket`, `complete-ticket-no-build`.

---

## When in doubt, replicate the original

When a requirement leaves a behaviour, a value or an approach open, replicate the original game's feature and the
way it does it (from dasm), rather than inventing one. Say so in the ticket or the report when the original
differs from what was asked.

---

## Code (MANDATORY)

- **Before writing or changing any Java code, load the `code-generation-rules` steering** and follow it, together
  with `.editorconfig` and `kb/testing-conventions.md`.
- `.editorconfig` in short: 4 spaces (continuation 8), `final` on every parameter and non-reassigned local, no
  alignment spacing, 120 columns, LF and one trailing newline, K&R braces, imports grouped (non-java/javax →
  `javax.*` → `java.*` → static, alphabetical), `Math.clamp` instead of `Math.min`/`Math.max` combinations.
- Follow the existing architecture; translate research into this project's patterns rather than mirroring the
  original's structure.
- **US spelling** (`color`, `gray`, `behavior`, `center`) in all new and changed code, identifiers, data keys,
  comments, tests, KB and tickets. Existing British spellings (`colour`, `grey`, ...) are renamed when the code
  around them is changed; stored data keys only with a migration.
