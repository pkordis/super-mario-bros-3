package house.x1337.app.smb3.ui.editor.level.levelobject.palette;

import house.x1337.app.smb3.annotation.Prototype;
import house.x1337.app.smb3.enumeration.LevelSceneLayerType;
import house.x1337.app.smb3.model.game.levelobject.ObjectStamp;
import house.x1337.app.smb3.ui.editor.level.enemy.palette.EnemyTilesAssembler;
import house.x1337.app.smb3.ui.editor.level.palette.LayerGatedToggleButton;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.awt.Insets;

import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;
import static house.x1337.app.smb3.enumeration.LevelSceneLayerType.NON_PLAYABLE_CHARACTERS;

/** An Objects palette entry: one whole object stamp, placed on the NPC layer. */
@Getter
@Prototype
@AllArgsConstructor
public class ObjectButton extends LayerGatedToggleButton {
    private final EnemyTilesAssembler enemyTilesAssembler = getBean(EnemyTilesAssembler.class);
    private ObjectStamp stamp;

    public static ObjectButton fromStamp(final ObjectStamp stamp) {
        final ObjectButton button = getBean(ObjectButton.class, stamp);
        button.setMargin(new Insets(2, 2, 2, 2));
        button.show(stamp);
        return button;
    }

    public void show(final ObjectStamp shown) {
        this.stamp = shown;
        setThumbnail(enemyTilesAssembler.toIcon(shown));
        setBaseTooltip("%s - %d x %d tiles, anchored at row %d, column %d".formatted(
            shown.getObjectType().getLabel(),
            shown.getColumns(),
            shown.getRows(),
            shown.getRenderingStarter().y(),
            shown.getRenderingStarter().x()
        ));
    }

    @Override
    public LevelSceneLayerType getOwningLayer() {
        return NON_PLAYABLE_CHARACTERS;
    }
}
