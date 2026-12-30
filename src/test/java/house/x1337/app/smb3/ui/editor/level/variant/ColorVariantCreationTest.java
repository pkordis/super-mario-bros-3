package house.x1337.app.smb3.ui.editor.level.variant;

import house.x1337.app.smb3.model.game.ColorVariant;
import house.x1337.app.smb3.model.game.enemy.EnemyStamp;
import house.x1337.app.smb3.model.game.levelobject.ObjectStamp;
import house.x1337.app.smb3.model.repository.LevelObjectRecord;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.service.EnemyStampService;
import house.x1337.app.smb3.service.ObjectStampService;
import house.x1337.app.smb3.service.TileService;
import house.x1337.app.smb3.ui.editor.level.enemy.palette.EnemyStampPalettes;
import house.x1337.app.smb3.ui.editor.level.levelobject.create.LevelObjectCreation;
import house.x1337.app.smb3.ui.editor.level.levelobject.palette.ObjectsPalettePanel;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneEditorGrid;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneEditorTab;
import house.x1337.app.smb3.ui.editor.level.tab.LevelSceneTabs;
import house.x1337.app.smb3.ui.editor.level.tile.palette.TilePalettes;
import house.x1337.app.smb3.ui.editor.level.variant.ColorVariantSource.EnemySource;
import house.x1337.app.smb3.ui.editor.level.variant.ColorVariantSource.LevelObjectSource;
import house.x1337.app.smb3.ui.editor.level.variant.ColorVariantSource.ObjectStampSource;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static house.x1337.app.smb3.GameConstants.NULL_TILE;
import static house.x1337.app.smb3.enumeration.GameContext.LEVEL_SCENE;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeMultiTiled.WOODEN_PLATFORM_FREE_FALL;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled.QUESTION_BLOCK;
import static house.x1337.app.smb3.enumeration.enemy.EnemyType.KOOPA_TROOPA_RED;
import static house.x1337.app.smb3.model.game.ColorVariant.ATTRIBUTE;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Create Variant makes a new stamp of the same type and mode from the edited pixels, leaving the source as it is; Edit
 * stores them on the object stamp itself.
 */
class ColorVariantCreationTest {
    private static final int TILE_PIXELS = 256;
    private static final int RED = 0xFFFF0000;
    private static final int BLUE = 0xFF0000FF;
    private static final ColorVariant TWO = new ColorVariant(2);

    private final TileService tileService = mock(TileService.class);
    private final EnemyStampService enemyStampService = mock(EnemyStampService.class);
    private final ObjectStampService objectStampService = mock(ObjectStampService.class);
    private final LevelObjectCreation levelObjectCreation = mock(LevelObjectCreation.class);
    private final EnemyStampPalettes enemyStampPalettes = mock(EnemyStampPalettes.class);
    private final ObjectsPalettePanel objectsPalettePanel = mock(ObjectsPalettePanel.class);
    private final LevelSceneTabs levelSceneTabs = mock(LevelSceneTabs.class);
    private final ColorVariantCreation creation = new ColorVariantCreation(
        tileService,
        enemyStampService,
        objectStampService,
        levelObjectCreation,
        enemyStampPalettes,
        objectsPalettePanel,
        mock(TilePalettes.class),
        levelSceneTabs
    );
    private final Tile head = Tile.builder().id(11).argbData(filled(RED)).build();
    private final Tile body = Tile.builder().id(12).argbData(filled(BLUE)).build();
    private final EnemyStamp troopa = EnemyStamp.builder()
        .id("red-troopa")
        .description("Red troopa")
        .enemyType(KOOPA_TROOPA_RED)
        .tiles(new Tile[][] {{head, NULL_TILE}, {body, NULL_TILE}})
        .renderingStarter(of(0, 1))
        .data(Map.of("speed", "slow", ATTRIBUTE, 0))
        .build();

    @Test
    @DisplayName("The stamp's parts are laid out as one picture, an empty part transparent")
    void theStampIsOnePicture() {
        // Execute
        final int[] pixels = creation.pixelsOf(new EnemySource(troopa));

        // Verify - 2 tiles wide and tall: the head top left, the body below it, the right column clear
        assertThat(pixels).hasSize(4 * TILE_PIXELS);
        assertThat(pixels[0]).isEqualTo(RED);
        assertThat(pixels[16]).isZero();
        assertThat(pixels[16 * 32]).isEqualTo(BLUE);
    }

