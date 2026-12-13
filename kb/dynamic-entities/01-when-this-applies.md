<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) -->
## When this applies
Adding any entity that moves under its own logic each frame **and** that the player can
collide with: powerup items (Super Leaf, Mushroom, Fire Flower, Star), enemies (Goomba,
Koopa, etc.), and projectiles (fireballs, hammers). The first such entity is `SuperLeaf`
(`game/object/level/reward/SuperLeaf.java` + `SuperLeafMotionManager`).
