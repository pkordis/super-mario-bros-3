package house.x1337.app.smb3.enumeration;

import house.x1337.app.smb3.annotation.GameEnum;
import house.x1337.app.smb3.util.EnumValuesMatcher;
import lombok.Getter;

@Getter
@GameEnum
public enum PipePortalType implements EnumValuesMatcher<PipePortalType> {
    IN,
    OUT,
    IN_AND_OUT;

    private String label;
    private String shortLabel;

    public boolean isEnterable() {
        return isAnyOf(IN, IN_AND_OUT);
    }

    public boolean isExitable() {
        return isAnyOf(OUT, IN_AND_OUT);
    }
}
