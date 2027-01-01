package house.x1337.app.smb3.game.object.level.enemy.placement;

import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.enumeration.enemy.EnemyType;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.game.object.Animator;
import house.x1337.app.smb3.game.object.level.LevelObject;
import house.x1337.app.smb3.game.object.level.LevelObjectType;
import house.x1337.app.smb3.game.object.level.MotionManager;
import house.x1337.app.smb3.game.object.level.dispenser.base.DispenserLevelObject;
import house.x1337.app.smb3.game.object.level.dispenser.motion.DispenserMotionManager;
import house.x1337.app.smb3.game.object.level.enemy.base.EnemyLevelObject;
import house.x1337.app.smb3.game.object.level.enemy.animator.EnemyAnimator;
import house.x1337.app.smb3.game.object.level.enemy.motion.EnemyMotionManager;
import house.x1337.app.smb3.game.object.level.enemy.rotodisc.RotoDiscHub;
import house.x1337.app.smb3.game.object.level.placement.BaseSpawner;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.enemy.EnemyPlacement;
import house.x1337.app.smb3.model.game.enemy.EnemyStamp;
import house.x1337.app.smb3.model.service.LevelObjectData;
import house.x1337.app.smb3.service.EnemyStampService;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.enemy.EnemyMode.MODE_ATTRIBUTE;
import static house.x1337.app.smb3.enumeration.enemy.EnemyType.ROTO_DISC;

@Slf4j
@Getter
@Prototype
public final class EnemySpawner extends BaseSpawner<PlacedEnemy> {
    private final Animator.Registry animatorRegistry = getBean(Animator.Registry.class);
    private final EnemyStampService enemyStampService = getBean(EnemyStampService.class);
    private final EnemyDepthAllocator depthAllocator = new EnemyDepthAllocator();
    private final Map<EnemyLevelObject, PlacedEnemy> placementsByEnemy = new IdentityHashMap<>();

    public EnemySpawner(final GameEngine gameEngine) {
        super(gameEngine);
    }

    /**
     * Reads the level's enemy placements, after dropping the previous level's enemies. Nothing is
     * instantiated here: the first {@link #spawnPlacementsComingIntoView()} spawns the opening screen's
     * enemies, and later ones spawn as the scroll reaches their column.
     */
    @Override
    public void spawn() {
        resetPlacedObjects();
        clearPlacements();
        placementsByEnemy.clear();
        depthAllocator.reset();
        setOpeningScreenSpawned(false);

        final LevelScene.LevelSceneLayer layer = getLevelScene().getNonPlayableCharactersLayer();
        if (layer == null || layer.getEnemyPlacements() == null) {
            return;
        }
        layer.getEnemyPlacements().forEach(this::record);
    }

    /**
     * Gives the enemy's placement back, so it spawns again the next time the look-ahead reaches its
     * column. This happens when a live enemy leaves the screen or the level.
     *
     * @param enemy the instance being thrown away; one without a placement is ignored
     */
    public void releasePlacementOf(final EnemyLevelObject enemy) {
        final PlacedEnemy placement = placementsByEnemy.remove(enemy);
        if (placement != null) {
            placement.release();
        }
    }

    /**
     * Forgets the enemy but keeps its placement spent, so it never spawns again this level.
     *
     * @param enemy the instance being thrown away; one without a placement is ignored
     */
    public void retirePlacementOf(final EnemyLevelObject enemy) {
        placementsByEnemy.remove(enemy);
    }

    /**
     * Moves a placement from one instance to the instance taking over its slot.
     *
     * @param predecessor the instance giving up its slot
     * @param successor   the instance taking it over
     */
    public void handOverPlacement(
        final EnemyLevelObject predecessor,
        final EnemyLevelObject successor
    ) {
        final PlacedEnemy placement = placementsByEnemy.remove(predecessor);
        if (placement != null) {
            placementsByEnemy.put(successor, placement);
        }
    }

    /**
     * Hands a single enemy that came into being <em>during</em> play to the manager that owns its type.
     *
     * @param enemy the enemy to register
     * @throws IllegalStateException if no manager claims the enemy's type
     */
    public void spawnOne(final EnemyLevelObject enemy) {
        spawnEnemy(enemy);
    }

