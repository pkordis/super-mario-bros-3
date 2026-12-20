package house.x1337.app.smb3.game.object.level.enemy.rotodisc;

import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.object.level.BakedLayerPainter;
import house.x1337.app.smb3.game.object.level.block.EmptyBlock;
import house.x1337.app.smb3.model.ImageResource;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.service.LevelObjectData;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.INTERACTIVE_OBJECTS;

/**
 * The block a Roto-Disc whose data has {@value #HUB_ATTRIBUTE} set turns round: the tile it is placed on shows the
 * disc's stamp and is an empty block, solid whatever the picture. It is there from the level's start, whether the disc
 * has come into view or not.
 */
@Getter
@RequiredArgsConstructor
public final class RotoDiscHub implements BakedLayerPainter {
    public static final String HUB_ATTRIBUTE = "hasHub";

    private final GameEngine gameEngine;
    private final Coordinates offset;

    /** @return whether a Roto-Disc with this data turns round a hub */
    public boolean isWanted(final LevelObjectData data) {
        return data.getBoolean(HUB_ATTRIBUTE);
    }

    /**
     * Puts the hub in the level: an empty block in the collision grid, painted with {@code picture} once the level's
     * layers are drawn. A scene set up before its layers are drawn gets its picture when the level is built.
     */
    public void build(final int[] picture) {
        final ImageResource imageResource = ImageResource.fromData(picture, TILE_SPRITE_SIZE, TILE_SPRITE_SIZE);
        gameEngine.getCollisionGrid().placeLevelObjectAt(offset, new EmptyBlock(gameEngine, imageResource, offset));
        gameEngine.findLayerGeometry(INTERACTIVE_OBJECTS).ifPresent(layer ->
            paintToBakedTexture(layer, gameEngine.getLevelScene().getDimensions(), picture));
    }
}
