package house.x1337.app.smb3.game.object.level.enemy.boomboom;

/** Where Boom Boom is in his fight; each stomp moves it on to the next attack, and the last one to his death. */
public enum BoomBoomPhase {
    BALL,
    DYING,
    FINAL_ATTACK,
    HOLDING,
    PRIMARY_ATTACK,
    SECONDARY_ATTACK,
    WAITING
}