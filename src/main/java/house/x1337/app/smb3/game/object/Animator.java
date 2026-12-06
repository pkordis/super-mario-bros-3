package house.x1337.app.smb3.game.object;

import house.x1337.app.smb3.annotation.Singleton;
import house.x1337.app.smb3.enumeration.WorldMapObjectTypeSingleTiled;
import house.x1337.app.smb3.game.object.map.WorldMapObjectAnimator;
import house.x1337.app.smb3.game.object.level.AnimatableLevelObject;
import house.x1337.app.smb3.game.object.level.LevelObjectType;
import house.x1337.app.smb3.game.object.level.LevelSceneObjectAnimator;
import house.x1337.app.smb3.util.CastCapable;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ListableBeanFactory;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;

public interface Animator {
    void reset();

    /**
     * The one place every animator bean is discovered, whichever family it belongs to. Families are
     * selected by subtype, because they are reset at different moments: the level scene's tile-bound
     * {@link LevelSceneObjectAnimator}s when the collision grid is (re)built, which is also when they are
     * re-registered, the enemy animators when the enemy world is set up, and the {@link WorldMapObjectAnimator}s
     * when the world map is built. Resetting one family at another's moment would undo a registration that had just
     * been made.
     */
    @Singleton
    @RequiredArgsConstructor
    class Registry implements CastCapable {
        private final ListableBeanFactory beanFactory;
        @Getter(lazy = true)
        private final List<? extends Animator> all = findAll();
        @Getter(lazy = true)
        private final Map<LevelObjectType, LevelSceneObjectAnimator<AnimatableLevelObject>> allMapped =
            findAllMapped();
        @Getter(lazy = true)
        private final Map<WorldMapObjectTypeSingleTiled, WorldMapObjectAnimator> worldMapObjectAnimatorsByType =
            findWorldMapObjectAnimatorsByType();

        public void resetAll(final Class<? extends Animator> family) {
            getAll(family).forEach(Animator::reset);
        }

        public <A extends Animator> List<A> getAll(final Class<A> family) {
            return getAll()
                .stream()
                .filter(family::isInstance)
                .map(family::cast)
                .toList();
        }

        public List<LevelSceneObjectAnimator<AnimatableLevelObject>> getLevelSceneObjectAnimators() {
            return getAll()
                .stream()
                .filter(LevelSceneObjectAnimator.class::isInstance)
                .map(this::<LevelSceneObjectAnimator<AnimatableLevelObject>>checkedCast)
                .toList();
        }

        public LevelSceneObjectAnimator<AnimatableLevelObject> findSuitableLevelSceneObjectAnimator(
            final LevelObjectType animatableObjectType
        ) {
            final LevelSceneObjectAnimator<AnimatableLevelObject> animator = getAllMapped().get(animatableObjectType);
            if (animator == null) {
                throw new IllegalStateException(
                    "No suitable LevelSceneObjectAnimator found for type " + animatableObjectType
                );
            }
            return animator;
        }

        public List<WorldMapObjectAnimator> getWorldMapObjectAnimators() {
            return getAll(WorldMapObjectAnimator.class);
        }

        public WorldMapObjectAnimator findSuitableWorldMapObjectAnimator(final WorldMapObjectTypeSingleTiled type) {
            final WorldMapObjectAnimator animator = getWorldMapObjectAnimatorsByType().get(type);
            if (animator == null) {
                throw new IllegalStateException("No suitable WorldMapObjectAnimator found for type " + type);
            }
            return animator;
        }

        private Map<LevelObjectType, LevelSceneObjectAnimator<AnimatableLevelObject>> findAllMapped() {
            final Map<LevelObjectType, LevelSceneObjectAnimator<AnimatableLevelObject>> map = new HashMap<>();
            for (final LevelSceneObjectAnimator<AnimatableLevelObject> animator : getLevelSceneObjectAnimators()) {
                for (final LevelObjectType supportedType : animator.getSupportedTypes()) {
                    map.put(supportedType, animator);
                }
            }
            return map;
        }

        private Map<WorldMapObjectTypeSingleTiled, WorldMapObjectAnimator> findWorldMapObjectAnimatorsByType() {
            final Map<WorldMapObjectTypeSingleTiled, WorldMapObjectAnimator> map =
                new EnumMap<>(WorldMapObjectTypeSingleTiled.class);
            for (final WorldMapObjectAnimator animator : getWorldMapObjectAnimators()) {
                for (final WorldMapObjectTypeSingleTiled supportedType : animator.getSupportedTypes()) {
                    map.put(supportedType, animator);
                }
            }
            return map;
        }

        private List<? extends Animator> findAll() {
            final ListableBeanFactory beanFactory = getBean(Registry.class).beanFactory;
            assert beanFactory != null;
            return beanFactory
                .getBeansOfType(Animator.class)
                .values()
                .stream()
                .map(this::<Animator>checkedCast)
                .toList();
        }
    }
}
