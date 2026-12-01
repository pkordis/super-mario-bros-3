package house.x1337.app.smb3.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;

import static java.lang.annotation.ElementType.TYPE;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

/**
 * An enum whose constants' properties are read from {@code game-enums/<fully qualified name>.json} at start-up
 * instead of being passed to a constructor. See {@code kb/game-enums.md}.
 */
@Documented
@Target(TYPE)
@Retention(RUNTIME)
public @interface GameEnum {
}
