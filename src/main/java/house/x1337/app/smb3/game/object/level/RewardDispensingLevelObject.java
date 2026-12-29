package house.x1337.app.smb3.game.object.level;

import house.x1337.app.smb3.enumeration.ItemType;
import house.x1337.app.smb3.enumeration.RewardDispenseSide;
import house.x1337.app.smb3.enumeration.SuperMushroomType;
import house.x1337.app.smb3.game.object.level.reward.FireFlower;
import house.x1337.app.smb3.game.object.level.reward.Starman;
import house.x1337.app.smb3.game.object.level.reward.SuperLeaf;
import house.x1337.app.smb3.game.object.level.reward.SuperMushroom;
import house.x1337.app.smb3.game.object.level.reward.motion.FireFlowerMotionManager;
import house.x1337.app.smb3.game.object.level.reward.motion.StarmanMotionManager;
import house.x1337.app.smb3.game.object.level.reward.motion.SuperLeafMotionManager;
import house.x1337.app.smb3.game.object.level.reward.motion.SuperMushroomMotionManager;
import house.x1337.app.smb3.game.object.level.variant.SuperMushroomVariantData;
import house.x1337.app.smb3.game.player.level.LevelScenePlayer;
import house.x1337.app.smb3.model.game.ColorVariant;

import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.ItemType.COIN;
import static house.x1337.app.smb3.enumeration.ItemType.ONE_UP_MUSHROOM;
import static house.x1337.app.smb3.enumeration.ItemType.STARMAN;
import static house.x1337.app.smb3.enumeration.ItemType.SWITCH_BLOCK;
import static house.x1337.app.smb3.enumeration.RewardDispenseSide.BELOW;
import static house.x1337.app.smb3.enumeration.SoundEffect.POWER_UP_BLOCK;
import static house.x1337.app.smb3.enumeration.SuperMushroomType.GROWING_CAPABLE;
import static house.x1337.app.smb3.enumeration.SuperMushroomType.LIFE_AWARDING_GREEN;
import static org.slf4j.LoggerFactory.getLogger;

public interface RewardDispensingLevelObject extends LevelObject {
    ColorVariant getColorVariant();
    ItemType getReward();
    void onCoinDispensed(LevelScenePlayer levelScenePlayer);
    void onSwitchBlockDispensed(LevelScenePlayer levelScenePlayer);

    default void dispenseReward(
        final LevelScenePlayer levelScenePlayer,
        final RewardDispenseSide side
    ) {
        if (levelScenePlayer.isSmall() && getReward().isNoneOf(COIN, ONE_UP_MUSHROOM, STARMAN, SWITCH_BLOCK)) {
            onSuperMushroomDispensed(levelScenePlayer, GROWING_CAPABLE, side);
            return;
        }

        switch (getReward()) {
            case COIN:
                onCoinDispensed(levelScenePlayer);
                break;
            case FIRE_FLOWER:
                onFireFlowerDispensed(levelScenePlayer, side);
                break;
            case SUPER_LEAF:
                onSuperLeafDispensed(levelScenePlayer, side);
                break;
            case SUPER_MUSHROOM:
                onSuperMushroomDispensed(levelScenePlayer, GROWING_CAPABLE, side);
                break;
            case ONE_UP_MUSHROOM:
                onSuperMushroomDispensed(levelScenePlayer, LIFE_AWARDING_GREEN, side);
                break;
            case STARMAN:
                onStarmanDispensed(levelScenePlayer, side);
                break;
            case SWITCH_BLOCK:
                onSwitchBlockDispensed(levelScenePlayer);
                break;
            default:
                getLogger(getClass()).warn("Unhandled Reward Type: {}", getReward());
                break;
        }
    }

    /**
     * Dispenses a super leaf. It makes no sound of its own: what struck the block (the player's head, a kicked
     * shell) plays the bump, and that bump is the leaf's sound.
     */
    default void onSuperLeafDispensed(
        final LevelScenePlayer levelScenePlayer,
        final RewardDispenseSide side
    ) {
        final SuperLeaf superLeaf = getBean(
            SuperLeaf.class,
            levelScenePlayer.getGameEngine(),
            getOffset()
        );
        superLeaf.wear(getColorVariant());
        if (side == BELOW) {
            superLeaf.dropOutOfTheBlockBelow();
        }
        getBean(SuperLeafMotionManager.class).spawn(superLeaf);
    }

    /** Dispenses a Fire Flower, which rises out of the block like a mushroom. */
    default void onFireFlowerDispensed(
        final LevelScenePlayer levelScenePlayer,
        final RewardDispenseSide side
    ) {
        final FireFlower fireFlower = getBean(FireFlower.class, levelScenePlayer.getGameEngine(), getOffset());
        fireFlower.wear(getColorVariant());
        if (side == BELOW) {
            fireFlower.dropOutOfTheBlockBelow();
        }
        getBean(FireFlowerMotionManager.class).spawn(fireFlower);
        getSoundPlayer().play(POWER_UP_BLOCK);
    }

    /** Dispenses a star. It is never swapped for a mushroom, whatever the player's size. */
    default void onStarmanDispensed(
        final LevelScenePlayer levelScenePlayer,
        final RewardDispenseSide side
    ) {
        final Starman starman = getBean(
            Starman.class,
            levelScenePlayer.getGameEngine(),
            getOffset()
        );
        starman.wear(getColorVariant());
        if (side == BELOW) {
            starman.dropOutOfTheBlockBelow();
        }
        getBean(StarmanMotionManager.class).spawn(starman);
        getSoundPlayer().play(POWER_UP_BLOCK);
    }

    default void onSuperMushroomDispensed(
        final LevelScenePlayer levelScenePlayer,
        final SuperMushroomType superMushroomType,
        final RewardDispenseSide side
    ) {
        final LevelObjectType levelObjectType = superMushroomType.asLevelObjectType();
        final LevelObject levelObject = getBean(
            levelObjectType.getInstanceType(),
            levelScenePlayer.getGameEngine(),
            getOffset()
        );
        if (levelObject instanceof SuperMushroom superMushroom) {
            superMushroom.configure((SuperMushroomVariantData) levelObjectType.getVariantData());
            superMushroom.wear(getColorVariant());
            if (side == BELOW) {
                superMushroom.dropOutOfTheBlockBelow();
            }
            getBean(SuperMushroomMotionManager.class).spawn(superMushroom);
            getSoundPlayer().play(POWER_UP_BLOCK);
        } else {
            throw new IllegalStateException("The mushroom dispensed must be an instance of SuperMushroom");
        }
    }
}
