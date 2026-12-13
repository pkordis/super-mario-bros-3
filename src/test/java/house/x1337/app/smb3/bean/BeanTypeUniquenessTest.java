package house.x1337.app.smb3.bean;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Beans are looked up by their class, so no bean class may extend another one. */
class BeanTypeUniquenessTest {
    private static final String BASE_PACKAGE = "house.x1337.app.smb3";

    @Test
    @DisplayName("No bean class extends another bean class")
    void noBeanClassExtendsAnother() throws ClassNotFoundException {
        // Prepare
        final List<Class<?>> beanTypes = new ArrayList<>();
        for (final BeanDefinition definition : new ClassPathScanningCandidateComponentProvider(true)
            .findCandidateComponents(BASE_PACKAGE)) {
            beanTypes.add(Class.forName(definition.getBeanClassName()));
        }

        // Execute
        final List<String> clashes = new ArrayList<>();
        for (final Class<?> beanType : beanTypes) {
            for (final Class<?> other : beanTypes) {
                if (beanType != other && beanType.isAssignableFrom(other)) {
                    clashes.add(other.getName() + " extends " + beanType.getName());
                }
            }
        }

        // Verify
        assertThat(beanTypes).as("Bean classes found").isNotEmpty();
        assertThat(clashes).isEmpty();
    }
}
