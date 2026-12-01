package house.x1337.app.smb3.enumeration;

import house.x1337.app.smb3.annotation.GameEnum;
import house.x1337.app.smb3.enumeration.resource.LevelCompletionCardImageResource;
import lombok.Getter;
import lombok.experimental.Accessors;

import java.util.Arrays;

@Getter
@GameEnum
public enum LevelCompletionCardType {
    MUSHROOM,
    FLOWER,
    STAR;

    @Getter(lazy = true)
    @Accessors(fluent = true)
    private final LevelCompletionCardImageResource asResource = initResource();

    private String levelSpritePath;
    private String statusBarPath;

    private LevelCompletionCardImageResource initResource() {
        return Arrays.stream(LevelCompletionCardImageResource.values())
            .filter(r -> r.getCard() == this)
            .findFirst()
            .orElse(null);
    }
}
