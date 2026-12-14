package house.x1337.app.smb3.game.object.level.projectile;

import com.jme3.scene.Geometry;
import house.x1337.app.smb3.game.object.level.ActiveLevelObject;
import house.x1337.app.smb3.game.object.level.effect.PoofMotionManager;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.DimensionsPixels;
import house.x1337.app.smb3.model.game.WorldOffset;
import house.x1337.app.smb3.model.game.collision.AxisAlignedBoundingBox;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.GameConstants.Z_DEPTH_POOF;
import static house.x1337.app.smb3.GameConstants.Z_DEPTH_PROJECTILE;
import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.SoundEffect.KOOPA_SHELL;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static java.lang.Math.floor;

/**
 * A projectile an enemy sends at the players, drawn in a 16 px tall cell: a piranha's fireball, a brother's boomerang,
 * a Para-Goomba's mini-goomba. It is never in the broad phase: its manager runs the player test, most often through
 * {@link ProjectileSlots}. A thrower may hold it for a while first ({@link #isHeld()}). See kb/throwing-brothers.md,
 * "Projectile slots".
 *
 * <p>The player test: with {@code i = 0} for a small or ducking player and {@code 1} otherwise,
 * {@code 0 <= Y + 8 - player Y - {18, 10}[i] < {16, 22}[i]} and {@code 0 <= X + 6 - player X < 16}.
 */
public interface ThrownProjectile extends ActiveLevelObject {
    int HIT_WIDTH_PIXELS = 16;
    int HIT_X_OFFSET_PIXELS = 6;
    int HIT_Y_OFFSET_PIXELS = 8;
    int LARGE_PLAYER_HIT_HEIGHT_PIXELS = 22;
    int LARGE_PLAYER_Y_OFFSET_PIXELS = 10;
    int OFF_SCREEN_RIGHT_PIXELS = 248;
    int SAME_SCREEN_HEIGHT_PIXELS = 256;
    int SMALL_PLAYER_HIT_HEIGHT_PIXELS = 16;
    int SMALL_PLAYER_Y_OFFSET_PIXELS = 18;
    int SPRITE_HEIGHT_PIXELS = 16;

    void setExpired(boolean expired);
    DimensionsPixels getSpritePixels();
    Geometry buildSprite();
    void refreshFrame();
    boolean isFlippedHorizontally();
    boolean isFlippedVertically();

    /**
     * One tick of the projectile's own motion, in hand or in flight.
     *
     * @param frameCounter its slots' tick counter, whose parity some motions follow
     */
    void advance(int frameCounter);

    default boolean isHeld() {
        return false;
    }

    default boolean isCaughtBack() {
        return false;
    }

    /** Whether touching this player turns the projectile into a puff instead of hurting the player. */
    default boolean isPuffedBy(final LevelScenePlayer player) {
        return player.isStarInvincible();
    }

    /** Turns it into a puff with the kick sound, for no score; its manager then removes it. */
    default void puff() {
        getSoundPlayer().play(KOOPA_SHELL);
        final int rows = getGameEngine().getLevelScene().getDimensions().rows();
        getBean(PoofMotionManager.class).spawnStruckProjectilePuff(
            getGameEngine(),
            WorldOffset.of(
                (float) (getPosition().x() / TILE_SPRITE_SIZE),
                rows - (float) ((getPosition().y() + TILE_SPRITE_SIZE) / TILE_SPRITE_SIZE),
                Z_DEPTH_POOF
            )
        );
        setExpired(true);
    }

    default float spriteDepth() {
        return Z_DEPTH_PROJECTILE;
    }

    default void spawnIntoScene() {
        setSpriteGeometry(buildSprite());
        getGameEngine().getRootNode().attachChild(getSpriteGeometry());
        positionSprite();
    }

    /**
     * Draws the sprite at the whole-pixel position, one pixel low as every sprite is. A flip is a negative scale about
     * the quad's bottom-left corner, so the translation moves by the quad's size.
     */
    default void positionSprite() {
        final Geometry spriteGeometry = getSpriteGeometry();
        if (spriteGeometry == null) {
            return;
        }
        refreshFrame();
        final int rows = getGameEngine().getLevelScene().getDimensions().rows();
        final boolean flippedHorizontally = isFlippedHorizontally();
        final boolean flippedVertically = isFlippedVertically();
        final float worldX = (float) pixelX() / TILE_SPRITE_SIZE;
        final float spriteBottom = (float) (pixelY() + SPRITE_HEIGHT_PIXELS) / TILE_SPRITE_SIZE;
        final float worldY = rows - spriteBottom - 1f / TILE_SPRITE_SIZE;
        spriteGeometry.setLocalScale(flippedHorizontally ? -1f : 1f, flippedVertically ? -1f : 1f, 1f);
        getScreenPixelGrid().place(
            spriteGeometry,
            flippedHorizontally ? worldX + getSpriteDimensions().width() : worldX,
            flippedVertically ? worldY + getSpriteDimensions().height() : worldY,
            spriteDepth()
        );
    }

    default boolean overlaps(final LevelScenePlayer player) {
        final boolean compact = player.isCompact();
        final int yOffset = compact ? SMALL_PLAYER_Y_OFFSET_PIXELS : LARGE_PLAYER_Y_OFFSET_PIXELS;
        final int height = compact ? SMALL_PLAYER_HIT_HEIGHT_PIXELS : LARGE_PLAYER_HIT_HEIGHT_PIXELS;
        final int dy = pixelY() + HIT_Y_OFFSET_PIXELS - (int) floor(player.getPosition().getY()) - yOffset;
        final int dx = pixelX() + HIT_X_OFFSET_PIXELS - (int) floor(player.getPosition().getX());
        return dy >= 0 && dy < height && dx >= 0 && dx < HIT_WIDTH_PIXELS;
    }

    default boolean isOffScreen(final AxisAlignedBoundingBox screen) {
        final int dx = pixelX() - (int) floor(screen.left());
        final int dy = pixelY() + SPRITE_HEIGHT_PIXELS - (int) floor(screen.top());
        return dx < 0 || dx >= OFF_SCREEN_RIGHT_PIXELS || dy < 0 || dy >= SAME_SCREEN_HEIGHT_PIXELS;
    }

    @Override
    default AxisAlignedBoundingBox getBounds() {
        return AxisAlignedBoundingBox.ofSize(getPosition(), getSpritePixels());
    }

    @Override
    default Coordinates getOffset() {
        return of(getPosition().column(), getPosition().row());
    }

    @Override
    default void onCollisionWith(final LevelScenePlayer player) {
        // Never in the broad phase: its manager runs the player test.
    }

    default int pixelX() {
        return (int) floor(getPosition().x());
    }

    default int pixelY() {
        return (int) floor(getPosition().y());
    }
}
