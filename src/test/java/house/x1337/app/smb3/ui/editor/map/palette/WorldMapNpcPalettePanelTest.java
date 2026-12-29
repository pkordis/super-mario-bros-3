package house.x1337.app.smb3.ui.editor.map.palette;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.enumeration.enemy.EnemyType;
import house.x1337.app.smb3.model.game.enemy.EnemyStamp;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.service.EnemyStampService;
import house.x1337.app.smb3.ui.editor.component.ScrollableFlowPanel;
import house.x1337.app.smb3.ui.editor.component.WrapLayout;
import house.x1337.app.smb3.ui.editor.level.enemy.edit.EnemyContextMenu;
import house.x1337.app.smb3.ui.editor.level.enemy.palette.EnemiesPalettePanel;
import house.x1337.app.smb3.ui.editor.level.enemy.palette.EnemyButton;
import house.x1337.app.smb3.ui.editor.level.enemy.palette.EnemyStampPalettes;
import house.x1337.app.smb3.ui.editor.level.enemy.palette.EnemyTilesAssembler;
import house.x1337.app.smb3.ui.editor.level.service.PaletteSelectionService;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneTabs;
import house.x1337.app.smb3.ui.editor.map.menu.WorldMapActiveLayerMenu;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapEditorTab;
import house.x1337.app.smb3.ui.editor.map.tab.WorldMapTabs;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.List;
import java.util.Map;

import static house.x1337.app.smb3.GameConstants.NULL_TILE;
import static house.x1337.app.smb3.enumeration.GameContext.WORLD_MAP;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.ACTIVE_MAP_OBJECTS;
import static house.x1337.app.smb3.enumeration.WorldMapLayerType.BACKGROUND;
import static house.x1337.app.smb3.enumeration.enemy.EnemyType.GOOMBA_NORMAL;
import static house.x1337.app.smb3.enumeration.enemy.EnemyType.HAMMER_BRO;
import static house.x1337.app.smb3.model.game.ColorVariant.ATTRIBUTE;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The world map NPC palette lists only the stamps of world map types, gated by the Active Map Objects layer; the level
 * scene Enemies palette keeps the others.
 */
class WorldMapNpcPalettePanelTest {
    private final PaletteSelectionService paletteSelectionService = new PaletteSelectionService();
    private final WorldMapTabs worldMapTabs = mock(WorldMapTabs.class);
    private final WorldMapEditorTab activeTab = mock(WorldMapEditorTab.class);
    private final WorldMapActiveLayerMenu activeLayerMenu = mock(WorldMapActiveLayerMenu.class);
    private final EnemyStamp hammerBro = stamp("hammer", HAMMER_BRO);
    private final EnemyStamp goomba = stamp("goomba", GOOMBA_NORMAL);
    private MockedStatic<StaticBeanFactory> staticBeanFactory;
    private WorldMapNpcPalettePanel palette;

