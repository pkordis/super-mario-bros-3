package house.x1337.app.smb3.game.engine;

import com.jme3.input.KeyInput;
import com.jme3.input.controls.ActionListener;
import com.jme3.input.controls.KeyTrigger;
import com.jme3.scene.Node;
import com.jme3.system.AppSettings;
import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.enumeration.GameContext;
import house.x1337.app.smb3.enumeration.GameEngineMode;
import house.x1337.app.smb3.enumeration.LevelType;
import house.x1337.app.smb3.enumeration.PlayerMode;
import house.x1337.app.smb3.game.camera.ScreenPixelGrid;
import house.x1337.app.smb3.game.collision.ActiveObjectGrid;
import house.x1337.app.smb3.game.collision.StaticEnvironmentCollisionGrid;
import house.x1337.app.smb3.game.engine.bonus.SpadeGameContext;
import house.x1337.app.smb3.game.engine.fade.FadeOverlayState;
import house.x1337.app.smb3.game.engine.fade.FadingEngine;
import house.x1337.app.smb3.game.engine.level.DefaultLevelScene;
import house.x1337.app.smb3.game.engine.level.LevelSceneContext;
import house.x1337.app.smb3.game.engine.map.WorldMapContext;
import house.x1337.app.smb3.game.hud.HeadsUpDisplay;
import house.x1337.app.smb3.game.hud.InventoryAward;
import house.x1337.app.smb3.game.hud.InventoryItemFlightOverlayState;
import house.x1337.app.smb3.game.hud.InventoryPanel;
import house.x1337.app.smb3.game.hud.factory.HeadsUpDisplayFactory;
import house.x1337.app.smb3.game.level.completion.LevelCompletion;
import house.x1337.app.smb3.game.level.completion.LevelCompletionMessageOverlayState;
import house.x1337.app.smb3.game.level.hammerbro.HammerBroLevelScene;
import house.x1337.app.smb3.game.level.toadhouse.ToadHouseLevelScene;
import house.x1337.app.smb3.game.map.Level;
import house.x1337.app.smb3.game.map.ToadHouseTreasure;
import house.x1337.app.smb3.game.map.run.WorldMapRun;
import house.x1337.app.smb3.game.object.level.ActiveLevelObject;
import house.x1337.app.smb3.game.object.level.MotionManager;
import house.x1337.app.smb3.game.object.level.placement.ObjectSpawner;
import house.x1337.app.smb3.game.player.Player;
import house.x1337.app.smb3.game.player.PlayerData;
import house.x1337.app.smb3.game.player.factory.PlayerFactory;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.game.player.level.death.PlayerDeathSequence;
import house.x1337.app.smb3.game.player.level.death.TimeUp;
import house.x1337.app.smb3.game.player.level.death.TimeUpOverlayState;
import house.x1337.app.smb3.game.player.map.WorldMapPlayer;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.game.sound.LevelMusic;
import house.x1337.app.smb3.game.sound.OpenAlSoftConfiguration;
import house.x1337.app.smb3.game.sound.PowerMeterSound;
import house.x1337.app.smb3.game.sound.SoundPlayer;
import house.x1337.app.smb3.game.sprite.MissingColorVariantSpritesException;
import house.x1337.app.smb3.game.sprite.MissingColorVariantSpritesReport;
import house.x1337.app.smb3.game.time.PowerSwitchTimeWindow;
import house.x1337.app.smb3.input.PlayerInputHandler;
import house.x1337.app.smb3.jme3.core.CameraState;
import house.x1337.app.smb3.jme3.core.DepthOrderedGeometryComparator;
import house.x1337.app.smb3.model.event.GameEngineStoppedEvent;
import house.x1337.app.smb3.model.event.GameplayHaltedEvent;
import house.x1337.app.smb3.model.event.GameplayResumedEvent;
import house.x1337.app.smb3.model.event.PlayerPowerLostEvent;
import house.x1337.app.smb3.service.GameSettingsService;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static com.jme3.renderer.queue.RenderQueue.Bucket.Translucent;
import static com.jme3.renderer.queue.RenderQueue.Bucket.Transparent;
import static house.x1337.app.smb3.GameConstants.BLACK;
import static house.x1337.app.smb3.GameConstants.HUD_VIEWPORT_BOTTOM;
import static house.x1337.app.smb3.GameConstants.SIMULATION_DT;
import static house.x1337.app.smb3.GameConstants.VIEWPORT_HEIGHT;
import static house.x1337.app.smb3.GameConstants.VIEWPORT_WIDTH;
import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.GameContext.BONUS_GAME;
import static house.x1337.app.smb3.enumeration.GameContext.LEVEL_SCENE;
import static house.x1337.app.smb3.enumeration.GameContext.WORLD_MAP;
import static house.x1337.app.smb3.enumeration.GameEngineMode.RUN;
import static house.x1337.app.smb3.enumeration.PlayerIdentityType.MARIO;
import static house.x1337.app.smb3.input.PlayerInputHandler.HANDLER_CAPTURE_TOGGLE;
import static lombok.AccessLevel.PRIVATE;

