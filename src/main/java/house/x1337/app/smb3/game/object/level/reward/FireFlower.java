package house.x1337.app.smb3.game.object.level.reward;

import com.jme3.scene.Geometry;
import com.jme3.scene.Mesh;
import com.jme3.scene.VertexBuffer;
import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.enumeration.Reward;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.object.level.LevelObjectType;
import house.x1337.app.smb3.game.object.level.SlopeFollowingCapable;
import house.x1337.app.smb3.game.object.level.reward.core.PowerUpCollectProtection;
import house.x1337.app.smb3.game.object.level.reward.core.RewardLevelObject;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.model.ImageResource;
import house.x1337.app.smb3.model.game.ColorVariant;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.Dimensions;
import house.x1337.app.smb3.model.game.motion.FixedPointVelocity;
import house.x1337.app.smb3.model.game.motion.PixelPosition;
import jakarta.annotation.PostConstruct;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.Setter;

import java.util.OptionalDouble;

import static house.x1337.app.smb3.GameConstants.PIXELS_TO_GAME_UNITS;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.GameConstants.Z_DEPTH_ITEM_REWARD;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled.FIRE_FLOWER;
import static house.x1337.app.smb3.enumeration.Reward.SCORE_1000;
import static house.x1337.app.smb3.model.game.motion.FixedPointVelocity.STILL;
import static java.lang.Math.clamp;

/**
 * The Fire Flower: it rises out of its block like a mushroom and then stays where it is, falling only when there is
 * nothing under it. Collecting it turns a large player into Fire Mario and a small one into Super Mario. See
 * kb/fire-suit.md, "The Fire Flower in a level".
 */
@Data
@Prototype
@RequiredArgsConstructor
public final class FireFlower implements RewardLevelObject, SlopeFollowingCapable {
    private static final String PICTURE = "classpath:/sprites/reward/flower/{variant}/fire_flower.png";
    private static final int RISE_TIMER_INITIAL = 61;
    private static final int RISE_MOVEMENT_THRESHOLD = 45;
    private static final int RISE_PIXEL_INTERVAL_FRAMES = 3;
    private static final int DROP_SPAWN_Y_OFFSET_PIXELS = 8;
    private static final int DROP_Y_VELOCITY_FIXED_POINT = 16;
    private static final int SPAWN_Y_OFFSET_PIXELS = -1;
    private static final int GRAVITY_FIXED_POINT = 3;
    private static final int MAX_FALL_FIXED_POINT = 64;

    private final LevelObjectType type = FIRE_FLOWER;
    private final Reward rewardType = SCORE_1000;

    private ColorVariant colorVariant = ColorVariant.DEFAULT;

    private final PowerUpCollectProtection collectProtection = new PowerUpCollectProtection();
    private final GameEngine gameEngine;
    private final Coordinates offset;

    private Dimensions spriteDimensions;
    private Geometry spriteGeometry;

    @Setter
    private boolean expired;
    private boolean collected;
    private boolean rising = true;
    private int riseTimer;
    private int riseSubCounter;
    private int slopeFollowPixels;
    private PixelPosition position;
    private FixedPointVelocity velocity = STILL;

    @Override
    public ImageResource getImageResource() {
        return inColorVariant(PICTURE);
    }

    @PostConstruct
    void init() {
        // One pixel above the block cell's origin: the 15 px creep then ends exactly on the block's top edge
        position = PixelPosition.ofTile(offset).plusY(SPAWN_Y_OFFSET_PIXELS);
        riseTimer = RISE_TIMER_INITIAL;
        final ImageResource imageResource = getImageResource();
        spriteDimensions = new Dimensions(
            "FireFlower",
            imageResource.getDimensions().width() * PIXELS_TO_GAME_UNITS,
            imageResource.getDimensions().height() * PIXELS_TO_GAME_UNITS
        );
        spriteGeometry = fromTexture(gameEngine.getAssetManager(), imageResource.asTexture(), spriteDimensions);
        gameEngine.getRootNode().attachChild(spriteGeometry);
        clipToEmergedPortion();
        positionSprite();
    }

