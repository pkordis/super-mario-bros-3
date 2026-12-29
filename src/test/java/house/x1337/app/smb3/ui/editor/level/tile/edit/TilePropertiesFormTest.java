package house.x1337.app.smb3.ui.editor.level.tile.edit;

import house.x1337.app.smb3.enumeration.GameContext;
import house.x1337.app.smb3.enumeration.TileType;
import house.x1337.app.smb3.model.game.ColorVariant;
import house.x1337.app.smb3.model.game.ColorVariantKey;
import house.x1337.app.smb3.model.repository.LevelObjectRecord;
import house.x1337.app.smb3.model.repository.WorldMapObjectRecord;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.service.ColorVariantClaims;
import house.x1337.app.smb3.service.LevelObjectService;
import house.x1337.app.smb3.service.TileService;
import house.x1337.app.smb3.service.WorldMapObjectService;
import house.x1337.app.smb3.ui.editor.component.ColorVariantGuard;
import house.x1337.app.smb3.ui.editor.component.CustomDataTablePanel;
import house.x1337.app.smb3.ui.editor.level.tile.edit.LevelObjectAssociation.Link;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

import javax.swing.JOptionPane;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.IntStream;
import java.util.concurrent.atomic.AtomicInteger;

import static house.x1337.app.smb3.GameConstants.TILE_SPRITE_SIZE;
import static house.x1337.app.smb3.enumeration.GameContext.LEVEL_SCENE;
import static house.x1337.app.smb3.enumeration.GameContext.WORLD_MAP;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled.QUESTION_BLOCK;
import static house.x1337.app.smb3.enumeration.WorldMapObjectTypeSingleTiled.DANCING_BUSH;
import static house.x1337.app.smb3.model.game.ColorVariantKey.Kind.LEVEL_OBJECT;
import static house.x1337.app.smb3.enumeration.TileType.Category.ENEMY;
import static house.x1337.app.smb3.enumeration.TileType.Category.VIRTUAL;
import static house.x1337.app.smb3.enumeration.TileType.BACKGROUND_COLOR;
import static house.x1337.app.smb3.enumeration.TileType.ENEMY_PART;
import static house.x1337.app.smb3.enumeration.TileType.MAP_LAND;
import static house.x1337.app.smb3.enumeration.TileType.MAP_PATH;
import static house.x1337.app.smb3.enumeration.TileType.MAP_ROCK;
import static house.x1337.app.smb3.enumeration.TileType.OBJECT_INTERACTIVE_PART;
import static house.x1337.app.smb3.enumeration.TileType.OBJECT_INTERACTIVE_SINGLE;
import static house.x1337.app.smb3.enumeration.TileType.SOLID;
import static house.x1337.app.smb3.enumeration.TileType.WATER;
import static house.x1337.app.smb3.ui.editor.level.tile.edit.TilePropertiesForm.NO_TYPE_LABEL;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** The tile form both tile windows share. */
class TilePropertiesFormTest {
    private static final int RED = Color.RED.getRGB();

    private static final int OBJECT_ID = 1500;
    private static final int MAP_OBJECT_ID = 2500;

    private final LevelObjectService levelObjectService = mock(LevelObjectService.class);
    private final TileEditing tileEditing = mock(TileEditing.class);
    private final TileProcessingPanel processingPanel = new TileProcessingPanel();
    private final LevelObjectAssociationPanel associationPanel = new LevelObjectAssociationPanel(
        levelObjectService,
        new CustomDataTablePanel(),
        new ColorVariantGuard(mock(ColorVariantClaims.class))
    );
    private final ColorVariantClaims colorVariantClaims = mock(ColorVariantClaims.class);
    private final OwnLevelObjectPanel ownLevelObjectPanel = new OwnLevelObjectPanel(
        levelObjectService,
        new CustomDataTablePanel(),
        new ColorVariantGuard(colorVariantClaims)
    );
    private final WorldMapObjectService worldMapObjectService = mock(WorldMapObjectService.class);
    private final WorldMapObjectAssociationPanel worldMapObjectPanel =
        new WorldMapObjectAssociationPanel(worldMapObjectService);
    private final TileService tileService = mock(TileService.class);
    private final TileReplacementPanel replacementPanel = new TileReplacementPanel(tileService);
    private final TilePropertiesForm form = new TilePropertiesForm(
        processingPanel,
        associationPanel,
        ownLevelObjectPanel,
        worldMapObjectPanel,
        replacementPanel,
        tileEditing,
        tileService
    );
    private final WorldMapObjectRecord dancingBush = WorldMapObjectRecord.builder()
        .id(MAP_OBJECT_ID)
        .type(DANCING_BUSH.name())
        .build();
    private final LevelObjectRecord questionBlock = LevelObjectRecord.builder()
        .id(OBJECT_ID)
        .type(QUESTION_BLOCK.name())
        .colorVariant(0)
        .build();

