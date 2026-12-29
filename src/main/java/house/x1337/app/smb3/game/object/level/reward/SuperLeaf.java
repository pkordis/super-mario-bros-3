package house.x1337.app.smb3.game.object.level.reward;

import com.jme3.scene.Geometry;
import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.enumeration.Reward;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.object.level.LevelObjectType;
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
import lombok.*;

import static com.jme3.material.RenderState.FaceCullMode.Off;
import static house.x1337.app.smb3.GameConstants.PIXELS_TO_GAME_UNITS;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.GameConstants.Z_DEPTH_ITEM_REWARD;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled.SUPER_LEAF;
import static house.x1337.app.smb3.enumeration.Reward.SCORE_1000;
import static house.x1337.app.smb3.model.game.motion.FixedPointVelocity.STILL;

@Data
@Prototype
@RequiredArgsConstructor
public final class SuperLeaf implements RewardLevelObject {
    private static final String PICTURE = "classpath:/sprites/reward/leaf/{variant}/leaf_normal.png";
    private static final int DROP_INITIAL_Y_VELOCITY_FIXED_POINT = 4;
    private static final int DROP_SPAWN_Y_OFFSET_PIXELS = 12;
    private static final int DROP_TICKS = 7;
    private static final int INITIAL_Y_VELOCITY_FIXED_POINT = -32;
    private static final int SPAWN_Y_OFFSET_PIXELS = -14;
    private static final int X_VELOCITY_STEP_FIXED_POINT = 2;
    private static final int X_VELOCITY_LIMIT_FIXED_POINT = 32;
    private static final int[] FLUTTER_Y_VELOCITY_BASE_FIXED_POINT = {10, -10, 8};
    private static final int FLUTTER_Y_VELOCITY_BIAS_FIXED_POINT = 6;

    private final LevelObjectType type = SUPER_LEAF;

    /** Points awarded (and captioned) when the leaf is collected: 1000. */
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
    private boolean facingRight;
    private boolean rising = true;
    private int dropTicksRemaining;
    private int oscillationDirectionCounter;
    private PixelPosition position;
    private FixedPointVelocity velocity = STILL;

    @Override
    public ImageResource getImageResource() {
        return inColorVariant(PICTURE);
    }

    @PostConstruct
    void init() {
        position = PixelPosition
            .ofTile(offset)
            .plusY(SPAWN_Y_OFFSET_PIXELS);
        velocity = new FixedPointVelocity(0, INITIAL_Y_VELOCITY_FIXED_POINT);

        final ImageResource imageResource = getImageResource();
        spriteDimensions = new Dimensions(
            "SuperLeaf",
            imageResource.getDimensions().width() * PIXELS_TO_GAME_UNITS,
            imageResource.getDimensions().height() * PIXELS_TO_GAME_UNITS
        );
        spriteGeometry = fromTexture(gameEngine.getAssetManager(), imageResource.asTexture(), spriteDimensions);
        spriteGeometry.getMaterial().getAdditionalRenderState().setFaceCullMode(Off);
        gameEngine.getRootNode().attachChild(spriteGeometry);
        positionSprite();
    }

    public void motionUpdate() {
        if (expired) {
            return;
        }

        collectProtection.tick();

        if (dropTicksRemaining > 0) {
            dropTicksRemaining--;
            position = position.steppedY(velocity);
            velocity = velocity.plusY(1);
            updateFacingAndPosition();
            return;
        }

        if (rising) {
            position = position.steppedY(velocity);
            velocity = velocity.plusY(1);
            if (velocity.y() != 0) {
                updateFacingAndPosition();
                return;
            }
            // Rise complete: clear the rise state and fall through into the flutter phase on this
            // same frame.
            rising = false;
        }

        final int direction = oscillationDirectionCounter & 1;
        velocity = velocity.plusX((direction == 0) ? X_VELOCITY_STEP_FIXED_POINT : -X_VELOCITY_STEP_FIXED_POINT);
        if (velocity.x() == ((direction == 0) ? X_VELOCITY_LIMIT_FIXED_POINT : -X_VELOCITY_LIMIT_FIXED_POINT)) {
            oscillationDirectionCounter++;
        }

        int bobIndex = direction;
        if (velocity.movingLeft()) {
            bobIndex++;
        }
        velocity = velocity.withY(
            FLUTTER_Y_VELOCITY_BASE_FIXED_POINT[bobIndex] + FLUTTER_Y_VELOCITY_BIAS_FIXED_POINT
        );

        position = position.stepped(velocity);

        updateFacingAndPosition();
    }

