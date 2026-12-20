package house.x1337.app.smb3.enumeration.enemy;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** The Podoboo's colours: those of a fortress, of the final castle, or of the giant hand trap. */
@Getter
@RequiredArgsConstructor
public enum PodobooMode implements EnemyMode {
    CASTLE("castle"),
    FORTRESS("fortress"),
    HAND_TRAP("hand_trap");

    private final String framesFolder;
}