    @BeforeEach
    void prepare() {
        when(levelObjectService.getSingleTiledLevelObjects()).thenReturn(List.of(questionBlock));
        processingPanel.init();
        associationPanel.init();
        ownLevelObjectPanel.init();
        when(worldMapObjectService.getWorldMapObjects()).thenReturn(List.of(dancingBush));
        when(tileService.canTakePixels(any(), any())).thenReturn(true);
        worldMapObjectPanel.init();
        replacementPanel.init();
        form.init();
    }

    @Test
    @DisplayName("The Type dropdown leaves out the types another tile with the same pixels has")
    void theTypeDropdownLeavesOutTakenTypes() {
        // Prepare
        final Tile sky = typedTile(1003, BACKGROUND_COLOR);
        when(tileService.getTypesTakenBySamePixels(sky)).thenReturn(Set.of(WATER));

        // Execute
        form.load(sky);

        // Verify
        final List<String> labels = new ArrayList<>();
        for (int index = 0; index < form.getTypeCombo().getItemCount(); index++) {
            labels.add(form.getTypeCombo().getItemAt(index));
        }
        assertThat(labels).contains(BACKGROUND_COLOR.getLabel(), SOLID.getLabel())
            .doesNotContain(WATER.getLabel());
        assertThat(form.getTypeCombo().getSelectedItem()).isEqualTo(BACKGROUND_COLOR.getLabel());
    }

    @Test
    @DisplayName("The replacement section leaves out a tile whose type another tile with the pixels has")
    void theReplacementSectionLeavesOutTakenTypes() {
        // Prepare
        final Tile ground = typedTile(1002, SOLID);
        final Tile sky = typedTile(1003, BACKGROUND_COLOR);
        final Tile unresolved = tile(null, null);
        when(tileService.getClassifiedTiles(LEVEL_SCENE)).thenReturn(List.of(ground, sky));
        when(tileService.canTakePixels(sky, unresolved)).thenReturn(false);
        form.showReplacement();

        // Execute
        form.load(unresolved);

        // Verify
        assertThat(replacementPanel.getTilesModel().toArray()).containsExactly(ground);
    }

    @Test
    @DisplayName("The Replace an Existing Tile section shows only once the window asks for it")
    void theReplacementSectionIsOptIn() {
        // Prepare
        form.load(tile(null, null));
        final boolean shownBefore = replacementPanel.isVisible();

        // Execute
        form.showReplacement();

        // Verify
        assertThat(shownBefore).isFalse();
        assertThat(replacementPanel.isVisible()).isTrue();
        assertThat(form.getReplacementOrLabel().isVisible()).isTrue();
    }

    @Test
    @DisplayName("The replacement section lists the tiles with a type of the loaded tile's context")
    void theReplacementSectionListsTheTypedTilesOfTheContext() {
        // Prepare
        final Tile mapPath = typedTile(2001, MAP_PATH);
        when(tileService.getClassifiedTiles(WORLD_MAP)).thenReturn(List.of(mapPath));
        form.showReplacement();

        // Execute
        form.load(mapTile(null));

        // Verify
        assertThat(replacementPanel.getTilesModel().toArray()).containsExactly(mapPath);
        verify(tileService, never()).getClassifiedTiles(LEVEL_SCENE);
    }

