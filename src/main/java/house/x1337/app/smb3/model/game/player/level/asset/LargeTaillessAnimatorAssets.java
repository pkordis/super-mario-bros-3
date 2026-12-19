package house.x1337.app.smb3.model.game.player.level.asset;

import com.jme3.texture.Texture;
import house.x1337.app.smb3.model.game.player.PlayerAnimatorAssetsMoving;

public interface LargeTaillessAnimatorAssets extends PlayerAnimatorAssetsMoving {
    Texture still();
    Texture skid();
    Texture duck();
    Texture slide();
    Texture jump();
    Texture fastJump();
    Texture[] somersault();
}