    /**
     * @return how many enemies the author placed of a type built as {@code kind} are still to be beaten: those not
     *         spawned yet (or spawned and released, which spawn again) and those alive and not yet defeated, plus
     *         every live enemy of the kind in the level not tracked through a placement (so enemies placed as level
     *         objects count too)
     */
    public long countUnbeatenPlacedEnemies(final Class<?> kind) {
        final long unspawnedOrAlive = getPlacements().stream()
            .filter(placement -> kind.isAssignableFrom(placement.getEnemyType().getLevelObjectType().getInstanceType()))
            .filter(placement -> !placement.isSpawned() || isAliveFrom(placement))
            .count();
        final long aliveButUntracked = countAliveUntrackedEnemiesOfKind(kind);
        return unspawnedOrAlive + aliveButUntracked;
    }

    /**
     * @return how many enemies of a type built as {@code kind} are still present in the level: those not spawned yet
     *         (or spawned and released) and those still active (not expired), plus every active enemy of the kind not
     *         tracked through a placement
     */
    public long countActivePlacedEnemies(final Class<?> kind) {
        final long unspawnedOrActive = getPlacements().stream()
            .filter(placement -> kind.isAssignableFrom(placement.getEnemyType().getLevelObjectType().getInstanceType()))
            .filter(placement -> !placement.isSpawned() || isActiveFrom(placement))
            .count();
        final long activeButUntracked = countActiveUntrackedEnemiesOfKind(kind);
        return unspawnedOrActive + activeButUntracked;
    }

    private boolean isAliveFrom(final PlacedEnemy placement) {
        return placementsByEnemy.entrySet().stream()
            .anyMatch(entry -> entry.getValue() == placement && !entry.getKey().isDefeated());
    }

    private boolean isActiveFrom(final PlacedEnemy placement) {
        return placementsByEnemy.entrySet().stream()
            .anyMatch(entry -> entry.getValue() == placement && !entry.getKey().isExpired());
    }

    private long countAliveUntrackedEnemiesOfKind(final Class<?> kind) {
        final EnemyMotionManager.Registry registry = getBean(EnemyMotionManager.Registry.class);
        if (registry == null) {
            return 0;
        }
        final List<EnemyLevelObject> enemies = new ArrayList<>();
        for (final MotionManager manager : registry.getAll()) {
            if (manager instanceof final EnemyMotionManager<?> enemyManager) {
                for (final Object enemy : enemyManager.getActiveInstances()) {
                    if (kind.isInstance(enemy) && enemy instanceof final EnemyLevelObject enemyLevelObject) {
                        if (!placementsByEnemy.containsKey(enemyLevelObject) && !enemyLevelObject.isDefeated()) {
                            enemies.add(enemyLevelObject);
                        }
                    }
                }
            }
        }
        return enemies.size();
    }

    private long countActiveUntrackedEnemiesOfKind(final Class<?> kind) {
        final EnemyMotionManager.Registry registry = getBean(EnemyMotionManager.Registry.class);
        if (registry == null) {
            return 0;
        }
        final List<EnemyLevelObject> enemies = new ArrayList<>();
        for (final MotionManager manager : registry.getAll()) {
            if (manager instanceof final EnemyMotionManager<?> enemyManager) {
                for (final Object enemy : enemyManager.getActiveInstances()) {
                    if (kind.isInstance(enemy) && enemy instanceof final EnemyLevelObject enemyLevelObject) {
                        if (!placementsByEnemy.containsKey(enemyLevelObject) && !enemyLevelObject.isExpired()) {
                            enemies.add(enemyLevelObject);
                        }
                    }
                }
            }
        }
        return enemies.size();
    }

    /**
     * Records an enemy the author placed; one whose stamp is gone or unusable places nothing and is logged. A
     * Roto-Disc with a hub puts its hub in the level at once.
     */
    private void record(final EnemyPlacement placement) {
        final Optional<EnemyStamp> stamp = enemyStampService
            .findById(placement.stampId())
            .filter(EnemyStamp::isWellFormed);
        if (stamp.isEmpty()) {
            log.warn("Enemy placement at x={}, y={} names no usable stamp ({}); nothing spawned.",
                placement.x(), placement.y(), placement.stampId());
            return;
        }
        getPlacements().add(new PlacedEnemy(
            stamp.get().getEnemyType(),
            placement.rendererCell(),
            dataOf(stamp.get())
        ));
        if (stamp.get().getEnemyType() == ROTO_DISC) {
            buildRotoDiscHub(stamp.get(), placement.rendererCell());
        }
    }

