package house.x1337.app.smb3.game.object.level.enemy.goomba.paragoomba.base;

import com.jme3.scene.Geometry;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.object.level.enemy.base.SlotPredecessor;
import house.x1337.app.smb3.game.object.level.enemy.goomba.base.GoombaFamilyEnemy;
import house.x1337.app.smb3.game.object.level.enemy.goomba.paragoomba.animator.ParaGoombaAnimator;
import house.x1337.app.smb3.model.game.WorldOffset;
import lombok.Data;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;

@Data
public abstract class ParaGoombaFamilyEnemy implements GoombaFamilyEnemy, SlotPredecessor {
    private final ParaGoombaAnimator animator = getBean(ParaGoombaAnimator.class);

    private Geometry leftWingGeometry;
    private Geometry rightWingGeometry;
    private boolean wingUp;
    private int wingClock;


    public abstract int getHopCounter();
    public abstract void flutterDown();
    public abstract void flyAbovePlayer();

    @Override
    public void spawnIntoScene() {
        final GameEngine gameEngine = getGameEngine();
        leftWingGeometry = animator.buildWingSprite(this, true);
        rightWingGeometry = animator.buildWingSprite(this, false);
        gameEngine.getRootNode().attachChild(leftWingGeometry);
        gameEngine.getRootNode().attachChild(rightWingGeometry);
    }

    protected void holdWings(final boolean up) {
        wingClock = up ? WING_FLAP_PHASE_BIT : 0;
        applyWingPhase();
    }

    public void flapWings(final int step) {
        wingClock = (wingClock + step) & OBJECT_CLOCK_WRAP;
        applyWingPhase();
    }

    /**
     * The wing clock: {@code +1} a frame, plus {@code +2} more while rising with
     * {@code hopCounter == 0} - i.e. on the way up out of the big hop, where the wings beat faster. Read
     * after the float decrement.
     */
    public void advanceWingClock() {
        final int risingBonus = getHopCounter() == 0 && getVelocity().rising() ? RISING_WING_FLAP_BONUS : 0;
        wingClock = (wingClock + risingBonus + 1) & OBJECT_CLOCK_WRAP;
        applyWingPhase();
    }

    public void applyWingPhase() {
        final boolean raised = (wingClock & WING_FLAP_PHASE_BIT) != 0;
        if (raised == wingUp) {
            return;
        }
        wingUp = raised;
        animator.applyCurrentWingFrames(this);
    }

    /**
     * Places the two wing quads relative to the body: 10 px up, and 2 px out past each of the body's two
     * 8x16 halves. World Y grows upward where sprite pixels grow downward, hence the addition.
     */
    public void positionWings(final WorldOffset bodyWorldOffset) {
        final float wingWorldY = bodyWorldOffset.y() + (float) WING_LIFT_PIXELS / TILE_SPRITE_SIZE;
        final float leftWingWorldX = bodyWorldOffset.x() - (float) WING_OUTWARD_OFFSET_PIXELS / TILE_SPRITE_SIZE;
        final float rightWingWorldX = bodyWorldOffset.x()
            + (float) (BODY_RIGHT_SPRITE_OFFSET_PIXELS + WING_OUTWARD_OFFSET_PIXELS) / TILE_SPRITE_SIZE;
        placePart(leftWingGeometry, leftWingWorldX, wingWorldY, depthBehindBody());
        placePart(rightWingGeometry, rightWingWorldX, wingWorldY, depthBehindBody());
    }

    public void detachWings() {
        leftWingGeometry = detachPart(leftWingGeometry);
        rightWingGeometry = detachPart(rightWingGeometry);
    }

    public void resetWingClock() {
        wingClock = 0;
    }
}