    /**
     * Starts the leaf out of the bottom of its block instead of the top: it falls from the lower half of the block,
     * speeding up, and then flutters as usual.
     */
    public void dropOutOfTheBlockBelow() {
        rising = false;
        position = PixelPosition
            .ofTile(offset)
            .plusY(DROP_SPAWN_Y_OFFSET_PIXELS);
        velocity = new FixedPointVelocity(0, DROP_INITIAL_Y_VELOCITY_FIXED_POINT);
        dropTicksRemaining = DROP_TICKS;
        positionSprite();
    }

    /**
     * Collects the leaf: awards {@link #rewardType} to the collecting player, marks the leaf
     * collected, and — for a small player — starts the small→Super grow transition via
     * {@link LevelScenePlayer#onRewardConsumption}. The leaf itself vanishes on contact
     * ({@link #detachesOnCollect()}), the same tick it is collected and before any grow freeze
     * begins, exactly like the mushroom. (Collecting the leaf should also grant the Raccoon suit;
     * that is still deferred.)
     *
     * @param levelScenePlayer the player that collected the leaf
     */
    @Override
    public void onCollisionWith(final LevelScenePlayer levelScenePlayer) {
        if (collected) {
            // Already collected this tick (a second player) — award and caption exactly once.
            return;
        }
        levelScenePlayer
            .getPlayerData()
            .add(rewardType.getData());
        collected = true;
        levelScenePlayer.onRewardConsumption(this);
    }

    @Override
    public boolean isCollidable() {
        return false;
    }

    /**
     * @return {@code true} once the spawn collect-protection window has elapsed. While the leaf is
     *         still emerging it cannot be picked up (a 16-tick collect protection starts when it spawns,
     *         and touching the player has no effect while it runs), so its manager keeps it out of the
     *         collision broadphase until then. Without this, a leaf dispensed while the player is flush
     *         against the block is collected on its first frame, whereas the player should have to move
     *         or jump to reach it.
     */
    @Override
    public boolean isCollectable() {
        return collectProtection.isElapsed();
    }

    /**
     * The leaf disappears on contact, the same tick it is collected — before the
     * grow freeze a small player triggers next tick — leaving only its rising
     * "1000" caption during the transition, mirroring the mushroom.
     */
    @Override
    public boolean detachesOnCollect() {
        return true;
    }

    private void updateFacingAndPosition() {
        if (velocity.movingRight()) {
            facingRight = true;
        } else if (velocity.movingLeft()) {
            facingRight = false;
        }
        positionSprite();
    }

    private void positionSprite() {
        final int rows = getLevelScene().getDimensions().rows();
        final float worldX = (float) (position.x() / TILE_SPRITE_SIZE);
        final float worldY = (rows - 1) - (float) (position.y() / TILE_SPRITE_SIZE);
        final float width = spriteDimensions.width();

        if (facingRight) {
            // Mirror the left-pointing art to point right — same negative-X-scale
            // flip (plus a width shift to keep it in place) used by player sprites.
            spriteGeometry.setLocalScale(-1f, 1f, 1f);
            getScreenPixelGrid().place(spriteGeometry, worldX + width, worldY, Z_DEPTH_ITEM_REWARD);
        } else {
            spriteGeometry.setLocalScale(1f, 1f, 1f);
            getScreenPixelGrid().place(spriteGeometry, worldX, worldY, Z_DEPTH_ITEM_REWARD);
        }
    }
}