@Data
@Slf4j
@Prototype
@RequiredArgsConstructor
@EqualsAndHashCode(callSuper = true)
public final class GameEngine extends GameEngineCapabilities {
    private final List<? extends MotionManager> motionManagers = getBean(MotionManager.Registry.class).getAll();
    private final FadingEngine fadingEngine = getBean(FadingEngine.class);
    private final LevelFrameCounter levelFrameCounter = getBean(LevelFrameCounter.class);
    private final LevelCompletion levelCompletion = getBean(LevelCompletion.class, this);
    private final TimeUp timeUp = getBean(TimeUp.class, this);
    private final PowerSwitchTimeWindow powerSwitchTimeWindow = getBean(PowerSwitchTimeWindow.class);
    private final GameSettingsService gameSettingsService = getBean(GameSettingsService.class);
    private final ScreenPixelGrid screenPixelGrid = getBean(ScreenPixelGrid.class);
    private final SoundPlayer soundPlayer = getBean(SoundPlayer.class);

    private final CameraState cameraState;
    private final PlayerData playerData;
    private final List<Player> allPlayers = new ArrayList<>();
    private final InventoryPanel inventoryPanel = getBean(InventoryPanel.class);

    private InventoryAward inventoryAward;
    private ActiveObjectGrid<ActiveLevelObject> activeObjectGrid;
    private LevelScene levelScene;
    @Getter
    private LevelSceneContext levelSceneContext = new DefaultLevelScene();
    private ObjectSpawner objectSpawner;
    private StaticEnvironmentCollisionGrid collisionGrid;
    private SpadeGameContext spadeGameContext;
    private ToadHouseTreasure toadHouseTreasure;
    private WorldMapContext worldMapContext;
    private WorldMapRun worldMapRun;
    private boolean showingActiveObjectsInView;
    private int levelTime = Level.DEFAULT_TIME;

    private GameContext gameContext = LEVEL_SCENE;
    private GameEngineMode engineMode = RUN;
    private HeadsUpDisplay headsUpDisplay;
    private FrameCaptureState frameCaptureState;

    @Getter(PRIVATE)
    private Player playerOne;

    /**
     * Accumulates real elapsed time between render frames. When it exceeds
     * {@link house.x1337.app.smb3.GameConstants#SIMULATION_DT}, one simulation
     * tick is consumed. This decouples game-logic rate (60 Hz) from render rate.
     */
    private double simulationAccumulator = 0.0;

    /** Whether gameplay was halted on the last tick, so its changes can be announced. */
    private boolean gameplayHalted;

