package house.x1337.app.smb3.enumeration;

import house.x1337.app.smb3.annotation.GameEnum;
import lombok.Getter;

import java.util.Arrays;
import java.util.Set;

import static house.x1337.app.smb3.GameConstants.Z_STEP_BETWEEN_LAYERS;
import static java.util.stream.Collectors.toUnmodifiableSet;

@Getter
@GameEnum
public enum LevelSceneLayerType {
    AIR,
    DECORATIONS_AIR,
    DECORATIONS_LAND,
    INTERACTIVE_OBJECTS,
    NON_PLAYABLE_CHARACTERS,
    STATIC_ENVIRONMENT;

    private int order;
    private String label;
    @Getter(lazy = true)
    private final String layerName = initLayerName();
    @Getter(lazy = true)
    private final float z = initZ();

    public final float initZ() {
        return getOrder() * Z_STEP_BETWEEN_LAYERS;
    }

    public String initLayerName() {
        return "Layer-" + name();
    }

    /**
     * The layers drawn in front of the player while it is in the background — the land decorations and
     * everything above them.
     *
     * <p>Unmodifiable because the set is shared: handing out the live collection would let one caller's
     * stray {@code add} silently change how every player is layered.
     */
    public static Set<LevelSceneLayerType> foregroundLayers() {
        return ForegroundLayers.LAYERS;
    }

    /** Built on first use, once the layers' orders are set. */
    private static final class ForegroundLayers {
        private static final Set<LevelSceneLayerType> LAYERS = Arrays
            .stream(LevelSceneLayerType.values())
            .filter(layer -> layer.getOrder() >= DECORATIONS_LAND.getOrder())
            .collect(toUnmodifiableSet());
    }
}