    @Test
    @DisplayName("An enemy variant is a new stamp with the edited parts as tiles, the variant and the source's record")
    void anEnemyVariantIsANewStamp() {
        // Prepare
        final int[] pixels = creation.pixelsOf(new EnemySource(troopa));
        Arrays.fill(pixels, 0, 16, BLUE);
        when(tileService.createEnemyPartTiles(anyList(), eq("Red troopa"), eq(LEVEL_SCENE)))
            .thenReturn(new int[] {21, 12});
        when(tileService.findById(any(Integer.class))).thenReturn(Optional.empty());

        // Execute
        creation.create(new EnemySource(troopa), pixels, TWO);

        // Verify
        final ArgumentCaptor<List<int[]>> parts = ArgumentCaptor.captor();
        verify(tileService).createEnemyPartTiles(parts.capture(), eq("Red troopa"), eq(LEVEL_SCENE));
        assertThat(parts.getValue()).as("The two parts; the empty cells stay empty").hasSize(2);
        assertThat(parts.getValue().getFirst()[0]).isEqualTo(BLUE);
        assertThat(parts.getValue().get(1)).isEqualTo(body.getArgbData());
        verify(enemyStampService).toTileGrid(new int[] {21, NULL_TILE.getId(), 12, NULL_TILE.getId()}, 2, 2);

        final ArgumentCaptor<EnemyStamp> stamp = ArgumentCaptor.forClass(EnemyStamp.class);
        verify(enemyStampService).upsert(stamp.capture());
        assertThat(stamp.getValue().getId()).isNotEqualTo("red-troopa");
        assertThat(stamp.getValue().getEnemyType()).isEqualTo(KOOPA_TROOPA_RED);
        assertThat(stamp.getValue().getDescription()).isEqualTo("Red troopa");
        assertThat(stamp.getValue().getRenderingStarter()).isEqualTo(of(0, 1));
        assertThat(stamp.getValue().getData()).containsOnly(entry("speed", "slow"), entry(ATTRIBUTE, 2));
        verify(enemyStampPalettes).addEnemy(stamp.getValue());
        assertThat(troopa.getData()).as("The source stays as it is").containsEntry(ATTRIBUTE, 0);
    }

    @Test
    @DisplayName("An object stamp variant is a new object stamp in its palette")
    void anObjectVariantIsANewStamp() {
        // Prepare
        final ObjectStamp platform = ObjectStamp.builder()
            .id("platform")
            .objectType(WOODEN_PLATFORM_FREE_FALL)
            .tiles(new Tile[][] {{head}})
            .renderingStarter(of(0, 0))
            .data(Map.of(ATTRIBUTE, 0))
            .build();
        when(tileService.createEnemyPartTiles(anyList(), any(), eq(LEVEL_SCENE))).thenReturn(new int[] {30});
        when(tileService.findById(any(Integer.class))).thenReturn(Optional.empty());

        // Execute
        creation.create(new ObjectStampSource(platform), creation.pixelsOf(new ObjectStampSource(platform)), TWO);

        // Verify
        final ArgumentCaptor<ObjectStamp> stamp = ArgumentCaptor.forClass(ObjectStamp.class);
        verify(objectStampService).upsert(stamp.capture());
        assertThat(stamp.getValue().getObjectType()).isEqualTo(WOODEN_PLATFORM_FREE_FALL);
        assertThat(stamp.getValue().colorVariant()).isEqualTo(TWO);
        verify(objectsPalettePanel).addStamp(stamp.getValue());
    }

    @Test
    @DisplayName("A single-tiled level object variant is a new level object with its own tile")
    void aLevelObjectVariantIsANewLevelObject() {
        // Prepare
        final LevelObjectRecord questionBlock = LevelObjectRecord.builder()
            .id(1037)
            .type(QUESTION_BLOCK.name())
            .description("Question block")
            .colorVariant(0)
            .data(new HashMap<>(Map.of("reward", "SUPER_LEAF")))
            .build();
        final int[] pixels = filled(BLUE);
        when(levelObjectCreation.create(any(), any(), any(), any(), any(), any()))
            .thenReturn(LevelObjectRecord.builder().id(1400).type(QUESTION_BLOCK.name()).build());

        // Execute
        creation.create(new LevelObjectSource(questionBlock, head), pixels, TWO);

        // Verify
        verify(levelObjectCreation).create(
            QUESTION_BLOCK.name(),
            "Question block",
            pixels,
            pixels,
            Map.of("reward", "SUPER_LEAF"),
            TWO
        );
    }

