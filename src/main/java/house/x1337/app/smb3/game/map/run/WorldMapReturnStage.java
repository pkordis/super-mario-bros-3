package house.x1337.app.smb3.game.map.run;

/**
 * The stages of {@link WorldMapReturn}. {@link #next()} gives the stage that follows: a clear runs from
 * {@link #WAIT_BEFORE_THE_CLEAR_EFFECT}, a death from {@link #SKID_BACK}, and both end with the march, the last wait
 * and {@link #OVER}.
 */
public enum WorldMapReturnStage {
    BONUSES,
    CLEAR_EFFECT,
    LAST_WAIT,
    LOCKS,
    MARCH,
    OVER,
    SKID_BACK,
    WAIT_BEFORE_THE_CLEAR_EFFECT,
    WAIT_BEFORE_THE_MARCH;

    public WorldMapReturnStage next() {
        return switch (this) {
            case WAIT_BEFORE_THE_CLEAR_EFFECT -> CLEAR_EFFECT;
            case CLEAR_EFFECT -> LOCKS;
            case LOCKS -> BONUSES;
            case BONUSES -> WAIT_BEFORE_THE_MARCH;
            case WAIT_BEFORE_THE_MARCH, SKID_BACK -> MARCH;
            case MARCH -> LAST_WAIT;
            case LAST_WAIT -> OVER;
            case OVER -> throw new IllegalStateException(this + " is the last stage");
        };
    }
}
