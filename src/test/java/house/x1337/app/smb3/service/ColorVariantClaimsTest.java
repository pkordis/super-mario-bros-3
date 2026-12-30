package house.x1337.app.smb3.service;

import house.x1337.app.smb3.enumeration.enemy.EnemyType;
import house.x1337.app.smb3.model.game.ColorVariant;
import house.x1337.app.smb3.model.game.ColorVariantKey;
import house.x1337.app.smb3.model.game.enemy.EnemyStamp;
import house.x1337.app.smb3.model.game.levelobject.ObjectStamp;
import house.x1337.app.smb3.model.repository.LevelObjectRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static house.x1337.app.smb3.enumeration.LevelObjectTypeMultiTiled.WOODEN_PLATFORM_FREE_FALL;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled.QUESTION_BLOCK;
import static house.x1337.app.smb3.enumeration.enemy.EnemyType.GOOMBA_NORMAL;
import static house.x1337.app.smb3.enumeration.enemy.EnemyType.GOOMBA_RED;
import static house.x1337.app.smb3.enumeration.enemy.EnemyType.HAMMER_BRO;
import static house.x1337.app.smb3.model.game.ColorVariant.ATTRIBUTE;
import static house.x1337.app.smb3.model.game.ColorVariantKey.Kind.ENEMY;
import static house.x1337.app.smb3.model.game.ColorVariantKey.Kind.LEVEL_OBJECT;
import static house.x1337.app.smb3.model.game.ColorVariantKey.Kind.OBJECT_STAMP;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** No two stamps of one type and mode share a color variant: the claims name the holder of one, and the free ones. */
class ColorVariantClaimsTest {
    private static final ColorVariantKey NORMAL_GOOMBA = new ColorVariantKey(ENEMY, GOOMBA_NORMAL.name());
    private static final ColorVariantKey LEAF_BLOCKS = new ColorVariantKey(
        LEVEL_OBJECT,
        QUESTION_BLOCK.name(),
        Map.of("reward", "SUPER_LEAF")
    );

    private final EnemyStampService enemyStampService = mock(EnemyStampService.class);
    private final ObjectStampService objectStampService = mock(ObjectStampService.class);
    private final LevelObjectService levelObjectService = mock(LevelObjectService.class);
    private final ColorVariantClaims claims = new ColorVariantClaims(
        enemyStampService,
        objectStampService,
        levelObjectService
    );

    @BeforeEach
    void prepare() {
        when(enemyStampService.findAll()).thenReturn(List.of(
            enemy("goomba-0", GOOMBA_NORMAL, 0, "Goomba"),
            enemy("goomba-1", GOOMBA_NORMAL, 1, "Dark Goomba"),
            enemy("red-goomba", GOOMBA_RED, 0, "Red Goomba"),
            EnemyStamp.builder().id("hammer").enemyType(HAMMER_BRO).build()
        ));
        when(objectStampService.findAll()).thenReturn(List.of(ObjectStamp.builder()
            .id("platform")
            .objectType(WOODEN_PLATFORM_FREE_FALL)
            .data(Map.of(ATTRIBUTE, 0))
            .build()));
        when(levelObjectService.findAll()).thenReturn(List.of(
            LevelObjectRecord.builder()
                .id(1037)
                .type(QUESTION_BLOCK.name())
                .colorVariant(2)
                .data(Map.of("reward", "SUPER_LEAF"))
                .build(),
            LevelObjectRecord.builder().id(1040).type(null).data(new HashMap<>()).build()
        ));
    }

    @Test
    @DisplayName("A variant held by another stamp of the same type and mode names that stamp")
    void theHolderIsNamed() {
        // Execute & Verify
        assertThat(claims.findHolder(NORMAL_GOOMBA, new ColorVariant(1), null)).hasValue("Dark Goomba");
        assertThat(claims.findHolder(LEAF_BLOCKS, new ColorVariant(2), null))
            .hasValueSatisfying(name -> assertThat(name).contains("#1037"));
    }

    @Test
    @DisplayName("A stamp keeps its own variant, and the same variant of another type or mode is free")
    void ownAndOtherKeysAreFree() {
        // Execute & Verify
        assertThat(claims.findHolder(NORMAL_GOOMBA, new ColorVariant(1), "goomba-1")).isEmpty();
        assertThat(claims.findHolder(new ColorVariantKey(ENEMY, GOOMBA_RED.name()), new ColorVariant(1), null))
            .isEmpty();
        assertThat(claims.findHolder(new ColorVariantKey(OBJECT_STAMP, WOODEN_PLATFORM_FREE_FALL.name()), new ColorVariant(1),
            null)).isEmpty();
    }

    @Test
    @DisplayName("Level objects of one type hold variants apart when their data differs, and alike when it differs "
        + "only in form")
    void levelObjectDataIsPartOfTheKey() {
        // Prepare
        final ColorVariantKey coinBlocks = new ColorVariantKey(LEVEL_OBJECT, QUESTION_BLOCK.name(), Map.of(
            "reward",
            "COIN"
        ));
        final ColorVariantKey leafBlocksAsTyped = new ColorVariantKey(LEVEL_OBJECT, QUESTION_BLOCK.name(), Map.of(
            " reward ",
            " SUPER_LEAF "
        ));

        // Execute & Verify
        assertThat(claims.findHolder(coinBlocks, new ColorVariant(2), null)).isEmpty();
        assertThat(claims.findFree(coinBlocks)).hasSize(16);
        assertThat(claims.findHolder(leafBlocksAsTyped, new ColorVariant(2), null)).isPresent();
    }

    @Test
    @DisplayName("The free variants of a type and mode are the others, in number order; map NPCs and unclassified "
        + "level objects hold none")
    void theFreeVariants() {
        // Execute
        final List<ColorVariant> free = claims.findFree(NORMAL_GOOMBA);

        // Verify
        assertThat(free).hasSize(14).startsWith(new ColorVariant(2)).doesNotContain(ColorVariant.DEFAULT);
        assertThat(claims.findFree(new ColorVariantKey(ENEMY, HAMMER_BRO.name()))).hasSize(16);
    }

    private EnemyStamp enemy(final String id, final EnemyType type, final int variant, final String description) {
        return EnemyStamp.builder()
            .id(id)
            .enemyType(type)
            .description(description)
            .data(Map.of(ATTRIBUTE, variant))
            .build();
    }
}
