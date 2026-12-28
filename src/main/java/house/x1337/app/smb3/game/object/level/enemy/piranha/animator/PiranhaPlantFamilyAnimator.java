package house.x1337.app.smb3.game.object.level.enemy.piranha.animator;

import com.jme3.scene.Geometry;
import com.jme3.texture.Texture;
import house.x1337.app.smb3.game.object.level.enemy.animator.EnemyAnimator;
import house.x1337.app.smb3.game.object.level.enemy.piranha.base.PiranhaPlantFamilyEnemy;
import house.x1337.app.smb3.model.game.enemy.EnemyAnimatorAssets;

import static com.jme3.material.RenderState.FaceCullMode.Off;
import static com.jme3.renderer.queue.RenderQueue.Bucket.Transparent;

public interface PiranhaPlantFamilyAnimator<A extends EnemyAnimatorAssets, E extends PiranhaPlantFamilyEnemy>
    extends
        EnemyAnimator<A, E> {
    Texture stemTexture(E enemy);

    default Geometry buildStemSprite(final E enemy) {
        final Geometry stem = fromTexture(enemy.getAssetManager(), stemTexture(enemy), enemy.getSpriteDimensions());
        // A plant hanging from a ceiling pipe flips the stem by negative Y scale, which reverses the winding.
        stem.getMaterial().getAdditionalRenderState().setFaceCullMode(Off);
        stem.setQueueBucket(Transparent);
        return stem;
    }
}
