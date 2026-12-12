package house.x1337.app.smb3.ui.editor.tester;

import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import house.x1337.app.smb3.enumeration.LevelSceneLayerType;
import house.x1337.app.smb3.event.TestSessionEventListener;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.engine.LevelRunStart;
import house.x1337.app.smb3.game.level.pipe.LevelSceneHost;
import house.x1337.app.smb3.game.level.pipe.PipePortalTransit;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.model.event.PipePortalTransitRequested;
import house.x1337.app.smb3.service.LevelSceneService;
import house.x1337.app.smb3.service.PipePortalService;
import house.x1337.app.smb3.ui.editor.level.tab.GameEngineTesterTab;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneTabs;
import house.x1337.app.smb3.ui.editor.level.tester.DebuggerPanel;
import house.x1337.app.smb3.ui.editor.pane.MiddlePane;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import javax.swing.JPanel;
import java.awt.Dimension;
import java.util.concurrent.atomic.AtomicBoolean;

import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;

/**
 * A game engine run in the editor, with its tester tab and debugger panel, that restarts the running level scene on
 * request and takes the player through pipes to other scenes.
 */
@RequiredArgsConstructor(access = AccessLevel.PROTECTED)
public abstract class TesterSession implements TestSessionEventListener, LevelSceneHost {
    private final AtomicBoolean restartPending = new AtomicBoolean(false);

    @Getter
    private final GameEngine gameEngine;
    private final DebuggerPanel debuggerPanel;
    private final LevelSceneTabs levelSceneTabs;
    private final MiddlePane middlePane;

    private LevelScene originalLevelScene;
    private PipePortalTransit pipePortalTransit;
    private boolean stopping;

    public abstract String getTesterTitle();

    public void start() {
        middlePane.setRightComponent(debuggerPanel);
        middlePane.setDividerSize(6);
        middlePane.setResizeWeight(0.7);
        middlePane.revalidate();
        middlePane.repaint();

        gameEngine.start();

        levelSceneTabs.addTesterTab(getBean(GameEngineTesterTab.class, gameEngine, this));
    }

    public void stop() {
        if (stopping) {
            return;
        }
        stopping = true;

        gameEngine.stop();

        // Remove the test tab
        levelSceneTabs.removeTesterTab();

        // Dispose of the debugger panel and its resources
        debuggerPanel.dispose();

        // Hide the right-side debugger area
        final JPanel emptyRight = new JPanel();
        emptyRight.setMinimumSize(new Dimension(0, 0));
        emptyRight.setPreferredSize(new Dimension(0, 0));
        middlePane.setRightComponent(emptyRight);
        middlePane.setDividerSize(0);
        middlePane.setResizeWeight(1.0);
        middlePane.revalidate();
        middlePane.repaint();
    }

    @Override
    public void onGameEngineStopped() {
        stop();
    }

    @Override
    public void requestLevelSceneRestart() {
        if (restartPending.compareAndSet(false, true)) {
            gameEngine.enqueue(this::runPendingRestart);
        }
    }

    private void runPendingRestart() {
        try {
            onLevelSceneRestart();
        } finally {
            restartPending.set(false);
        }
    }

    @Override
    public void onLevelSceneRestart() {
        cancelPipePortalTransit();
        detachLevelRun();
        if (originalLevelScene != null) {
            gameEngine.setLevelScene(originalLevelScene);
        }
        gameEngine.buildLevel();
    }

    @Override
    public void onPipePortalTransitRequested(final PipePortalTransitRequested event) {
        pipePortalTransit().onPipePortalTransitRequested(event);
    }

    @Override
    public void swapLevelScene(final LevelScene levelScene, final LevelRunStart start) {
        if (originalLevelScene == null) {
            originalLevelScene = gameEngine.getLevelScene();
        }
        detachLevelRun();
        gameEngine.setLevelScene(levelScene);
        gameEngine.buildLevel(start);
    }

    /** Runs {@code levelScene} from its start, which a restart then returns to, in place of whatever runs now. */
    protected void runLevelScene(final LevelScene levelScene, final LevelRunStart start) {
        cancelPipePortalTransit();
        detachLevelRun();
        originalLevelScene = levelScene;
        gameEngine.setLevelScene(levelScene);
        gameEngine.buildLevel(start);
    }

    /** Takes the running level scene down, and any pipe trip through it. */
    protected void leaveLevelScene() {
        cancelPipePortalTransit();
        detachLevelRun();
        originalLevelScene = null;
    }

    private void cancelPipePortalTransit() {
        if (pipePortalTransit != null) {
            pipePortalTransit.cancel();
        }
    }

    private PipePortalTransit pipePortalTransit() {
        if (pipePortalTransit == null) {
            pipePortalTransit = getBean(
                PipePortalTransit.class,
                gameEngine,
                getBean(PipePortalService.class),
                getBean(LevelSceneService.class),
                gameEngine.getFadingEngine(),
                this
            );
        }
        return pipePortalTransit;
    }

    private void detachLevelRun() {
        final Node rootNode = gameEngine.getRootNode();
        // Detach the current player's node by name (there is exactly one "PlayerNode" in a level run).
        // Done by name rather than via the Player handle because the Player interface exposes no node —
        // only the level player does — and the restart only ever runs in a level scene.
        final Spatial playerNode = rootNode.getChild("PlayerNode");
        if (playerNode != null) {
            playerNode.removeFromParent();
        }
        final Spatial cameraTarget = rootNode.getChild("CameraTarget");
        if (cameraTarget != null) {
            cameraTarget.removeFromParent();
        }
        for (final LevelSceneLayerType layer : LevelSceneLayerType.values()) {
            final Spatial layerGeometry = rootNode.getChild(layer.getLayerName());
            if (layerGeometry != null) {
                layerGeometry.removeFromParent();
            }
        }
    }
}
