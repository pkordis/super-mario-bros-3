package house.x1337.app.smb3.game.player.level.animator;

import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.enumeration.PlayerMode;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.model.game.player.PlayerIdentity;
import house.x1337.app.smb3.model.game.player.level.asset.NormalAnimatorAssets;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import static house.x1337.app.smb3.enumeration.PlayerMode.NORMAL;

@Getter
@Prototype
@RequiredArgsConstructor
public final class NormalAnimator extends LargeTaillessAnimator<NormalAnimatorAssets> {
    private final PlayerMode mode = NORMAL;
    private final GameEngine gameEngine;
    private final PlayerIdentity identity;
}