    @Test
    @DisplayName("Replace needs a chosen tile, then hands it and the pixels shown to the tile editing")
    void replaceHandsTheChosenTileAndThePixels() {
        // Prepare
        final Tile ground = typedTile(1002, SOLID);
        final Tile unresolved = tile(null, null);
        when(tileService.getClassifiedTiles(LEVEL_SCENE)).thenReturn(List.of(ground));
        when(tileEditing.replace(any(), any(), any(), any())).thenReturn(true);
        form.showReplacement();
        form.load(unresolved);
        replacementPanel.getRadio().doClick();
        final boolean replaceableWithoutAChoice = replacementPanel.isReplaceable();
        replacementPanel.getTilesList().setSelectedIndex(0);

        // Execute
        final boolean saved = form.save(null, unresolved);

        // Verify
        assertThat(replaceableWithoutAChoice).isFalse();
        assertThat(replacementPanel.isReplaceable()).isTrue();
        assertThat(form.getTypeCombo().isEnabled()).as("Tile properties are off while replacing").isFalse();
        assertThat(saved).isTrue();
        final ArgumentCaptor<int[]> pixels = ArgumentCaptor.forClass(int[].class);
        verify(tileEditing).replace(isNull(), eq(unresolved), eq(ground), pixels.capture());
        assertThat(pixels.getValue()).isEqualTo(unresolved.getArgbData());
        verify(tileEditing, never()).save(any(), any(), any());
    }

    @Test
    @DisplayName("With no tile the form is disabled and Set cannot be pressed")
    void emptyFormIsDisabled() {
        // Verify
        assertThat(form.getTypeCombo().isEnabled()).isFalse();
        assertThat(form.getDescriptionField().isEnabled()).isFalse();
        assertThat(form.isSettable()).isFalse();
    }

    @Test
    @DisplayName("A tile without a type can only be set once a type is chosen")
    void setNeedsAType() {
        // Prepare
        form.load(tile(null, null));
        final boolean settableWithoutAType = form.isSettable();

        // Execute
        form.getTypeCombo().setSelectedItem(SOLID.getLabel());
        final boolean settableWithAType = form.isSettable();
        form.getTypeCombo().setSelectedItem(NO_TYPE_LABEL);

        // Verify
        assertThat(settableWithoutAType).isFalse();
        assertThat(settableWithAType).isTrue();
        assertThat(form.isSettable()).as("Back to no type").isFalse();
    }

    @Test
    @DisplayName("A classified tile loads with its type and description, ready to set")
    void aClassifiedTileLoads() {
        // Execute
        form.load(tile(SOLID, "Ground"));

        // Verify
        assertThat(form.getTypeCombo().getSelectedItem()).isEqualTo(SOLID.getLabel());
        assertThat(form.getDescriptionField().getText()).isEqualTo("Ground");
        assertThat(form.isSettable()).isTrue();
    }

    @Test
    @DisplayName("The changes hold the chosen type, the trimmed description and the pixels")
    void changesHoldTheForm() {
        // Prepare
        form.load(tile(SOLID, "Ground"));
        form.getTypeCombo().setSelectedItem(OBJECT_INTERACTIVE_SINGLE.getLabel());
        form.getDescriptionField().setText("  Brick  ");

        // Execute
        final TileChanges changes = form.changes();

        // Verify
        assertThat(changes.type()).isEqualTo(OBJECT_INTERACTIVE_SINGLE);
        assertThat(changes.description()).isEqualTo("Brick");
        assertThat(changes.argbData()).containsOnly(RED);
    }

    @Test
    @DisplayName("A blank description becomes no description")
    void aBlankDescriptionIsNone() {
        // Prepare
        form.load(tile(SOLID, "Ground"));
        form.getDescriptionField().setText("   ");

        // Execute & Verify
        assertThat(form.changes().description()).isNull();
    }

    @Test
    @DisplayName("Set runs the action it was given")
    void setRunsTheAction() {
        // Prepare
        final AtomicInteger runs = new AtomicInteger();
        form.onSet(runs::incrementAndGet);
        form.load(tile(SOLID, null));

        // Execute
        form.getSetButton().doClick();

        // Verify
        assertThat(runs).hasValue(1);
    }