    @Test
    @DisplayName("Editing an object stamp stores the edited parts and the variant on the stamp itself, under its id")
    void anEditedObjectStampKeepsItsId() {
        // Prepare
        final ObjectStamp platform = platform();
        final ObjectStampSource source = new ObjectStampSource(platform);
        final int[] pixels = creation.pixelsOf(source);
        Arrays.fill(pixels, 0, 16, BLUE);
        final Tile[][] grid = {{body, body}};
        when(tileService.createEnemyPartTiles(anyList(), eq("Platform"), eq(LEVEL_SCENE)))
            .thenReturn(new int[] {12, 12});
        when(tileService.findById(any(Integer.class))).thenReturn(Optional.empty());
        when(objectStampService.toTileGrid(new int[] {12, 12}, 1, 2)).thenReturn(grid);
        final LevelSceneEditorTab tab = mock(LevelSceneEditorTab.class);
        final LevelSceneEditorGrid editorGrid = mock(LevelSceneEditorGrid.class);
        when(tab.getLevelSceneEditorGrid()).thenReturn(editorGrid);
        when(levelSceneTabs.getLevelSceneTabs()).thenReturn(List.of(tab));

        // Execute
        final boolean changed = creation.edit(source, pixels, TWO);

        // Verify
        assertThat(changed).isTrue();
        final ArgumentCaptor<List<int[]>> parts = ArgumentCaptor.captor();
        verify(tileService).createEnemyPartTiles(parts.capture(), eq("Platform"), eq(LEVEL_SCENE));
        assertThat(parts.getValue()).hasSize(2);
        assertThat(parts.getValue().getFirst()[0]).isEqualTo(BLUE);

        final ArgumentCaptor<ObjectStamp> stamp = ArgumentCaptor.forClass(ObjectStamp.class);
        verify(objectStampService).upsert(stamp.capture());
        assertThat(stamp.getValue().getId()).isEqualTo("platform");
        assertThat(stamp.getValue().getObjectType()).isEqualTo(WOODEN_PLATFORM_FREE_FALL);
        assertThat(stamp.getValue().getDescription()).isEqualTo("Platform");
        assertThat(stamp.getValue().getRenderingStarter()).isEqualTo(of(1, 0));
        assertThat(stamp.getValue().getTiles()).isSameAs(grid);
        assertThat(stamp.getValue().getData()).containsOnly(entry("speed", "slow"), entry(ATTRIBUTE, 2));
        verify(objectsPalettePanel).addStamp(stamp.getValue());
        verify(editorGrid).repaint();
        assertThat(head.getArgbData()).as("The tile the stamp had is not repainted").isEqualTo(filled(RED));
        assertThat(platform.getData()).as("The source copy stays as it is").containsEntry(ATTRIBUTE, 0);
    }

    @Test
    @DisplayName("Editing only the variant keeps the stamp's pixels, as tiles that already hold them")
    void anEditedVariantOnly() {
        // Prepare
        final ObjectStampSource source = new ObjectStampSource(platform());
        when(tileService.createEnemyPartTiles(anyList(), any(), eq(LEVEL_SCENE))).thenReturn(new int[] {11, 12});
        when(tileService.findById(any(Integer.class))).thenReturn(Optional.empty());

        // Execute
        final boolean changed = creation.edit(source, creation.pixelsOf(source), TWO);

        // Verify
        assertThat(changed).isTrue();
        final ArgumentCaptor<List<int[]>> parts = ArgumentCaptor.captor();
        verify(tileService).createEnemyPartTiles(parts.capture(), any(), eq(LEVEL_SCENE));
        assertThat(parts.getValue()).containsExactly(head.getArgbData(), body.getArgbData());
        verify(objectStampService).toTileGrid(new int[] {11, 12}, 1, 2);
    }

    @Test
    @DisplayName("An edit that changes neither the pixels nor the variant stores nothing")
    void anUnchangedEditStoresNothing() {
        // Prepare
        final ObjectStampSource source = new ObjectStampSource(platform());

        // Execute
        final boolean changed = creation.edit(source, creation.pixelsOf(source), ColorVariant.DEFAULT);

        // Verify
        assertThat(changed).isFalse();
        verifyNoInteractions(tileService, objectStampService, objectsPalettePanel, levelSceneTabs);
    }

    private ObjectStamp platform() {
        return ObjectStamp.builder()
            .id("platform")
            .description("Platform")
            .objectType(WOODEN_PLATFORM_FREE_FALL)
            .tiles(new Tile[][] {{head, body}})
            .renderingStarter(of(1, 0))
            .data(Map.of("speed", "slow", ATTRIBUTE, 0))
            .build();
    }

    private static int[] filled(final int argb) {
        final int[] pixels = new int[TILE_PIXELS];
        Arrays.fill(pixels, argb);
        return pixels;
    }
}
