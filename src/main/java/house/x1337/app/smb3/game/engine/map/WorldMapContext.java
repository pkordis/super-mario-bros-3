package house.x1337.app.smb3.game.engine.map;

import com.jme3.scene.Node;
import com.jme3.scene.Spatial.CullHint;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.map.run.WorldMapBrotherSprites;
import house.x1337.app.smb3.game.map.run.WorldMapClearEffectSprite;
import house.x1337.app.smb3.game.map.run.WorldMapLockBust;
import house.x1337.app.smb3.game.map.run.WorldMapLockBustSprite;
import house.x1337.app.smb3.game.map.run.WorldMapRun;
import house.x1337.app.smb3.game.map.run.WorldMapScene;
import house.x1337.app.smb3.game.map.run.WorldMapScreen;
import house.x1337.app.smb3.game.map.run.WorldMapSkidSound;
import house.x1337.app.smb3.game.object.Animator;
import house.x1337.app.smb3.game.object.map.WorldMapObjectAnimator;
import house.x1337.app.smb3.game.object.map.WorldMapObjectLoader;
import house.x1337.app.smb3.game.player.PlayerData;
import house.x1337.app.smb3.jme3.core.CameraState;
import house.x1337.app.smb3.jme3.core.ViewMargins;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.WorldMapDimensions;
import lombok.RequiredArgsConstructor;

import java.util.List;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;

/**
 * The world map of a map run, shown by the engine in place of a level: its layers and objects, the intro card, the
 * brothers, the clear effect, a lock opening with its grey flash, and the map's music, which waits while the run holds
 * it back after a clear.
 */
@RequiredArgsConstructor
public final class WorldMapContext {
    private static final ViewMargins MARGINS = new ViewMargins(
        (float) WorldMapScreen.WINDOW_LEFT / TILE_SPRITE_SIZE,
        (float) WorldMapScreen.WINDOW_RIGHT_MARGIN / TILE_SPRITE_SIZE,
        (float) WorldMapScreen.WINDOW_TOP / TILE_SPRITE_SIZE
    );

    private final List<WorldMapObjectAnimator> objectAnimators = getBean(Animator.Registry.class)
        .getWorldMapObjectAnimators();
    private final GameEngine gameEngine;
    private final WorldMapRun run;
    private final WorldMapSkidSound skidSound = new WorldMapSkidSound();

    private WorldMapBrotherSprites brotherSprites;
    private WorldMapClearEffectSprite clearEffectSprite;
    private WorldMapLockBustSprite lockBustSprite;
    private WorldMapMonochrome monochrome;
    private WorldMapScreen screen;
    private boolean musicHeld;

    /** Builds the map's layers, objects and screen, frames the camera on the map and shows the map's world. */
    public void build() {
        final PlayerData playerData = gameEngine.getPlayerData();
        final WorldMapDimensions dimensions = run.getWorldMap().getDimensions();
        final WorldMapScene scene = new WorldMapScene();
        final Node node = scene.build(gameEngine.getAssetManager(), run, gameEngine.getScreenPixelGrid());
        brotherSprites = scene.getBrotherSprites();
        clearEffectSprite = scene.getClearEffectSprite();
        lockBustSprite = scene.getLockBustSprite();
        monochrome = new WorldMapMonochrome(node);
        gameEngine.getRootNode().attachChild(node);
        getBean(WorldMapObjectLoader.class).load(node, run.getWorldMap());
        gameEngine.getCameraState().setFramedBounds(dimensions.columns(), dimensions.rows(), MARGINS);

        // The intro card and the status bar show the map's world
        playerData.setWorld(run.worldNumberOr(playerData.getWorld()));
        screen = new WorldMapScreen(
            gameEngine.getAssetManager(),
            gameEngine.getScreenPixelGrid(),
            run.getIntro(),
            new WorldMapScreen.CardText(
                playerData.getIdentity().getName(),
                playerData.getWorld(),
                playerData.getLives(),
                run.getMode()
            )
        );
        node.attachChild(screen.getNode());
    }

    public void startMusic() {
        musicHeld = run.holdsTheMusic();
        if (musicHeld) {
            gameEngine.getSoundPlayer().stopMusic();
        } else {
            run.getWorldMap().playBackgroundMusic();
        }
    }

    /**
     * The map's own sequence (the world intro, the sequence after a level, the brothers) waits while a blocking fade
     * halts the map, as the player does. The brothers are not shown during the intro, and music held back after a
     * clear starts once that sequence is over.
     */
    public void tick() {
        objectAnimators.forEach(WorldMapObjectAnimator::update);
        if (brotherSprites == null) {
            return;
        }
        final CameraState cameraState = gameEngine.getCameraState();
        if (!gameEngine.getFadingEngine().isHaltingGameplay()) {
            final Coordinates playerOnScreen = screen.toScreen(
                run.getWalk().getCoordinates(),
                cameraState.getPosition(),
                run.getWorldMap().getDimensions().rows()
            );
            run.tick(playerOnScreen).ifPresent(gameEngine.getSoundPlayer()::play);
            skidSound.update(run.isSkidding(), gameEngine.getSoundPlayer());
        }
        if (musicHeld && !run.holdsTheMusic()) {
            musicHeld = false;
            run.getWorldMap().playBackgroundMusic();
        }
        brotherSprites.update();
        brotherSprites.getNode().setCullHint(run.getIntro().isUnderway() ? CullHint.Always : CullHint.Inherit);
        if (clearEffectSprite != null) {
            clearEffectSprite.update();
        }
        if (lockBustSprite != null) {
            lockBustSprite.update();
        }
        monochrome.show(run.getLockBust().filter(WorldMapLockBust::isGrey).isPresent());
    }

    public void update() {
        if (screen != null) {
            screen.follow(gameEngine.getCameraState().getPosition());
        }
    }
}
