package house.x1337.app.smb3.game.object.level.enemy.rotodisc;

import com.jme3.material.MatParamTexture;
import com.jme3.material.Material;
import com.jme3.scene.Geometry;
import com.jme3.texture.Image;
import com.jme3.texture.Texture2D;
import com.jme3.texture.image.ColorSpace;
import com.jme3.util.BufferUtils;
import house.x1337.app.smb3.bean.StaticBeanFactory;
import house.x1337.app.smb3.game.collision.StaticEnvironmentCollisionGrid;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.level.scene.LevelScene;
import house.x1337.app.smb3.game.object.level.LevelObject;
import house.x1337.app.smb3.game.object.level.block.EmptyBlock;
import house.x1337.app.smb3.model.ImageResource;
import house.x1337.app.smb3.model.game.Coordinates;
import house.x1337.app.smb3.model.game.LevelSceneDimensions;
import house.x1337.app.smb3.model.service.LevelObjectData;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.Map;
import java.util.Optional;

import static com.jme3.texture.Image.Format.RGBA8;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.INTERACTIVE_OBJECTS;
import static house.x1337.app.smb3.game.object.level.enemy.rotodisc.RotoDiscHub.HUB_ATTRIBUTE;
import static house.x1337.app.smb3.model.game.Coordinates.of;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** A Roto-Disc's hub is an empty block on its tile, drawn with the disc's stamp. */
class RotoDiscHubTest {
    private static final int COLUMNS = 4;
    private static final int ROWS = 3;
    private static final Coordinates CELL = of(2, 1);
    private static final int COLOUR = 0xFF_C0_40_20;

    private final GameEngine gameEngine = mock(GameEngine.class);
    private final StaticEnvironmentCollisionGrid collisionGrid = mock(StaticEnvironmentCollisionGrid.class);
    private final ByteBuffer pixels = BufferUtils.createByteBuffer(COLUMNS * 16 * ROWS * 16 * 4);

    @Test
    @DisplayName("Only a disc whose data says hasHub = true has a hub, whether stored as text or as a boolean")
    void theHubIsWantedByItsData() {
        // Prepare
        final RotoDiscHub hub = new RotoDiscHub(gameEngine, CELL);

        // Execute & Verify
        assertThat(hub.isWanted(new LevelObjectData(Map.of(HUB_ATTRIBUTE, "true")))).isTrue();
        assertThat(hub.isWanted(new LevelObjectData(Map.of(HUB_ATTRIBUTE, true)))).isTrue();
        assertThat(hub.isWanted(new LevelObjectData(Map.of(HUB_ATTRIBUTE, "false")))).isFalse();
        assertThat(hub.isWanted(new LevelObjectData(Map.of()))).isFalse();
    }

    @Test
    @DisplayName("The hub's tile becomes an empty block, and shows the stamp's picture")
    void theHubIsAnEmptyBlockShowingTheStamp() {
        // Prepare
        final int[] picture = new int[16 * 16];
        Arrays.fill(picture, COLOUR);
        final LevelScene levelScene = mock(LevelScene.class);
        when(levelScene.getDimensions()).thenReturn(new LevelSceneDimensions(COLUMNS, ROWS));
        when(gameEngine.getLevelScene()).thenReturn(levelScene);
        when(gameEngine.getCollisionGrid()).thenReturn(collisionGrid);
        final Geometry layer = bakedLayer();
        when(gameEngine.findLayerGeometry(INTERACTIVE_OBJECTS)).thenReturn(Optional.of(layer));

        // Execute
        try (MockedStatic<StaticBeanFactory> beans = mockStatic(StaticBeanFactory.class)) {
            beans.when(() -> StaticBeanFactory.getBean(ImageResource.class))
                .thenAnswer(invocation -> new ImageResource());
            new RotoDiscHub(gameEngine, CELL).build(picture);
        }

        // Verify
        final ArgumentCaptor<LevelObject> placed = ArgumentCaptor.forClass(LevelObject.class);
        verify(collisionGrid).placeLevelObjectAt(eq(CELL), placed.capture());
        assertThat(placed.getValue()).isInstanceOf(EmptyBlock.class);
        assertThat(placed.getValue().isCollidable()).isTrue();
        assertThat(placed.getValue().getOffset()).isEqualTo(CELL);
        final int pixel = ((ROWS - 1 - CELL.y()) * 16 * COLUMNS * 16 + CELL.x() * 16) * 4;
        assertThat(pixels.get(pixel) & 0xFF).as("Red").isEqualTo(0xC0);
        assertThat(pixels.get(pixel + 3) & 0xFF).as("Alpha").isEqualTo(0xFF);
    }

    @Test
    @DisplayName("A scene set up before its layers are drawn still gets the hub's block, and the picture later")
    void aSceneWithoutItsLayersYetGetsTheBlock() {
        // Prepare
        when(gameEngine.getCollisionGrid()).thenReturn(collisionGrid);
        when(gameEngine.findLayerGeometry(INTERACTIVE_OBJECTS)).thenReturn(Optional.empty());

        // Execute
        try (MockedStatic<StaticBeanFactory> beans = mockStatic(StaticBeanFactory.class)) {
            beans.when(() -> StaticBeanFactory.getBean(ImageResource.class))
                .thenAnswer(invocation -> new ImageResource());
            new RotoDiscHub(gameEngine, CELL).build(new int[16 * 16]);
        }

        // Verify
        verify(collisionGrid).placeLevelObjectAt(eq(CELL), any(EmptyBlock.class));
    }

    private Geometry bakedLayer() {
        final Texture2D texture = new Texture2D(new Image(RGBA8, COLUMNS * 16, ROWS * 16, pixels, ColorSpace.sRGB));
        final MatParamTexture colourMap = mock(MatParamTexture.class);
        when(colourMap.getTextureValue()).thenReturn(texture);
        final Material material = mock(Material.class);
        when(material.getTextureParam("ColorMap")).thenReturn(colourMap);
        final Geometry geometry = mock(Geometry.class);
        when(geometry.getMaterial()).thenReturn(material);
        return geometry;
    }
}