    @Test
    @DisplayName("Save in the association section runs the same action as Set")
    void saveRunsTheAction() {
        // Prepare
        final AtomicInteger runs = new AtomicInteger();
        form.onSet(runs::incrementAndGet);
        form.load(tile(null, null));
        associationPanel.getRadio().doClick();
        associationPanel.getLevelObjectCombo().setSelectedIndex(1);

        // Execute
        associationPanel.getSaveButton().doClick();

        // Verify
        assertThat(runs).hasValue(1);
    }

    @Test
    @DisplayName("Applying the changes sets the tile's type, description, pixels and link")
    void changesApplyToTheTile() {
        // Prepare
        final Tile tile = tile(SOLID, "Ground");
        tile.setLevelObjectId(OBJECT_ID);
        final int[] pixels = new int[TILE_SPRITE_SIZE * TILE_SPRITE_SIZE];

        // Execute
        new TileChanges(OBJECT_INTERACTIVE_SINGLE, null, pixels).applyTo(tile);

        // Verify
        assertThat(tile.getType()).isEqualTo(OBJECT_INTERACTIVE_SINGLE);
        assertThat(tile.getDescription()).isNull();
        assertThat(tile.getArgbData()).isSameAs(pixels);
        assertThat(tile.getLevelObjectId()).as("Properties alone clear the link").isNull();
    }

    @Test
    @DisplayName("An unlinked tile opens on the tile properties, with the association section disabled")
    void anUnlinkedTileOpensOnTheProperties() {
        // Execute
        form.load(tile(SOLID, null));

        // Verify
        assertThat(form.getPropertiesRadio().isSelected()).isTrue();
        assertThat(form.getTypeCombo().isEnabled()).isTrue();
        assertThat(associationPanel.getLevelObjectCombo().isEnabled()).isFalse();
        assertThat(associationPanel.isSavable()).isFalse();
    }

    @Test
    @DisplayName("A linked tile opens on the association section, with the tile properties disabled")
    void aLinkedTileOpensOnTheAssociation() {
        // Prepare
        final Tile tile = tile(OBJECT_INTERACTIVE_SINGLE, null);
        tile.setLevelObjectId(OBJECT_ID);

        // Execute
        form.load(tile);

        // Verify
        assertThat(form.isAssociating()).isTrue();
        assertThat(form.getTypeCombo().isEnabled()).isFalse();
        assertThat(form.getDescriptionField().isEnabled()).isFalse();
        assertThat(form.isSettable()).isFalse();
        assertThat(associationPanel.getLevelObjectCombo().isEnabled()).isTrue();
        assertThat(associationPanel.isSavable()).isTrue();
    }

    @Test
    @DisplayName("The radio buttons switch which section is active")
    void theRadioButtonsSwitchSections() {
        // Prepare
        form.load(tile(SOLID, null));

        // Execute
        associationPanel.getRadio().doClick();
        final boolean typeEnabledWhileAssociating = form.getTypeCombo().isEnabled();
        final boolean comboEnabledWhileAssociating = associationPanel.getLevelObjectCombo().isEnabled();
        form.getPropertiesRadio().doClick();

        // Verify
        assertThat(typeEnabledWhileAssociating).isFalse();
        assertThat(comboEnabledWhileAssociating).isTrue();
        assertThat(form.getTypeCombo().isEnabled()).isTrue();
        assertThat(associationPanel.getLevelObjectCombo().isEnabled()).isFalse();
    }

    @Test
    @DisplayName("Saving from the tile properties hands the changes to the tile editing")
    void savingThePropertiesSavesTheChanges() {
        // Prepare
        final Tile tile = tile(SOLID, "Ground");
        form.load(tile);
        when(tileEditing.save(any(), any(), any())).thenReturn(true);

        // Execute
        final boolean saved = form.save(null, tile);

        // Verify
        final ArgumentCaptor<TileChanges> changes = ArgumentCaptor.forClass(TileChanges.class);
        verify(tileEditing).save(eq(null), eq(tile), changes.capture());
        assertThat(saved).isTrue();
        assertThat(changes.getValue().type()).isEqualTo(SOLID);
        assertThat(changes.getValue().levelObjectId()).isNull();
    }

