package house.x1337.app.smb3.game.engine;

import house.x1337.app.smb3.annotation.Prototype;
import lombok.Getter;

@Getter
@Prototype
public final class LevelFrameCounter {
    private int ticks;

    public void tick() {
        ticks++;
    }

    public void reset() {
        ticks = 0;
    }
}
