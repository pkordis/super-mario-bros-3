package house.x1337.app.smb3.ui.editor.map.level;

import house.x1337.app.smb3.game.map.Level;
import house.x1337.app.smb3.game.map.LevelSpot;
import house.x1337.app.smb3.service.InventoryItemService;
import house.x1337.app.smb3.service.LevelSceneService;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapEditorTab;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.swing.SpinnerNumberModel;
import java.awt.GraphicsEnvironment;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static house.x1337.app.smb3.enumeration.ItemType.SUPER_MUSHROOM;
import static house.x1337.app.smb3.enumeration.LevelAnchor.TILE;
import static house.x1337.app.smb3.enumeration.LevelType.FORTRESS;
import static house.x1337.app.smb3.enumeration.LevelType.TOAD_HOUSE;
import static house.x1337.app.smb3.enumeration.ToadHouseTreasureMode.BY_CHEST;
import static house.x1337.app.smb3.enumeration.ToadHouseTreasureMode.BY_TYPE;
import static house.x1337.app.smb3.enumeration.ToadHouseType.POWER_UP_DRAW;
import static house.x1337.app.smb3.enumeration.ToadHouseType.WARP_WHISTLE_HOUSE;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Builds the real Level window over a mocked tab: a Level's time, and a Toad House's chests. Skipped where there is no
 * display, since a {@code JDialog} cannot be created headless.
 */
class LevelWindowTest {
    private final WorldMapEditorTab tab = mock(WorldMapEditorTab.class);
    private final InventoryItemService inventoryItemService = mock(InventoryItemService.class);
    private final LevelSceneService levelSceneService = mock(LevelSceneService.class);

    @BeforeEach
    void prepare() {
        assumeFalse(GraphicsEnvironment.isHeadless(), "A JDialog needs a display");
        when(tab.getLevelSceneTitles()).thenReturn(new HashMap<>());
        when(tab.findLevelAt(any())).thenReturn(Optional.empty());
        when(tab.nextFreeNumber()).thenReturn(1);
        when(inventoryItemService.getOnboarded()).thenReturn(List.of(SUPER_MUSHROOM));
        when(inventoryItemService.isOnboarded(SUPER_MUSHROOM)).thenReturn(true);
    }

    @Test
    @DisplayName("A new Level's time starts at 300 and may go from 0, no limit, to 999")
    void theTimeStartsAt300() {
        // Execute
        final LevelWindow window = open(new LevelSpot(TILE, of(2, 2), true));

        // Verify
        try {
            final SpinnerNumberModel model = (SpinnerNumberModel) window.getTimeSpinner().getModel();
            assertThat(model.getNumber()).isEqualTo(300);
            assertThat(model.getMinimum()).isEqualTo(0);
            assertThat(model.getMaximum()).isEqualTo(999);
            assertThat(window.toLevel().getTime()).isEqualTo(300);
        } finally {
            window.dispose();
        }
    }

    @Test
    @DisplayName("A Toad House has no time, and its chests take one item each in Item per chest")
    void aToadHouseTakesAnItemPerChest() {
        // Prepare
        final LevelWindow window = open(new LevelSpot(TILE, of(2, 2), false, true));

        // Execute
        window.getModeCombo().setSelectedItem(BY_CHEST);
        window.getChestCombos().get(1).setSelectedIndex(1);
        final Level level = window.toLevel();

        // Verify
        try {
            assertThat(level.getTime()).isZero();
            assertThat(level.getToadHouseTreasure().mode()).isEqualTo(BY_CHEST);
            assertThat(level.getToadHouseTreasure().chestItems()).containsExactly(null, SUPER_MUSHROOM, null);
            assertThat(window.getTypeCombo().isEnabled()).as("The house type is not used").isFalse();
        } finally {
            window.dispose();
        }
    }

    @Test
    @DisplayName("By type, a house none of whose items is imported yet is refused")
    void aHouseTypeWithoutItemsIsRefused() {
        // Prepare
        final LevelWindow window = open(new LevelSpot(TILE, of(2, 2), false, true));
        window.getModeCombo().setSelectedItem(BY_TYPE);

        // Execute
        window.getTypeCombo().setSelectedItem(WARP_WHISTLE_HOUSE);
        final Optional<String> refused = window.findTreasureProblem();
        window.getTypeCombo().setSelectedItem(POWER_UP_DRAW);
        final Optional<String> accepted = window.findTreasureProblem();

        // Verify
        try {
            assertThat(refused).hasValueSatisfying(problem -> assertThat(problem).contains("Warp Whistle"));
            assertThat(accepted).isEmpty();
        } finally {
            window.dispose();
        }
    }

    @Test
    @DisplayName("A Toad House runs the Toad House scene, and cannot be saved while none is set")
    void aToadHouseRunsTheToadHouseScene() {
        // Prepare
        when(levelSceneService.findToadHouseId()).thenReturn(Optional.of("toad-house"));
        final LevelWindow bound = open(new LevelSpot(TILE, of(2, 2), false, true));
        when(levelSceneService.findToadHouseId()).thenReturn(Optional.empty());
        final LevelWindow unbound = open(new LevelSpot(TILE, of(2, 2), false, true));

        // Execute
        final Level boundLevel = bound.toLevel();
        final Level unboundLevel = unbound.toLevel();

        // Verify
        try {
            assertThat(boundLevel.getLevelSceneId()).isEqualTo("toad-house");
            assertThat(boundLevel.getType()).isEqualTo(TOAD_HOUSE);
            assertThat(unboundLevel.getLevelSceneId()).isNull();
        } finally {
            bound.dispose();
            unbound.dispose();
        }
    }

    @Test
    @DisplayName("A Level takes the type of the scene it starts")
    void aLevelTakesTheTypeOfItsScene() {
        // Prepare
        when(tab.getLevelSceneTitles()).thenReturn(new HashMap<>(Map.of("fortress-scene", "W01-F01-S01")));
        when(levelSceneService.findTypeOf("fortress-scene")).thenReturn(FORTRESS);
        final LevelWindow window = open(new LevelSpot(TILE, of(2, 2), false));

        // Execute
        window.getSceneCombo().setSelectedIndex(0);
        final Level level = window.toLevel();

        // Verify
        try {
            assertThat(level.getLevelSceneId()).isEqualTo("fortress-scene");
            assertThat(level.getType()).isEqualTo(FORTRESS);
        } finally {
            window.dispose();
        }
    }

    private LevelWindow open(final LevelSpot spot) {
        final LevelWindow window = new LevelWindow(null, tab, spot, mock(WorldMapLevelEditing.class),
            inventoryItemService, levelSceneService);
        window.init();
        return window;
    }
}