    /**
     * @return whether gameplay is halted: by a player, or by a blocking screen fade, which leaves nothing else
     *         running while the screen fades in or out. While halted the countdown timer and the whole
     *         active-object pipeline are frozen, and non-halting players freeze themselves in
     *         {@code updateFrame}; only the halting player's own transition (e.g. the grow flicker) advances.
     *         Objects, the camera and the timer all stop while gameplay is halted. The P-Switch window stops only
     *         for a blocking fade: a player's halt leaves it counting.
     */
    public boolean isGameplayHalted() {
        if (fadingEngine.isHaltingGameplay()) {
            return true;
        }
        if (levelSceneContext.isHaltingGameplay()) {
            return true;
        }
        for (final Player player : allPlayers) {
            if (player.isHaltingGameplay()) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void start() {
        final AppSettings settings = new AppSettings(true);
        settings.setResolution(VIEWPORT_WIDTH, VIEWPORT_HEIGHT);
        settings.setFullscreen(false);
        settings.setGammaCorrection(false);
        settings.setVSync(false);
        settings.setFrameRate(-1);
        setSettings(settings);
        setShowSettings(false);

        // Before super.start(), which opens the audio device: OpenAL reads its settings only as it loads.
        getBean(OpenAlSoftConfiguration.class).apply();
        super.start();
    }

    @Override
    public void stop() {
        if (context != null) {
            super.stop();
            final GameEngineStoppedEvent event = new GameEngineStoppedEvent();
            publish(event);
        }
    }

    @Override
    public void requestClose(final boolean esc) {
        stop();
    }

    /**
     * A run that stops on missing color variant sprites tells the author which object type and variant lack them, in
     * a modal error dialog, instead of the engine's generic one.
     */
    @Override
    public void handleError(
        final String errorMessage,
        final Throwable error
    ) {
        final MissingColorVariantSpritesReport report = getBean(MissingColorVariantSpritesReport.class);
        final Optional<MissingColorVariantSpritesException> missing = report.findIn(error);
        if (missing.isEmpty()) {
            super.handleError(errorMessage, error);
            return;
        }
        log.error(errorMessage, error);
        report.show(missing.get());
        stop();
    }

    @Override
    public void simpleInitApp() {
        // Replace jme3's variable-timestep NanoTimer with a fixed-rate timer
        // that ticks at TARGET_FPS. The simulation loop inside simpleUpdate
        // accumulates the elapsed time and steps game logic at SIMULATION_FPS,
        // decoupling render rate from game speed.
        setTimer(new FixedRateTimer());

        setDisplayFps(false);
        setDisplayStatView(false);

        stateManager.attach(cameraState);
        viewPort.setBackgroundColor(BLACK);

        // A death ends when its music and its body are both gone (PlayerDeathStartedEvent, SoundPlayCompleteEvent and,
        // for a throe, PlayerDeathFallEndedEvent -> PlayerDiedEvent). The sequence is a singleton that outlives this
        // engine, and destroy() purges the bus, so each engine subscribes it once here rather than in @PostConstruct.
        getBean(PlayerDeathSequence.class).subscribe();

        // The sound player is a singleton too: it plays through whichever engine attached itself last. The level
        // music and the P-meter sound subscribe here for the same reason as the death sequence above, and so does
        // this engine's level completion.
        soundPlayer.attach(this);
        getBean(LevelMusic.class).subscribe();
        getBean(PowerMeterSound.class).subscribe();
        levelCompletion.subscribe();
        timeUp.subscribe();

        // The fading engine is a singleton too, so a fade left running (or the screen held black) by a previous engine
        // must not carry into this one.
        fadingEngine.reset();

        // Make the Z_DEPTH_* ladder decide what covers what, instead of jME's camera-distance sort -
        // which, for a 2D scene, is really a distance-from-screen-centre sort and reorders two sprites
        // of the same object as it moves. Both buckets, because the foreground layers are moved between
        // them while the player is in the background (LevelScenePlayerRenderer#updateForegroundLayerBuckets).
        viewPort.getQueue().setGeometryComparator(Transparent, new DepthOrderedGeometryComparator());
        viewPort.getQueue().setGeometryComparator(Translucent, new DepthOrderedGeometryComparator());

        // Restrict the game viewport to the upper portion of the window,
        // leaving the bottom strip for the fixed HUD region.
        viewPort.getCamera().setViewPort(0f, 1f, HUD_VIEWPORT_BOTTOM, 1f);

        // Build the level (or the world map of a map run), player, HUD and timer. Extracted so the death-restart can
        // replay exactly this sequence from scratch (a player death re-enters the level fresh: the engine stays up
        // and the level is rebuilt in place).
        if (worldMapRun != null) {
            buildWorldMap();
        } else {
            buildLevel();
        }

        // Post views render in the order they are created, and these are stacked over the finished frame: the
        // foremost sprites, then the level completion's messages and the TIME-UP message, then the fade (which must
        // darken them all), then frame capture (which must record the fade). The foremost overlay is built here, at
        // once; the app states build theirs when they initialise, in the order they are attached.
        getBean(ForemostSpriteOverlay.class).prepare(this);
        stateManager.attach(getBean(LevelCompletionMessageOverlayState.class, levelCompletion));
        stateManager.attach(getBean(TimeUpOverlayState.class, timeUp));
        stateManager.attach(getBean(InventoryItemFlightOverlayState.class, this));
        stateManager.attach(getBean(FadeOverlayState.class, fadingEngine));

        // Frame-capture state — toggled by pressing 9.
        // Uses a post viewport so the readback fires after all main viewports
        // (game scene + HUD) have fully rendered including their Translucent
        // bucket, which is where the player sprite lives.
        frameCaptureState = new FrameCaptureState();
        stateManager.attach(frameCaptureState);
        registerCaptureTrigger();
    }

    /**
     * Builds (or rebuilds) the level from its start, as {@link #buildLevel(LevelRunStart)} with
     * {@link LevelRunStart#FRESH}.
     */
    public void buildLevel() {
        buildLevel(LevelRunStart.FRESH);
    }

    /**
     * Builds (or rebuilds) everything that belongs to one run of the level: the baked tile layers and
     * their camera target, the collision/active-object grids and placed enemies, the player at its
     * spawn in the start's mode, the HUD, and, when the start asks for it, a restarted countdown timer.
     * Everything else set up in {@link #simpleInitApp()} — the fixed-rate timer, the viewports, the
     * camera-state and frame-capture app states, the input mappings, the player identity. Is one-time
     * and is deliberately left untouched so this can run again on a death-restart without duplicating
     * app lifecycle state.
     *
     * @param start the player's power-up and whether the timer starts over
     */
    public void buildLevel(final LevelRunStart start) {
        gameContext = LEVEL_SCENE;
        tearDownTheSpadeGame();
        // Camera target node - the camera follows the player
        final Node cameraTarget = new Node("CameraTarget");
        rootNode.attachChild(cameraTarget);
        cameraState.setTarget(cameraTarget);

        // Render the level tile layers
        renderLevelTiles(cameraTarget);

        // Constrain camera to level boundaries — the viewport can never
        // scroll past the tile area, eliminating the black background at edges.
        cameraState.setLevelSceneBounds(
            levelScene.getDimensions().columns(),
            levelScene.getDimensions().rows()
        );

        // Clear every manager's leftover population BEFORE rebuilding, so a restart does not carry the
        // previous run's rewards, score captions or effect animations into the fresh scene. Done before
        // setupLevel because setupLevel -> spawnPlacedEnemies repopulates the enemy managers (and resets
        // them itself first); resetting after it would wipe the enemies just spawned.
        motionManagers.forEach(MotionManager::reset);

        // A run that starts over closes any P-Switch window. A run carried through a pipe keeps it open with the
        // time it has left, so the new scene shows the substitution and plays its music from the first frame.
        if (!start.isCarryOver()) {
            powerSwitchTimeWindow.reset();
        }

        // (Re)build the collision/active-object grids and (re)spawn the authored enemies. On a restart
        // this rebuilds the grids fresh and spawnPlacedEnemies first resets the enemy managers, so no
        // enemy is duplicated.
        setupLevel(levelScene);
        collisionGrid.eraseHiddenObjects();
        inventoryPanel.reset();
        inventoryAward = null;
        levelSceneContext.tearDown();
        levelSceneContext = createLevelSceneContext();
        levelSceneContext.setUp();

        // Every run starts its level frame counter phases over, with the end-level card uncollected and every sound
        // effect heard again, after a completion has muted them.
        levelFrameCounter.reset();
        levelCompletion.reset();
        timeUp.reset();
        soundPlayer.unmuteEffects();

        playerData.setIdentity(MARIO.identity());
        // A fresh start begins with an empty P-meter; a run carried through a pipe keeps its charge
        if (!start.isCarryOver() && playerData.resetPowerMeter()) {
            publish(new PlayerPowerLostEvent());
        }
        // A fresh LevelScenePlayer re-reads the spawn point and builds a fresh vertical scroll, so the camera returns
        // to the level start.
        spawnPlayerOne(start.mode());
        if (start.restartTimer()) {
            playerData.getPlayerTimer().clear();
            playerData.getPlayerTimer().setInitialTime(levelTime);
            // A fresh start takes the pace saved last; a run carried through a pipe keeps the pace it started with
            playerData.getPlayerTimer().setPace(gameSettingsService.getSettings().getTimerPace());
            playerData.getPlayerTimer().start();
        }

        // After the window has been closed or carried over, as the music follows it
        getBean(LevelMusic.class).start(levelScene, start);
    }

    /**
     * Builds the world map of the map run in place of a level, with the player where the run left them: the layers
     * and NPCs, the map player, the HUD without a timer, and the map's music (held back after a clear).
     */
    public void buildWorldMap() {
        gameContext = WORLD_MAP;
        tearDownTheSpadeGame();
        levelSceneContext.tearDown();
        levelSceneContext = new DefaultLevelScene();
        inventoryPanel.reset();
        inventoryAward = null;
        motionManagers.forEach(MotionManager::reset);
        powerSwitchTimeWindow.reset();
        levelCompletion.reset();
        timeUp.reset();
        soundPlayer.unmuteEffects();

        playerData.setIdentity(MARIO.identity());
        worldMapContext = new WorldMapContext(this, worldMapRun);
        worldMapContext.build();
        // The map's status bar shows an empty P-meter, whatever the level ended with
        if (playerData.resetPowerMeter()) {
            publish(new PlayerPowerLostEvent());
        }
        spawnPlayerOne(worldMapRun.getMode());
        playerData.getPlayerTimer().clear();
        worldMapContext.startMusic();
    }

    /**
     * Builds the spade game in place of the map or a level: the map's or level's pieces are taken down, the player is
     * retired with nothing spawned in its place, and the HUD stays, without a timer.
     *
     * @param mode the power-up the room shows the player in
     */
    public void buildSpadeGame(final PlayerMode mode) {
        gameContext = BONUS_GAME;
        tearDownTheSpadeGame();
        levelSceneContext.tearDown();
        levelSceneContext = new DefaultLevelScene();
        inventoryPanel.reset();
        inventoryAward = null;
        motionManagers.forEach(MotionManager::reset);
        powerSwitchTimeWindow.reset();
        levelCompletion.reset();
        timeUp.reset();
        soundPlayer.unmuteEffects();
        worldMapContext = null;

        final PlayerInputHandler previousInput = findInputHandler(playerOne);
        if (previousInput != null) {
            previousInput.detachInput();
        }
        playerOne = null;
        allPlayers.clear();
        playerData.getPlayerTimer().clear();
        spadeGameContext = new SpadeGameContext(this, mode);
        spadeGameContext.build();
        replaceHeadsUpDisplay();
    }

    private void tearDownTheSpadeGame() {
        if (spadeGameContext != null) {
            spadeGameContext.tearDown();
            spadeGameContext = null;
        }
    }

    /**
     * Spawns player one in the given mode in place of the previous player, and the HUD with it. The previous player's
     * input listener is retired before the new one attaches, and the keys it held stay held for the new player. The
     * key mappings are shared and stay; input events are dispatched on this thread, between frames, so none can
     * arrive mid-swap.
     */
    private void spawnPlayerOne(final PlayerMode mode) {
        final PlayerInputHandler previousInput = findInputHandler(playerOne);
        if (previousInput != null) {
            previousInput.detachInput();
        }
        playerOne = PlayerFactory.spawn(
            playerData,
            onSpawn -> {
                onSpawn.setMode(mode);
                onSpawn.renderPlayer();
                onSpawn.updateInCameraState(cameraState);
            },
            this
        );
        allPlayers.clear();
        allPlayers.add(playerOne);
        levelSceneContext.onPlayerSpawned(playerOne);
        final PlayerInputHandler spawnedInput = findInputHandler(playerOne);
        if (previousInput != null && spawnedInput != null) {
            spawnedInput.carryOverFrom(previousInput);
        }
        replaceHeadsUpDisplay();
    }

    private PlayerInputHandler findInputHandler(final Player player) {
        return switch (player) {
            case final LevelScenePlayer levelPlayer -> levelPlayer.getInputHandler();
            case final WorldMapPlayer mapPlayer -> mapPlayer.getInputHandler();
            case null, default -> null;
        };
    }

    /** Each HUD has its own viewport, so the one it replaces must stop rendering. */
    private void replaceHeadsUpDisplay() {
        if (headsUpDisplay != null) {
            headsUpDisplay.dispose();
        }
        headsUpDisplay = HeadsUpDisplayFactory.create(this);
    }

    private void registerCaptureTrigger() {
        getInputManager().addMapping(
            HANDLER_CAPTURE_TOGGLE,
            new KeyTrigger(KeyInput.KEY_9)
        );
        getInputManager().addListener(
            (ActionListener) (name, isPressed, tpf) -> {
                if (isPressed && HANDLER_CAPTURE_TOGGLE.equals(name)) {
                    frameCaptureState.toggleCapture();
                }
            },
            HANDLER_CAPTURE_TOGGLE
        );
    }

    @Override
    public void simpleUpdate(final float timePerFrame) {
        // A jingle that has ended is reported before this frame's ticks, which react to it
        soundPlayer.update(timePerFrame);
        simulationAccumulator += timePerFrame;

        // jME3 fully runs simpleInitApp() — which spawns the player, builds its
        // node and loads its assets — before it ever calls simpleUpdate(). So
        // the player (and, for a level, its position/node/assets) is guaranteed
        // present here; no null checks are needed. On a world map only the players,
        // the fade, the map objects' animators and the HUD run, as the level branch below is skipped.
        while (simulationAccumulator >= SIMULATION_DT) {
            simulationAccumulator -= SIMULATION_DT;
            // The level frame counter counts every frame, halted or not.
            levelFrameCounter.tick();
            // First, and outside the halt branch below: a blocking fade halts gameplay, so a fade ticked from
            // anything the halt skips would never finish.
            fadingEngine.tick();
            inventoryPanel.tick();
            allPlayers.forEach(Player::updateFrame);

            if (gameContext == WORLD_MAP && worldMapContext != null) {
                worldMapContext.tick();
            }
            if (gameContext == BONUS_GAME && spadeGameContext != null) {
                spadeGameContext.tick();
            }
            if (gameContext == LEVEL_SCENE) {
                levelSceneContext.tick();
                timeUp.tick();
                // While any player is halting gameplay (e.g. the small→Super grow
                // transition), freeze the countdown timer and the whole active-object
                // pipeline EXCEPT the rising score captions, which keep animating (the
                // "1000" over a mushroom collected at the start of the grow — the sole
                // object that advances through the freeze). The halting player advanced its own transition inside
                // updateFrame above; every other player froze itself. The camera
                // follows the (now-stationary) player node and the un-advanced
                // vertical scroll, so it holds still too.
                final boolean halted = isGameplayHalted();
                announceHaltChange(halted);
                if (halted) {
                    motionManagers.forEach(MotionManager::updateWhileHalted);
                    // The P-Switch window keeps counting while a player halts gameplay (a pipe, a grow, a death),
                    // and stops only while a blocking fade does, as between two scenes.
                    if (!fadingEngine.isHaltingGameplay()) {
                        collisionGrid.countDownPowerSwitchTimeWindow();
                    }
                    continue;
                }

                playerData.getPlayerTimer().tick();
                levelSceneContext.tickGameplay();

                // Active-object tick, split into phases so a single scene-wide broadphase can serve
                // every manager: (1) clear the shared grid and spawn the placed enemies the scroll's
                // look-ahead has reached; (2) each manager ticks its objects and
                // inserts the live ones; (3) overlapping walkers turn away from each other;
                // (4) one collision pass over the union dispatches onCollisionWith; (5) managers react
                // to this tick's collisions (e.g. spawn a score caption) on the same frame the
                // collision was detected.
                //
                // Phase 3 sits after every insert because an object-vs-object test needs the whole
                // scene present; asking mid-move would only see the managers that ran first.
                activeObjectGrid.clear();
                activeObjectGrid.spawnEnemiesComingIntoView();
                if (objectSpawner != null) {
                    objectSpawner.spawnPlacementsComingIntoView();
                }
                levelCompletion.spawnCardComingIntoView();
                levelCompletion.tick();
                motionManagers.forEach(MotionManager::update);
                activeObjectGrid.resolveObjectToObjectBumps();
                activeObjectGrid.resolveKickedObjectKills();
                activeObjectGrid.resolveCarriedObjectKills();
                activeObjectGrid.resolveActiveObjectCollisions(checkedCast(getAllPlayers()));
                collisionGrid.bumpThePlayersOnBumpedBlocks();
                motionManagers.forEach(MotionManager::postCollision);
                levelScene.tick();
                collisionGrid.tick();
            }
        }

        // Interpolate the player's visual position between the previous and
        // current simulation states so that rendering at rates above 60 Hz
        // produces smooth, jitter-free movement.
        final double alpha = simulationAccumulator / SIMULATION_DT;
        allPlayers.forEach(player -> player.interpolateVisualPosition(alpha));
        motionManagers.forEach(manager -> manager.interpolateVisualPositions(alpha));
        cameraState.placeOnTarget();
        if (gameContext == LEVEL_SCENE) {
            levelSceneContext.update();
        }
        if (showingActiveObjectsInView && gameContext == LEVEL_SCENE) {
            showingActiveObjectsInView = false;
            showActiveObjectsInView();
        }
        if (gameContext == WORLD_MAP && worldMapContext != null) {
            worldMapContext.update();
        }
        if (gameContext == BONUS_GAME && spadeGameContext != null) {
            spadeGameContext.update();
        }
        // Last, so nothing drawn this frame shows a sprite before the scene has faded in
        fadingEngine.updateSprites(rootNode, gameContext == LEVEL_SCENE);

        headsUpDisplay.update(timePerFrame);
    }

    /**
     * Shows the active objects in the view at the end of this frame, once the camera is placed, standing still until
     * gameplay runs again: a player arriving in a scene comes out of its portal while gameplay is halted, and the
     * surrounding objects would otherwise show only once it is out.
     */
    public void showActiveObjectsInViewThisFrame() {
        showingActiveObjectsInView = true;
    }

    private void showActiveObjectsInView() {
        activeObjectGrid.spawnEnemiesInView();
        if (objectSpawner != null) {
            objectSpawner.spawnPlacementsInView();
        }
        levelCompletion.spawnCardComingIntoView();
        motionManagers.forEach(MotionManager::bringSpawnedIntoScene);
    }

    LevelSceneContext createLevelSceneContext() {
        final LevelType type = levelScene.getType();
        if (type == null) {
            return new DefaultLevelScene();
        }
        return switch (type) {
            case HAMMER_BRO -> new HammerBroLevelScene(this);
            case TOAD_HOUSE -> new ToadHouseLevelScene(this, toadHouseTreasure);
            default -> new DefaultLevelScene();
        };
    }

    public void setupLevel(final LevelScene levelScene) {
        this.levelScene = levelScene;
        this.collisionGrid = levelScene.toCollisionGrid(this);
        levelScene.startTheMovingArea(this, collisionGrid);
        this.activeObjectGrid = levelScene.toActiveObjectGrid(this);
        this.objectSpawner = getBean(ObjectSpawner.class, this);
        activeObjectGrid.spawnPlacedEnemies();
        objectSpawner.spawn();
        levelScene.reset();
    }

    /** @return whether a level scene fades in: nothing but its background shows, and its player waits. */
    public boolean isLevelSceneFadingIn() {
        return gameContext == LEVEL_SCENE && fadingEngine.isFadingIn();
    }

    /**
     * Publishes {@link GameplayHaltedEvent} or {@link GameplayResumedEvent} on the tick gameplay stops or starts
     * again.
     */
    private void announceHaltChange(final boolean halted) {
        if (halted == gameplayHalted) {
            return;
        }
        gameplayHalted = halted;
        if (halted) {
            publish(new GameplayHaltedEvent());
        } else {
            publish(new GameplayResumedEvent());
        }
    }
}
