package house.x1337.app.smb3.game.level.hammerbro;

import house.x1337.app.smb3.enumeration.ItemType;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.DimensionsPixels;
import house.x1337.app.smb3.model.game.collision.AxisAlignedBoundingBox;
import house.x1337.app.smb3.model.game.motion.FixedPointVelocity;
import house.x1337.app.smb3.model.game.motion.PixelPosition;
import lombok.Getter;

import java.util.Optional;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.enumeration.SoundEffect.N_SPADE_CLEAR;
import static house.x1337.app.smb3.enumeration.SoundEffect.POWER_UP_BLOCK;
import static house.x1337.app.smb3.enumeration.SoundEffect.TANOOKI;
import static java.lang.Math.floor;
import static java.lang.Math.floorDiv;

/**
 * A Hammer Bro battle's treasure box: it appears with a puff at its marker, falls and bounces until a player touches
 * it, then opens into its item, which rises, flashes for a while and goes into the inventory. See
 * kb/hammer-bro-battle.md, "The treasure box".
 *
 * <p>Velocities are in 16ths of a pixel per tick. The touch box is {@value #TOUCH_WIDTH} x {@value #TOUCH_HEIGHT} at
 * ({@value #TOUCH_LEFT}, {@value #TOUCH_TOP}) from the box's top-left.
 */
@Getter
public final class TreasureBox {
    public static final int APPEAR_TICKS = 31;
    public static final int BOUNCE_DIVISOR = 4;
    public static final int CLEAR_SOUND_DELAY = 48;
    public static final int FALL_GRAVITY = 3;
    public static final int FLASH_MASK = 12;
    public static final int FLOOR_DEPTH_LIMIT_PIXELS = 4;
    public static final int MAX_FALL_SPEED = 64;
    public static final int OPEN_Y_VELOCITY = -48;
    public static final int PUFF_TICKS_LEFT = 24;
    public static final int SHOW_TICKS = 112;
    public static final int SMALLEST_BOUNCE = 3;
    public static final int SPAWN_LEFT_OFFSET = 48;
    public static final int SPAWN_RIGHT_OFFSET = 192;
    public static final int TOUCH_HEIGHT = 8;
    public static final int TOUCH_LEFT = 1;
    public static final int TOUCH_TOP = 2;
    public static final int TOUCH_WIDTH = 13;
    private static final DimensionsPixels TOUCH_SIZE = new DimensionsPixels(TOUCH_WIDTH, TOUCH_HEIGHT);

    private final ItemType reward;
    private final Coordinates markerCell;
    private PixelPosition position;
    private Phase phase = Phase.APPEARING;
    private LevelScenePlayer collector;
    private boolean clearSoundPlayed;
    private int clearSoundTimer;
    private int yVelocity;
    private int timer = APPEAR_TICKS;

    public TreasureBox(
        final Coordinates cell,
        final ItemType reward
    ) {
        this.markerCell = cell;
        this.position = PixelPosition.ofTile(cell);
        this.reward = reward;
    }

    /**
     * Moves the spawn position away from the player when both are on the same side of the viewport.
     *
     * @param viewportLeft   left edge of viewport in pixels
     * @param viewportWidth  width of viewport in pixels
     * @param playerX        player X position in pixels
     */
    public void mirrorIfNeeded(final double viewportLeft, final double viewportWidth, final double playerX) {
        final double markerX = position.x();

        // Determine which half of viewport player and marker are in
        final double viewportCenter = viewportLeft + viewportWidth / 2;
        final boolean playerOnRight = playerX >= viewportCenter;
        final boolean markerOnRight = markerX >= viewportCenter;

        if (playerOnRight == markerOnRight) {
            // Place at fixed offset on opposite side: left at 48px, right at 192px from viewport left
            final double mirroredX = playerOnRight
                ? viewportLeft + SPAWN_LEFT_OFFSET
                : viewportLeft + SPAWN_RIGHT_OFFSET;

            position = position.withX(mirroredX);
        }
    }

    public void tick(final TreasureBoxSurroundings surroundings) {
        switch (phase) {
            case APPEARING -> appear(surroundings);
            case WAITING -> waitForAPlayer(surroundings);
            case RISING -> rise(surroundings);
            case SHOWING -> show(surroundings);
            case GRANTED -> {}
        }
    }

