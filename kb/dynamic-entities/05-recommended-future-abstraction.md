<!-- Strategy: dynamic / self-driven entities (items, enemies, projectiles) -->
## Recommended future abstraction (extract only when the 2nd consumer arrives)
A tiny interface that `SuperLeaf` ALREADY satisfies informally:

```java
public interface ActiveLevelObject extends LevelObject, GameRenderer {
    void tick();                                   // ObjNorm
    boolean intersectsPlayer();                    // hit test
    void onCollisionWith(LevelScenePlayer player); // ObjHit
    boolean isExpired();                           // ObjKill state
    void detach();                                 // scene-graph removal
}
```

Then make the manager generic over `ActiveLevelObject` (`SuperLeafMotionManager` is really
an ENTITY manager, not an animation manager — a generic `ActiveObjectManager` holding a
`List<ActiveLevelObject>` with the tick/collide/remove loop is the natural home).
