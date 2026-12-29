package house.x1337.app.smb3.game.object.level.block;

import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.game.engine.GameEngine;
import house.x1337.app.smb3.game.object.level.LevelObject;
import house.x1337.app.smb3.game.object.level.LevelObjectType;
import house.x1337.app.smb3.game.sprite.ColorVariantSprites;
import house.x1337.app.smb3.model.ImageResource;
import house.x1337.app.smb3.model.game.ColorVariant;
import house.x1337.app.smb3.model.game.Coordinates;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;

import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled.PRESSED_SWITCH_BLOCK;

@Getter
@Prototype
@RequiredArgsConstructor
public class PressedSwitchBlock implements LevelObject {
    private static final String PICTURE = "classpath:/sprites/object/block/switch/{variant}/pressed.png";

    private final LevelObjectType type = PRESSED_SWITCH_BLOCK;
    private final GameEngine gameEngine;
    private final Coordinates offset;

    @Setter
    private ColorVariant colorVariant = ColorVariant.DEFAULT;

    public ImageResource getImageResource() {
        return getBean(ColorVariantSprites.class).pictureOf(getType().getLabel(), PICTURE, colorVariant);
    }

    @Override
    public boolean isCollidable() {
        return false;
    }
}
