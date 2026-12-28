package house.x1337.app.smb3.model.game.player;

import com.jme3.texture.Texture;

public interface PlayerAnimatorAssetsMoving extends PlayerAnimatorAssets {
    Texture faceForward();
    Texture[] hold();
    Texture kick();
    Texture[] walk();
    Texture[] run();
    Texture[] swimStroke();
    Texture[] swimIdle();
}
