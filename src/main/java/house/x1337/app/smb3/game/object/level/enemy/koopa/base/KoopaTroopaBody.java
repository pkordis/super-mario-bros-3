package house.x1337.app.smb3.game.object.level.enemy.koopa.base;

import house.x1337.app.smb3.game.object.level.enemy.base.SlotPredecessor;
import house.x1337.app.smb3.game.object.level.enemy.shellbearing.base.ShellBearingEnemyBody;
import house.x1337.app.smb3.model.game.WorldOffset;

import static house.x1337.app.smb3.GameConstants.PIXELS_TO_GAME_UNITS;

/** A Koopa's walking body: the shell-bearing enemy's, with the head bobbing a pixel down on every other frame. */
public interface KoopaTroopaBody extends ShellBearingEnemyBody, SlotPredecessor {
    int getWalkFrameIndex();

    @Override
    default WorldOffset spriteDrawOffset(final WorldOffset feetAnchor) {
        return ShellBearingEnemyBody.super.spriteDrawOffset(feetAnchor).plus(0f, -walkFrameBob(), 0f);
    }

    default float walkFrameBob() {
        return getWalkFrameIndex() % 2 == 0 ? 0f : PIXELS_TO_GAME_UNITS;
    }
}
