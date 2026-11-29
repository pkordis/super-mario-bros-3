package house.x1337.app.smb3.enumeration;

import house.x1337.app.smb3.game.object.level.LevelObject;
import house.x1337.app.smb3.game.object.level.LevelObjectType;
import house.x1337.app.smb3.game.object.level.block.GiantBrickBlock;
import house.x1337.app.smb3.game.object.level.block.GiantEmptyBlock;
import house.x1337.app.smb3.game.object.level.dispenser.goombapipe.GoombaPipe;
import house.x1337.app.smb3.game.object.level.enemy.goomba.goomba.Goomba;
import house.x1337.app.smb3.game.object.level.enemy.goomba.minigoomba.MiniGoomba;
import house.x1337.app.smb3.game.object.level.enemy.goomba.paragoomba.ParaGoomba;
import house.x1337.app.smb3.game.object.level.enemy.koopa.koopaparatroopa.KoopaParaTroopa;
import house.x1337.app.smb3.game.object.level.enemy.koopa.koopatroopa.KoopaTroopa;
import house.x1337.app.smb3.game.object.level.enemy.piranha.piranhaplant.PiranhaPlant;
import house.x1337.app.smb3.game.object.level.enemy.piranha.venusfiretrap.VenusFireTrap;
import house.x1337.app.smb3.game.object.level.projectile.PiranhaFireball;
import house.x1337.app.smb3.game.object.level.variant.ConfigurableVariant;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum LevelObjectTypeMultiTiled implements LevelObjectType {
    // Blocks
    BRICK_BLOCK("Brick Block (breakable)", GiantBrickBlock.class),
    EMPTY_BLOCK("Empty Block (solid/used)", GiantEmptyBlock.class),

    // Enemies
    GOOMBA("Goomba", Goomba.class),
    GOOMBA_PIPE_RIGHT_NORMAL("Goomba dispensed by pipe (from left to right)", GoombaPipe.class),
    KOOPA_PARATROOPA("Koopa Paratroopa", KoopaParaTroopa.class),
    KOOPA_TROOPA("Koopa Troopa", KoopaTroopa.class),
    PARA_GOOMBA("Para-Goomba", ParaGoomba.class),
    PIRANHA_PLANT("Piranha Plant", PiranhaPlant.class),
    VENUS_FIRE_TRAP("Venus Fire Trap", VenusFireTrap.class),

    // Projectiles
    MINI_GOOMBA("Mini-Goomba", MiniGoomba.class),
    PIRANHA_FIREBALL("Piranha Fireball", PiranhaFireball.class);

    private final boolean singleTiled = false;
    private final String label;
    private final Class<? extends LevelObject> instanceType;
    private final ConfigurableVariant.VariantData variantData = null;
}
