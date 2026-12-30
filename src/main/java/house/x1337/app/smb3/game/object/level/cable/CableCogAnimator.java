package house.x1337.app.smb3.game.object.level.cable;

import com.jme3.scene.Geometry;
import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.game.collision.StaticEnvironmentCollisionGrid;
import house.x1337.app.smb3.game.object.level.ColorVariantObjectAnimator;
import house.x1337.app.smb3.game.object.level.LevelObjectType;
import lombok.Getter;

import java.util.List;

import static house.x1337.app.smb3.enumeration.LevelObjectTypeSingleTiled.CABLE_COG;

/** Turns the cable cogs, four frames in a loop, in the layer each cog's tile is painted on. */
@Getter
@Singleton
public final class CableCogAnimator extends ColorVariantObjectAnimator<CableCogLevelObject> {
    private final List<LevelObjectType> supportedTypes = List.of(CABLE_COG);
    private final int ticksPerFrame = 8;
    private final String animationFramesPath = "classpath:/sprites/object/cable/cog/{variant}/frame_{0,3}.png";

    @Override
    protected Geometry findLayerGeometry(final CableCogLevelObject cog) {
        final StaticEnvironmentCollisionGrid grid = cog.getGameEngine().getCollisionGrid();
        if (grid == null) {
            return super.findLayerGeometry(cog);
        }
        return cog.getGameEngine()
            .findLayerGeometry(grid.getSourceLayerAt(cog.getOffset()))
            .orElseGet(() -> super.findLayerGeometry(cog));
    }
}
