package house.x1337.app.smb3.game.object.level.enemy.rotodisc.animator;

import com.jme3.texture.Texture;
import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.game.object.level.enemy.animator.EnemyAnimator;
import house.x1337.app.smb3.game.object.level.enemy.animator.EnemyLook;
import house.x1337.app.smb3.game.object.level.enemy.rotodisc.RotoDisc;
import house.x1337.app.smb3.model.game.enemy.asset.RotoDiscAnimatorAssets;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.HashMap;
import java.util.Map;

import static house.x1337.app.smb3.enumeration.PlayerMode.FIRE;

@Getter
@Singleton
@RequiredArgsConstructor
public final class RotoDiscAnimator implements EnemyAnimator<RotoDiscAnimatorAssets, RotoDisc> {
    private final String framesPath = "rotodisc";
    private final Class<RotoDiscAnimatorAssets> assetsType = RotoDiscAnimatorAssets.class;
    private final Map<EnemyLook, RotoDiscAnimatorAssets> assetsByLook = new HashMap<>();

    /** The first colour is the closest player's suit's, as the player's own colours are borrowed. */
    @Override
    public Texture frameTexture(final RotoDisc disc) {
        final RotoDiscAnimatorAssets assets = assetsFor(disc);
        final Texture[] frames = switch (disc.colourIndex()) {
            case 0 -> isClosestPlayerOnFire(disc) ? assets.fireSuit() : assets.suit();
            case 1 -> assets.red();
            case 2 -> assets.cyan();
            default -> assets.orange();
        };
        return frames[disc.frameIndex()];
    }

    private boolean isClosestPlayerOnFire(final RotoDisc disc) {
        return disc.getCollisionGrid()
            .findClosestPlayerTo(disc.getPosition().x(), disc.getPosition().y())
            .map(player -> player.getMode() == FIRE)
            .orElse(false);
    }
}
