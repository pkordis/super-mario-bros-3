package house.x1337.app.smb3.enumeration.enemy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.Arrays;

import static house.x1337.app.smb3.enumeration.GameContext.LEVEL_SCENE;
import static house.x1337.app.smb3.enumeration.GameContext.WORLD_MAP;
import static org.assertj.core.api.Assertions.assertThat;

class EnemyTypeGameContextTest {

    @ParameterizedTest
    @EnumSource(EnemyType.class)
    @DisplayName("A type has one context: a level scene enemy has a level object type and a mode, a map NPC neither")
    void aTypeBelongsToOneContext(final EnemyType type) {
        // Execute & Verify
        assertThat(type.getContext()).as("%s belongs somewhere", type).isNotNull();
        if (type.belongsTo(LEVEL_SCENE)) {
            assertThat(type.getLevelObjectType()).as("%s in a level scene", type).isNotNull();
            assertThat(type.getMode()).as("%s in a level scene", type).isNotNull();
        } else {
            assertThat(type.getLevelObjectType()).as("%s on a world map", type).isNull();
            assertThat(type.getMode()).as("%s on a world map", type).isNull();
        }
    }

    @Test
    @DisplayName("The world map NPC types")
    void theWorldMapTypes() {
        // Execute
        final EnemyType[] worldMapTypes = Arrays.stream(EnemyType.values())
            .filter(type -> type.belongsTo(WORLD_MAP))
            .toArray(EnemyType[]::new);

        // Verify
        assertThat(worldMapTypes).extracting(EnemyType::getLabel).containsExactly(
            "Airship",
            "Battleship",
            "Boomerang Bro",
            "Canoe",
            "Coin ship",
            "Fire Bro",
            "Hammer Bro",
            "Hammer Bro Variant",
            "Help bubble",
            "Lock / Gate",
            "Piranha plant (map)",
            "N-Spade",
            "Sledge Bro",
            "Tank",
            "White toad house"
        );
    }

    @Test
    @DisplayName("Every enemy that existed before the world map NPCs stays a level scene enemy")
    void theLevelTypes() {
        // Execute & Verify
        assertThat(Arrays.stream(EnemyType.values()).filter(type -> type.belongsTo(LEVEL_SCENE)))
            .hasSize(24)
            .contains(
                EnemyType.BOOMERANG_BROTHER_BLUE,
                EnemyType.BUZZY_BEETLE,
                EnemyType.DRY_BONES,
                EnemyType.BOOMERANG_BROTHER_GREEN,
                EnemyType.GOOMBA_NORMAL,
                EnemyType.GOOMBA_PIPE_RIGHT,
                EnemyType.HAMMER_BROTHER,
                EnemyType.PODOBOO,
                EnemyType.PODOBOO_CASTLE,
                EnemyType.PODOBOO_HAND_TRAP,
                EnemyType.ROTO_DISC,
                EnemyType.VENUS_FIRE_TRAP_RED
            );
    }
}
