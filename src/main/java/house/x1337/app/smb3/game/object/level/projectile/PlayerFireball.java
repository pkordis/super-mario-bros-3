package house.x1337.app.smb3.game.object.level.projectile;

import com.jme3.scene.Geometry;
import com.jme3.texture.Texture;
import house.x1337.app.smb3.game.collision.StaticEnvironmentCollisionGrid;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.engine.GameEngineAware;
import house.x1337.app.smb3.game.object.level.ActiveLevelObject;
import house.x1337.app.smb3.game.object.level.LevelObject;
import house.x1337.app.smb3.game.object.level.enemy.base.EnemyLevelObject;
import house.x1337.app.smb3.game.object.level.reward.core.RewardLevelObject;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.Dimensions;
import house.x1337.app.smb3.model.game.DimensionsPixels;
import house.x1337.app.smb3.model.game.collision.AxisAlignedBoundingBox;
import house.x1337.app.smb3.model.game.collision.RampProfile;
import house.x1337.app.smb3.util.GameRenderer;
import lombok.Getter;

import java.util.List;
import java.util.Optional;

import static com.jme3.material.RenderState.FaceCullMode.Off;
import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.GameConstants.Z_DEPTH_POOF;
import static house.x1337.app.smb3.GameConstants.Z_DEPTH_PROJECTILE;
import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.SoundEffect.BLOCK;
import static house.x1337.app.smb3.enumeration.SoundEffect.KOOPA_SHELL;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static house.x1337.app.smb3.model.game.Dimensions.fullTile;
import static house.x1337.app.smb3.model.game.Dimensions.halfTileWidth;
import static java.lang.Math.floor;
import static java.lang.Math.floorDiv;
import static java.lang.Math.floorMod;

/**
 * A fireball Fire Mario throws: it flies in whole pixels, falls, bounces along the ground, is absorbed by walls and
 * kills the enemies it touches, then goes up in a poof that keeps its slot until it is over. Everything it tests, the
 * world and the objects, is tested at one point, {@value #TEST_POINT_X_PIXELS} px right of and
 * {@value #TEST_POINT_Y_PIXELS} px below its top-left corner. See kb/fire-suit.md.
 */
@Getter
public final class PlayerFireball implements GameEngineAware, GameRenderer {
    static final int ABSORBING_PASS = 2;
    static final int BOUNCE_GRAVITY_COUNTER = 3;
    static final int BOUNCE_LIFT_PIXELS = 2;
    static final int BOUNCE_Y_VELOCITY = -3;
    static final int DOWNHILL_BOUNCE_Y_VELOCITY = -2;
    static final int FLIGHT_FRAME_MASK = 3;
    static final int FRAME_SHIFT = 2;
    static final int GRAVITY_TICK_MASK = 3;
    static final int KNOCK_X_VELOCITY_FIXED_POINT = 12;
    static final int MAX_FALL_Y_VELOCITY = 4;
    static final int PLATFORM_BOUNCE_DEPTH_PIXELS = 5;
    static final int POOF_END = 16;
    static final int POOF_LOWEST_SCREEN_Y_PIXELS = 208;
    static final int POOF_START = 3;
    static final int POOF_X_OFFSET_PIXELS = -5;
    static final int SCREEN_LEFT_MARGIN_PIXELS = 8;
    static final int SCREEN_LOWEST_Y_PIXELS = 192;
    static final int SCREEN_RIGHT_LIMIT_PIXELS = 244;
    static final int SLOPE_DEPTH_LIMIT_PIXELS = 12;
    static final int SPAWN_X_OFFSET_PIXELS = 4;
    static final int SPEED_PIXELS = 3;
    static final int TEST_POINT_X_PIXELS = 4;
    static final int TEST_POINT_Y_PIXELS = 14;
    static final int THROWN_Y_VELOCITY = 3;
    static final int UPHILL_BOUNCE_Y_VELOCITY = -5;

    private static final int SPRITE_HEIGHT_PIXELS = 16;
    private static final Dimensions FLIGHT_DIMENSIONS = halfTileWidth("PlayerFireball");
    private static final Dimensions POOF_DIMENSIONS = fullTile("PlayerFireballPoof");

    private final GameEngine gameEngine;
    private final int xVelocity;
    private int x;
    private int y;
    private int yVelocity = THROWN_Y_VELOCITY;
    private int counter;
    private int hitPasses;
    private int poofCounter;
    private Geometry spriteGeometry;
    private boolean poofShown;

    /**
     * @param playerX     the thrower's X, in level pixels
     * @param playerY     the thrower's Y, in level pixels
     * @param movingRight whether the thrower faces right
     */
    public PlayerFireball(
        final GameEngine gameEngine,
        final double playerX,
        final double playerY,
        final boolean movingRight
    ) {
        this.gameEngine = gameEngine;
        this.x = (int) floor(playerX) + SPAWN_X_OFFSET_PIXELS;
        this.y = (int) floor(playerY);
        this.xVelocity = movingRight ? SPEED_PIXELS : -SPEED_PIXELS;
    }

