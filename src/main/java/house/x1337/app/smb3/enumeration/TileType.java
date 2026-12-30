package house.x1337.app.smb3.enumeration;

import house.x1337.app.smb3.annotation.GameEnum;
import house.x1337.app.smb3.model.game.collision.RampProfile;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static house.x1337.app.smb3.enumeration.TileType.Category.VIRTUAL;
import static house.x1337.app.smb3.model.game.collision.RampProfile.GENTLE_FALLING_HIGH;
import static house.x1337.app.smb3.model.game.collision.RampProfile.GENTLE_FALLING_LOW;
import static house.x1337.app.smb3.model.game.collision.RampProfile.GENTLE_RISING_HIGH;
import static house.x1337.app.smb3.model.game.collision.RampProfile.GENTLE_RISING_LOW;
import static house.x1337.app.smb3.model.game.collision.RampProfile.STEEP_FALLING;
import static house.x1337.app.smb3.model.game.collision.RampProfile.STEEP_RISING;

/**
 * What a tile is, which decides how it collides and the layer it is painted on. The constants are grouped by kind, and
 * this enum is the one exception to declaring constants alphabetically: keep the groups and add a new constant to the
 * group it belongs to. No code relies on the order.
 */
@Getter
@GameEnum
public enum TileType {
    // Virtual
    NULL,

    // Air
    BACKGROUND_COLOR,
    CLOUD,
    DOOR,
    LEVEL_COMPLETION,
    SHADOW,
    STAR,
    WINDOW,

    // Vegetation
    BUSH,
    HEDGE,

    // Panel
    PANEL_WALKABLE_TOP,
    PANEL_TRANSPARENT,

    // Toad House
    TOAD_HOUSE_CHEST,

    // Solid
    LAKITU_CLOUD,
    OBJECT_INTERACTIVE_SINGLE,
    OBJECT_INTERACTIVE_PART,
    PIPE_TERMINATION_PART,
    PIPE_BODY_PART,
    SOLID,
    SOLID_RAMP_STEEP_RISING,
    SOLID_RAMP_STEEP_FALLING,
    SOLID_RAMP_GENTLE_RISING_LOW,
    SOLID_RAMP_GENTLE_RISING_HIGH,
    SOLID_RAMP_GENTLE_FALLING_HIGH,
    SOLID_RAMP_GENTLE_FALLING_LOW,
    SOLID_CEILING_RAMP_STEEP_RISING,
    SOLID_CEILING_RAMP_STEEP_FALLING,
    SOLID_CEILING_RAMP_GENTLE_RISING_LOW,
    SOLID_CEILING_RAMP_GENTLE_RISING_HIGH,
    SOLID_CEILING_RAMP_GENTLE_FALLING_HIGH,
    SOLID_CEILING_RAMP_GENTLE_FALLING_LOW,

    // Enemy
    ENEMY_PART,

    // Water
    WATER,

    // Lava
    LAVA,

    // Cable
    CABLE,

    // World map: Background
    MAP_LAND,
    MAP_WATER,

    // World map: Decorations
    MAP_BUSH_TREE,
    MAP_ROCK,
    MAP_RIVER,
    MAP_BORDER,

    // World map: Paths and Levels
    MAP_PATH,
    MAP_LEVEL,
    MAP_FORTRESS,
    MAP_CASTLE,
    MAP_TOAD_HOUSE,
    MAP_SPADE_PANEL,
    MAP_START,
    MAP_LOCK_GATE,
    MAP_BRIDGE,
    MAP_PIPE;

    private String label;
    private Category category;
    private LevelSceneLayerType levelSceneLayerOwningType;
    private List<GameContext> context;
    private WorldMapLayerType worldMapLayerOwningType;

    public enum Category {
        COLLIDING,
        ENEMY,
        NON_COLLIDING,
        ONE_WAY_PLATFORM,
        VIRTUAL
    }