    public boolean isGranted() {
        return phase == Phase.GRANTED;
    }

    public boolean isShowingTheItem() {
        return phase == Phase.RISING || phase == Phase.SHOWING;
    }

    /** Whether anything of it is drawn this tick: not while it appears, nor in the flash's dark ticks. */
    public boolean isVisible() {
        return switch (phase) {
            case APPEARING, GRANTED -> false;
            case RISING, WAITING -> true;
            case SHOWING -> (timer & FLASH_MASK) != 0;
        };
    }

    public Optional<ItemType> findReward() {
        return Optional.ofNullable(reward);
    }

    public Optional<LevelScenePlayer> findCollector() {
        return Optional.ofNullable(collector);
    }

    private void appear(final TreasureBoxSurroundings surroundings) {
        timer--;
        if (timer == PUFF_TICKS_LEFT) {
            surroundings.puffAt(position);
            surroundings.play(TANOOKI);
        }
        if (timer > 0) {
            return;
        }
        phase = Phase.WAITING;
        waitForAPlayer(surroundings);
    }

    private void waitForAPlayer(final TreasureBoxSurroundings surroundings) {
        fall(surroundings);
        final AxisAlignedBoundingBox touchBox = AxisAlignedBoundingBox.ofSize(
            position.plus(TOUCH_LEFT, TOUCH_TOP),
            TOUCH_SIZE
        );
        surroundings.findPlayerTouching(touchBox).ifPresent(player -> open(player, surroundings));
    }

    /** Falls under gravity, and lands on a floor it is no more than a few pixels into, bouncing off a hard landing. */
    private void fall(final TreasureBoxSurroundings surroundings) {
        position = position.steppedY(new FixedPointVelocity(0, yVelocity));
        final boolean landed = isOnAFloor(surroundings);
        yVelocity = Math.min(yVelocity + FALL_GRAVITY, MAX_FALL_SPEED);
        if (!landed) {
            return;
        }
        final int bounce = yVelocity / BOUNCE_DIVISOR;
        position = position.withY(floorDiv((int) floor(position.y()), TILE_SPRITE_SIZE) * TILE_SPRITE_SIZE);
        yVelocity = bounce >= SMALLEST_BOUNCE ? -bounce : 0;
    }

    private boolean isOnAFloor(final TreasureBoxSurroundings surroundings) {
        final int top = (int) floor(position.y());
        final int row = floorDiv(top, TILE_SPRITE_SIZE);
        if (top - row * TILE_SPRITE_SIZE >= FLOOR_DEPTH_LIMIT_PIXELS) {
            return false;
        }
        final int centerColumn = floorDiv((int) floor(position.x()) + TILE_SPRITE_SIZE / 2, TILE_SPRITE_SIZE);
        return surroundings.isGroundAt(Coordinates.of(centerColumn, row + 1));
    }

    private void open(
        final LevelScenePlayer player,
        final TreasureBoxSurroundings surroundings
    ) {
        collector = player;
        phase = Phase.RISING;
        yVelocity = OPEN_Y_VELOCITY;
        clearSoundTimer = CLEAR_SOUND_DELAY;
        surroundings.play(POWER_UP_BLOCK);
        surroundings.stopTheClock();
        surroundings.puffAt(position);
    }

    private void rise(final TreasureBoxSurroundings surroundings) {
        maybePlayClearSound(surroundings);
        position = position.steppedY(new FixedPointVelocity(0, yVelocity));
        yVelocity++;
        if (yVelocity >= 0) {
            phase = Phase.SHOWING;
            timer = SHOW_TICKS;
        }
    }

    private void show(final TreasureBoxSurroundings surroundings) {
        maybePlayClearSound(surroundings);
        timer--;
        if (timer == 1) {
            findReward().ifPresent(surroundings::grant);
            phase = Phase.GRANTED;
        }
    }

    private void maybePlayClearSound(final TreasureBoxSurroundings surroundings) {
        if (clearSoundPlayed) {
            return;
        }
        if (clearSoundTimer > 0) {
            clearSoundTimer--;
            return;
        }
        surroundings.play(N_SPADE_CLEAR);
        clearSoundPlayed = true;
    }

    public enum Phase {
        APPEARING,
        GRANTED,
        RISING,
        SHOWING,
        WAITING
    }
}