    @Test
    @DisplayName("A level scene tile of type Interactive Object (Single-tiled) shows its own level object's data and "
        + "color variant; other types and world map tiles do not")
    void anInteractiveTileShowsItsOwnLevelObject() {
        // Prepare
        final Tile tile = tile(OBJECT_INTERACTIVE_SINGLE, null);
        givenItsOwnLevelObject(tile);

        // Execute
        form.load(tile);

        // Verify
        assertThat(ownLevelObjectPanel.isVisible()).isTrue();
        assertThat(ownLevelObjectPanel.getDataPanel().getData()).containsExactly(entry("reward", "COIN"));
        assertThat(ownLevelObjectPanel.getVariantRow().isVisible()).isTrue();
        assertThat(ownLevelObjectPanel.getVariantCombo().getSelectedVariant()).isEqualTo(ColorVariant.DEFAULT);
        assertThat(ownLevelObjectPanel.getDataPanel().isEditable()).isTrue();
        form.getTypeCombo().setSelectedItem(SOLID.getLabel());
        assertThat(ownLevelObjectPanel.isVisible()).as("Hidden for another type").isFalse();
        form.load(mapTile(OBJECT_INTERACTIVE_SINGLE));
        assertThat(ownLevelObjectPanel.isVisible()).as("Hidden for a world map tile").isFalse();
    }

    @Test
    @DisplayName("Set stores the own level object with the data and color variant edited")
    void setStoresTheEditedOwnLevelObject() {
        // Prepare
        final Tile tile = tile(OBJECT_INTERACTIVE_SINGLE, null);
        givenItsOwnLevelObject(tile);
        form.load(tile);
        ownLevelObjectPanel.getDataPanel().show(Map.of("reward", "SUPER_LEAF"));
        ownLevelObjectPanel.getVariantCombo().setSelectedItem(new ColorVariant(2));
        when(tileEditing.save(any(), any(), any(), any(LevelObjectRecord.class))).thenReturn(true);

        // Execute
        final boolean saved = form.save(null, tile);

        // Verify
        final ArgumentCaptor<LevelObjectRecord> stored = ArgumentCaptor.forClass(LevelObjectRecord.class);
        verify(tileEditing).save(isNull(), eq(tile), any(TileChanges.class), stored.capture());
        assertThat(saved).isTrue();
        assertThat(stored.getValue().getId()).isEqualTo(tile.getId());
        assertThat(stored.getValue().getType()).isEqualTo(QUESTION_BLOCK.name());
        assertThat(stored.getValue().getData()).containsExactly(entry("reward", "SUPER_LEAF"));
        assertThat(stored.getValue().colorVariant()).isEqualTo(new ColorVariant(2));
        verify(colorVariantClaims).findHolder(
            new ColorVariantKey(LEVEL_OBJECT, QUESTION_BLOCK.name(), Map.of("reward", "SUPER_LEAF")),
            new ColorVariant(2),
            String.valueOf(tile.getId())
        );
    }

    @Test
    @DisplayName("Set with the own level object unchanged stores no level object")
    void setWithAnUnchangedOwnLevelObject() {
        // Prepare
        final Tile tile = tile(OBJECT_INTERACTIVE_SINGLE, null);
        givenItsOwnLevelObject(tile);
        form.load(tile);

        // Execute
        form.save(null, tile);

        // Verify
        verify(tileEditing).save(isNull(), eq(tile), any(TileChanges.class), (LevelObjectRecord) isNull());
    }

