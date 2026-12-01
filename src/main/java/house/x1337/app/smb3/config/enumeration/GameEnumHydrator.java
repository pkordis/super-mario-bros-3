package house.x1337.app.smb3.config.enumeration;

import house.x1337.app.smb3.annotation.GameEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.AnnotatedBeanDefinition;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.JsonNodeType;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Sets the properties of every {@link GameEnum} constant from its JSON file. Each constant is a root attribute of the
 * file, holding one attribute per property; every constant must be there, with the same properties. A property that
 * is not a string, a number, a boolean, an array, a {@code Class} (by name) or an enum of its own type (by name) is
 * written as {@code "<class name>#<public static field>"}, such as {@code "java.awt.Color#RED"}.
 * See {@code kb/game-enums.md}.
 */
@Slf4j
public final class GameEnumHydrator {
    private static final String BASE_PACKAGE = "house.x1337.app.smb3";
    private static final String DIRECTORY = "game-enums/";
    private static final char MEMBER_SEPARATOR = '#';

    private final JsonMapper jsonMapper = JsonMapper.builder().build();
    private final ClassLoader classLoader = GameEnumHydrator.class.getClassLoader();

    public void hydrateAll() {
        final List<Class<?>> types = findGameEnums();
        types.forEach(this::hydrate);
        log.info("Hydrated {} game enums.", types.size());
    }

    public List<Class<?>> findGameEnums() {
        final ClassPathScanningCandidateComponentProvider scanner = new ClassPathScanningCandidateComponentProvider(
            false
        ) {
            @Override
            protected boolean isCandidateComponent(final AnnotatedBeanDefinition beanDefinition) {
                return beanDefinition.getMetadata().isIndependent();
            }
        };
        scanner.addIncludeFilter(new AnnotationTypeFilter(GameEnum.class));
        final List<Class<?>> types = new ArrayList<>();
        for (final BeanDefinition candidate : scanner.findCandidateComponents(BASE_PACKAGE)) {
            final Class<?> type = loadClass(candidate.getBeanClassName(), false);
            if (!type.isEnum()) {
                throw new IllegalStateException(type.getName() + " is a @GameEnum but not an enum.");
            }
            types.add(type);
        }
        return types;
    }

    public void hydrate(final Class<?> type) {
        final String resource = resourceOf(type);
        final JsonNode root = read(resource);
        final Object[] constants = type.getEnumConstants();
        assertEveryConstantIsListed(resource, root, constants);

        Set<String> properties = null;
        for (final Object constant : constants) {
            final String name = ((Enum<?>) constant).name();
            final JsonNode values = root.get(name);
            final Set<String> names = new LinkedHashSet<>(values.propertyNames());
            if (properties == null) {
                properties = names;
            } else if (!properties.equals(names)) {
                throw failure(resource, name + " has the properties " + names + ", the others " + properties);
            }
            for (final Map.Entry<String, JsonNode> property : values.properties()) {
                final Field field = fieldOf(resource, type, property.getKey());
                set(resource, field, constant, toValue(resource, field, property.getValue()));
            }
        }
    }

    public String resourceOf(final Class<?> type) {
        return DIRECTORY + type.getName().replace('$', '.') + ".json";
    }

    private JsonNode read(final String resource) {
        try (InputStream input = classLoader.getResourceAsStream(resource)) {
            if (input == null) {
                throw failure(resource, "the file is missing");
            }
            return jsonMapper.readTree(input);
        } catch (final IOException exception) {
            throw new UncheckedIOException("Could not read " + resource, exception);
        }
    }

    private void assertEveryConstantIsListed(final String resource, final JsonNode root, final Object[] constants) {
        if (!root.isObject()) {
            throw failure(resource, "the root is not an object");
        }
        final Set<String> listed = new LinkedHashSet<>(root.propertyNames());
        for (final Object constant : constants) {
            final String name = ((Enum<?>) constant).name();
            if (!listed.remove(name)) {
                throw failure(resource, name + " is missing");
            }
        }
        if (!listed.isEmpty()) {
            throw failure(resource, "no constant is named " + listed);
        }
    }

    private Field fieldOf(final String resource, final Class<?> type, final String name) {
        final Field field;
        try {
            field = type.getDeclaredField(name);
        } catch (final NoSuchFieldException exception) {
            throw failure(resource, type.getSimpleName() + " has no property " + name);
        }
        final int modifiers = field.getModifiers();
        if (Modifier.isStatic(modifiers) || Modifier.isFinal(modifiers)) {
            throw failure(resource, name + " must be an instance field that is not final");
        }
        return field;
    }

    private Object toValue(final String resource, final Field field, final JsonNode node) {
        final Class<?> type = field.getType();
        if (node.isNull()) {
            if (type.isPrimitive()) {
                throw failure(resource, field.getName() + " cannot be null");
            }
            return null;
        }
        if (type == Class.class) {
            return loadClass(node.asString(), false);
        }
        if (type != String.class && node.getNodeType() == JsonNodeType.STRING
            && node.asString().indexOf(MEMBER_SEPARATOR) > 0) {
            return memberValue(resource, field, node.asString());
        }
        return jsonMapper.treeToValue(node, jsonMapper.constructType(field.getGenericType()));
    }

    private Object memberValue(final String resource, final Field field, final String reference) {
        final int separator = reference.indexOf(MEMBER_SEPARATOR);
        final Class<?> owner = loadClass(reference.substring(0, separator), true);
        final Object value;
        try {
            value = owner.getField(reference.substring(separator + 1)).get(null);
        } catch (final ReflectiveOperationException exception) {
            throw failure(resource, reference + " is not a public static field");
        }
        if (value != null && !field.getType().isInstance(value)) {
            throw failure(resource, reference + " is not a " + field.getType().getSimpleName());
        }
        return value;
    }

    private void set(final String resource, final Field field, final Object constant, final Object value) {
        try {
            field.setAccessible(true);
            field.set(constant, value);
        } catch (final IllegalAccessException | IllegalArgumentException exception) {
            throw failure(resource, "could not set " + field.getName() + ": " + exception.getMessage());
        }
    }

    private Class<?> loadClass(final String name, final boolean initialize) {
        try {
            return Class.forName(name, initialize, classLoader);
        } catch (final ClassNotFoundException exception) {
            throw new IllegalStateException("No class " + name, exception);
        }
    }

    private IllegalStateException failure(final String resource, final String reason) {
        return new IllegalStateException(resource + ": " + reason);
    }
}