    /** Starts the flower out of the bottom of its block: it falls out and stays where it lands. */
    public void dropOutOfTheBlockBelow() {
        rising = false;
        riseTimer = 0;
        position = PixelPosition.ofTile(offset).plusY(DROP_SPAWN_Y_OFFSET_PIXELS);
        velocity = velocity.withY(DROP_Y_VELOCITY_FIXED_POINT);
        restoreFullSprite();
        positionSprite();
    }

    @Override
    public void motionUpdate() {
        if (expired) {
            return;
        }
        collectProtection.tick();
        if (rising) {
            tickRise();
            return;
        }
        velocity = velocity.falling(GRAVITY_FIXED_POINT, MAX_FALL_FIXED_POINT);
        moveVertically();
        positionSprite();
    }

    private void tickRise() {
        riseTimer--;
        if (riseTimer <= 0) {
            rising = false;
            restoreFullSprite();
            positionSprite();
            return;
        }
        if (!isHoldingInTheBlock()) {
            if (riseSubCounter == 0) {
                position = position.plusY(-1);
                riseSubCounter = RISE_PIXEL_INTERVAL_FRAMES - 1;
            } else {
                riseSubCounter--;
            }
        }
        clipToEmergedPortion();
        positionSprite();
    }

    private boolean isHoldingInTheBlock() {
        return rising && riseTimer >= RISE_MOVEMENT_THRESHOLD;
    }

    @Override
    public boolean isExemptFromDeletionOffScreen() {
        return isHoldingInTheBlock();
    }

    @Override
    public void moveVertically() {
        final PixelPosition proposed = followSlope(position.steppedY(velocity));
        final OptionalDouble landingY = velocity.descending() ? findLandingY(proposed) : OptionalDouble.empty();
        if (landingY.isPresent()) {
            position = position.withY(landingY.getAsDouble());
            velocity = velocity.withY(0);
        } else {
            position = proposed;
        }
    }

    @Override
    public void onCollisionWith(final LevelScenePlayer levelScenePlayer) {
        if (collected) {
            return;
        }
        levelScenePlayer.getPlayerData().add(rewardType.getData());
        collected = true;
        levelScenePlayer.onRewardConsumption(this);
    }

    @Override
    public boolean isCollectable() {
        return collectProtection.isElapsed() && !isHoldingInTheBlock();
    }

    @Override
    public boolean isCollidable() {
        return false;
    }

    @Override
    public boolean detachesOnCollect() {
        return true;
    }

    private void positionSprite() {
        final int rows = gameEngine.getLevelScene().getDimensions().rows();
        final float worldX = (float) (position.x() / TILE_SPRITE_SIZE);
        final double drawY = rising ? position.y() : position.y() + slopeDrawOffsetPixels(position);
        float worldY = (rows - 1) - (float) (drawY / TILE_SPRITE_SIZE);
        if (!rising) {
            // One logical pixel down, so its resting base does not rasterise a pixel above the surface
            worldY -= 1f / TILE_SPRITE_SIZE;
        }
        getScreenPixelGrid().place(spriteGeometry, worldX, worldY, Z_DEPTH_ITEM_REWARD);
    }

    /** Clips the sprite to the slice above the block's top edge, so the block appears to contain the rest. */
    private void clipToEmergedPortion() {
        final float spriteHeight = spriteDimensions.height();
        final float emerged = isHoldingInTheBlock()
            ? 0f
            : (float) clamp(offset.y() - position.y() / TILE_SPRITE_SIZE, 0.0, spriteHeight);
        setQuad(spriteHeight - emerged);
    }

    private void restoreFullSprite() {
        setQuad(0f);
    }

    private void setQuad(final float localBottom) {
        final float spriteWidth = spriteDimensions.width();
        final float spriteHeight = spriteDimensions.height();
        final float texCoordBottom = localBottom / spriteHeight;
        final Mesh mesh = spriteGeometry.getMesh();
        mesh.setBuffer(VertexBuffer.Type.Position, 3, new float[] {
            0f, localBottom, 0f,
            spriteWidth, localBottom, 0f,
            spriteWidth, spriteHeight, 0f,
            0f, spriteHeight, 0f
        });
        mesh.setBuffer(VertexBuffer.Type.TexCoord, 2, new float[] {
            0f, texCoordBottom,
            1f, texCoordBottom,
            1f, 1f,
            0f, 1f
        });
        mesh.updateBound();
    }
}