    @Test
    @DisplayName("Set refuses a color variant another level object of the type and data holds")
    void setRefusesATakenVariant() {
        // Prepare
        final Tile tile = tile(OBJECT_INTERACTIVE_SINGLE, null);
        givenItsOwnLevelObject(tile);
        form.load(tile);
        ownLevelObjectPanel.getVariantCombo().setSelectedItem(new ColorVariant(1));
        when(colorVariantClaims.findHolder(any(), eq(new ColorVariant(1)), any()))
            .thenReturn(Optional.of("Question Block #1400"));

        // Execute
        final boolean saved;
        try (MockedStatic<JOptionPane> ignored = mockStatic(JOptionPane.class)) {
            saved = form.save(null, tile);
        }

        // Verify
        assertThat(saved).isFalse();
        verify(tileEditing, never()).save(any(), any(), any(), any(LevelObjectRecord.class));
    }

    @Test
    @DisplayName("Saving from the association section links the tile with its pixels")
    void savingTheAssociationLinksTheTile() {
        // Prepare
        final Tile tile = tile(null, null);
        form.load(tile);
        associationPanel.getRadio().doClick();
        associationPanel.getLevelObjectCombo().setSelectedIndex(1);
        when(tileEditing.associate(any(), any(), any(), any())).thenReturn(true);

        // Execute
        final boolean saved = form.save(null, tile);

        // Verify
        final ArgumentCaptor<int[]> pixels = ArgumentCaptor.forClass(int[].class);
        verify(tileEditing).associate(eq(null), eq(tile), pixels.capture(), eq(new Link(questionBlock)));
        assertThat(saved).isTrue();
        assertThat(pixels.getValue()).containsOnly(RED);
        verify(tileEditing, never()).save(any(), any(), any());
    }

    @Test
    @DisplayName("A level scene tile's Type dropdown lists the level scene types, the interactive objects included")
    void aLevelSceneTileListsTheLevelTypes() {
        // Execute
        form.load(tile(null, null));

        // Verify
        assertThat(typeLabels()).containsExactlyElementsOf(expectedLabels(LEVEL_SCENE));
        assertThat(typeLabels())
            .contains(SOLID.getLabel(), OBJECT_INTERACTIVE_SINGLE.getLabel(), OBJECT_INTERACTIVE_PART.getLabel())
            .contains(ENEMY_PART.getLabel())
            .doesNotContain(MAP_PATH.getLabel());
        assertThat(associationPanel.isVisible()).isTrue();
    }

    @Test
    @DisplayName("A world map tile lists the world map types and shows the map object section, not the level one")
    void aWorldMapTileListsTheWorldMapTypes() {
        // Execute
        form.load(mapTile(MAP_ROCK));

        // Verify
        assertThat(typeLabels()).containsExactlyElementsOf(expectedLabels(WORLD_MAP));
        assertThat(typeLabels())
            .contains(MAP_PATH.getLabel(), OBJECT_INTERACTIVE_SINGLE.getLabel(), OBJECT_INTERACTIVE_PART.getLabel())
            .doesNotContain(SOLID.getLabel());
        assertThat(typeLabels()).as("Map NPC parts are made from an image only").doesNotContain(ENEMY_PART.getLabel());
        assertThat(form.getTypeCombo().getSelectedItem()).isEqualTo(MAP_ROCK.getLabel());
        assertThat(associationPanel.isVisible()).isFalse();
        assertThat(worldMapObjectPanel.isVisible()).as("A Rock can be a map object").isTrue();
        assertThat(form.isAssociating()).isFalse();
        assertThat(form.isSettable()).isTrue();
    }

    @Test
    @DisplayName("Moving from a world map tile to a level scene tile lists the level scene types again")
    void theDropdownFollowsEachTile() {
        // Prepare
        form.load(mapTile(MAP_PATH));

        // Execute
        form.load(tile(SOLID, null));

        // Verify
        assertThat(typeLabels()).containsExactlyElementsOf(expectedLabels(LEVEL_SCENE));
        assertThat(form.getTypeCombo().getSelectedItem()).isEqualTo(SOLID.getLabel());
        assertThat(associationPanel.isVisible()).isTrue();
        assertThat(worldMapObjectPanel.isVisible()).isFalse();
    }

