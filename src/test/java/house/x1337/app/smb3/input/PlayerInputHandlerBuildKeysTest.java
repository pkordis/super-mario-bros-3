package house.x1337.app.smb3.input;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.enumeration.GameEngineMode;
import house.x1337.app.smb3.event.GameEventBus;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.model.event.LevelScenePlayerSwitchedLayer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.MockedStatic;

import java.util.ArrayList;
import java.util.List;

import static house.x1337.app.smb3.enumeration.GameEngineMode.BUILD;
import static house.x1337.app.smb3.enumeration.GameEngineMode.RUN;
import static house.x1337.app.smb3.input.PlayerInputHandler.HANDLER_JUMP;
import static house.x1337.app.smb3.input.PlayerInputHandler.HANDLER_LAYER_TOGGLE;
import static house.x1337.app.smb3.input.PlayerInputHandler.HANDLER_LEVEL_COMPLETE;
import static house.x1337.app.smb3.input.PlayerInputHandler.HANDLER_SIZE_TOGGLE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/** The layer switch, the power-up cycle and the level completion work only while the engine runs in BUILD. */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class PlayerInputHandlerBuildKeysTest {
    private final List<LevelScenePlayerSwitchedLayer> published = new ArrayList<>();
    private final GameEngine gameEngine = mock(GameEngine.class);

    private MockedStatic<StaticBeanFactory> staticBeanFactory;

    @BeforeEach
    void prepare() {
        published.clear();
        final GameEventBus gameEventBus = new GameEventBus();
        gameEventBus.subscribe(LevelScenePlayerSwitchedLayer.class, published::add);
        staticBeanFactory = mockStatic(StaticBeanFactory.class);
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(GameEventBus.class))
            .thenReturn(gameEventBus);
    }

    @AfterEach
    void tearDown() {
        staticBeanFactory.close();
    }

    List<String> buildKeys() {
        return List.of(HANDLER_SIZE_TOGGLE, HANDLER_LAYER_TOGGLE, HANDLER_LEVEL_COMPLETE);
    }

    @ParameterizedTest
    @MethodSource("buildKeys")
    @DisplayName("In BUILD a build key's press is there to take")
    void buildKeysWorkInBuild(final String key) {
        // Prepare
        final PlayerInputHandler handler = handlerIn(BUILD);

        // Execute
        handler.onAction(key, true, 0f);

        // Verify
        assertThat(handler.consumePress(key)).isTrue();
    }

    @ParameterizedTest
    @MethodSource("buildKeys")
    @DisplayName("In RUN a build key's press is dropped")
    void buildKeysAreDroppedInRun(final String key) {
        // Prepare
        final PlayerInputHandler handler = handlerIn(RUN);

        // Execute
        handler.onAction(key, true, 0f);

        // Verify
        assertThat(handler.isActive(key)).isFalse();
        assertThat(handler.consumePress(key)).isFalse();
    }

    @Test
    @DisplayName("The layer switch is announced in BUILD and not in RUN")
    void theLayerSwitchIsAnnouncedOnlyInBuild() {
        // Prepare
        final PlayerInputHandler running = handlerIn(RUN);

        // Execute
        running.onAction(HANDLER_LAYER_TOGGLE, true, 0f);
        final PlayerInputHandler building = handlerIn(BUILD);
        building.onAction(HANDLER_LAYER_TOGGLE, true, 0f);

        // Verify
        assertThat(published).hasSize(1);
        assertThat(published.getFirst().getInputHandlerId()).isEqualTo(building.getId());
    }

    @Test
    @DisplayName("In RUN the gameplay keys still work")
    void gameplayKeysWorkInRun() {
        // Prepare
        final PlayerInputHandler handler = handlerIn(RUN);

        // Execute
        handler.onAction(HANDLER_JUMP, true, 0f);

        // Verify
        assertThat(handler.isActive(HANDLER_JUMP)).isTrue();
    }

    @Test
    @DisplayName("Only BUILD allows the build keys")
    void onlyBuildAllowsTheBuildKeys() {
        // Execute & Verify
        assertThat(BUILD.allowsBuildKeys()).isTrue();
        assertThat(RUN.allowsBuildKeys()).isFalse();
    }

    private PlayerInputHandler handlerIn(final GameEngineMode mode) {
        when(gameEngine.getEngineMode()).thenReturn(mode);
        return new PlayerInputHandler(gameEngine);
    }
}
