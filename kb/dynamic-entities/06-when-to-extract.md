<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) -->
## When to extract (avoid premature abstraction)
- **Do NOT** extract for a population of one; a base lifted from a single example encodes that
  example's accidents. Concrete accident to watch: `SuperLeaf` ignores tile/world collision
  (leaves pass through blocks) — enemies will NOT. World collision must be optional/composed,
  not baked into a shared base.
- **DO** extract when the FIRST ENEMY lands, so the interface is validated by two genuinely
  different implementations (item that ignores tiles vs. enemy that walks on them, turns at
  ledges, reacts to stomp). Split world-collision into a separate concern/mixin at that point.
