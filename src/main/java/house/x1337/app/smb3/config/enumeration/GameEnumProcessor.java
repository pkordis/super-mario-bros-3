package house.x1337.app.smb3.config.enumeration;

import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.core.PriorityOrdered;
import org.springframework.stereotype.Component;

/**
 * Hydrates every game enum before any bean is created, so no bean ever sees an enum without its properties.
 */
@Component
public class GameEnumProcessor implements BeanFactoryPostProcessor, PriorityOrdered {
    private final GameEnumHydrator hydrator = new GameEnumHydrator();

    @Override
    public void postProcessBeanFactory(final ConfigurableListableBeanFactory beanFactory) {
        hydrator.hydrateAll();
    }

    @Override
    public int getOrder() {
        return HIGHEST_PRECEDENCE;
    }
}