    /**
     * Whether a tile of this type may be painted while {@code activeLayer} is the active one.
     *
     * <p>A tile belongs to exactly one layer, and painting it anywhere else is the authoring mistake this
     * guards: brick blocks dropped into the static-environment layer, for instance, are terrain rather
     * than interactive objects. The null type, the empty cell, owns no layer, so it is always available. A type
     * outside the level scene context paints on no level scene layer.
     *
     * @param activeLayer the layer currently being edited, may be {@code null} when no scene is open
     * @return {@code true} when this type is free to paint
     */
    public boolean isPaintableOn(final LevelSceneLayerType activeLayer) {
        return belongsTo(GameContext.LEVEL_SCENE)
            && (levelSceneLayerOwningType == null || levelSceneLayerOwningType == activeLayer);
    }

    public boolean belongsTo(final GameContext gameContext) {
        return context.contains(gameContext);
    }

    /**
     * Whether a tile of this type may be painted on {@code activeLayer} of a world map: only on the layer it owns
     * there. The null type, the empty cell, may go anywhere; a type that owns no world map layer, nowhere.
     */
    public boolean isPaintableOnWorldMapLayer(final WorldMapLayerType activeLayer) {
        return category == VIRTUAL || (worldMapLayerOwningType != null && worldMapLayerOwningType == activeLayer);
    }

    public boolean isInteractiveObject() {
        return this == OBJECT_INTERACTIVE_SINGLE || this == OBJECT_INTERACTIVE_PART;
    }

    /**
     * Whether a tile of this type can be a world map object: a world map type on any layer but Background, other than
     * an NPC part.
     */
    public boolean canBeWorldMapObject() {
        return belongsTo(GameContext.WORLD_MAP)
            && category != Category.ENEMY
            && worldMapLayerOwningType != null
            && worldMapLayerOwningType != WorldMapLayerType.BACKGROUND;
    }

    public boolean isLevelTile() {
        return this == MAP_LEVEL || this == MAP_CASTLE || this == MAP_FORTRESS || this == MAP_TOAD_HOUSE
            || this == MAP_PIPE;
    }

    public boolean isNumberedLevelTile() {
        return this == MAP_LEVEL;
    }

    public static TileType fromLabel(final String label) {
        for (final TileType t : TileType.values()) {
            if (t.getLabel().equals(label)) return t;
        }
        return null;
    }

    public static List<TileType> getByCategory(final Category... categories) {
        final List<Category> list = Arrays.asList(categories);
        return Arrays
            .stream(TileType.values())
            .filter(t -> list.contains(t.category))
            .toList();
    }

    public static List<TileType> getByExcludedCategory(final Category... categories) {
        final List<Category> list = Arrays.asList(categories);
        return Arrays
            .stream(TileType.values())
            .filter(t -> !list.contains(t.category))
            .toList();
    }

    public Optional<RampProfile> findRampProfile() {
        return Optional.ofNullable(switch (this) {
            case SOLID_RAMP_STEEP_RISING, SOLID_CEILING_RAMP_STEEP_RISING -> STEEP_RISING;
            case SOLID_RAMP_STEEP_FALLING, SOLID_CEILING_RAMP_STEEP_FALLING -> STEEP_FALLING;
            case SOLID_RAMP_GENTLE_RISING_LOW, SOLID_CEILING_RAMP_GENTLE_RISING_LOW -> GENTLE_RISING_LOW;
            case SOLID_RAMP_GENTLE_RISING_HIGH, SOLID_CEILING_RAMP_GENTLE_RISING_HIGH -> GENTLE_RISING_HIGH;
            case SOLID_RAMP_GENTLE_FALLING_HIGH, SOLID_CEILING_RAMP_GENTLE_FALLING_HIGH -> GENTLE_FALLING_HIGH;
            case SOLID_RAMP_GENTLE_FALLING_LOW, SOLID_CEILING_RAMP_GENTLE_FALLING_LOW -> GENTLE_FALLING_LOW;
            default -> null;
        });
    }

    public boolean isCeilingRamp() {
        return this.name().startsWith("SOLID_CEILING_RAMP");
    }
}
