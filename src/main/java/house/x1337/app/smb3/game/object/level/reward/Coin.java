package house.x1337.app.smb3.game.object.level.reward;

import com.jme3.scene.Geometry;
import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.enumeration.CoinType;
import house.x1337.app.smb3.enumeration.Reward;
import house.x1337.app.smb3.enumeration.SoundEffect;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.object.level.AnimatableLevelObject;
import house.x1337.app.smb3.game.object.level.LevelObjectType;
import house.x1337.app.smb3.game.object.level.block.BreakableBrickCapabilities;
import house.x1337.app.smb3.game.object.level.reward.animation.CoinAnimator;
import house.x1337.app.smb3.game.object.level.reward.core.RewardLevelObject;
import house.x1337.app.smb3.game.player.PlayerData;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.game.time.PowerSwitchTimeWindow;
import house.x1337.app.smb3.model.ImageResource;
import house.x1337.app.smb3.model.game.ColorVariant;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.Dimensions;
import house.x1337.app.smb3.model.game.collision.AxisAlignedBoundingBox;
import house.x1337.app.smb3.model.game.motion.FixedPointVelocity;
import house.x1337.app.smb3.model.game.motion.PixelPosition;
import house.x1337.app.smb3.model.service.LevelObjectData;
import jakarta.annotation.PostConstruct;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.Setter;

import static house.x1337.app.smb3.GameConstants.PIXELS_TO_GAME_UNITS;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.CoinType.FLIPPING;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled.COIN_FLIPPING;
import static house.x1337.app.smb3.enumeration.Reward.SCORE_50;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.INTERACTIVE_OBJECTS;
import static house.x1337.app.smb3.enumeration.SoundEffect.COIN;
import static house.x1337.app.smb3.model.game.ColorVariant.DEFAULT;
import static house.x1337.app.smb3.model.game.motion.FixedPointVelocity.STILL;

@Data
@Prototype
@RequiredArgsConstructor
public final class Coin implements AnimatableLevelObject, BreakableBrickCapabilities, RewardLevelObject {
    private final CoinAnimator animator = getBean(CoinAnimator.class);
    private final PowerSwitchTimeWindow powerSwitchTimeWindow = getBean(PowerSwitchTimeWindow.class);
    private final LevelObjectType type = COIN_FLIPPING;
    private final Reward rewardType = SCORE_50;
    private final GameEngine gameEngine;
    private final ImageResource imageResource;
    private final Coordinates offset;

    /** A coin never moves: it is collected where it was placed. */
    private FixedPointVelocity velocity = STILL;
    private Geometry spriteGeometry = null; // Not individually attached
    private Dimensions spriteDimensions;
    private CoinType coinType;
    private ColorVariant colorVariant = DEFAULT;

    @Setter
    private boolean expired;
    private PixelPosition position;

    @PostConstruct
    void init() {
        position = PixelPosition.ofTile(offset);

        spriteDimensions = new Dimensions(
            "Coin",
            imageResource.getDimensions().width() * PIXELS_TO_GAME_UNITS,
            imageResource.getDimensions().height() * PIXELS_TO_GAME_UNITS
        );
    }

    @Override
    public void configure(final LevelObjectData data) {
        coinType = data
            .getEnum(CoinType.class, "type")
            .orElse(FLIPPING);
        data.findColorVariant().ifPresent(variant -> colorVariant = variant);
    }

    @Override
    public void onCollisionWith(final LevelScenePlayer player) {
        if (expired || isBrickSubstituted()) {
            return;
        }
        setExpired(true);

        final PlayerData playerData = player.getPlayerData();
        getSoundPlayer().play(COIN);
        if (playerData.addCoin()) {
            getSoundPlayer().play(SoundEffect.ONE_UP);
        }
        playerData.addPoints(rewardType.getData().getPoints());

        animator.unregisterAt(offset);
        eraseFromBakedTexture(
            gameEngine.getLayerGeometry(INTERACTIVE_OBJECTS),
            gameEngine.getLevelScene().getDimensions()
        );
        getCollisionGrid().removeLevelObjectAt(offset);
    }

    @Override
    public boolean isCollected() {
        return expired;
    }

    @Override
    public AxisAlignedBoundingBox getBounds() {
        // The whole tile, whatever the size of the picture it is drawn with
        return new AxisAlignedBoundingBox(
            position.x(),
            position.y(),
            position.x() + TILE_SPRITE_SIZE,
            position.y() + TILE_SPRITE_SIZE
        );
    }

    @Override
    public boolean isWeaponImmune() {
        return true;
    }

    @Override
    public boolean isCollidable() {
        return isBrickSubstituted();
    }

    @Override
    public void onCollisionFromBelow(final LevelScenePlayer levelScenePlayer) {
        if (!isBrickSubstituted()) {
            return;
        }
        hitBrickFromBelow(levelScenePlayer);
    }

    @Override
    public void onTailAttack(final LevelScenePlayer levelScenePlayer) {
        if (!isBrickSubstituted()) {
            // A coin is collected by contact, not struck by the tail attack.
            return;
        }
        smashBrick(levelScenePlayer);
    }

    /**
     * @return {@code true} while this coin reads as a brick — open window, and not already spent
     */
    private boolean isBrickSubstituted() {
        return !expired && powerSwitchTimeWindow.isActive();
    }
}
