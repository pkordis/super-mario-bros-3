package house.x1337.app.smb3.game.sprite;

import static house.x1337.app.smb3.bean.StaticBeanFactory.getBean;

public interface SpriteSetAware {
    /** @return the path to load for the sprite at {@code path} in the sprite set in use */
    default String resolveSpritePath(final String path) {
        final SpriteSet spriteSet = getBean(SpriteSet.class);
        return spriteSet == null ? path : spriteSet.resolve(path);
    }
}