    @BeforeEach
    void prepare() {
        staticBeanFactory = mockStatic(StaticBeanFactory.class);
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(ScrollableFlowPanel.class))
            .thenAnswer(invocation -> new ScrollableFlowPanel());
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(WrapLayout.class))
            .thenAnswer(invocation -> new WrapLayout());
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(PaletteSelectionService.class))
            .thenReturn(paletteSelectionService);
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(EnemyTilesAssembler.class))
            .thenReturn(mock(EnemyTilesAssembler.class));
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(WorldMapActiveLayerMenu.class))
            .thenReturn(activeLayerMenu);
        staticBeanFactory
            .when(() -> StaticBeanFactory.getBean(eq(EnemyButton.class), any()))
            .thenAnswer(invocation -> new EnemyButton(invocation.getArgument(1)));
        when(worldMapTabs.hasActiveTab()).thenReturn(true);
        when(worldMapTabs.getActiveTab()).thenReturn(activeTab);
        when(activeTab.getActiveLayerType()).thenReturn(BACKGROUND);
        final EnemyStampService enemyStampService = mock(EnemyStampService.class);
        when(enemyStampService.findAllIn(any())).thenReturn(List.of(goomba, hammerBro));
        palette = new WorldMapNpcPalettePanel(
            enemyStampService,
            paletteSelectionService,
            worldMapTabs,
            mock(EnemyContextMenu.class)
        );
        palette.init();
    }

    @AfterEach
    void tearDown() {
        staticBeanFactory.close();
    }

    @Test
    @DisplayName("The palette lists the stored world map stamps only")
    void onlyWorldMapStamps() {
        // Execute & Verify
        assertThat(palette.getContext()).isEqualTo(WORLD_MAP);
        assertThat(palette.getButtons()).extracting(EnemyButton::getEnemy).containsExactly(hammerBro);
        assertThat(palette.getButtons()).hasOnlyElementsOfType(WorldMapEnemyButton.class);
    }

    @Test
    @DisplayName("A new stamp lands in the palette of its type's context only")
    void eachStampGoesToItsOwnPalette() {
        // Prepare
        final EnemiesPalettePanel levelScenePalette = new EnemiesPalettePanel(
            mock(EnemyStampService.class),
            paletteSelectionService,
            mock(LevelSceneTabs.class),
            mock(EnemyContextMenu.class)
        );
        final EnemyStampPalettes palettes = new EnemyStampPalettes(List.of(levelScenePalette, palette));
        final EnemyStamp airship = stamp("airship", EnemyType.AIRSHIP);
        final EnemyStamp redGoomba = stamp("red", EnemyType.GOOMBA_RED);

        // Execute
        palettes.addEnemy(airship);
        palettes.addEnemy(redGoomba);

        // Verify
        assertThat(palette.getButtons()).extracting(EnemyButton::getEnemy).containsExactly(hammerBro, airship);
        assertThat(levelScenePalette.getButtons()).extracting(EnemyButton::getEnemy).containsExactly(redGoomba);
    }

    @Test
    @DisplayName("An NPC is greyed off the Active Map Objects layer, and placeable on it")
    void greyedOffTheActiveMapObjectsLayer() {
        // Execute & Verify
        assertThat(onlyButton().isOutOfActiveLayer()).isTrue();
        assertThat(onlyButton().isEnabled()).isTrue();
        assertThat(onlyButton().getToolTipText()).contains(ACTIVE_MAP_OBJECTS.getLabel());

        when(activeTab.getActiveLayerType()).thenReturn(ACTIVE_MAP_OBJECTS);
        palette.syncEnabledState();
        assertThat(onlyButton().isOutOfActiveLayer()).isFalse();
    }

    @Test
    @DisplayName("Clicking a greyed NPC switches the map to Active Map Objects and arms it")
    void clickingAGreyedNpcSwitchesLayer() {
        // Prepare
        when(activeLayerMenu.activate(ACTIVE_MAP_OBJECTS)).thenReturn(true);

        // Execute
        onlyButton().doClick();

        // Verify
        verify(activeLayerMenu).activate(ACTIVE_MAP_OBJECTS);
        assertThat(paletteSelectionService.getSelectedEnemy()).isSameAs(hammerBro);
    }

    @Test
    @DisplayName("An armed NPC is released once the Active Map Objects layer stops being the active one")
    void anArmedNpcIsReleasedOffItsLayer() {
        // Prepare
        when(activeTab.getActiveLayerType()).thenReturn(ACTIVE_MAP_OBJECTS);
        palette.syncEnabledState();
        onlyButton().doClick();

        // Execute
        when(activeTab.getActiveLayerType()).thenReturn(BACKGROUND);
        palette.syncEnabledState();

        // Verify
        assertThat(paletteSelectionService.getSelectedEnemy()).isNull();
    }

    @Test
    @DisplayName("Without a world map tab the NPCs are disabled")
    void withoutAMapTabNpcsAreDisabled() {
        // Prepare
        when(worldMapTabs.hasActiveTab()).thenReturn(false);
        when(worldMapTabs.getActiveTab()).thenReturn(null);

        // Execute
        palette.syncEnabledState();

        // Verify
        assertThat(onlyButton().isEnabled()).isFalse();
    }

    private EnemyButton onlyButton() {
        assertThat(palette.getButtons()).hasSize(1);
        return palette.getButtons().getFirst();
    }

    private EnemyStamp stamp(final String id, final EnemyType type) {
        return EnemyStamp.builder()
            .id(id)
            .enemyType(type)
            .tiles(new Tile[][] {{NULL_TILE}})
            .renderingStarter(of(0, 0))
            .data(Map.of(ATTRIBUTE, 0))
            .build();
    }
}
