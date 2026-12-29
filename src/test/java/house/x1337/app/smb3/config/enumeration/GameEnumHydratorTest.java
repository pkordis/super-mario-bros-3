package house.x1337.app.smb3.config.enumeration;

import house.x1337.app.smb3.enumeration.ItemType;
import house.x1337.app.smb3.enumeration.LevelAnchor;
import house.x1337.app.smb3.enumeration.LevelCompletionCardType;
import house.x1337.app.smb3.enumeration.LevelObjectTypeMultiTiled;
import house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled;
import house.x1337.app.smb3.enumeration.LevelSceneLayerType;
import house.x1337.app.smb3.enumeration.MusicTrack;
import house.x1337.app.smb3.enumeration.PortalType;
import house.x1337.app.smb3.enumeration.ScrollMode;
import house.x1337.app.smb3.enumeration.SoundEffect;
import house.x1337.app.smb3.enumeration.TileType;
import house.x1337.app.smb3.enumeration.ToadHouseType;
import house.x1337.app.smb3.enumeration.VerticalScrollMode;
import house.x1337.app.smb3.enumeration.VirtualLevelObjectType;
import house.x1337.app.smb3.enumeration.VirtualObjectType;
import house.x1337.app.smb3.enumeration.WoodenPlatformBehaviour;
import house.x1337.app.smb3.enumeration.WorldMapLayerType;
import house.x1337.app.smb3.enumeration.WorldMapLevelFont;
import house.x1337.app.smb3.enumeration.WorldMapObjectTypeSingleTiled;
import house.x1337.app.smb3.enumeration.enemy.EnemyType;
import house.x1337.app.smb3.enumeration.enemy.GoombaMode;
import house.x1337.app.smb3.enumeration.enemy.PiranhaPlantMode;
import house.x1337.app.smb3.game.engine.fade.FadeProfile;
import house.x1337.app.smb3.game.level.completion.FireworksFade;
import house.x1337.app.smb3.game.object.level.enemy.goomba.goomba.Goomba;
import house.x1337.app.smb3.game.object.level.variant.LevelObjectVariantsAware;
import house.x1337.app.smb3.model.game.collision.RampProfile;
import house.x1337.app.smb3.ui.editor.component.browse.core.BrowseTableOwner;
import house.x1337.app.smb3.ui.editor.level.tile.edit.paint.PixelTool;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.awt.Color;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import static house.x1337.app.smb3.enumeration.GameContext.LEVEL_SCENE;
import static house.x1337.app.smb3.enumeration.GameContext.WORLD_MAP;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.STATIC_ENVIRONMENT;
import static house.x1337.app.smb3.enumeration.SoundChannelRule.CUTS;
import static house.x1337.app.smb3.enumeration.SoundChannelRule.LOCKS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.TestInstance.Lifecycle.PER_CLASS;

@TestInstance(PER_CLASS)
class GameEnumHydratorTest {
    private final GameEnumHydrator hydrator = new GameEnumHydrator();

    @Test
    @DisplayName("Every game enum is found on the class path")
    void everyGameEnumIsFound() {
        // Execute
        final List<Class<?>> found = hydrator.findGameEnums();

        // Verify
        assertThat(found).containsExactlyInAnyOrderElementsOf(gameEnums().toList());
    }

    @ParameterizedTest
    @MethodSource("gameEnums")
    @DisplayName("A game enum's properties can only be read: no setter, and the fields are private")
    void propertiesAreReadOnly(final Class<?> type) {
        // Execute & Verify
        assertThat(type.getMethods())
            .as("%s has no setter", type.getSimpleName())
            .noneMatch(method -> method.getName().startsWith("set") && !Modifier.isStatic(method.getModifiers()));
        assertThat(instanceFieldsOf(type))
            .as("%s keeps its fields private", type.getSimpleName())
            .allMatch(field -> Modifier.isPrivate(field.getModifiers()));
    }

    @ParameterizedTest
    @MethodSource("gameEnums")
    @DisplayName("Hydrating a game enum again leaves it as it was")
    void hydratingAgainChangesNothing(final Class<?> type) {
        // Prepare
        final String before = Arrays.toString(snapshot(type));

        // Execute
        hydrator.hydrate(type);

        // Verify
        assertThat(Arrays.toString(snapshot(type))).isEqualTo(before);
    }

    @Test
    @DisplayName("Strings, numbers, booleans, enums by name and lists of them are read as they are written")
    void plainValuesAreRead() {
        // Execute & Verify
        assertThat(TileType.SOLID.getLabel()).isEqualTo("Solid Flat Ground/Obstacle/Block");
        assertThat(TileType.SOLID.getLevelSceneLayerOwningType()).isEqualTo(STATIC_ENVIRONMENT);
        assertThat(TileType.SOLID.getContext()).containsExactly(LEVEL_SCENE);
        assertThat(TileType.OBJECT_INTERACTIVE_SINGLE.getContext()).containsExactly(LEVEL_SCENE, WORLD_MAP);
        assertThat(MusicTrack.WORLD_1_GRASS_LAND.getContext()).isEqualTo(WORLD_MAP);
        assertThat(MusicTrack.OVERWORLD.isFaster()).isTrue();
        assertThat(SoundEffect.ONE_UP.getChannelRule()).isEqualTo(LOCKS);
        assertThat(SoundEffect.JUMP.getChannelRule()).isEqualTo(CUTS);
        assertThat(LevelSceneLayerType.INTERACTIVE_OBJECTS.getOrder()).isEqualTo(4);
        assertThat(PiranhaPlantMode.RED.getRiseDistancePixels()).isEqualTo(33);
        assertThat(FadeProfile.TOAD_AND_KING.getSteps()).isEqualTo(11);
        assertThat(PortalType.IN_AND_OUT.getShortLabel()).isEqualTo("I/O");
        assertThat(BrowseTableOwner.Field.fromColumnIndex(1)).isEqualTo(BrowseTableOwner.Field.TITLE);
        assertThat(LevelCompletionCardType.STAR.getStatusBarPath()).isEqualTo("classpath:/hud/card/star.png");
        assertThat(FireworksFade.MIDDLE.getStep()).isEqualTo(1);
        assertThat(RampProfile.STEEP_FALLING.surfaceDepthAt(15)).isEqualTo(15);
    }