    public boolean isPoofing() {
        return poofCounter > 0;
    }

    public boolean isMovingLeft() {
        return xVelocity < 0;
    }

    public int testPointX() {
        return x + TEST_POINT_X_PIXELS;
    }

    public int testPointY() {
        return y + TEST_POINT_Y_PIXELS;
    }

    /** One tick of flight: whole pixels both ways, and one more pixel of fall every fourth tick, up to the cap. */
    public void fly() {
        y += yVelocity;
        x += xVelocity;
        counter++;
        if (yVelocity != MAX_FALL_Y_VELOCITY && (counter & GRAVITY_TICK_MASK) == 0) {
            yVelocity++;
        }
    }

    /**
     * @param screen the view, in level pixels
     * @return whether it has flown out of the screen's sides, below the playfield or above the view
     */
    public boolean isOffScreen(final AxisAlignedBoundingBox screen) {
        final int screenX = x - (int) floor(screen.left());
        final int screenY = y - (int) floor(screen.top());
        return screenX < SCREEN_LEFT_MARGIN_PIXELS || screenX > SCREEN_RIGHT_LIMIT_PIXELS
            || screenY < 0 || screenY >= SCREEN_LOWEST_Y_PIXELS;
    }

    /**
     * Tests the tile under the test point: bounces off what it lands on and counts the ticks it spends inside a solid
     * tile, which absorbs it on the second one in a row, and absorbs it at once in a ceiling ramp. See kb/fire-suit.md,
     * "Bounce or absorb".
     *
     * @return {@code true} if the world absorbed it
     */
    public boolean isAbsorbedByTheWorld(final StaticEnvironmentCollisionGrid collisionGrid) {
        final int testX = testPointX();
        final int testY = testPointY();
        final Coordinates cell = of(floorDiv(testX, TILE_SPRITE_SIZE), floorDiv(testY, TILE_SPRITE_SIZE));
        final int depth = floorMod(testY, TILE_SPRITE_SIZE);
        final LevelObject tile = collisionGrid.isGroundSolidTile(cell)
            ? collisionGrid.getLevelObjectAt(cell)
            : null;
        if (tile != null && tile.findCeilingSlopeProfile().isPresent()) {
            return true;
        }
        final Optional<RampProfile> slope = tile == null ? Optional.empty() : tile.findSlopeProfile();
        if (slope.isPresent()) {
            bounceOffASlope(slope.get(), floorMod(testX, TILE_SPRITE_SIZE), depth);
            return false;
        }
        if (tile == null || tile.isHidden() || tile.isPassableForPlayers()) {
            hitPasses = 0;
            return false;
        }
        if (tile.isOneWayPlatform()) {
            if (depth < PLATFORM_BOUNCE_DEPTH_PIXELS) {
                bounce(BOUNCE_Y_VELOCITY);
            }
            return false;
        }
        hitPasses++;
        if (hitPasses == ABSORBING_PASS) {
            return true;
        }
        y -= BOUNCE_LIFT_PIXELS;
        bounce(BOUNCE_Y_VELOCITY);
        return false;
    }

    private void bounceOffASlope(
        final RampProfile slope,
        final int column,
        final int depth
    ) {
        if (depth < SLOPE_DEPTH_LIMIT_PIXELS && depth < slope.surfaceDepthAt(column)) {
            return;
        }
        bounce(slope.isUphillFor(!isMovingLeft()) ? UPHILL_BOUNCE_Y_VELOCITY : DOWNHILL_BOUNCE_Y_VELOCITY);
    }

    private void bounce(final int velocity) {
        yVelocity = velocity;
        counter = BOUNCE_GRAVITY_COUNTER;
    }

    /**
     * Tests every candidate object at the test point. An enemy reached kills, unless it is immune to fire; a power-up
     * is immune to fire. Each one reached poofs the fireball, and the test goes on through the rest, so one fireball
     * may kill two enemies that overlap.
     *
     * @param candidates the objects near the test point
     * @param screen     the view, in level pixels: only objects wholly inside it are tested
     */
    public void strikeObjects(
        final List<ActiveLevelObject> candidates,
        final AxisAlignedBoundingBox screen
    ) {
        for (final ActiveLevelObject candidate : candidates) {
            if (candidate instanceof final EnemyLevelObject enemy) {
                strikeEnemy(enemy, screen);
            } else if (candidate instanceof final RewardLevelObject reward
                && !reward.isWeaponImmune()
                && isWhollyOnScreen(reward, screen)
                && reaches(reward, EnemyLevelObject.FIREBALL_HIT_BOX)) {
                poofAgainstAFireImmuneObject();
            }
        }
    }

