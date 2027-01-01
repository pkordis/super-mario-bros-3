package house.x1337.app.smb3.ui.editor.map.level;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.enumeration.enemy.EnemyType;
import house.x1337.app.smb3.game.map.Level;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.enemy.EnemyStamp;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.service.EnemyStampService;
import house.x1337.app.smb3.ui.editor.level.service.PaletteSelectionService;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapEditorTab;
import house.x1337.app.smb3.ui.editor.tab.EditorTabSystem;
import house.x1337.app.smb3.util.factory.WorldMapImportRouter;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static house.x1337.app.smb3.enumeration.LevelAnchor.NPC;
import static house.x1337.app.smb3.enumeration.TileType.ENEMY_PART;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.ACTIVE_MAP_OBJECTS;
import static house.x1337.app.smb3.enumeration.enemy.EnemyType.BOOMERANG_BRO;
import static house.x1337.app.smb3.enumeration.enemy.EnemyType.HAMMER_BRO;
import static house.x1337.app.smb3.enumeration.enemy.EnemyType.HAMMER_BRO_VARIANT;
import static house.x1337.app.smb3.enumeration.enemy.EnemyType.N_SPADE;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The editor's side of Hammer Bro variants: placing one asks which brothers it is for, the map's brothers are listed
 * as the variant window shows them, the associations move between the two lists, and Map > Levels flags a variant
 * left without a brother.
 */
class HammerBroVariantEditingTest {
    private final PaletteSelectionService paletteSelectionService = mock(PaletteSelectionService.class);
    private final EnemyStampService enemyStampService = mock(EnemyStampService.class);
    private final WorldMapLevelEditing levelEditing = mock(WorldMapLevelEditing.class);
    private final Map<String, EnemyStamp> knownStamps = new HashMap<>();
    private MockedStatic<StaticBeanFactory> staticBeanFactory;
    private WorldMapEditorTab tab;

    @BeforeEach
    void prepare() {
        staticBeanFactory = mockStatic(StaticBeanFactory.class);
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(EditorTabSystem.class))
            .thenReturn(mock(EditorTabSystem.class));
        staticBeanFactory.when(() -> StaticBeanFactory.getBean(EnemyStampService.class)).thenReturn(enemyStampService);
        staticBeanFactory.when(() -> StaticBeanFactory.getBean(WorldMapLevelEditing.class)).thenReturn(levelEditing);
        when(enemyStampService.findById(any()))
            .thenAnswer(invocation -> Optional.ofNullable(knownStamps.get(invocation.<String>getArgument(0))));
        tab = new WorldMapEditorTab(paletteSelectionService, new WorldMapImportRouter());
        tab.setActiveLayerType(ACTIVE_MAP_OBJECTS);
        tab.setLevelSceneTitles(new HashMap<>(Map.of("battle", "World 1 Battle A")));
    }

    @AfterEach
    void tearDown() {
        tab.getGrid().dispose();
        staticBeanFactory.close();
    }

    @Test
    @DisplayName("Placing a Hammer Bro variant opens its window at once; any other NPC opens nothing")
    void placingAVariantOpensItsWindow() {
        // Prepare
        final EnemyStamp variant = stamp(HAMMER_BRO_VARIANT);
        final EnemyStamp spade = stamp(N_SPADE);

        // Execute
        when(paletteSelectionService.getSelectedEnemy()).thenReturn(spade);
        tab.placeArmedEnemyAt(of(1, 1));
        when(paletteSelectionService.getSelectedEnemy()).thenReturn(variant);
        tab.placeArmedEnemyAt(of(3, 1));

        // Verify
        verify(levelEditing).openVariantWindow(tab, of(3, 1), true);
        verify(levelEditing, never()).openVariantWindow(eq(tab), eq(of(1, 1)), anyBoolean());
    }

    @Test
    @DisplayName("The brothers are the Levels on brother NPCs, top to bottom, described by kind, cell and description")
    void theBrothersOfTheMap() {
        // Prepare
        place(HAMMER_BRO, of(5, 3));
        place(BOOMERANG_BRO, of(2, 1));
        place(N_SPADE, of(4, 4));
        final Level hammer = levelAt(of(5, 3)).toBuilder().description("north loop").build();
        final Level boomerang = levelAt(of(2, 1));
        tab.putLevel(hammer);
        tab.putLevel(boomerang);
        tab.putLevel(levelAt(of(4, 4)));

        // Execute
        final List<Level> brothers = tab.findBrotherLevels();

        // Verify
        assertThat(brothers).containsExactly(boomerang, hammer);
        assertThat(tab.describeBrotherLevel(hammer)).isEqualTo("Hammer Bro (5, 3): north loop - World 1 Battle A");
    }

    @Test
    @DisplayName("Associations move between the lists in the map's order, and an id naming no brother is dropped")
    void associationsMoveBetweenTheLists() {
        // Prepare
        final Level first = levelAt(of(1, 1));
        final Level second = levelAt(of(2, 2));
        final Level third = levelAt(of(3, 3));
        final HammerBroVariantAssociations associations = new HammerBroVariantAssociations(
            List.of(first, second, third),
            List.of(third.getId(), "gone")
        );

        // Execute
        associations.associate(List.of(first));
        final List<String> afterAdding = associations.getAssociatedIds();
        associations.dissociate(List.of(third));

        // Verify
        assertThat(afterAdding).containsExactly(first.getId(), third.getId());
        assertThat(associations.getAssociated()).containsExactly(first);
        assertThat(associations.getAvailable()).containsExactly(second, third);
    }

    @Test
    @DisplayName("Map > Levels flags a variant none of whose brothers is left, and shows the description")
    void aVariantWithoutABrotherIsFlagged() {
        // Prepare
        place(HAMMER_BRO, of(2, 2));
        place(HAMMER_BRO_VARIANT, of(4, 2));
        place(HAMMER_BRO_VARIANT, of(6, 2));
        final Level brother = levelAt(of(2, 2));
        tab.putLevel(brother);
        tab.putLevel(levelAt(of(4, 2)).toBuilder().brotherLevelIds(List.of(brother.getId())).build());
        tab.putLevel(levelAt(of(6, 2)).toBuilder().description("sky").brotherLevelIds(List.of("gone")).build());

        // Execute
        final WorldMapLevelsTableModel model = new WorldMapLevelsTableModel(tab);

        // Verify
        assertThat(model.getValueAt(1, 5)).isEqualTo("");
        assertThat(model.getValueAt(2, 4)).isEqualTo("sky");
        assertThat(model.getValueAt(2, 5)).isEqualTo("No brother");
    }

    private EnemyStamp stamp(final EnemyType type) {
        final EnemyStamp stamp = EnemyStamp.builder()
            .id(type.name())
            .enemyType(type)
            .tiles(new Tile[][] {{Tile.builder().id(3000).type(ENEMY_PART).build()}})
            .renderingStarter(of(0, 0))
            .build();
        knownStamps.put(type.name(), stamp);
        return stamp;
    }

    private void place(final EnemyType type, final Coordinates cell) {
        tab.findEnemyPlacements().add(stamp(type).placedAt(cell));
    }

    private Level levelAt(final Coordinates cell) {
        return Level.builder().id("level-" + cell).anchor(NPC).cell(cell).levelSceneId("battle").build();
    }
}