    @Test
    @DisplayName("A world map tile linked to a map object opens on the map object section, showing it")
    void aLinkedWorldMapTileOpensOnTheMapObject() {
        // Prepare
        final Tile tile = mapTile(MAP_ROCK);
        tile.setLevelObjectId(MAP_OBJECT_ID);

        // Execute
        form.load(tile);

        // Verify
        assertThat(worldMapObjectPanel.isVisible()).isTrue();
        assertThat(form.isAssociating()).isTrue();
        assertThat(form.getTypeCombo().isEnabled()).isFalse();
        assertThat(worldMapObjectPanel.association()).isEqualTo(dancingBush);
    }

    @Test
    @DisplayName("A Background tile cannot be a map object, so the map object section is hidden")
    void aBackgroundTileHidesTheMapObjectSection() {
        // Prepare
        final Tile tile = mapTile(MAP_LAND);
        tile.setLevelObjectId(MAP_OBJECT_ID);

        // Execute
        form.load(tile);

        // Verify
        assertThat(worldMapObjectPanel.isVisible()).isFalse();
        assertThat(form.isAssociating()).isFalse();
        assertThat(form.getTypeCombo().isEnabled()).isTrue();
    }

    @Test
    @DisplayName("Saving the map object section links the tile to the chosen map object")
    void savingLinksTheMapObject() {
        // Prepare
        final Tile tile = mapTile(MAP_ROCK);
        form.load(tile);
        worldMapObjectPanel.getRadio().doClick();
        worldMapObjectPanel.getWorldMapObjectCombo().setSelectedIndex(1);

        // Execute
        form.save(null, tile);

        // Verify
        verify(tileEditing).associateWorldMapObject(eq(null), eq(tile), any(), eq(dancingBush));
        assertThat(worldMapObjectPanel.getSaveButton().getText()).isEqualTo(WorldMapObjectAssociationPanel.LINK_LABEL);
    }

    @Test
    @DisplayName("An enemy or NPC part tile shows neither object section, in either context")
    void partTilesAreNeverLinked() {
        // Execute
        form.load(tile(ENEMY_PART, null));
        final boolean levelSection = associationPanel.isVisible();
        form.load(mapTile(ENEMY_PART));

        // Verify
        assertThat(levelSection).isFalse();
        assertThat(associationPanel.isVisible()).isFalse();
        assertThat(worldMapObjectPanel.isVisible()).isFalse();
        assertThat(form.isAssociating()).isFalse();
    }

    private List<String> typeLabels() {        return IntStream.range(0, form.getTypeCombo().getItemCount())
            .mapToObj(index -> form.getTypeCombo().getItemAt(index))
            .toList();
    }

    private List<String> expectedLabels(final GameContext context) {
        final List<String> labels = new ArrayList<>(List.of(NO_TYPE_LABEL));
        TileType.getByExcludedCategory(VIRTUAL).stream()
            .filter(type -> type.belongsTo(context))
            .filter(type -> context == LEVEL_SCENE || type.getCategory() != ENEMY)
            .map(TileType::getLabel)
            .sorted()
            .forEach(labels::add);
        return labels;
    }

    private void givenItsOwnLevelObject(final Tile tile) {
        when(levelObjectService.findById(tile.getId())).thenReturn(Optional.of(LevelObjectRecord.builder()
            .id(tile.getId())
            .type(QUESTION_BLOCK.name())
            .colorVariant(0)
            .data(Map.of("reward", "COIN"))
            .build()));
        when(colorVariantClaims.findFree(any())).thenReturn(List.of(new ColorVariant(1), new ColorVariant(2)));
    }

    private Tile tile(final TileType type, final String description) {
        final int[] pixels = new int[TILE_SPRITE_SIZE * TILE_SPRITE_SIZE];
        Arrays.fill(pixels, RED);
        return Tile.builder().id(1001).type(type).description(description).argbData(pixels).build();
    }

    private Tile mapTile(final TileType type) {
        final Tile tile = tile(type, null);
        tile.setContext(WORLD_MAP);
        return tile;
    }

    private Tile typedTile(final int id, final TileType type) {
        final Tile tile = tile(type, null);
        tile.setId(id);
        return tile;
    }
}
