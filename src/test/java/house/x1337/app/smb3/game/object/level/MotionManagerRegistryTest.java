package house.x1337.app.smb3.game.object.level;

import house.x1337.app.smb3.bean.StaticBeanFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.beans.factory.ListableBeanFactory;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

class MotionManagerRegistryTest {
    private final ListableBeanFactory beanFactory = mock(ListableBeanFactory.class);
    private final MotionManager.Registry registry = new MotionManager.Registry(beanFactory);

    private MockedStatic<StaticBeanFactory> staticBeanFactory;

    @BeforeEach
    void prepare() {
        staticBeanFactory = mockStatic(StaticBeanFactory.class);
        staticBeanFactory.when(() -> StaticBeanFactory.getBean(MotionManager.Registry.class)).thenReturn(registry);
    }

    @AfterEach
    void tearDown() {
        staticBeanFactory.close();
    }

    @Test
    @DisplayName("A manager that updates last comes after all the others, which keep their order")
    void aManagerThatUpdatesLastComesLast() {
        // Prepare
        final MotionManager first = mock(MotionManager.class);
        final MotionManager last = mock(MotionManager.class);
        when(last.updatesLast()).thenReturn(true);
        final MotionManager second = mock(MotionManager.class);
        final Map<String, MotionManager> beans = new LinkedHashMap<>();
        beans.put("first", first);
        beans.put("last", last);
        beans.put("second", second);
        when(beanFactory.getBeansOfType(MotionManager.class)).thenReturn(beans);

        // Execute
        final List<MotionManager> all = List.copyOf(registry.getAll());

        // Verify
        assertThat(all).containsExactly(first, second, last);
    }
}