    private void strikeEnemy(
        final EnemyLevelObject enemy,
        final AxisAlignedBoundingBox screen
    ) {
        if (!isWhollyOnScreen(enemy, screen) || !reaches(enemy, enemy.getFireballHitBox())) {
            return;
        }
        if (enemy.isFireImmune() || !enemy.isHittable() || enemy.isWeaponImmune()) {
            if (enemy.isFireImmune()) {
                poofAgainstAFireImmuneObject();
            }
            return;
        }
        poof();
        getSoundPlayer().play(KOOPA_SHELL);
        enemy.onStruckByFireball(isMovingLeft() ? -KNOCK_X_VELOCITY_FIXED_POINT : KNOCK_X_VELOCITY_FIXED_POINT);
    }

    private void poofAgainstAFireImmuneObject() {
        poof();
        getSoundPlayer().play(BLOCK);
    }

    private boolean reaches(
        final ActiveLevelObject object,
        final DimensionsPixels hitBox
    ) {
        final int dx = testPointX() - (int) floor(object.getPosition().x());
        final int dy = testPointY() - (int) floor(object.getPosition().y());
        return dx >= 0 && dx < hitBox.width() && dy >= 0 && dy < hitBox.height();
    }

    private boolean isWhollyOnScreen(
        final ActiveLevelObject object,
        final AxisAlignedBoundingBox screen
    ) {
        final double left = object.getPosition().x();
        final double top = object.getPosition().y();
        return left >= screen.left() && left + TILE_SPRITE_SIZE <= screen.right()
            && top >= screen.top() && top + TILE_SPRITE_SIZE <= screen.bottom();
    }

    /** Turns it into a poof where it is. A poof already running is not started over. */
    public void poof() {
        if (!isPoofing()) {
            poofCounter = POOF_START;
        }
    }

    /**
     * One tick of the poof.
     *
     * @return {@code true} once the poof is over, or has sunk below the playfield
     */
    public boolean advancePoof(final AxisAlignedBoundingBox screen) {
        poofCounter++;
        final int screenY = y - (int) floor(screen.top());
        return poofCounter >= POOF_END || screenY >= POOF_LOWEST_SCREEN_Y_PIXELS || screenY < 0;
    }

    public int poofFrame() {
        return poofCounter >> FRAME_SHIFT;
    }

    /** @return which of the four flight poses is drawn: the two patterns, then both turned half a circle */
    public int flightFrame(final int animationTicks) {
        return (animationTicks >> FRAME_SHIFT) & FLIGHT_FRAME_MASK;
    }

    public void spawnIntoScene(final int animationTicks) {
        final PlayerFireballAnimator animator = getBean(PlayerFireballAnimator.class);
        spriteGeometry = fromTexture(
            getAssetManager(),
            animator.flightTexture(getAssetManager(), 0),
            FLIGHT_DIMENSIONS
        );
        spriteGeometry.getMaterial().getAdditionalRenderState().setFaceCullMode(Off);
        getGameEngine().getRootNode().attachChild(spriteGeometry);
        draw(animationTicks);
    }

    /** Draws it at its whole-pixel position, one pixel low as every sprite: in flight, or as its poof. */
    public void draw(final int animationTicks) {
        if (spriteGeometry == null) {
            return;
        }
        final PlayerFireballAnimator animator = getBean(PlayerFireballAnimator.class);
        if (isPoofing()) {
            if (!poofShown) {
                poofShown = true;
                spriteGeometry.setMesh(POOF_DIMENSIONS.toQuad());
            }
            final Texture texture = animator.poofTexture(getAssetManager(), poofFrame());
            spriteGeometry.getMaterial().setTexture("ColorMap", texture);
            place(x + POOF_X_OFFSET_PIXELS, false, false, POOF_DIMENSIONS, Z_DEPTH_POOF);
            return;
        }
        final int frame = flightFrame(animationTicks);
        final boolean turned = frame >= 2;
        spriteGeometry.getMaterial().setTexture("ColorMap", animator.flightTexture(getAssetManager(), frame & 1));
        place(x, turned ^ isMovingLeft(), turned, FLIGHT_DIMENSIONS, Z_DEPTH_PROJECTILE);
    }

    private void place(
        final int left,
        final boolean flippedHorizontally,
        final boolean flippedVertically,
        final Dimensions dimensions,
        final float depth
    ) {
        final int rows = getLevelScene().getDimensions().rows();
        final float worldX = (float) left / TILE_SPRITE_SIZE;
        final float spriteBottom = (float) (y + SPRITE_HEIGHT_PIXELS) / TILE_SPRITE_SIZE;
        final float worldY = rows - spriteBottom - 1f / TILE_SPRITE_SIZE;
        spriteGeometry.setLocalScale(flippedHorizontally ? -1f : 1f, flippedVertically ? -1f : 1f, 1f);
        getScreenPixelGrid().place(
            spriteGeometry,
            flippedHorizontally ? worldX + dimensions.width() : worldX,
            flippedVertically ? worldY + dimensions.height() : worldY,
            depth
        );
    }

    public void detach() {
        if (spriteGeometry != null) {
            getGameEngine().getRootNode().detachChild(spriteGeometry);
            spriteGeometry = null;
        }
    }
}