    private void buildRotoDiscHub(final EnemyStamp stamp, final Coordinates cell) {
        final RotoDiscHub hub = new RotoDiscHub(getGameEngine(), cell);
        final int[] picture = stamp.renderingStarterTile().getArgbData();
        if (hub.isWanted(new LevelObjectData(dataOf(stamp))) && picture != null) {
            hub.build(picture);
        }
    }

    private Map<String, Object> dataOf(final EnemyStamp stamp) {
        return stamp.getData() == null ? Map.of() : Map.copyOf(stamp.getData());
    }

    /**
     * Builds the placement's enemy and hands it to the manager that drives its type. The instance is
     * built exactly as {@code LevelObjectRecordCapabilities#toLevelObject} builds a multi-tiled object
     * ({@code gameEngine} plus its placement {@link Coordinates}, then its attributes):
     * {@code EnemyType.GOOMBA} → {@code LevelObjectTypeMultiTiled.GOOMBA} → {@code Goomba}.
     *
     * <p>The attributes are the enemy's stored custom data with the {@link EnemyType}'s mode written
     * <em>last</em> under {@code MODE_ATTRIBUTE}, so the type is the single source of truth for the mode:
     * a stored {@code mode} entry, which the editor refuses to save anyway, never overrides it.
     */
    @Override
    public void spawnFrom(final PlacedEnemy placement) {
        final EnemyType enemyType = placement.getEnemyType();
        final LevelObjectType type = enemyType.getLevelObjectType();
        final LevelObject levelObject = getBean(type.getInstanceType(), getGameEngine(), placement.getCoordinates());
        final Map<String, Object> data = new HashMap<>(placement.getData());
        data.put(MODE_ATTRIBUTE, enemyType.getMode().name());
        levelObject.configure(new LevelObjectData(data));
        if (levelObject instanceof final EnemyLevelObject enemyLevelObject) {
            enemyLevelObject.setBaseDepth(depthAllocator.next());
            spawnEnemy(enemyLevelObject);
            placement.markSpawned();
            placementsByEnemy.put(enemyLevelObject, placement);
        } else if (levelObject instanceof final DispenserLevelObject dispenser) {
            spawnDispenser(dispenser);
            placement.markSpawned();
        }
    }

    /**
     * Drops every enemy and dispenser manager's population, so no level's enemies survive into the next one. Scoped
     * to those managers on purpose: the tile-bound {@code LevelSceneObjectAnimator}s are motion managers too, and
     * resetting those here would undo the registration the collision-grid build has just done.
     */
    private void resetPlacedObjects() {
        enemyManagers().forEach(EnemyMotionManager::reset);
        dispenserManagers().forEach(DispenserMotionManager::reset);
        animatorRegistry.resetAll(EnemyAnimator.class);
    }

    /**
     * Hands a freshly placed enemy to the manager that owns its type — the enemy equivalent of
     * {@code Animator.Registry#findSuitableLevelSceneObjectAnimator}. Called each time a placement spawns or an
     * enemy comes into being mid-level, so a linear scan over the handful of managers is ample.
     *
     * @param enemy the enemy to hand over
     * @throws IllegalStateException if no manager claims the enemy's type
     */
    private void spawnEnemy(final EnemyLevelObject enemy) {
        enemyManagers()
            .filter(manager -> manager.getType().isInstance(enemy))
            .findFirst()
            .orElseThrow(() -> new IllegalStateException(
                "No suitable EnemyLevelObjectMotionManager found for " + enemy.getClass().getSimpleName()
            ))
            .spawn(enemy);
    }

    private Stream<EnemyMotionManager<EnemyLevelObject>> enemyManagers() {
        return checkedCast(getMotionManagers(EnemyMotionManager.class).stream());
    }

    private void spawnDispenser(final DispenserLevelObject dispenser) {
        dispenserManagers()
            .filter(manager -> manager.getType().isInstance(dispenser))
            .findFirst()
            .orElseThrow(() -> new IllegalStateException(
                "No suitable DispenserMotionManager found for " + dispenser.getClass().getSimpleName()
            ))
            .spawn(dispenser);
    }

    private Stream<DispenserMotionManager<DispenserLevelObject>> dispenserManagers() {
        return checkedCast(getMotionManagers(DispenserMotionManager.class).stream());
    }
}
