package house.x1337.app.smb3.game.object.level.block;

import com.jme3.scene.Geometry;
import com.jme3.texture.Image;
import com.jme3.texture.Texture2D;
import house.x1337.app.smb3.enumeration.LevelSceneLayerType;
import house.x1337.app.smb3.game.collision.StaticEnvironmentCollisionGrid;
import house.x1337.app.smb3.game.engine.GameEngineAware;
import house.x1337.app.smb3.game.object.level.LevelSceneObjectAnimatorSingleTiled;
import house.x1337.app.smb3.game.object.level.AnimatableLevelObject;
import house.x1337.app.smb3.game.object.level.block.motion.BrickBlockMotionManager;
import house.x1337.app.smb3.game.object.level.reward.core.RewardLevelObject;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;

import java.nio.ByteBuffer;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.Reward.SCORE_10;
import static house.x1337.app.smb3.enumeration.SoundEffect.BLOCK;
import static house.x1337.app.smb3.enumeration.SoundEffect.BREAKING_BLOCK;

public interface BreakableBrickCapabilities extends AnimatableLevelObject, GameEngineAware {
    LevelSceneObjectAnimatorSingleTiled<?> getAnimator();

    default void hitBrickFromBelow(final LevelScenePlayer levelScenePlayer) {
        if (levelScenePlayer.isLarge()) {
            smashBrick(levelScenePlayer);
        } else {
            bumpBrick();
            getSoundPlayer().play(BLOCK);
            levelScenePlayer.bounceOffBumpedBlock();
        }
    }

    /**
     * Retires this brick: out of collision, off its animator, and out of the baked texture.
     *
     * <p>The texture has to be erased from the layer that actually paints the tile, which is not always
     * the interactive-objects one — a brick authored as terrain lives in the static environment layer, and
     * erasing the wrong layer leaves it on screen while it is gone from collision. The grid tracks that
     * provenance per cell, so it is read before the cell is retired.
     */
    default void smashBrick(final LevelScenePlayer levelScenePlayer) {
        if (this instanceof RewardLevelObject rewardLevelObject) {
            rewardLevelObject.setExpired(true);
        }
        final StaticEnvironmentCollisionGrid collisionGrid = levelScenePlayer.getCollisionGrid();
        final LevelSceneLayerType sourceLayer = collisionGrid.getSourceLayerAt(getOffset());
        collisionGrid.removeLevelObjectAt(getOffset());
        getAnimator().unregisterAt(getOffset());
        eraseFromBakedTexture(
            getGameEngine().getLayerGeometry(sourceLayer),
            getGameEngine()
                .getLevelScene()
                .getDimensions()
        );
        getBean(BrickBlockMotionManager.class).spawnBreak(getGameEngine(), getOffset(), getColorVariant());
        getSoundPlayer().play(BREAKING_BLOCK);
        levelScenePlayer
            .getPlayerData()
            .addPoints(SCORE_10.getData().getPoints());
    }

    default void bumpBrick() {
        getBean(BrickBlockMotionManager.class)
            .spawnBounce(getGameEngine(), getOffset(), getColorVariant(), getAnimator());
    }

    default void bakeTileToTexture(
        final Geometry interactiveObjectsLayerGeometry,
        final LevelSceneDimensions dimensions,
        final Coordinates targetOffset,
        final int[] pixels
    ) {
        final Texture2D texture = (Texture2D) interactiveObjectsLayerGeometry
            .getMaterial()
            .getTextureParam("ColorMap")
            .getTextureValue();
        final Image image = texture.getImage();
        final ByteBuffer buffer = image.getData(0);
        final int imageWidth = dimensions.columns() * TILE_SPRITE_SIZE;

        getAnimator().writeTile(dimensions, buffer, pixels, targetOffset, imageWidth);
        image.setUpdateNeeded();
    }
}
