package house.x1337.app.smb3.game.object.level.card;

import house.x1337.app.smb3.enumeration.GameContext;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Only a level scene has a card: the map and the spade game reset the spawner without one, scene or no scene. */
class LevelCompletionCardSpawnerContextTest {

    @ParameterizedTest
    @EnumSource(value = GameContext.class, names = {"BONUS_GAME", "WORLD_MAP"})
    @DisplayName("Outside a level scene the spawner has no card, even with no level scene built yet")
    void noCardOutsideALevelScene(final GameContext context) {
        // Prepare
        final GameEngine gameEngine = mock(GameEngine.class);
        when(gameEngine.getGameContext()).thenReturn(context);
        final LevelCompletionCardSpawner spawner = new LevelCompletionCardSpawner(gameEngine);

        // Execute & Verify
        assertThatCode(spawner::reset).doesNotThrowAnyException();
        assertThatCode(spawner::spawnComingIntoView).doesNotThrowAnyException();
        verify(gameEngine, never()).getCameraState();
    }

    @ParameterizedTest
    @EnumSource(value = GameContext.class, names = {"BONUS_GAME", "WORLD_MAP"})
    @DisplayName("A level scene left from an earlier level gives no card outside a level scene")
    void anEarlierLevelGivesNoCard(final GameContext context) {
        // Prepare
        final GameEngine gameEngine = mock(GameEngine.class);
        final LevelScene levelScene = mock(LevelScene.class);
        when(levelScene.getLevelCompletionCard()).thenReturn(of(20, 8));
        when(gameEngine.getGameContext()).thenReturn(context);
        when(gameEngine.getLevelScene()).thenReturn(levelScene);
        final LevelCompletionCardSpawner spawner = new LevelCompletionCardSpawner(gameEngine);

        // Execute
        spawner.reset();
        spawner.spawnComingIntoView();

        // Verify
        verify(gameEngine, never()).getCameraState();
    }
}
