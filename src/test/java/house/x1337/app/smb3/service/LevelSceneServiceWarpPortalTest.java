package house.x1337.app.smb3.service;

import house.x1337.app.smb3.enumeration.LevelSceneLayerType;
import house.x1337.app.smb3.enumeration.PortalType;
import house.x1337.app.smb3.enumeration.TileType;
import house.x1337.app.smb3.enumeration.VirtualObjectType;
import house.x1337.app.smb3.model.game.portal.Portal;
import house.x1337.app.smb3.model.repository.LevelSceneRecord;
import house.x1337.app.smb3.model.repository.LevelSceneRecord.LevelSceneLayerData;
import house.x1337.app.smb3.model.ui.tile.Tile;
import house.x1337.app.smb3.repository.LevelSceneRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.INTERACTIVE_OBJECTS;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.STATIC_ENVIRONMENT;
import static house.x1337.app.smb3.enumeration.PortalType.IN;
import static house.x1337.app.smb3.enumeration.PortalType.OUT;
import static house.x1337.app.smb3.enumeration.TileType.OBJECT_INTERACTIVE_SINGLE;
import static house.x1337.app.smb3.enumeration.TileType.SOLID;
import static house.x1337.app.smb3.enumeration.VirtualObjectType.PORTAL_HORIZONTAL;
import static house.x1337.app.smb3.enumeration.VirtualObjectType.PORTAL_WARP;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * A stored scene's warp note block portal goes with its block when a tile replacement or a layer move takes the block
 * off its cell. The scene is 1 x 4 with a warp note block on the Interactive Objects layer's column 1.
 */
class LevelSceneServiceWarpPortalTest {
    private static final int WARP = 1200;
    private static final int OTHER_WARP = 1201;
    private static final int BRICK = 1300;

    private final LevelSceneRepository repository = mock(LevelSceneRepository.class);
    private final TileService tileService = mock(TileService.class);
    private final PortalService portalService = mock(PortalService.class);
    private final LevelObjectService levelObjectService = mock(LevelObjectService.class);
    private final LevelSceneService service = new LevelSceneService(
        repository,
        tileService,
        portalService,
        levelObjectService
    );

    private final Portal bound = portal(PORTAL_WARP, IN, 1);
    private final Portal exit = portal(PORTAL_WARP, OUT, 3);
    private final Portal pipe = portal(PORTAL_HORIZONTAL, IN, 2);

    @BeforeEach
    void prepare() {
        when(repository.findTitlesById()).thenReturn(Map.of("scene-1", "Sky"));
        when(repository.findById("scene-1")).thenAnswer(invocation -> Optional.of(LevelSceneRecord.builder()
            .id("scene-1")
            .rows(1)
            .columns(4)
            .layer(INTERACTIVE_OBJECTS.name(), layer(INTERACTIVE_OBJECTS, 0, WARP, 0, 0))
            .layer(STATIC_ENVIRONMENT.name(), layer(STATIC_ENVIRONMENT, 0, 0, 0, 0))
            .build()));
        when(portalService.findByLevelSceneId("scene-1")).thenReturn(List.of(bound, exit, pipe));
        tile(WARP, OBJECT_INTERACTIVE_SINGLE, true);
        tile(OTHER_WARP, OBJECT_INTERACTIVE_SINGLE, true);
        tile(BRICK, SOLID, false);
    }

    @Test
    @DisplayName("Replacing the block with a tile that is no warp note block deletes its portal and keeps the rest")
    void replacingTheBlockDeletesItsPortal() {
        // Execute
        service.replaceTile("scene-1", WARP, BRICK);

        // Verify
        verify(portalService).replaceAll("scene-1", List.of(exit, pipe));
    }

    @Test
    @DisplayName("Replacing the block with another warp note block keeps its portal")
    void replacingWithAnotherWarpBlockKeepsThePortal() {
        // Execute
        service.replaceTile("scene-1", WARP, OTHER_WARP);

        // Verify
        verify(portalService, never()).replaceAll(anyString(), any());
    }

    @Test
    @DisplayName("Moving the block's tile to another layer deletes its portal")
    void movingTheBlockOffItsLayerDeletesItsPortal() {
        // Execute
        service.moveTile(WARP, STATIC_ENVIRONMENT);

        // Verify
        verify(portalService).replaceAll("scene-1", List.of(exit, pipe));
    }

    private void tile(final int id, final TileType type, final boolean warp) {
        final Tile tile = Tile.builder().id(id).type(type).build();
        when(tileService.findById(id)).thenReturn(Optional.of(tile));
        when(levelObjectService.isWarpNoteBlock(tile)).thenReturn(warp);
    }

    private LevelSceneLayerData layer(final LevelSceneLayerType type, final int... tileIds) {
        return LevelSceneLayerData.builder().type(type).tileIds(tileIds).build();
    }

    private Portal portal(
        final VirtualObjectType kind,
        final PortalType type,
        final int column
    ) {
        return Portal.builder()
            .type(type)
            .virtualObjectType(kind)
            .levelSceneId("scene-1")
            .coordinates(of(column, 0))
            .build();
    }
}