    @Test
    @DisplayName("Classes are read by name, and other values through a public static field")
    void referencesAreResolved() {
        // Execute & Verify
        assertThat(LevelObjectTypeMultiTiled.GOOMBA.getInstanceType()).isEqualTo(Goomba.class);
        assertThat(VirtualLevelObjectType.LEVEL_COMPLETION_CARD.getLabel()).isEqualTo("Level Completion Card");
        assertThat(VirtualObjectType.MARIO_SPAWN_POINT.getColour()).isEqualTo(Color.GREEN);
        assertThat(EnemyType.GOOMBA_RED.getLevelObjectType()).isEqualTo(LevelObjectTypeMultiTiled.GOOMBA);
        assertThat(EnemyType.GOOMBA_RED.getMode()).isEqualTo(GoombaMode.RED);
        assertThat(LevelObjectTypeSingleTiled.SUPER_MUSHROOM.getVariantData())
            .isSameAs(LevelObjectVariantsAware.V_GROWING_CAPABLE);
        assertThat(LevelObjectTypeSingleTiled.QUESTION_BLOCK.getVariantData()).isNull();
    }

    @Test
    @DisplayName("A file without one of the constants is refused")
    void aMissingConstantIsRefused() {
        // Execute & Verify
        assertThatThrownBy(() -> hydrator.hydrate(MissingConstant.class))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("SECOND is missing");
    }

    @Test
    @DisplayName("A file naming a constant the enum does not have is refused")
    void anUnknownConstantIsRefused() {
        // Execute & Verify
        assertThatThrownBy(() -> hydrator.hydrate(UnknownConstant.class))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("no constant is named [THIRD]");
    }

    @Test
    @DisplayName("A property the enum does not declare is refused")
    void anUnknownPropertyIsRefused() {
        // Execute & Verify
        assertThatThrownBy(() -> hydrator.hydrate(UnknownProperty.class))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("has no property colour");
    }

    @Test
    @DisplayName("Constants with different properties are refused")
    void differentPropertiesAreRefused() {
        // Execute & Verify
        assertThatThrownBy(() -> hydrator.hydrate(DifferentProperties.class))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("SECOND has the properties");
    }

    @Test
    @DisplayName("A final property is refused")
    void aFinalPropertyIsRefused() {
        // Execute & Verify
        assertThatThrownBy(() -> hydrator.hydrate(FinalProperty.class))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("must be an instance field that is not final");
    }

    @Test
    @DisplayName("An enum without a file is refused")
    void aMissingFileIsRefused() {
        // Execute & Verify
        assertThatThrownBy(() -> hydrator.hydrate(WithoutFile.class))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining(
                "game-enums/house.x1337.app.smb3.config.enumeration.GameEnumHydratorTest.WithoutFile.json: "
                    + "the file is missing"
            );
    }

    Stream<Class<?>> gameEnums() {
        return Stream.of(
            BrowseTableOwner.Field.class,
            EnemyType.class,
            FadeProfile.class,
            FireworksFade.class,
            ItemType.class,
            LevelAnchor.class,
            LevelCompletionCardType.class,
            LevelObjectTypeMultiTiled.class,
            LevelObjectTypeSingleTiled.class,
            LevelSceneLayerType.class,
            MusicTrack.class,
            PiranhaPlantMode.class,
            PixelTool.class,
            PortalType.class,
            RampProfile.class,
            ScrollMode.class,
            SoundEffect.class,
            TileType.class,
            ToadHouseType.class,
            VerticalScrollMode.class,
            VirtualLevelObjectType.class,
            VirtualObjectType.class,
            WoodenPlatformBehaviour.class,
            WorldMapLayerType.class,
            WorldMapLevelFont.class,
            WorldMapObjectTypeSingleTiled.class
        );
    }

    private List<Field> instanceFieldsOf(final Class<?> type) {
        return Arrays.stream(type.getDeclaredFields())
            .filter(field -> !Modifier.isStatic(field.getModifiers()) && !field.isSynthetic())
            .toList();
    }

    private Object[] snapshot(final Class<?> type) {
        return Arrays.stream(type.getEnumConstants())
            .flatMap(constant -> instanceFieldsOf(type).stream().map(field -> read(field, constant)))
            .toArray();
    }

    private Object read(final Field field, final Object constant) {
        try {
            field.setAccessible(true);
            final Object value = field.get(constant);
            return value instanceof int[] ints ? Arrays.toString(ints) : value;
        } catch (final IllegalAccessException exception) {
            throw new IllegalStateException(exception);
        }
    }

    enum MissingConstant {
        FIRST,
        SECOND;

        private String label;
    }

    enum UnknownConstant {
        FIRST,
        SECOND;

        private String label;
    }

    enum UnknownProperty {
        FIRST;

        private String label;
    }

    enum DifferentProperties {
        FIRST,
        SECOND;

        private String label;
        private int order;
    }

    enum FinalProperty {
        FIRST;

        private final String label = "fixed";
    }

    enum WithoutFile {
        FIRST
    }
}
